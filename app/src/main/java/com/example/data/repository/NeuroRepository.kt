package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.ensureUUID
import com.example.core.handleFirestoreError
import com.example.data.local.CardCommentEntity
import com.example.data.local.ContactEntity
import com.example.data.local.NeuroDatabase
import com.example.data.local.NoteEntity
import com.example.data.local.NotificationEntity
import com.example.data.local.ProfileEntity
import com.example.data.model.AppConfig
import com.example.data.model.AuditLog
import com.example.data.model.BiometricCredential
import com.example.data.model.Broadcast
import com.example.data.model.CardComment
import com.example.data.model.Contact
import com.example.data.model.Note
import com.example.data.model.NotificationItem
import com.example.data.model.ProximitySession
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class NeuroRepository(
    private val db: FirebaseFirestore,
    private val localDb: NeuroDatabase
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        localDb = NeuroDatabase.getInstance(context.applicationContext)
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    // --- Offline-First Local Room Streams ---
    fun observeCachedProfile(uid: String): Flow<UserProfile?> =
        localDb.profileDao().observeProfile(uid).map { it?.toModel() }

    fun observeCachedContacts(uid: String): Flow<List<Contact>> =
        localDb.contactDao().observeContacts(uid).map { list -> list.map { it.toModel() } }

    fun observeCachedNotes(uid: String): Flow<List<Note>> =
        localDb.noteDao().observeNotes(uid).map { list -> list.map { it.toModel() } }

    fun observeCachedNotifications(uid: String): Flow<List<NotificationItem>> =
        localDb.notificationDao().observeNotifications(uid).map { list -> list.map { it.toModel() } }

    fun observeCachedComments(uid: String): Flow<List<CardComment>> =
        localDb.cardCommentDao().observeComments(uid).map { list -> list.map { it.toModel() } }

    // --- Remote Firestore Realtime Sync ---
    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    val model = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    if (model != null) {
                        localDb.profileDao().upsert(ProfileEntity.fromModel(model))
                    }
                    model
                }
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeContacts(uid: String): Flow<List<Contact>> = flow {
        val path = "users/$uid/contacts"
        emitAll(
            db.collection("users").document(uid).collection("contacts")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(Contact::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.contactScore }
                    localDb.contactDao().upsertAll(list.map { ContactEntity.fromModel(it) })
                    list
                }
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeNotes(uid: String): Flow<List<Note>> = flow {
        val path = "users/$uid/notes"
        emitAll(
            db.collection("users").document(uid).collection("notes")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(Note::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    localDb.noteDao().upsertAll(list.map { NoteEntity.fromModel(it) })
                    list
                }
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeNotifications(uid: String): Flow<List<NotificationItem>> = flow {
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    localDb.notificationDao().upsertAll(list.map { NotificationEntity.fromModel(it) })
                    list
                }
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCardComments(uid: String): Flow<List<CardComment>> = flow {
        val path = "card_comments"
        emitAll(
            db.collection("card_comments")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    val list = snap.toObjects(CardComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    localDb.cardCommentDao().upsertAll(list.map { CardCommentEntity.fromModel(it) })
                    list
                }
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAppConfig(): Flow<AppConfig?> = flow {
        val path = "app_config/global"
        emitAll(
            db.collection("app_config").document("global")
                .snapshots()
                .map { snap ->
                    snap.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    handleFirestoreError(fe ?: error, OperationType.GET, path)
                    emit(null)
                }
        )
    }

    fun observeBroadcasts(): Flow<List<Broadcast>> = flow {
        val path = "broadcasts"
        emitAll(
            db.collection("broadcasts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Broadcast::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    emit(emptyList())
                }
        )
    }

    fun observeProximitySessions(): Flow<List<ProximitySession>> = flow {
        val path = "proximity_sessions"
        emitAll(
            db.collection("proximity_sessions")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ProximitySession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    emit(emptyList())
                }
        )
    }

    // Admin Streams
    fun observeAllUsers(): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    emit(emptyList())
                }
        )
    }

    fun observeAuditLogs(): Flow<List<AuditLog>> = flow {
        val path = "audit_logs"
        emitAll(
            db.collection("audit_logs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fe = unwrapFirestoreError(error)
                    if (fe == null && error is CancellationException) throw error
                    handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    emit(emptyList())
                }
        )
    }

    // --- Mutations (All returning Result<Unit>, updating Room offline cache immediately) ---
    suspend fun ensureUserProfile(
        uid: String,
        displayName: String,
        email: String,
        photoUrl: String?
    ): Result<UserProfile> {
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) {
                    localDb.profileDao().upsert(ProfileEntity.fromModel(existing))
                    return Result.success(existing)
                }
            }
            val safeUuid = ensureUUID(uid)
            val safeName = displayName.ifBlank { email.substringBefore("@").ifBlank { "Executive Member" } }.take(120)
            val safeEmail = email.ifBlank { "member@neuronetworks.app" }.take(200)
            val isBootstrapAdmin = safeEmail.equals("simao.lusimadio@gmail.com", ignoreCase = true)
            val profile = UserProfile(
                id = uid,
                userId = uid,
                uuid = safeUuid,
                fullName = safeName,
                jobTitle = "Executive Director",
                company = "Neuro NetWorks",
                email = safeEmail,
                industry = "AI & Enterprise",
                bio = "Connecting leaders, founders, and investors through intelligent digital identity.",
                template = "executive",
                themeColor = "#06B6D4",
                avatarUrl = photoUrl.orEmpty(),
                status = "Active",
                role = if (isBootstrapAdmin) "super_admin" else "individual",
                plan = if (isBootstrapAdmin) "Pro" else "Free",
                profileViews = 0,
                cardSaves = 0,
                aiCreditsUsed = 0
            )
            localDb.profileDao().upsert(ProfileEntity.fromModel(profile))
            val payload = mapOf(
                "userId" to uid,
                "uuid" to safeUuid,
                "fullName" to safeName,
                "jobTitle" to profile.jobTitle,
                "company" to profile.company,
                "email" to safeEmail,
                "industry" to profile.industry,
                "bio" to profile.bio,
                "template" to profile.template,
                "themeColor" to profile.themeColor,
                "avatarUrl" to photoUrl?.take(1000),
                "status" to profile.status,
                "role" to profile.role,
                "plan" to profile.plan,
                "profileViews" to 0,
                "cardSaves" to 0,
                "aiCreditsUsed" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(profile: UserProfile): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid"
        return try {
            val safe = profile.copy(
                id = uid,
                userId = uid,
                uuid = ensureUUID(profile.uuid.ifBlank { uid }),
                fullName = profile.fullName.trim().ifBlank { "Executive" }.take(120),
                email = profile.email.trim().ifBlank { "member@neuronetworks.app" }.take(200)
            )
            // Always update offline cache immediately
            localDb.profileDao().upsert(ProfileEntity.fromModel(safe))

            val updates = mapOf(
                "fullName" to safe.fullName,
                "jobTitle" to safe.jobTitle.take(120),
                "company" to safe.company.take(120),
                "email" to safe.email,
                "phone" to safe.phone.take(40),
                "website" to safe.website.take(250),
                "bio" to safe.bio.take(1000),
                "template" to safe.template,
                "themeColor" to safe.themeColor.take(16),
                "linkedin" to safe.linkedin.take(250),
                "twitter" to safe.twitter.take(250),
                "instagram" to safe.instagram.take(250),
                "whatsapp" to safe.whatsapp.take(60),
                "calendly" to safe.calendly.take(250),
                "portfolio" to safe.portfolio.take(250),
                "industry" to safe.industry.take(120),
                "avatarUrl" to safe.avatarUrl.take(1000),
                "bannerUrl" to safe.bannerUrl.take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveFcmToken(token: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val safeToken = token.trim()
        if (safeToken.length < 10 || safeToken.length > 512) {
            return Result.failure(IllegalArgumentException("Invalid push token."))
        }
        val docId = ensureUUID(safeToken)
        val path = "users/$uid/fcm_tokens/$docId"
        return try {
            val payload = mapOf(
                "userId" to uid,
                "token" to safeToken,
                "platform" to "android",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("fcm_tokens").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun clearLocalUserCache(uid: String) {
        localDb.contactDao().clearForUser(uid)
        localDb.noteDao().clearForUser(uid)
        localDb.notificationDao().clearForUser(uid)
        localDb.cardCommentDao().clearForUser(uid)
        localDb.profileDao().deleteByUser(uid)
    }

    suspend fun deleteAccountData(): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val subcollections = listOf("contacts", "notes", "notifications", "biometric_credentials", "fcm_tokens")
            for (col in subcollections) {
                val snap = db.collection("users").document(uid).collection(col).get().await()
                for (doc in snap.documents) {
                    doc.reference.delete().await()
                }
            }
            val comments = db.collection("card_comments").whereEqualTo("userId", uid).get().await()
            for (doc in comments.documents) {
                doc.reference.delete().await()
            }
            runCatching { db.collection("proximity_sessions").document(uid).delete().await() }
            db.collection("users").document(uid).delete().await()
            clearLocalUserCache(uid)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun incrementAiCredits(currentCredits: Int): Result<Unit> {
        // Usage counters are server/admin-managed in Firestore rules to prevent client tampering.
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return Result.success(Unit).also {
            runCatching {
                val current = localDb.profileDao().observeProfile(uid)
                if (currentCredits < 0) return@runCatching
                // Kept non-blocking until backend metering updates users/{uid}.aiCreditsUsed.
                current
            }
        }
    }

    suspend fun saveContact(contact: Contact): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val safeUuid = ensureUUID(contact.uuid.ifBlank { null })
        val docId = contact.id.ifBlank { safeUuid }
        val path = "users/$uid/contacts/$docId"
        return try {
            val safeContact = contact.copy(
                id = docId,
                userId = uid,
                uuid = safeUuid,
                fullName = contact.fullName.trim().ifBlank { "New Contact" }.take(120),
                aiTags = contact.aiTags.take(12).map { it.take(40) },
                contactScore = contact.contactScore.coerceIn(0, 100)
            )
            localDb.contactDao().upsert(ContactEntity.fromModel(safeContact))
            val payload = mapOf(
                "userId" to uid,
                "uuid" to safeUuid,
                "firstName" to safeContact.firstName.take(80),
                "lastName" to safeContact.lastName.take(80),
                "fullName" to safeContact.fullName,
                "jobTitle" to safeContact.jobTitle.take(120),
                "company" to safeContact.company.take(120),
                "email" to safeContact.email.take(200),
                "phone" to safeContact.phone.take(40),
                "industry" to safeContact.industry.take(120),
                "roleLevel" to safeContact.roleLevel.take(60),
                "opportunityType" to safeContact.opportunityType.take(60),
                "contactScore" to safeContact.contactScore,
                "aiTags" to safeContact.aiTags,
                "aiSummary" to safeContact.aiSummary.take(1000),
                "metAt" to safeContact.metAt.take(200),
                "notes" to safeContact.notes.take(2000),
                "profilePhoto" to safeContact.profilePhoto.take(1000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("contacts").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteContact(contactId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/contacts/$contactId"
        return try {
            localDb.contactDao().deleteById(contactId)
            db.collection("users").document(uid).collection("contacts").document(contactId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveNote(title: String, content: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val uuid = ensureUUID(null)
        val path = "users/$uid/notes/$uuid"
        return try {
            val safeContent = content.trim().take(5000)
            require(safeContent.isNotEmpty()) { "Note content cannot be empty." }
            val note = Note(id = uuid, userId = uid, uuid = uuid, title = title.take(160), content = safeContent)
            localDb.noteDao().upsert(NoteEntity.fromModel(note))
            val payload = mapOf(
                "userId" to uid,
                "uuid" to uuid,
                "title" to title.take(160),
                "content" to safeContent,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("notes").document(uuid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/notes/$noteId"
        return try {
            localDb.noteDao().deleteById(noteId)
            db.collection("users").document(uid).collection("notes").document(noteId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun registerBiometricCredential(email: String, credentialId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val uuid = ensureUUID(credentialId)
        val path = "users/$uid/biometric_credentials/$uuid"
        return try {
            val docRef = db.collection("users").document(uid).collection("biometric_credentials").document(uuid)
            val existing = try {
                docRef.get().await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            // Biometric credentials are immutable (`allow update: if false` in firestore.rules).
            // Skip writing when the deterministic credential document is already registered.
            if (existing?.exists() == true) {
                return Result.success(Unit)
            }
            val payload = mapOf(
                "userId" to uid,
                "uuid" to uuid,
                "userEmail" to email.ifBlank { "member@neuronetworks.app" }.take(200),
                "credentialId" to credentialId.take(256),
                "type" to "android-biometric",
                "rawId" to uuid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addNotification(title: String, content: String, type: String = "system", priority: String = "normal"): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val uuid = ensureUUID(null)
        val path = "users/$uid/notifications/$uuid"
        return try {
            val payload = mapOf(
                "userId" to uid,
                "uuid" to uuid,
                "type" to type.take(60),
                "title" to title.take(160),
                "content" to content.take(1000),
                "priority" to if (priority == "urgent") "urgent" else "normal",
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("notifications").document(uuid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(items: List<NotificationItem>): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            localDb.notificationDao().markAllRead(uid)
            val batch = db.batch()
            items.filter { !it.read && it.id.isNotBlank() }.forEach { item ->
                val ref = db.collection("users").document(uid).collection("notifications").document(item.id)
                batch.update(ref, mapOf("read" to true, "updatedAt" to FieldValue.serverTimestamp()))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/notifications")
            Result.failure(e)
        }
    }

    suspend fun addCardComment(cardId: String, authorName: String, text: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = ensureUUID(null)
        val path = "card_comments/$docId"
        return try {
            val safeText = text.trim().take(1000)
            require(safeText.isNotEmpty()) { "Comment cannot be empty." }
            val payload = mapOf(
                "userId" to uid,
                "cardId" to ensureUUID(cardId),
                "authorName" to authorName.ifBlank { "Member" }.take(120),
                "text" to safeText,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("card_comments").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishProximitySession(profile: UserProfile, active: Boolean): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "proximity_sessions/$uid"
        return try {
            val payload = mapOf(
                "userId" to uid,
                "displayName" to profile.fullName.ifBlank { "Executive" }.take(120),
                "jobTitle" to profile.jobTitle.take(120),
                "company" to profile.company.take(120),
                "industry" to profile.industry.take(120),
                "matchScore" to 90,
                "distanceMeters" to 120,
                "active" to active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("proximity_sessions").document(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Admin Actions ---
    suspend fun updateUserRoleOrStatus(targetUid: String, role: String, status: String): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            db.collection("users").document(targetUid).update(
                mapOf("role" to role, "status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendBroadcast(subject: String, body: String, priority: String, adminEmail: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = ensureUUID(null)
        return try {
            val payload = mapOf(
                "adminId" to uid,
                "subject" to subject.trim().take(160),
                "body" to body.trim().take(2000),
                "priority" to if (priority == "urgent") "urgent" else "normal",
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("broadcasts").document(docId).set(payload).await()
            writeAuditLog(adminEmail, "BROADCAST_SENT", "Dispatched '$subject' ($priority)", "BROADCAST")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "broadcasts/$docId")
            Result.failure(e)
        }
    }

    suspend fun updateAppConfig(signupsEnabled: Boolean, copilotSpeed: String, maintenanceMode: Boolean, adminEmail: String): Result<Unit> {
        val path = "app_config/global"
        return try {
            val payload = mapOf(
                "signupsEnabled" to signupsEnabled,
                "copilotSpeed" to copilotSpeed,
                "maintenanceMode" to maintenanceMode,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("app_config").document("global").set(payload).await()
            writeAuditLog(adminEmail, "CONFIG_UPDATED", "maintenance=$maintenanceMode, signups=$signupsEnabled, speed=$copilotSpeed", "SECURITY")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun writeAuditLog(adminEmail: String, action: String, details: String, level: String = "INFO"): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val docId = ensureUUID(null)
        return try {
            val payload = mapOf(
                "adminId" to uid,
                "adminEmail" to adminEmail.ifBlank { "admin@neuronetworks.app" }.take(200),
                "action" to action.take(120),
                "details" to details.take(1000),
                "level" to level,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("audit_logs").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "audit_logs/$docId")
            Result.failure(e)
        }
    }
}
