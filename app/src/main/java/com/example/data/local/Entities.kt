package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.CardComment
import com.example.data.model.Contact
import com.example.data.model.Note
import com.example.data.model.NotificationItem
import com.example.data.model.UserProfile

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val userId: String,
    val uuid: String,
    val fullName: String,
    val jobTitle: String,
    val company: String,
    val email: String,
    val phone: String,
    val website: String,
    val bio: String,
    val template: String,
    val themeColor: String,
    val linkedin: String,
    val twitter: String,
    val instagram: String,
    val whatsapp: String,
    val calendly: String,
    val portfolio: String,
    val industry: String,
    val avatarUrl: String,
    val bannerUrl: String,
    val status: String,
    val role: String,
    val plan: String,
    val profileViews: Int,
    val cardSaves: Int,
    val aiCreditsUsed: Int,
    val cachedAtMs: Long = System.currentTimeMillis()
) {
    fun toModel() = UserProfile(
        id = userId,
        userId = userId,
        uuid = uuid,
        fullName = fullName,
        jobTitle = jobTitle,
        company = company,
        email = email,
        phone = phone,
        website = website,
        bio = bio,
        template = template,
        themeColor = themeColor,
        linkedin = linkedin,
        twitter = twitter,
        instagram = instagram,
        whatsapp = whatsapp,
        calendly = calendly,
        portfolio = portfolio,
        industry = industry,
        avatarUrl = avatarUrl,
        bannerUrl = bannerUrl,
        status = status,
        role = role,
        plan = plan,
        profileViews = profileViews,
        cardSaves = cardSaves,
        aiCreditsUsed = aiCreditsUsed
    )

    companion object {
        fun fromModel(p: UserProfile) = ProfileEntity(
            userId = p.userId.ifBlank { p.id },
            uuid = p.uuid,
            fullName = p.fullName,
            jobTitle = p.jobTitle,
            company = p.company,
            email = p.email,
            phone = p.phone,
            website = p.website,
            bio = p.bio,
            template = p.template,
            themeColor = p.themeColor,
            linkedin = p.linkedin,
            twitter = p.twitter,
            instagram = p.instagram,
            whatsapp = p.whatsapp,
            calendly = p.calendly,
            portfolio = p.portfolio,
            industry = p.industry,
            avatarUrl = p.avatarUrl,
            bannerUrl = p.bannerUrl,
            status = p.status,
            role = p.role,
            plan = p.plan,
            profileViews = p.profileViews,
            cardSaves = p.cardSaves,
            aiCreditsUsed = p.aiCreditsUsed
        )
    }
}

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val uuid: String,
    val firstName: String,
    val lastName: String,
    val fullName: String,
    val jobTitle: String,
    val company: String,
    val email: String,
    val phone: String,
    val industry: String,
    val roleLevel: String,
    val opportunityType: String,
    val contactScore: Int,
    val aiTagsCsv: String,
    val aiSummary: String,
    val metAt: String,
    val notes: String,
    val profilePhoto: String,
    val cachedAtMs: Long = System.currentTimeMillis()
) {
    fun toModel() = Contact(
        id = id,
        userId = userId,
        uuid = uuid,
        firstName = firstName,
        lastName = lastName,
        fullName = fullName,
        jobTitle = jobTitle,
        company = company,
        email = email,
        phone = phone,
        industry = industry,
        roleLevel = roleLevel,
        opportunityType = opportunityType,
        contactScore = contactScore,
        aiTags = aiTagsCsv.split("|").filter { it.isNotBlank() },
        aiSummary = aiSummary,
        metAt = metAt,
        notes = notes,
        profilePhoto = profilePhoto
    )

    companion object {
        fun fromModel(c: Contact) = ContactEntity(
            id = c.id.ifBlank { c.uuid },
            userId = c.userId,
            uuid = c.uuid,
            firstName = c.firstName,
            lastName = c.lastName,
            fullName = c.fullName,
            jobTitle = c.jobTitle,
            company = c.company,
            email = c.email,
            phone = c.phone,
            industry = c.industry,
            roleLevel = c.roleLevel,
            opportunityType = c.opportunityType,
            contactScore = c.contactScore,
            aiTagsCsv = c.aiTags.joinToString("|"),
            aiSummary = c.aiSummary,
            metAt = c.metAt,
            notes = c.notes,
            profilePhoto = c.profilePhoto
        )
    }
}

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val uuid: String,
    val title: String,
    val content: String,
    val cachedAtMs: Long = System.currentTimeMillis()
) {
    fun toModel() = Note(id = id, userId = userId, uuid = uuid, title = title, content = content)

    companion object {
        fun fromModel(n: Note) = NoteEntity(
            id = n.id.ifBlank { n.uuid },
            userId = n.userId,
            uuid = n.uuid,
            title = n.title,
            content = n.content
        )
    }
}

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val uuid: String,
    val type: String,
    val title: String,
    val content: String,
    val priority: String,
    val read: Boolean,
    val cachedAtMs: Long = System.currentTimeMillis()
) {
    fun toModel() = NotificationItem(
        id = id,
        userId = userId,
        uuid = uuid,
        type = type,
        title = title,
        content = content,
        priority = priority,
        read = read
    )

    companion object {
        fun fromModel(n: NotificationItem) = NotificationEntity(
            id = n.id.ifBlank { n.uuid },
            userId = n.userId,
            uuid = n.uuid,
            type = n.type,
            title = n.title,
            content = n.content,
            priority = n.priority,
            read = n.read
        )
    }
}

@Entity(tableName = "card_comments")
data class CardCommentEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val cardId: String,
    val authorName: String,
    val text: String,
    val cachedAtMs: Long = System.currentTimeMillis()
) {
    fun toModel() = CardComment(
        id = id,
        userId = userId,
        cardId = cardId,
        authorName = authorName,
        text = text
    )

    companion object {
        fun fromModel(c: CardComment) = CardCommentEntity(
            id = c.id.ifBlank { "${c.cardId}_${c.text.hashCode()}" },
            userId = c.userId,
            cardId = c.cardId,
            authorName = c.authorName,
            text = c.text
        )
    }
}
