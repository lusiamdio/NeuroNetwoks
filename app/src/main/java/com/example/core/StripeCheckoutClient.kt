package com.example.core

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

object StripeCheckoutClient {
    private val ALLOWED_PLANS = setOf("Pro", "Business")

    fun isValidStripeCheckoutUrl(rawUrl: String): Boolean {
        return try {
            val uri = URI(rawUrl.trim())
            val scheme = uri.scheme?.lowercase()
            val host = uri.host?.lowercase()
            scheme == "https" && (host == "checkout.stripe.com" || host == "billing.stripe.com")
        } catch (_: Exception) {
            false
        }
    }

    fun isValidBackendEndpoint(rawUrl: String): Boolean {
        return try {
            val uri = URI(rawUrl.trim())
            uri.scheme?.equals("https", ignoreCase = true) == true &&
                !uri.host.isNullOrBlank() &&
                uri.host != "your-backend.example.com"
        } catch (_: Exception) {
            false
        }
    }

    suspend fun createCheckoutSession(plan: String): Result<String> = withContext(Dispatchers.IO) {
        if (plan !in ALLOWED_PLANS) {
            return@withContext Result.failure(IllegalArgumentException("Unsupported plan selected."))
        }
        val baseUrl = StripeConfig.backendUrl.trimEnd('/')
        if (!isValidBackendEndpoint(baseUrl)) {
            return@withContext Result.failure(
                IllegalStateException("Set STRIPE_BACKEND_URL in AI Studio Secrets to enable live checkout.")
            )
        }
        val user = Firebase.auth.currentUser
            ?: return@withContext Result.failure(IllegalStateException("Please sign in before upgrading."))

        try {
            val idToken = user.getIdToken(false).await().token
                ?: return@withContext Result.failure(IllegalStateException("Unable to verify sign-in session."))

            val endpoint = URL("$baseUrl/createCheckoutSession")
            val conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 20_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $idToken")
            }

            try {
                val payload = JSONObject().put("plan", plan).toString()
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload) }

                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

                if (code !in 200..299) {
                    val serverMsg = runCatching { JSONObject(body).optString("error") }.getOrNull().orEmpty()
                    return@withContext Result.failure(
                        IllegalStateException(serverMsg.ifBlank { "Checkout service returned HTTP $code." })
                    )
                }

                val checkoutUrl = JSONObject(body).optString("checkoutUrl")
                if (!isValidStripeCheckoutUrl(checkoutUrl)) {
                    return@withContext Result.failure(
                        IllegalStateException("Received an invalid checkout URL from server.")
                    )
                }
                Result.success(checkoutUrl)
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Unable to start Stripe checkout."))
        }
    }
}
