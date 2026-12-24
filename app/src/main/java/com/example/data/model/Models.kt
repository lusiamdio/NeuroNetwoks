package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CardTemplate(
    val id: String,
    val displayName: String,
    val tagline: String,
    val bgColor: Color,
    val surfaceColor: Color,
    val accentColor: Color,
    val textColor: Color,
    val secondaryTextColor: Color,
    val isLight: Boolean
) {
    EXECUTIVE(
        id = "executive",
        displayName = "Executive",
        tagline = "Obsidian minimalism",
        bgColor = Color(0xFF0A0A0C),
        surfaceColor = Color(0xFF14141C),
        accentColor = Color(0xFFFFFFFF),
        textColor = Color(0xFFFFFFFF),
        secondaryTextColor = Color(0xB3FFFFFF),
        isLight = false
    ),
    MINIMAL(
        id = "minimal",
        displayName = "Minimal",
        tagline = "Pure editorial light",
        bgColor = Color(0xFFFFFFFF),
        surfaceColor = Color(0xFFF3F4F6),
        accentColor = Color(0xFF111827),
        textColor = Color(0xFF09090B),
        secondaryTextColor = Color(0xFF4B5563),
        isLight = true
    ),
    LUXURY_GOLD(
        id = "luxury_gold",
        displayName = "Luxury Gold",
        tagline = "Private banking prestige",
        bgColor = Color(0xFF1A1A24),
        surfaceColor = Color(0xFF232332),
        accentColor = Color(0xFFFBBF24),
        textColor = Color(0xFFFEF3C7),
        secondaryTextColor = Color(0xFFD1C4A1),
        isLight = false
    ),
    CORPORATE(
        id = "corporate",
        displayName = "Corporate",
        tagline = "Enterprise clarity",
        bgColor = Color(0xFF0D1117),
        surfaceColor = Color(0xFF161B22),
        accentColor = Color(0xFF3B82F6),
        textColor = Color(0xFFF0F6FC),
        secondaryTextColor = Color(0xFF9FB3C8),
        isLight = false
    ),
    CREATIVE(
        id = "creative",
        displayName = "Creative",
        tagline = "Studio avant-garde",
        bgColor = Color(0xFF110E14),
        surfaceColor = Color(0xFF1D1624),
        accentColor = Color(0xFFEC4899),
        textColor = Color(0xFFFDF2F8),
        secondaryTextColor = Color(0xFFE0B4CC),
        isLight = false
    ),
    STARTUP(
        id = "startup",
        displayName = "Startup",
        tagline = "High-velocity founder",
        bgColor = Color(0xFF0A1412),
        surfaceColor = Color(0xFF11231F),
        accentColor = Color(0xFF10B981),
        textColor = Color(0xFFECFDF5),
        secondaryTextColor = Color(0xFFA7F3D0),
        isLight = false
    ),
    PERSONAL_BRAND(
        id = "personal_brand",
        displayName = "Personal Brand",
        tagline = "Bold keynote presence",
        bgColor = Color(0xFF140A0A),
        surfaceColor = Color(0xFF231212),
        accentColor = Color(0xFFF97316),
        textColor = Color(0xFFFFF7ED),
        secondaryTextColor = Color(0xFFFDBA74),
        isLight = false
    ),
    FINANCE(
        id = "finance",
        displayName = "Finance",
        tagline = "Capital markets precision",
        bgColor = Color(0xFF081A26),
        surfaceColor = Color(0xFF0F2B3E),
        accentColor = Color(0xFF06B6D4),
        textColor = Color(0xFFECFEFF),
        secondaryTextColor = Color(0xFFA5F3FC),
        isLight = false
    ),
    HEALTHCARE(
        id = "healthcare",
        displayName = "Healthcare",
        tagline = "Clinical trust light",
        bgColor = Color(0xFFF8FAFC),
        surfaceColor = Color(0xFFE2E8F0),
        accentColor = Color(0xFF2563EB),
        textColor = Color(0xFF0F172A),
        secondaryTextColor = Color(0xFF475569),
        isLight = true
    ),
    ACADEMIC(
        id = "academic",
        displayName = "Academic",
        tagline = "Research & distinction",
        bgColor = Color(0xFF27272A),
        surfaceColor = Color(0xFF333338),
        accentColor = Color(0xFFEAB308),
        textColor = Color(0xFFFAFAFA),
        secondaryTextColor = Color(0xFFD4D4D8),
        isLight = false
    );

    companion object {
        fun fromId(id: String?): CardTemplate =
            entries.firstOrNull { it.id == id } ?: EXECUTIVE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val uuid: String = "",
    val fullName: String = "",
    val jobTitle: String = "",
    val company: String = "",
    val email: String = "",
    val phone: String = "",
    val website: String = "",
    val bio: String = "",
    val template: String = CardTemplate.EXECUTIVE.id,
    val themeColor: String = "#06B6D4",
    val linkedin: String = "",
    val twitter: String = "",
    val instagram: String = "",
    val whatsapp: String = "",
    val calendly: String = "",
    val portfolio: String = "",
    val industry: String = "",
    val avatarUrl: String = "",
    val bannerUrl: String = "",
    val status: String = "Active",
    val role: String = "individual",
    val plan: String = "Pro",
    val profileViews: Int = 0,
    val cardSaves: Int = 0,
    val aiCreditsUsed: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isAdmin: Boolean get() = role == "super_admin"
    val isSuspended: Boolean get() = status == "Suspended"
    val initials: String
        get() = fullName.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "NN" }
}

@Keep
@IgnoreExtraProperties
data class Contact(
    @DocumentId val id: String = "",
    val userId: String = "",
    val uuid: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val fullName: String = "",
    val jobTitle: String = "",
    val company: String = "",
    val email: String = "",
    val phone: String = "",
    val industry: String = "",
    val roleLevel: String = "Executive",
    val opportunityType: String = "client",
    val contactScore: Int = 82,
    val aiTags: List<String> = emptyList(),
    val aiSummary: String = "",
    val metAt: String = "",
    val notes: String = "",
    val profilePhoto: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Note(
    @DocumentId val id: String = "",
    val userId: String = "",
    val uuid: String = "",
    val title: String = "",
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val uuid: String = "",
    val type: String = "system",
    val title: String = "",
    val content: String = "",
    val priority: String = "normal",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BiometricCredential(
    @DocumentId val id: String = "",
    val userId: String = "",
    val uuid: String = "",
    val userEmail: String = "",
    val credentialId: String = "",
    val type: String = "android-biometric",
    val rawId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CardComment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cardId: String = "",
    val authorName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Broadcast(
    @DocumentId val id: String = "",
    val adminId: String = "",
    val subject: String = "",
    val body: String = "",
    val priority: String = "normal",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val adminId: String = "",
    val adminEmail: String = "",
    val action: String = "",
    val details: String = "",
    val level: String = "INFO",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val signupsEnabled: Boolean = true,
    val copilotSpeed: String = "fast",
    val maintenanceMode: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProximitySession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val jobTitle: String = "",
    val company: String = "",
    val industry: String = "",
    val matchScore: Int = 85,
    val distanceMeters: Int = 180,
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// AI Studio & Biometrics UI models
data class ChatMessage(
    val id: String,
    val role: String, // "user" or "model"
    val text: String,
    val persona: String = "",
    val citations: List<String> = emptyList(),
    val timestampMs: Long = System.currentTimeMillis()
)

data class CardConcept(
    val suggestedTemplate: String,
    val suggestedColorHex: String,
    val suggestedIndustry: String,
    val headlineTagline: String,
    val bioSuggestion: String,
    val rationale: String
)

data class ExtractedCard(
    val fullName: String,
    val jobTitle: String,
    val company: String,
    val email: String,
    val phone: String,
    val industry: String
)

data class NormalizedPoint(val x: Float, val y: Float)

data class FaceDetectionResult(
    val label: String,
    val boxLeft: Float,
    val boxTop: Float,
    val boxRight: Float,
    val boxBottom: Float,
    val landmarks: Map<String, NormalizedPoint>,
    val gender: String,
    val ageRange: String,
    val expression: String,
    val glasses: Boolean,
    val embedding64: List<Float>
)

data class FaceComparisonResult(
    val scorePercent: Float,
    val cosinePercent: Float,
    val geometricPercent: Float,
    val matched: Boolean,
    val summary: String,
    val faceA: FaceDetectionResult,
    val faceB: FaceDetectionResult
)
