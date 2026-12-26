package com.example

import com.example.core.StripeCheckoutClient
import com.example.core.ensureUUID
import com.example.core.isValidUUID
import com.example.data.model.CardTemplate
import com.example.data.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreLogicTest {

    @Test
    fun `uuid validation and deterministic generation`() {
        val valid = "550e8400-e29b-41d4-a716-446655440000"
        assertTrue(isValidUUID(valid))
        assertFalse(isValidUUID("not-a-uuid"))
        assertFalse(isValidUUID(""))

        val a = ensureUUID("user_seed_123")
        val b = ensureUUID("user_seed_123")
        assertTrue(isValidUUID(a))
        assertEquals(a, b)
        assertEquals(valid, ensureUUID(valid))
    }

    @Test
    fun `stripe checkout url and backend endpoint validation`() {
        assertTrue(StripeCheckoutClient.isValidStripeCheckoutUrl("https://checkout.stripe.com/c/pay/cs_test_123"))
        assertTrue(StripeCheckoutClient.isValidStripeCheckoutUrl("https://billing.stripe.com/p/session/123"))
        assertFalse(StripeCheckoutClient.isValidStripeCheckoutUrl("http://checkout.stripe.com/c/pay/cs_test_123"))
        assertFalse(StripeCheckoutClient.isValidStripeCheckoutUrl("https://evil.example.com/checkout.stripe.com"))
        assertFalse(StripeCheckoutClient.isValidStripeCheckoutUrl("javascript:alert(1)"))

        assertTrue(StripeCheckoutClient.isValidBackendEndpoint("https://us-central1-myapp.cloudfunctions.net"))
        assertFalse(StripeCheckoutClient.isValidBackendEndpoint("https://your-backend.example.com"))
        assertFalse(StripeCheckoutClient.isValidBackendEndpoint("http://us-central1-myapp.cloudfunctions.net"))
    }

    @Test
    fun `card template fallback and profile role flags`() {
        assertEquals(10, CardTemplate.entries.size)
        assertEquals(CardTemplate.LUXURY_GOLD, CardTemplate.fromId("luxury_gold"))
        assertEquals(CardTemplate.EXECUTIVE, CardTemplate.fromId("unknown_template"))

        val regular = UserProfile(role = "individual", status = "Active")
        assertFalse(regular.isAdmin)
        assertFalse(regular.isSuspended)

        val admin = UserProfile(role = "super_admin", status = "Active")
        assertTrue(admin.isAdmin)

        val suspended = UserProfile(role = "individual", status = "Suspended")
        assertTrue(suspended.isSuspended)
    }
}
