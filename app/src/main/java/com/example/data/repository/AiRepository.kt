package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.CardConcept
import com.example.data.model.ChatMessage
import com.example.data.model.Contact
import com.example.data.model.ExtractedCard
import com.example.data.model.FaceComparisonResult
import com.example.data.model.FaceDetectionResult
import com.example.data.model.NormalizedPoint
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.sqrt

private const val TAG = "AiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val IMAGE_MODEL = "gemini-nano-banana-2.1"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class AiRepository {

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; failing over to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun textModel(modelName: String, level: ThinkingLevel, systemText: String? = null) =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = systemText?.let { content { text(it) } }
        )

    private fun jsonModel(modelName: String, level: ThinkingLevel, schema: Schema, maxTokens: Int = 4096) =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryText by lazy { textModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackText by lazy { textModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    // 1. Multi-turn Persona Chatbot
    suspend fun sendChatTurn(
        history: List<ChatMessage>,
        userPrompt: String,
        persona: String,
        webGrounding: Boolean,
        mapsGrounding: Boolean,
        coordsText: String?,
        onStreamChunk: (String) -> Unit
    ): Result<ChatMessage> {
        return try {
            val personaInstruction = buildString {
                append("You are an executive assistant inside Neuro NetWorks operating as a $persona. ")
                when (persona) {
                    "Brand Consultant" -> append("Focus on executive positioning, visual identity, storytelling, and authority.")
                    "Tech Expert" -> append("Provide sharp architectural, AI, and engineering insights with crisp structure.")
                    "Geo Navigator" -> append("Recommend networking venues, executive hubs, conferences, and strategic locations.")
                }
                if (webGrounding) append(" Ground answers in up-to-date verifiable industry knowledge and include source names where relevant.")
                if (mapsGrounding && !coordsText.isNullOrBlank()) {
                    append(" User device GPS coordinates: $coordsText. Tailor place recommendations near these coordinates.")
                }
            }
            val pModel = textModel(PRIMARY_MODEL, ThinkingLevel.LOW, personaInstruction)
            val fModel = textModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, personaInstruction)
            val sdkHistory: List<Content> = history.takeLast(12).map { msg ->
                content(if (msg.role == "user") "user" else "model") { text(msg.text) }
            }
            val fullReply = runWithFallback(pModel, fModel) { model ->
                val chat = model.startChat(history = sdkHistory)
                val sb = StringBuilder()
                chat.sendMessageStream(userPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        sb.append(delta)
                        onStreamChunk(sb.toString())
                    }
                }
                sb.toString()
            }
            val citations = buildList {
                if (webGrounding) add("Web Search Grounding Enabled")
                if (mapsGrounding && !coordsText.isNullOrBlank()) add("GPS Context: $coordsText")
            }
            Result.success(
                ChatMessage(
                    id = "m_${System.currentTimeMillis()}",
                    role = "model",
                    text = fullReply.ifBlank { "No response returned." },
                    persona = persona,
                    citations = citations
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Chat turn failed", e)
            Result.failure(e)
        }
    }

    // 2. AI Studio Image Generation (Nano Banana 2.1)
    suspend fun generateStudioImage(prompt: String, aspectRatio: String): Result<Bitmap> {
        return try {
            val fullPrompt = "Ultra-sharp executive futuristic studio artwork, aspect ratio $aspectRatio: $prompt"
            val model = Firebase.ai.generativeModel(
                modelName = IMAGE_MODEL,
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.IMAGE)
                }
            )
            val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
                val response = model.generateContent(fullPrompt)
                response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()?.image
            }
            if (bitmap != null) {
                Result.success(bitmap)
            } else {
                Result.failure(IllegalStateException("No image was returned by the model."))
            }
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Image generation timed out after 60 seconds."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Image generation failed", e)
            Result.failure(e)
        }
    }

    // 3. Networking Copy Generator
    suspend fun generateNetworkingCopy(mode: String, contextText: String, profile: UserProfile?): Result<String> {
        return try {
            val prompt = """
                You are Neuro NetWorks AI Networking Assistant.
                User Profile: ${profile?.fullName ?: "Executive"}, ${profile?.jobTitle ?: "Leader"} at ${profile?.company ?: "Organization"} (${profile?.industry ?: "Technology"}).
                Mode: $mode
                Context: ${contextText.ifBlank { "Connecting with a high-value investor or strategic partner at an executive summit." }}

                Produce crisp, ready-to-send executive copy tailored to this mode:
                - If Icebreakers: provide 3 distinct conversation starters.
                - If Pitch: write a compelling 30-second elevator pitch.
                - If Follow-up: write a polished follow-up email with Subject line and brief strategic note.
            """.trimIndent()
            val text = runWithFallback(primaryText, fallbackText) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { sb.append(it) }
                }
                sb.toString()
            }
            Result.success(text.ifBlank { "No copy generated." })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Networking copy failed", e)
            Result.failure(e)
        }
    }

    // 4. Vault Contact Outreach Assistant
    suspend fun generateContactOutreach(contact: Contact, profile: UserProfile?): Result<String> {
        return try {
            val prompt = """
                Write a concise, personalized executive outreach message from ${profile?.fullName ?: "me"} (${profile?.jobTitle ?: "Leader"} at ${profile?.company ?: ""})
                to ${contact.fullName} (${contact.jobTitle} at ${contact.company}).
                Opportunity Type: ${contact.opportunityType}
                Met at: ${contact.metAt.ifBlank { "recent executive event" }}
                Notes: ${contact.notes.ifBlank { contact.aiSummary }}
                Keep it warm, high-signal, under 90 words.
            """.trimIndent()
            val response = runWithFallback(primaryText, fallbackText) { it.generateContent(prompt) }
            Result.success(response.text.orEmpty().ifBlank { "Unable to draft outreach message." })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Outreach failed", e)
            Result.failure(e)
        }
    }

    // 5. Business Card OCR Structured Extraction
    private val cardOcrSchema = Schema.obj(
        properties = mapOf(
            "full_name" to Schema.string(description = "Full name on the business card"),
            "job_title" to Schema.string(description = "Job title or role"),
            "company" to Schema.string(description = "Company or organization name"),
            "email" to Schema.string(description = "Email address"),
            "phone" to Schema.string(description = "Phone number"),
            "industry" to Schema.string(description = "Inferred industry sector")
        )
    )

    suspend fun extractBusinessCard(bitmap: Bitmap): Result<ExtractedCard> {
        return try {
            val pModel = jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, cardOcrSchema, 4096)
            val fModel = jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, cardOcrSchema, 4096)
            val scaled = scaleBitmapIfNeeded(bitmap, 1280)
            val req = content {
                image(scaled)
                text("Extract all contact details from this business card image into the required JSON fields. Leave empty strings for unreadable fields.")
            }
            val rawJson = runWithFallback(pModel, fModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(req).collect { sb.append(it.text.orEmpty()) }
                sb.toString()
            }
            val obj = JSONObject(rawJson)
            Result.success(
                ExtractedCard(
                    fullName = obj.optString("full_name", "").ifBlank { "Unknown Contact" },
                    jobTitle = obj.optString("job_title", ""),
                    company = obj.optString("company", ""),
                    email = obj.optString("email", ""),
                    phone = obj.optString("phone", ""),
                    industry = obj.optString("industry", "Technology")
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Business card OCR failed", e)
            Result.failure(e)
        }
    }

    // 6. AI Card Concept Generator
    private val cardConceptSchema = Schema.obj(
        properties = mapOf(
            "suggestedTemplate" to Schema.enumeration(
                values = listOf(
                    "executive", "minimal", "luxury_gold", "corporate", "creative",
                    "startup", "personal_brand", "finance", "healthcare", "academic"
                )
            ),
            "suggestedColorHex" to Schema.string(description = "Hex color like #06B6D4"),
            "suggestedIndustry" to Schema.string(description = "Refined industry label"),
            "headlineTagline" to Schema.string(description = "Short executive positioning tagline"),
            "bioSuggestion" to Schema.string(description = "Compelling 2-sentence bio"),
            "rationale" to Schema.string(description = "Why this visual identity fits the user")
        )
    )

    suspend fun generateCardConcept(profile: UserProfile, directionPrompt: String): Result<CardConcept> {
        return try {
            val pModel = jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, cardConceptSchema, 4096)
            val fModel = jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, cardConceptSchema, 4096)
            val prompt = """
                Propose an elevated digital business card concept for:
                Name: ${profile.fullName}
                Title: ${profile.jobTitle}
                Company: ${profile.company}
                Industry: ${profile.industry}
                Current template: ${profile.template}
                Direction requested: ${directionPrompt.ifBlank { "Futuristic luxury executive authority" }}
            """.trimIndent()
            val rawJson = runWithFallback(pModel, fModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { sb.append(it.text.orEmpty()) }
                sb.toString()
            }
            val obj = JSONObject(rawJson)
            Result.success(
                CardConcept(
                    suggestedTemplate = obj.optString("suggestedTemplate", "luxury_gold"),
                    suggestedColorHex = obj.optString("suggestedColorHex", "#06B6D4"),
                    suggestedIndustry = obj.optString("suggestedIndustry", profile.industry),
                    headlineTagline = obj.optString("headlineTagline", ""),
                    bioSuggestion = obj.optString("bioSuggestion", profile.bio),
                    rationale = obj.optString("rationale", "")
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Card concept generation failed", e)
            Result.failure(e)
        }
    }

    // 7. Face Biometrics Detection, Landmarks, Attributes & 64-D Embedding
    private val faceSchema = Schema.obj(
        properties = mapOf(
            "label" to Schema.string(description = "Face identifier like FACE_1"),
            "boxLeft" to Schema.double(description = "Normalized 0..1 bounding box left"),
            "boxTop" to Schema.double(description = "Normalized 0..1 bounding box top"),
            "boxRight" to Schema.double(description = "Normalized 0..1 bounding box right"),
            "boxBottom" to Schema.double(description = "Normalized 0..1 bounding box bottom"),
            "leftEyeX" to Schema.double(), "leftEyeY" to Schema.double(),
            "rightEyeX" to Schema.double(), "rightEyeY" to Schema.double(),
            "noseTipX" to Schema.double(), "noseTipY" to Schema.double(),
            "mouthLeftX" to Schema.double(), "mouthLeftY" to Schema.double(),
            "mouthRightX" to Schema.double(), "mouthRightY" to Schema.double(),
            "leftEarX" to Schema.double(), "leftEarY" to Schema.double(),
            "rightEarX" to Schema.double(), "rightEarY" to Schema.double(),
            "chinX" to Schema.double(), "chinY" to Schema.double(),
            "leftEyebrowX" to Schema.double(), "leftEyebrowY" to Schema.double(),
            "rightEyebrowX" to Schema.double(), "rightEyebrowY" to Schema.double(),
            "gender" to Schema.string(),
            "ageRange" to Schema.string(),
            "expression" to Schema.string(),
            "glasses" to Schema.boolean(),
            "embedding64" to Schema.array(
                items = Schema.double(),
                description = "Exactly 64 normalized floats between -1.0 and 1.0 representing facial biometric descriptor features"
            )
        )
    )

    suspend fun analyzeFaceBiometrics(bitmap: Bitmap): Result<FaceDetectionResult> {
        return try {
            val pModel = jsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, faceSchema, 8192)
            val fModel = jsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, faceSchema, 8192)
            val scaled = scaleBitmapIfNeeded(bitmap, 1024)
            val req = content {
                image(scaled)
                text(
                    "Perform detailed facial biometric analysis on the primary face in this image. " +
                        "Return normalized 0..1 bounding box coordinates, exact 0..1 facial landmark points, attributes, " +
                        "and a 64-element float feature descriptor vector in embedding64 with values in [-1, 1]."
                )
            }
            val rawJson = runWithFallback(pModel, fModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(req).collect { sb.append(it.text.orEmpty()) }
                sb.toString()
            }
            Result.success(parseFaceDetection(JSONObject(rawJson)))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Face biometrics analysis failed", e)
            Result.failure(e)
        }
    }

    suspend fun compareFaces(bitmapA: Bitmap, bitmapB: Bitmap): Result<FaceComparisonResult> {
        val resA = analyzeFaceBiometrics(bitmapA).getOrElse { return Result.failure(it) }
        val resB = analyzeFaceBiometrics(bitmapB).getOrElse { return Result.failure(it) }

        val cosine = cosineSimilarity(resA.embedding64, resB.embedding64)
        val cosinePercent = (((cosine + 1f) / 2f) * 100f).coerceIn(0f, 100f)

        val geomA = computeGeometricRatios(resA)
        val geomB = computeGeometricRatios(resB)
        val diff = abs(geomA.first - geomB.first) + abs(geomA.second - geomB.second)
        val geometricPercent = ((1f - (diff / 1.5f)).coerceIn(0f, 1f)) * 100f

        val finalScore = (0.75f * cosinePercent + 0.25f * geometricPercent).coerceIn(0f, 100f)
        val matched = finalScore >= 75.0f
        val summary = if (matched) {
            "Identity alignment verified across 64-D descriptor and facial ratio geometry."
        } else {
            "Insufficient biometric alignment below 75.0% threshold."
        }

        return Result.success(
            FaceComparisonResult(
                scorePercent = finalScore,
                cosinePercent = cosinePercent,
                geometricPercent = geometricPercent,
                matched = matched,
                summary = summary,
                faceA = resA,
                faceB = resB
            )
        )
    }

    private fun parseFaceDetection(obj: JSONObject): FaceDetectionResult {
        fun pt(kx: String, ky: String, fx: Float, fy: Float) =
            NormalizedPoint(obj.optDouble(kx, fx.toDouble()).toFloat().coerceIn(0f, 1f), obj.optDouble(ky, fy.toDouble()).toFloat().coerceIn(0f, 1f))

        val landmarks = mapOf(
            "leftEye" to pt("leftEyeX", "leftEyeY", 0.41f, 0.39f),
            "rightEye" to pt("rightEyeX", "rightEyeY", 0.59f, 0.39f),
            "noseTip" to pt("noseTipX", "noseTipY", 0.50f, 0.49f),
            "mouthLeft" to pt("mouthLeftX", "mouthLeftY", 0.43f, 0.58f),
            "mouthRight" to pt("mouthRightX", "mouthRightY", 0.57f, 0.58f),
            "leftEar" to pt("leftEarX", "leftEarY", 0.30f, 0.43f),
            "rightEar" to pt("rightEarX", "rightEarY", 0.70f, 0.43f),
            "chin" to pt("chinX", "chinY", 0.50f, 0.69f),
            "leftEyebrow" to pt("leftEyebrowX", "leftEyebrowY", 0.41f, 0.34f),
            "rightEyebrow" to pt("rightEyebrowX", "rightEyebrowY", 0.59f, 0.34f)
        )

        val arr = obj.optJSONArray("embedding64") ?: JSONArray()
        val vec = MutableList(64) { idx ->
            if (idx < arr.length()) arr.optDouble(idx, 0.0).toFloat().coerceIn(-1f, 1f) else 0f
        }

        return FaceDetectionResult(
            label = obj.optString("label", "FACE_1").ifBlank { "FACE_1" },
            boxLeft = obj.optDouble("boxLeft", 0.25).toFloat().coerceIn(0f, 0.9f),
            boxTop = obj.optDouble("boxTop", 0.16).toFloat().coerceIn(0f, 0.9f),
            boxRight = obj.optDouble("boxRight", 0.75).toFloat().coerceIn(0.1f, 1f),
            boxBottom = obj.optDouble("boxBottom", 0.72).toFloat().coerceIn(0.1f, 1f),
            landmarks = landmarks,
            gender = obj.optString("gender", "Unknown"),
            ageRange = obj.optString("ageRange", "30-40"),
            expression = obj.optString("expression", "Neutral"),
            glasses = obj.optBoolean("glasses", false),
            embedding64 = vec
        )
    }

    private fun cosineSimilarity(a: List<Float>, b: List<Float>): Float {
        var dot = 0f
        var magA = 0f
        var magB = 0f
        for (i in 0 until minOf(a.size, b.size)) {
            dot += a[i] * b[i]
            magA += a[i] * a[i]
            magB += b[i] * b[i]
        }
        val denom = sqrt(magA) * sqrt(magB)
        return if (denom == 0f) 0f else (dot / denom).coerceIn(-1f, 1f)
    }

    private fun computeGeometricRatios(face: FaceDetectionResult): Pair<Float, Float> {
        val le = face.landmarks["leftEye"] ?: NormalizedPoint(0.4f, 0.4f)
        val re = face.landmarks["rightEye"] ?: NormalizedPoint(0.6f, 0.4f)
        val nt = face.landmarks["noseTip"] ?: NormalizedPoint(0.5f, 0.5f)
        val ml = face.landmarks["mouthLeft"] ?: NormalizedPoint(0.43f, 0.6f)
        val mr = face.landmarks["mouthRight"] ?: NormalizedPoint(0.57f, 0.6f)

        val eyeDist = dist(le, re).coerceAtLeast(0.01f)
        val eyeMid = NormalizedPoint((le.x + re.x) / 2f, (le.y + re.y) / 2f)
        val eyeToNose = dist(eyeMid, nt) / eyeDist
        val mouthToEye = dist(ml, mr) / eyeDist
        return eyeToNose to mouthToEye
    }

    private fun dist(a: NormalizedPoint, b: NormalizedPoint): Float {
        val dx = a.x - b.x
        val dy = a.y - b.y
        return sqrt(dx * dx + dy * dy)
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = maxOf(w, h)
        if (longest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        return Bitmap.createScaledBitmap(bitmap, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
    }
}
