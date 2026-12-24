package com.example.ui.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CardConcept
import com.example.data.model.ChatMessage
import com.example.data.model.Contact
import com.example.data.model.ExtractedCard
import com.example.data.model.FaceComparisonResult
import com.example.data.model.FaceDetectionResult
import com.example.data.model.UserProfile
import com.example.data.repository.AiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ImageGenState {
    data object Idle : ImageGenState
    data object Loading : ImageGenState
    data class Success(val bitmap: Bitmap) : ImageGenState
    data class Error(val message: String) : ImageGenState
}

sealed interface ScannerState {
    data object Idle : ScannerState
    data object Processing : ScannerState
    data class ResultReady(val card: ExtractedCard) : ScannerState
    data class Error(val message: String) : ScannerState
}

sealed interface NetworkingState {
    data object Idle : NetworkingState
    data object Loading : NetworkingState
    data class Success(val text: String) : NetworkingState
    data class Error(val message: String) : NetworkingState
}

sealed interface ConceptState {
    data object Idle : ConceptState
    data object Loading : ConceptState
    data class Success(val concept: CardConcept) : ConceptState
    data class Error(val message: String) : ConceptState
}

sealed interface FaceAnalyzeState {
    data object Idle : FaceAnalyzeState
    data object Loading : FaceAnalyzeState
    data class Success(val result: FaceDetectionResult) : FaceAnalyzeState
    data class Error(val message: String) : FaceAnalyzeState
}

sealed interface FaceCompareState {
    data object Idle : FaceCompareState
    data object Loading : FaceCompareState
    data class Success(val result: FaceComparisonResult) : FaceCompareState
    data class Error(val message: String) : FaceCompareState
}

class AiStudioViewModel(
    private val aiRepository: AiRepository = AiRepository()
) : ViewModel() {

    // --- Chat ---
    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                id = "welcome",
                role = "model",
                text = "Welcome to **Neuro AI Labs**. Select a persona above, optionally toggle Web or Maps grounding, and ask anything.",
                persona = "Brand Consultant"
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatStreaming = MutableStateFlow(false)
    val isChatStreaming: StateFlow<Boolean> = _isChatStreaming.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    fun sendChatMessage(
        prompt: String,
        persona: String,
        webGrounding: Boolean,
        mapsGrounding: Boolean,
        coordsText: String?,
        onCreditUsed: () -> Unit
    ) {
        if (prompt.isBlank() || _isChatStreaming.value) return
        _chatError.value = null
        val userMsg = ChatMessage(id = "u_${System.currentTimeMillis()}", role = "user", text = prompt.trim())
        val streamId = "s_${System.currentTimeMillis()}"
        val historyBefore = _chatMessages.value
        _chatMessages.value = historyBefore + userMsg
        _isChatStreaming.value = true

        viewModelScope.launch {
            val placeholder = ChatMessage(id = streamId, role = "model", text = "", persona = persona)
            _chatMessages.value = _chatMessages.value + placeholder

            val result = aiRepository.sendChatTurn(
                history = historyBefore,
                userPrompt = prompt.trim(),
                persona = persona,
                webGrounding = webGrounding,
                mapsGrounding = mapsGrounding,
                coordsText = coordsText,
                onStreamChunk = { partial ->
                    _chatMessages.value = _chatMessages.value.map {
                        if (it.id == streamId) it.copy(text = partial) else it
                    }
                }
            )
            result.onSuccess { finalMsg ->
                _chatMessages.value = _chatMessages.value.map {
                    if (it.id == streamId) finalMsg.copy(id = streamId) else it
                }
                onCreditUsed()
            }.onFailure { err ->
                _chatMessages.value = _chatMessages.value.filterNot { it.id == streamId }
                _chatError.value = err.localizedMessage ?: "AI chat request failed."
            }
            _isChatStreaming.value = false
        }
    }

    // --- Image Generation ---
    private val _imageGenState = MutableStateFlow<ImageGenState>(ImageGenState.Idle)
    val imageGenState: StateFlow<ImageGenState> = _imageGenState.asStateFlow()

    fun generateImage(prompt: String, aspectRatio: String, onCreditUsed: () -> Unit) {
        if (prompt.isBlank()) return
        _imageGenState.value = ImageGenState.Loading
        viewModelScope.launch {
            aiRepository.generateStudioImage(prompt.trim(), aspectRatio)
                .onSuccess { bmp ->
                    _imageGenState.value = ImageGenState.Success(bmp)
                    onCreditUsed()
                }
                .onFailure { err ->
                    _imageGenState.value = ImageGenState.Error(err.localizedMessage ?: "Image generation failed.")
                }
        }
    }

    // --- Card OCR Scanner ---
    private val _scannerState = MutableStateFlow<ScannerState>(ScannerState.Idle)
    val scannerState: StateFlow<ScannerState> = _scannerState.asStateFlow()

    fun scanCard(bitmap: Bitmap, onCreditUsed: () -> Unit) {
        _scannerState.value = ScannerState.Processing
        viewModelScope.launch {
            aiRepository.extractBusinessCard(bitmap)
                .onSuccess { card ->
                    _scannerState.value = ScannerState.ResultReady(card)
                    onCreditUsed()
                }
                .onFailure { err ->
                    _scannerState.value = ScannerState.Error(err.localizedMessage ?: "Card scan failed.")
                }
        }
    }

    fun resetScanner() {
        _scannerState.value = ScannerState.Idle
    }

    // --- Networking Assistant ---
    private val _networkingState = MutableStateFlow<NetworkingState>(NetworkingState.Idle)
    val networkingState: StateFlow<NetworkingState> = _networkingState.asStateFlow()

    fun generateNetworking(mode: String, contextText: String, profile: UserProfile?, onCreditUsed: () -> Unit) {
        _networkingState.value = NetworkingState.Loading
        viewModelScope.launch {
            aiRepository.generateNetworkingCopy(mode, contextText, profile)
                .onSuccess { text ->
                    _networkingState.value = NetworkingState.Success(text)
                    onCreditUsed()
                }
                .onFailure { err ->
                    _networkingState.value = NetworkingState.Error(err.localizedMessage ?: "Generation failed.")
                }
        }
    }

    // --- Card Concept Generator ---
    private val _conceptState = MutableStateFlow<ConceptState>(ConceptState.Idle)
    val conceptState: StateFlow<ConceptState> = _conceptState.asStateFlow()

    fun generateConcept(profile: UserProfile, direction: String, onCreditUsed: () -> Unit) {
        _conceptState.value = ConceptState.Loading
        viewModelScope.launch {
            aiRepository.generateCardConcept(profile, direction)
                .onSuccess { c ->
                    _conceptState.value = ConceptState.Success(c)
                    onCreditUsed()
                }
                .onFailure { err ->
                    _conceptState.value = ConceptState.Error(err.localizedMessage ?: "Concept generation failed.")
                }
        }
    }

    // --- Vault Contact Outreach ---
    private val _outreachMap = MutableStateFlow<Map<String, String>>(emptyMap())
    val outreachMap: StateFlow<Map<String, String>> = _outreachMap.asStateFlow()

    private val _outreachLoadingId = MutableStateFlow<String?>(null)
    val outreachLoadingId: StateFlow<String?> = _outreachLoadingId.asStateFlow()

    fun generateOutreachForContact(contact: Contact, profile: UserProfile?) {
        val id = contact.id.ifBlank { contact.uuid }
        _outreachLoadingId.value = id
        viewModelScope.launch {
            aiRepository.generateContactOutreach(contact, profile)
                .onSuccess { text ->
                    _outreachMap.value = _outreachMap.value + (id to text)
                }
                .onFailure { err ->
                    _outreachMap.value = _outreachMap.value + (id to "Error: ${err.localizedMessage ?: "Unable to draft message."}")
                }
            _outreachLoadingId.value = null
        }
    }

    // --- Face Biometrics ---
    private val _faceAnalyzeState = MutableStateFlow<FaceAnalyzeState>(FaceAnalyzeState.Idle)
    val faceAnalyzeState: StateFlow<FaceAnalyzeState> = _faceAnalyzeState.asStateFlow()

    fun analyzeFace(bitmap: Bitmap, onCreditUsed: () -> Unit) {
        _faceAnalyzeState.value = FaceAnalyzeState.Loading
        viewModelScope.launch {
            aiRepository.analyzeFaceBiometrics(bitmap)
                .onSuccess {
                    _faceAnalyzeState.value = FaceAnalyzeState.Success(it)
                    onCreditUsed()
                }
                .onFailure { err ->
                    _faceAnalyzeState.value = FaceAnalyzeState.Error(err.localizedMessage ?: "Face analysis failed.")
                }
        }
    }

    private val _faceCompareState = MutableStateFlow<FaceCompareState>(FaceCompareState.Idle)
    val faceCompareState: StateFlow<FaceCompareState> = _faceCompareState.asStateFlow()

    fun compareFaces(bitmapA: Bitmap, bitmapB: Bitmap, onCreditUsed: () -> Unit) {
        _faceCompareState.value = FaceCompareState.Loading
        viewModelScope.launch {
            aiRepository.compareFaces(bitmapA, bitmapB)
                .onSuccess {
                    _faceCompareState.value = FaceCompareState.Success(it)
                    onCreditUsed()
                }
                .onFailure { err ->
                    _faceCompareState.value = FaceCompareState.Error(err.localizedMessage ?: "Face comparison failed.")
                }
        }
    }
}
