package com.example.data.repository

import android.graphics.Bitmap
import android.util.Log
import com.example.core.LinkedInIntelUtils
import com.example.core.OpenAiFallbackClient
import com.example.data.model.CardConcept
import com.example.data.model.ChatMessage
import com.example.data.model.Contact
import com.example.data.model.ExtractedCard
import com.example.data.model.ProspectIntel
import com.example.data.model.ProspectSource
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
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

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
            Log.w(TAG, "Gemini chat turn failed; trying OpenAI fallback", e)
            if (OpenAiFallbackClient.isConfigured) {
                val personaInstruction = "You are an executive assistant inside Neuro NetWorks operating as a $persona."
                val fallbackRes = OpenAiFallbackClient.generateText(
                    systemInstruction = personaInstruction,
                    prompt = userPrompt,
                    history = history
                )
                if (fallbackRes.isSuccess) {
                    val reply = fallbackRes.getOrThrow()
                    onStreamChunk(reply)
                    return Result.success(
                        ChatMessage(
                            id = "m_${System.currentTimeMillis()}",
                            role = "model",
                            text = reply,
                            persona = persona,
                            citations = listOf("Fallback: OpenAI gpt-4o-mini")
                        )
                    )
                }
            }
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
            Log.w(TAG, "Gemini networking copy failed; trying OpenAI fallback", e)
            if (OpenAiFallbackClient.isConfigured) {
                val prompt = "Mode: $mode. Profile: ${profile?.fullName ?: "Executive"}, ${profile?.jobTitle ?: "Leader"} at ${profile?.company ?: "Organization"}. Context: $contextText"
                val fb = OpenAiFallbackClient.generateText(
                    systemInstruction = "You are Neuro NetWorks AI Networking Assistant. Produce crisp executive copy.",
                    prompt = prompt
                )
                if (fb.isSuccess) return fb
            }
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
            Log.w(TAG, "Gemini outreach failed; trying OpenAI fallback", e)
            if (OpenAiFallbackClient.isConfigured) {
                val prompt = "Write a warm under-90-word executive outreach message from ${profile?.fullName ?: "me"} to ${contact.fullName} (${contact.jobTitle} at ${contact.company}). Notes: ${contact.notes.ifBlank { contact.aiSummary }}"
                val fb = OpenAiFallbackClient.generateText(
                    systemInstruction = "You write concise, high-signal executive outreach messages.",
                    prompt = prompt
                )
                if (fb.isSuccess) return fb
            }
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

    // 7. LinkedIn Prospect Public Intel (Google Search Grounding)
    suspend fun analyzeLinkedInProspect(
        normalizedUrl: String,
        meetingContext: String,
        profile: UserProfile?,
        languageName: String
    ): Result<ProspectIntel> {
        return try {
            val nameHint = LinkedInIntelUtils.extractNameHint(normalizedUrl)
            val searchInstruction = """
                You are an executive networking researcher inside Neuro NetWorks.
                Use Google Search grounding to gather the MOST RECENT publicly indexed information about the prospect referenced by this LinkedIn URL: $normalizedUrl (name hint from URL: $nameHint).
                Do NOT claim to have accessed private login-walled LinkedIn profile sections. If exact public details are sparse, state transparently what is publicly verifiable vs general sector context.
                Write all content strictly in $languageName, while keeping these exact uppercase section labels unchanged:
                NAME: <Full name or best verified match>
                HEADLINE: <Current role / title>
                COMPANY: <Current company or organization>
                INDUSTRY: <Industry sector>
                HIGHLIGHTS:
                - <Up to 4 concise bullet points on recent public work, talks, launches, press, or roles>
                COMMON_GROUND:
                - <Up to 3 relevant conversation angles linking the user's background to the prospect>
                ICEBREAKERS:
                - <3 distinct, natural, non-salesy networking icebreakers>
                FOLLOW_UP:
                <One crisp, warm first-touch LinkedIn/email message under 85 words>
            """.trimIndent()

            val pModel = Firebase.ai.generativeModel(
                modelName = PRIMARY_MODEL,
                tools = listOf(Tool.googleSearch()),
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
                },
                systemInstruction = content { text(searchInstruction) }
            )
            val fModel = Firebase.ai.generativeModel(
                modelName = FALLBACK_MODEL,
                tools = listOf(Tool.googleSearch()),
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
                },
                systemInstruction = content { text(searchInstruction) }
            )

            val userPrompt = buildString {
                append("Research public information for: $normalizedUrl (hint: $nameHint).\n")
                append("My executive profile: ${profile?.fullName ?: "Executive"}, ")
                append("${profile?.jobTitle ?: "Leader"} at ${profile?.company ?: "Organization"} ")
                append("(${profile?.industry ?: "Technology"}).\n")
                if (meetingContext.isNotBlank()) {
                    append("Networking context: $meetingContext\n")
                }
                append("Prioritize recent public news, posts, speaking engagements, funding, or leadership updates.")
            }

            val response = runWithFallback(pModel, fModel) { model ->
                model.generateContent(userPrompt)
            }
            val rawText = response.text.orEmpty()
            val sources = response.candidates
                .firstOrNull()
                ?.groundingMetadata
                ?.groundingChunks
                ?.mapNotNull { chunk ->
                    val web = chunk.web ?: return@mapNotNull null
                    val uri = web.uri ?: return@mapNotNull null
                    if (!uri.startsWith("https://")) return@mapNotNull null
                    ProspectSource(
                        title = web.title?.takeIf { it.isNotBlank() } ?: uri,
                        uri = uri
                    )
                }
                ?.distinctBy { it.uri }
                .orEmpty()

            if (rawText.isBlank()) {
                Result.failure(IllegalStateException("No public research summary was returned."))
            } else {
                Result.success(LinkedInIntelUtils.parseProspectIntel(rawText, normalizedUrl, sources))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Gemini LinkedIn prospect intel failed; trying OpenAI fallback", e)
            if (OpenAiFallbackClient.isConfigured) {
                val nameHint = LinkedInIntelUtils.extractNameHint(normalizedUrl)
                val sys = "You are an executive networking advisor. Respond strictly in $languageName using these exact section headers: NAME:, HEADLINE:, COMPANY:, INDUSTRY:, HIGHLIGHTS:, COMMON_GROUND:, ICEBREAKERS:, FOLLOW_UP:. State transparently that live web lookup was unavailable (fallback mode) and never fabricate private LinkedIn data."
                val prompt = "Prospect LinkedIn URL: $normalizedUrl (name hint: $nameHint). Context: $meetingContext. My profile: ${profile?.fullName ?: "Executive"}, ${profile?.jobTitle ?: "Leader"} at ${profile?.company ?: "Organization"}."
                val fb = OpenAiFallbackClient.generateText(sys, prompt)
                if (fb.isSuccess) {
                    val parsed = LinkedInIntelUtils.parseProspectIntel(
                        rawText = fb.getOrThrow(),
                        url = normalizedUrl,
                        sources = emptyList()
                    )
                    return Result.success(parsed)
                }
            }
            Result.failure(e)
        }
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
