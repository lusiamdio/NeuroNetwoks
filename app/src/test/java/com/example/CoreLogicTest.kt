package com.example

import com.example.core.AppLanguage
import com.example.core.LinkedInIntelUtils
import com.example.core.OpenAiFallbackClient
import com.example.core.StripeCheckoutClient
import com.example.core.ensureUUID
import com.example.core.isValidUUID
import com.example.data.model.CardTemplate
import com.example.data.model.ProspectSource
import com.example.data.model.UserProfile
import com.example.data.repository.AuthRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    @Test
    fun `linkedin url validator enforces https and profile paths`() {
        assertEquals(
            "https://www.linkedin.com/in/satya-nadella",
            LinkedInIntelUtils.normalizeAndValidateUrl("https://www.linkedin.com/in/satya-nadella/")
        )
        assertEquals(
            "https://www.linkedin.com/in/maria-silva-123456",
            LinkedInIntelUtils.normalizeAndValidateUrl("pt.linkedin.com/in/maria-silva-123456")
        )
        assertEquals(
            "https://www.linkedin.com/company/openai",
            LinkedInIntelUtils.normalizeAndValidateUrl("http://linkedin.com/company/openai?trk=feed")
        )
        assertNull(LinkedInIntelUtils.normalizeAndValidateUrl("https://evil.com/in/john-doe"))
        assertNull(LinkedInIntelUtils.normalizeAndValidateUrl("javascript:alert(1)"))
        assertNull(LinkedInIntelUtils.normalizeAndValidateUrl("https://www.linkedin.com/feed/"))
        assertNull(LinkedInIntelUtils.normalizeAndValidateUrl(""))
    }

    @Test
    fun `linkedin slug hint and section parser produce structured intel`() {
        assertEquals("Maria Silva", LinkedInIntelUtils.extractNameHint("https://www.linkedin.com/in/maria-silva-1234567"))
        val raw = """
            NAME: Maria Silva
            HEADLINE: VP of AI Strategy
            COMPANY: Orbit Cloud
            INDUSTRY: Enterprise AI
            HIGHLIGHTS:
            - Keynote speaker at Web Summit Lisbon
            - Led Series B product expansion
            COMMON_GROUND:
            - Shared focus on enterprise AI networking
            ICEBREAKERS:
            - Loved your Lisbon keynote on trustworthy AI adoption.
            - Congrats on the Orbit Cloud expansion this quarter!
            FOLLOW_UP:
            Hi Maria, great seeing your recent Web Summit talk. Would love to connect and compare notes on enterprise AI adoption.
        """.trimIndent()
        val parsed = LinkedInIntelUtils.parseProspectIntel(
            rawText = raw,
            url = "https://www.linkedin.com/in/maria-silva",
            sources = listOf(
                ProspectSource("Web Summit", "https://websummit.com/speakers"),
                ProspectSource("Bad Source", "http://insecure.example.com")
            )
        )
        assertEquals("Maria Silva", parsed.fullName)
        assertEquals("VP of AI Strategy", parsed.headline)
        assertEquals("Orbit Cloud", parsed.company)
        assertEquals(2, parsed.highlights.size)
        assertEquals(1, parsed.commonGround.size)
        assertEquals(2, parsed.icebreakers.size)
        assertTrue(parsed.followUpMessage.contains("Web Summit"))
        assertEquals(1, parsed.sources.size)
        assertEquals("https://websummit.com/speakers", parsed.sources.first().uri)
    }

    @Test
    fun `app language tag resolution supports en pt fr with fallback`() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("en-US"))
        assertEquals(AppLanguage.PORTUGUESE, AppLanguage.fromTag("pt_BR"))
        assertEquals(AppLanguage.FRENCH, AppLanguage.fromTag("fr-FR"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("de"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag(null))
    }

    @Test
    fun `openai fallback endpoint and email validation`() {
        assertTrue(OpenAiFallbackClient.isValidBackendEndpoint("https://us-central1-myapp.cloudfunctions.net"))
        assertFalse(OpenAiFallbackClient.isValidBackendEndpoint("https://your-backend.example.com"))
        assertFalse(OpenAiFallbackClient.isValidBackendEndpoint("http://us-central1-myapp.cloudfunctions.net"))
        assertFalse(OpenAiFallbackClient.isValidBackendEndpoint(""))

        assertTrue(AuthRepository.isValidEmail("exec@neuronetworks.app"))
        assertFalse(AuthRepository.isValidEmail("invalid-email"))
        assertFalse(AuthRepository.isValidEmail("missing@domain"))
        assertFalse(AuthRepository.isValidEmail(""))
    }
}
