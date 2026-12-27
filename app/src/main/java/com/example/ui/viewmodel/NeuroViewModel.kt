package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.ConnectivityObserver
import com.example.data.model.AppConfig
import com.example.data.model.AuditLog
import com.example.data.model.Broadcast
import com.example.data.model.CardComment
import com.example.data.model.Contact
import com.example.data.model.Note
import com.example.data.model.NotificationItem
import com.example.data.model.ProximitySession
import com.example.data.model.UserProfile
import com.example.data.repository.NeuroRepository
import com.example.data.repository.RealtimePresenceRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SyncBannerState {
    data object LoadingIdentity : SyncBannerState
    data object Persisting : SyncBannerState
    data object Synced : SyncBannerState
    data class Error(val message: String) : SyncBannerState
}

class NeuroViewModel(
    private val uid: String,
    private val repository: NeuroRepository,
    connectivityObserver: ConnectivityObserver,
    private val presenceRepository: RealtimePresenceRepository? = null
) : ViewModel() {

    val isOnline: StateFlow<Boolean> = connectivityObserver.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), connectivityObserver.isCurrentlyOnline())

    private val _profile = MutableStateFlow<UserProfile?>(null)
    val profile: StateFlow<UserProfile?> = _profile.asStateFlow()

    private val _isLoadingProfile = MutableStateFlow(true)
    val isLoadingProfile: StateFlow<Boolean> = _isLoadingProfile.asStateFlow()

    private val _syncState = MutableStateFlow<SyncBannerState>(SyncBannerState.LoadingIdentity)
    val syncState: StateFlow<SyncBannerState> = _syncState.asStateFlow()

    private val _contacts = MutableStateFlow<List<Contact>>(emptyList())
    val contacts: StateFlow<List<Contact>> = _contacts.asStateFlow()

    private val _notes = MutableStateFlow<List<Note>>(emptyList())
    val notes: StateFlow<List<Note>> = _notes.asStateFlow()

    private val _notifications = MutableStateFlow<List<NotificationItem>>(emptyList())
    val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()

    private val _comments = MutableStateFlow<List<CardComment>>(emptyList())
    val comments: StateFlow<List<CardComment>> = _comments.asStateFlow()

    private val _broadcasts = MutableStateFlow<List<Broadcast>>(emptyList())
    val broadcasts: StateFlow<List<Broadcast>> = _broadcasts.asStateFlow()

    private val _appConfig = MutableStateFlow(AppConfig())
    val appConfig: StateFlow<AppConfig> = _appConfig.asStateFlow()

    private val _proximitySessions = MutableStateFlow<List<ProximitySession>>(emptyList())
    val proximitySessions: StateFlow<List<ProximitySession>> = _proximitySessions.asStateFlow()

    private val _adminUsers = MutableStateFlow<List<UserProfile>>(emptyList())
    val adminUsers: StateFlow<List<UserProfile>> = _adminUsers.asStateFlow()

    private val _auditLogs = MutableStateFlow<List<AuditLog>>(emptyList())
    val auditLogs: StateFlow<List<AuditLog>> = _auditLogs.asStateFlow()

    private val _vaultUnlocked = MutableStateFlow(false)
    val vaultUnlocked: StateFlow<Boolean> = _vaultUnlocked.asStateFlow()

    private val _toast = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toast: SharedFlow<String> = _toast.asSharedFlow()

    val rtdbOnlineCount: StateFlow<Int> = (presenceRepository?.observeOnlineCount()
        ?: kotlinx.coroutines.flow.flowOf(0))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    private var adminStreamsStarted = false

    init {
        startOfflineFirstSync()
    }

    private fun startOfflineFirstSync() {
        // 1. Hydrate immediately from Room local cache so app feels instant offline
        viewModelScope.launch {
            repository.observeCachedProfile(uid).collect { cached ->
                if (cached != null && _profile.value == null) {
                    _profile.value = cached
                    _isLoadingProfile.value = false
                }
            }
        }
        viewModelScope.launch {
            repository.observeCachedContacts(uid).collect { cached ->
                if (cached.isNotEmpty() && _contacts.value.isEmpty()) _contacts.value = cached
            }
        }
        viewModelScope.launch {
            repository.observeCachedNotes(uid).collect { cached ->
                if (cached.isNotEmpty() && _notes.value.isEmpty()) _notes.value = cached
            }
        }
        viewModelScope.launch {
            repository.observeCachedNotifications(uid).collect { cached ->
                if (cached.isNotEmpty() && _notifications.value.isEmpty()) _notifications.value = cached
            }
        }
        viewModelScope.launch {
            repository.observeCachedComments(uid).collect { cached ->
                if (cached.isNotEmpty() && _comments.value.isEmpty()) _comments.value = cached
            }
        }

        // 2. Ensure remote Firestore user profile exists
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            if (user != null && user.uid == uid) {
                val res = repository.ensureUserProfile(
                    uid = uid,
                    displayName = user.displayName.orEmpty(),
                    email = user.email.orEmpty(),
                    photoUrl = user.photoUrl?.toString()
                )
                res.onSuccess { p ->
                    _profile.value = p
                    _syncState.value = SyncBannerState.Synced
                    presenceRepository?.startPresence(uid, p.fullName)
                    if (p.isAdmin) startAdminStreams()
                }.onFailure { err ->
                    _syncState.value = SyncBannerState.Error(err.localizedMessage ?: "Offline mode active")
                }
            }
            _isLoadingProfile.value = false
        }

        // 3. Realtime Firestore listeners with safe unwrap of CancellationException/FirestoreException
        viewModelScope.launch {
            repository.observeProfile(uid)
                .catch { e -> handleStreamError("profile", e) }
                .collect { p ->
                    if (p != null) {
                        _profile.value = p
                        _isLoadingProfile.value = false
                        _syncState.value = SyncBannerState.Synced
                        if (p.isAdmin) startAdminStreams()
                    }
                }
        }
        viewModelScope.launch {
            repository.observeContacts(uid)
                .catch { e -> handleStreamError("contacts", e) }
                .collect { _contacts.value = it }
        }
        viewModelScope.launch {
            repository.observeNotes(uid)
                .catch { e -> handleStreamError("notes", e) }
                .collect { _notes.value = it }
        }
        viewModelScope.launch {
            repository.observeNotifications(uid)
                .catch { e -> handleStreamError("notifications", e) }
                .collect { _notifications.value = it }
        }
        viewModelScope.launch {
            repository.observeCardComments(uid)
                .catch { e -> handleStreamError("comments", e) }
                .collect { _comments.value = it }
        }
        viewModelScope.launch {
            repository.observeBroadcasts()
                .catch { e -> handleStreamError("broadcasts", e) }
                .collect { _broadcasts.value = it }
        }
        viewModelScope.launch {
            repository.observeAppConfig()
                .catch { e -> handleStreamError("config", e) }
                .collect { cfg -> if (cfg != null) _appConfig.value = cfg }
        }
        viewModelScope.launch {
            repository.observeProximitySessions()
                .catch { e -> handleStreamError("proximity", e) }
                .collect { _proximitySessions.value = it }
        }
    }

    private fun startAdminStreams() {
        if (adminStreamsStarted) return
        adminStreamsStarted = true
        viewModelScope.launch {
            repository.observeAllUsers()
                .catch { e -> handleStreamError("adminUsers", e) }
                .collect { _adminUsers.value = it }
        }
        viewModelScope.launch {
            repository.observeAuditLogs()
                .catch { e -> handleStreamError("auditLogs", e) }
                .collect { _auditLogs.value = it }
        }
    }

    private fun handleStreamError(label: String, error: Throwable) {
        val fe = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fe == null && error is CancellationException) throw error
        _syncState.value = SyncBannerState.Error(
            fe?.message ?: error.localizedMessage ?: "Sync error ($label)"
        )
    }

    fun emitToast(message: String) {
        _toast.tryEmit(message)
    }

    fun unlockVault(credentialId: String? = null) {
        _vaultUnlocked.value = true
        if (!credentialId.isNullOrBlank()) {
            viewModelScope.launch {
                repository.registerBiometricCredential(
                    email = _profile.value?.email.orEmpty(),
                    credentialId = credentialId
                )
            }
        }
        emitToast("Smart Vault unlocked")
    }

    fun lockVault() {
        _vaultUnlocked.value = false
    }

    fun saveProfile(updated: UserProfile, onComplete: ((Boolean) -> Unit)? = null) {
        viewModelScope.launch {
            _syncState.value = SyncBannerState.Persisting
            _profile.value = updated
            val res = repository.updateProfile(updated)
            res.onSuccess {
                _syncState.value = SyncBannerState.Synced
                emitToast("Profile securely synced")
                onComplete?.invoke(true)
            }.onFailure { err ->
                _syncState.value = SyncBannerState.Error(err.localizedMessage ?: "Saved locally (offline)")
                emitToast("Saved offline — will sync when online")
                onComplete?.invoke(false)
            }
        }
    }

    fun updateTemplate(templateId: String) {
        val current = _profile.value ?: return
        saveProfile(current.copy(template = templateId))
    }

    fun recordAiCreditUsage() {
        val current = _profile.value ?: return
        viewModelScope.launch {
            repository.incrementAiCredits(current.aiCreditsUsed)
        }
    }

    fun saveContact(contact: Contact, onComplete: ((Boolean) -> Unit)? = null) {
        viewModelScope.launch {
            _syncState.value = SyncBannerState.Persisting
            val res = repository.saveContact(contact)
            res.onSuccess {
                _syncState.value = SyncBannerState.Synced
                emitToast("Saved ${contact.fullName} to Vault")
                onComplete?.invoke(true)
            }.onFailure {
                _syncState.value = SyncBannerState.Synced
                emitToast("Saved locally to offline Vault")
                onComplete?.invoke(false)
            }
        }
    }

    fun deleteContact(contactId: String) {
        viewModelScope.launch {
            repository.deleteContact(contactId)
            emitToast("Contact removed")
        }
    }

    fun saveNote(title: String, content: String) {
        if (content.isBlank()) return
        viewModelScope.launch {
            val res = repository.saveNote(title, content)
            res.onSuccess { emitToast("Note saved to Vault") }
                .onFailure { emitToast("Note cached locally") }
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
            emitToast("Note deleted")
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            repository.markAllNotificationsRead(_notifications.value)
            emitToast("All notifications marked read")
        }
    }

    fun addCardComment(cardId: String, text: String) {
        if (text.isBlank()) return
        val author = _profile.value?.fullName.orEmpty().ifBlank { "Executive" }
        viewModelScope.launch {
            val res = repository.addCardComment(cardId, author, text)
            res.onSuccess { emitToast("Comment posted") }
                .onFailure { err -> emitToast("Failed to post comment: ${err.localizedMessage}") }
        }
    }

    fun publishProximity(active: Boolean) {
        val p = _profile.value ?: return
        viewModelScope.launch {
            repository.publishProximitySession(p, active)
            emitToast(if (active) "Proximity broadcast active" else "Proximity broadcast paused")
        }
    }

    fun registerFcmToken(token: String) {
        viewModelScope.launch {
            repository.saveFcmToken(token)
        }
    }

    fun deleteAccount(onComplete: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                val dataRes = repository.deleteAccountData()
                if (dataRes.isFailure) {
                    onComplete(dataRes)
                    return@withContext
                }
                val user = Firebase.auth.currentUser
                if (user == null) {
                    onComplete(Result.success(Unit))
                    return@withContext
                }
                try {
                    user.delete().await()
                    onComplete(Result.success(Unit))
                } catch (_: FirebaseAuthRecentLoginRequiredException) {
                    onComplete(
                        Result.failure(
                            IllegalStateException("Data deleted. Please sign out and sign back in to finish deleting your Google login.")
                        )
                    )
                } catch (e: Exception) {
                    onComplete(Result.failure(e))
                }
            }
        }
    }

    // --- Admin Actions ---
    fun adminUpdateUser(targetUid: String, role: String, status: String) {
        val adminEmail = _profile.value?.email.orEmpty()
        viewModelScope.launch {
            val res = repository.updateUserRoleOrStatus(targetUid, role, status)
            res.onSuccess {
                repository.writeAuditLog(adminEmail, "USER_UPDATED", "uid=$targetUid -> role=$role, status=$status", "SECURITY")
                emitToast("User updated")
            }.onFailure { err ->
                emitToast("Update failed: ${err.localizedMessage}")
            }
        }
    }

    fun adminSendBroadcast(subject: String, body: String, priority: String) {
        if (subject.isBlank() || body.isBlank()) {
            emitToast("Subject and body are required")
            return
        }
        val adminEmail = _profile.value?.email.orEmpty()
        viewModelScope.launch {
            val res = repository.sendBroadcast(subject, body, priority, adminEmail)
            res.onSuccess { emitToast("Broadcast dispatched") }
                .onFailure { err -> emitToast("Broadcast failed: ${err.localizedMessage}") }
        }
    }

    fun adminUpdateConfig(signupsEnabled: Boolean, copilotSpeed: String, maintenanceMode: Boolean) {
        val adminEmail = _profile.value?.email.orEmpty()
        viewModelScope.launch {
            val res = repository.updateAppConfig(signupsEnabled, copilotSpeed, maintenanceMode, adminEmail)
            res.onSuccess { emitToast("Platform settings updated") }
                .onFailure { err -> emitToast("Config failed: ${err.localizedMessage}") }
        }
    }

    override fun onCleared() {
        presenceRepository?.stopPresence()
        super.onCleared()
    }

    companion object {
        fun provideFactory(context: Context, uid: String): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val appContext = context.applicationContext
                NeuroViewModel(
                    uid = uid,
                    repository = NeuroRepository(appContext),
                    connectivityObserver = ConnectivityObserver(appContext),
                    presenceRepository = RealtimePresenceRepository(appContext)
                )
            }
        }
    }
}
