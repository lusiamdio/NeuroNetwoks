package com.example.core

import com.example.BuildConfig
import com.example.data.model.ChatMessage
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

/**
 * Calls the authenticated server-side `openaiFallback` Cloud Function when Gemini fails.
 * `OPENAI_API_KEY` is strictly excluded from the Android APK / BuildConfig and lives only
 * in Cloud Functions secrets.
 */
object OpenAiFallbackClient {
    private const val PLACEHOLDER_URL = "https://your-backend.example.com"

    val backendUrl: String
        get() {
            val aiUrl = BuildConfig.AI_FALLBACK_URL.trim()
            if (isValidBackendEndpoint(aiUrl)) return aiUrl
            val stripeUrl = BuildConfig.STRIPE_BACKEND_URL.trim()
            if (isValidBackendEndpoint(stripeUrl)) return stripeUrl
            return ""
        }

    val isConfigured: Boolean
        get() = backendUrl.isNotEmpty()

    fun isValidBackendEndpoint(rawUrl: String): Boolean {
        return try {
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty() || trimmed == PLACEHOLDER_URL) return false
            val uri = URI(trimmed)
            uri.scheme?.equals("https", ignoreCase = true) == true &&
                !uri.host.isNullOrBlank() &&
                uri.host != "your-backend.example.com"
        } catch (_: Exception) {
            false
        }
    }

    suspend fun generateText(
        systemInstruction: String,
        prompt: String,
        history: List<ChatMessage> = emptyList()
    ): Result<String> = withContext(Dispatchers.IO) {
        val baseUrl = backendUrl.trimEnd('/')
        if (baseUrl.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("OpenAI fallback proxy URL is not configured (set AI_FALLBACK_URL in Secrets).")
            )
        }
        val user = Firebase.auth.currentUser
            ?: return@withContext Result.failure(IllegalStateException("Sign in required for AI fallback."))

        try {
            val idToken = user.getIdToken(false).await().token
                ?: return@withContext Result.failure(IllegalStateException("Unable to verify sign-in token."))

            val endpoint = URL("$baseUrl/openaiFallback")
            val conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 30_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $idToken")
            }

            try {
                val historyArr = JSONArray().apply {
                    history.takeLast(10).forEach { msg ->
                        put(
                            JSONObject()
                                .put("role", if (msg.role == "user") "user" else "assistant")
                                .put("text", msg.text.take(4000))
                        )
                    }
                }
                val payload = JSONObject()
                    .put("systemInstruction", systemInstruction.take(4000))
                    .put("prompt", prompt.take(8000))
                    .put("history", historyArr)
                    .toString()

                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload) }

                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

                if (code !in 200..299) {
                    val serverMsg = runCatching { JSONObject(body).optString("error") }.getOrNull().orEmpty()
                    return@withContext Result.failure(
                        IllegalStateException(serverMsg.ifBlank { "OpenAI fallback returned HTTP $code." })
                    )
                }

                val text = JSONObject(body).optString("text").trim()
                if (text.isBlank()) {
                    Result.failure(IllegalStateException("OpenAI fallback returned an empty response."))
                } else {
                    Result.success(text)
                }
            } finally {
                conn.disconnect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "OpenAI fallback request failed."))
        }
    }
}
