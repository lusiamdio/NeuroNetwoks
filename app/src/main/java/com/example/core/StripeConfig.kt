package com.example.core

import com.example.BuildConfig

/**
 * Reads client-safe Stripe configuration injected via the Secrets Gradle Plugin.
 *
 * Server-only secrets (`STRIPE_SECRET_KEY`, `STRIPE_WEBHOOK_SECRET`) are strictly excluded
 * from BuildConfig in `app/build.gradle.kts` and must only be used by your backend endpoint
 * (e.g., Firebase Cloud Functions) to create PaymentIntents/Checkout Sessions and verify webhooks.
 */
object StripeConfig {
    private const val PLACEHOLDER_PK = "pk_test_replace_with_your_publishable_key"
    private const val PLACEHOLDER_URL = "https://your-backend.example.com"

    val publishableKey: String
        get() = BuildConfig.STRIPE_PUBLISHABLE_KEY.trim()

    val backendUrl: String
        get() = BuildConfig.STRIPE_BACKEND_URL.trim()

    val isPublishableKeyConfigured: Boolean
        get() = publishableKey.isNotEmpty() &&
            publishableKey != PLACEHOLDER_PK &&
            (publishableKey.startsWith("pk_test_") || publishableKey.startsWith("pk_live_"))

    val isBackendUrlConfigured: Boolean
        get() = backendUrl.isNotEmpty() &&
            backendUrl != PLACEHOLDER_URL &&
            backendUrl.startsWith("https://")

    val isLiveMode: Boolean
        get() = isPublishableKeyConfigured && publishableKey.startsWith("pk_live_")

    val isReadyForCheckout: Boolean
        get() = isPublishableKeyConfigured && isBackendUrlConfigured

    val modeLabel: String
        get() = when {
            !isPublishableKeyConfigured -> "AWAITING SECRETS"
            isLiveMode -> "LIVE MODE"
            else -> "TEST MODE"
        }
}
