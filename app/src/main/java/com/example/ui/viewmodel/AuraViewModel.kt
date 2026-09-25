package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AuraDatabase
import com.example.data.model.ChatMessage
import com.example.data.model.UserMemoryInsight
import com.example.data.network.AiBackendConfig
import com.example.data.repository.AuraRepository
import com.example.data.util.ImageUtils
import com.example.data.util.SafeLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class AuraUiState {
    object Idle : AuraUiState()
    object Sending : AuraUiState()
    data class Error(val message: String) : AuraUiState()
}

class AuraViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AuraDatabase.getDatabase(application)
    private val repository = AuraRepository(database.chatDao(), database.memoryDao())

    val messages: StateFlow<List<ChatMessage>> = repository.allMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val insights: StateFlow<List<UserMemoryInsight>> = repository.allInsights
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val approvedInsights: StateFlow<List<UserMemoryInsight>> = repository.approvedInsights
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingCandidates: StateFlow<List<UserMemoryInsight>> = repository.pendingCandidates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val paymentVerifications: StateFlow<List<ChatMessage>> = repository.paymentVerifications
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _uiState = MutableStateFlow<AuraUiState>(AuraUiState.Idle)
    val uiState: StateFlow<AuraUiState> = _uiState.asStateFlow()

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    private val _selectedImageBitmap = MutableStateFlow<Bitmap?>(null)
    val selectedImageBitmap: StateFlow<Bitmap?> = _selectedImageBitmap.asStateFlow()

    private var selectedImageBytes: ByteArray? = null
    private var selectedImageMime: String? = null

    private val _selectedImageUri = MutableStateFlow<String?>(null)
    val selectedImageUri: StateFlow<String?> = _selectedImageUri.asStateFlow()

    private val _selectedVideoLink = MutableStateFlow<String?>(null)
    val selectedVideoLink: StateFlow<String?> = _selectedVideoLink.asStateFlow()

    private val _isPaymentMode = MutableStateFlow(false)
    val isPaymentMode: StateFlow<Boolean> = _isPaymentMode.asStateFlow()

    private val _isMemoryEnabled = MutableStateFlow(true)
    val isMemoryEnabled: StateFlow<Boolean> = _isMemoryEnabled.asStateFlow()

    private val _showMemorySheet = MutableStateFlow(false)
    val showMemorySheet: StateFlow<Boolean> = _showMemorySheet.asStateFlow()

    private val _showVideoDialog = MutableStateFlow(false)
    val showVideoDialog: StateFlow<Boolean> = _showVideoDialog.asStateFlow()

    private val _showPrivacyDialog = MutableStateFlow(false)
    val showPrivacyDialog: StateFlow<Boolean> = _showPrivacyDialog.asStateFlow()

    private val _showSettingsDialog = MutableStateFlow(false)
    val showSettingsDialog: StateFlow<Boolean> = _showSettingsDialog.asStateFlow()

    private var isSubmitting = false

    init {
        viewModelScope.launch {
            repository.initializeWithWelcomeIfEmpty()
        }
    }

    fun onInputTextChanged(newText: String) {
        _inputText.value = newText
    }

    fun togglePaymentMode() {
        _isPaymentMode.value = !_isPaymentMode.value
    }

    fun toggleMemorySheet(show: Boolean) {
        _showMemorySheet.value = show
    }

    fun toggleVideoDialog(show: Boolean) {
        _showVideoDialog.value = show
    }

    fun togglePrivacyDialog(show: Boolean) {
        _showPrivacyDialog.value = show
    }

    fun toggleSettingsDialog(show: Boolean) {
        _showSettingsDialog.value = show
    }

    fun setMemorySystemEnabled(enabled: Boolean) {
        _isMemoryEnabled.value = enabled
        repository.isMemorySystemEnabled = enabled
    }

    fun setVideoLink(link: String) {
        _selectedVideoLink.value = link.trim().ifBlank { null }
        _showVideoDialog.value = false
    }

    fun clearSelectedMedia() {
        _selectedImageBitmap.value = null
        selectedImageBytes = null
        selectedImageMime = null
        _selectedImageUri.value = null
        _selectedVideoLink.value = null
        _isPaymentMode.value = false
    }

    fun handleImageUriSelected(uri: Uri?, isPayment: Boolean = false) {
        if (uri == null) return
        val context = getApplication<Application>()

        viewModelScope.launch(Dispatchers.IO) {
            val result = ImageUtils.processImageUri(context, uri)
            result.onSuccess { processed ->
                withContext(Dispatchers.Main) {
                    _selectedImageBitmap.value = processed.previewBitmap
                    selectedImageBytes = processed.bytes
                    selectedImageMime = processed.mimeType
                    _selectedImageUri.value = uri.toString()
                    if (isPayment) {
                        _isPaymentMode.value = true
                    }
                }
            }.onFailure { error ->
                SafeLogger.w("Failed to process selected image", error)
                withContext(Dispatchers.Main) {
                    _uiState.value = AuraUiState.Error("Unable to process the selected image. Please try another image.")
                }
            }
        }
    }

    fun sendCurrentMessage() {
        if (isSubmitting) return

        val text = _inputText.value.trim()
        val imageBytes = selectedImageBytes
        val imageMime = selectedImageMime
        val imageUri = _selectedImageUri.value
        val video = _selectedVideoLink.value
        val isPayment = _isPaymentMode.value

        if (text.isBlank() && imageBytes == null && video.isNullOrBlank()) {
            return
        }

        val promptText = if (text.isNotBlank()) text else {
            when {
                isPayment -> "Here is a bank payment screenshot for OCR extraction and submission."
                video != null -> "Here is a media link I would like to discuss: $video"
                else -> "Here is a photo I would like to reflect on."
            }
        }

        val mediaType = when {
            isPayment -> "payment"
            imageBytes != null -> "image"
            video != null -> "video"
            else -> null
        }

        // Reset inputs and mark sending
        _inputText.value = ""
        clearSelectedMedia()
        isSubmitting = true
        _uiState.value = AuraUiState.Sending

        viewModelScope.launch {
            val result = repository.sendMessage(
                userText = promptText,
                mediaUri = imageUri,
                mediaType = mediaType,
                videoLink = video,
                isPaymentHint = isPayment,
                imageBytes = imageBytes,
                imageMimeType = imageMime
            )

            result.onSuccess {
                _uiState.value = AuraUiState.Idle
            }.onFailure { error ->
                _uiState.value = AuraUiState.Error(error.message ?: "Unable to connect to Aura right now.")
            }
            isSubmitting = false
        }
    }

    fun retryFailedMessage(messageId: Long) {
        if (isSubmitting) return
        isSubmitting = true
        _uiState.value = AuraUiState.Sending

        viewModelScope.launch {
            val result = repository.retryMessage(messageId)
            result.onSuccess {
                _uiState.value = AuraUiState.Idle
            }.onFailure { error ->
                _uiState.value = AuraUiState.Error(error.message ?: "Retry failed. Please check connection.")
            }
            isSubmitting = false
        }
    }

    fun approveMemory(insightId: Long) {
        viewModelScope.launch {
            repository.approveMemoryCandidate(insightId)
        }
    }

    fun deleteMemory(insightId: Long) {
        viewModelScope.launch {
            repository.deleteMemory(insightId)
        }
    }

    fun sendQuickPrompt(prompt: String) {
        _inputText.value = prompt
        sendCurrentMessage()
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun clearAllMemories() {
        viewModelScope.launch {
            repository.clearAllMemories()
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.resetAllLocalData()
        }
    }

    fun dismissError() {
        _uiState.value = AuraUiState.Idle
    }

    fun updateBackendUrl(url: String?) {
        AiBackendConfig.customBackendUrl = url?.ifBlank { null }
    }
}
