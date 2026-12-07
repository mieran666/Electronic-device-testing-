package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.DeviceAiRepository
import com.example.data.ai.ImageCompressor
import com.example.data.local.AppDatabase
import com.example.data.local.DeviceCacheRepository
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.AppLanguage
import com.example.data.model.ChatMessage
import com.example.data.model.DeviceComparisonResult
import com.example.data.model.DeviceSpec
import com.example.voice.VoiceAssistantEngine
import com.example.voice.VoiceState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

private const val TAG = "MainViewModel"

enum class AppTab {
    SCAN,
    SPECS,
    COMPARE,
    ASSISTANT,
}

sealed interface ScannerUiState {
    data object Idle : ScannerUiState
    data object Compressing : ScannerUiState
    data object Analyzing : ScannerUiState
    data class Success(val device: DeviceSpec) : ScannerUiState
    data class Error(val message: String) : ScannerUiState
}

sealed interface CompareUiState {
    data object Idle : CompareUiState
    data object Loading : CompareUiState
    data class Success(val result: DeviceComparisonResult) : CompareUiState
    data class Error(val message: String) : CompareUiState
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = UserPreferencesRepository(application)
    private val cacheRepository = DeviceCacheRepository(AppDatabase.getInstance(application).deviceDao())
    private val imageCompressor = ImageCompressor(application)
    private val aiRepository = DeviceAiRepository()
    private val voiceEngine = VoiceAssistantEngine(application)

    val language: StateFlow<AppLanguage> = preferences.languageFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppLanguage.ARABIC)

    val autoSpeakVoice: StateFlow<Boolean> = preferences.autoSpeakFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val recentDevices: StateFlow<List<DeviceSpec>> = cacheRepository.recentDevices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val voiceState: StateFlow<VoiceState> = voiceEngine.voiceState

    private val _currentTab = MutableStateFlow(AppTab.SCAN)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _scannerState = MutableStateFlow<ScannerUiState>(ScannerUiState.Idle)
    val scannerState: StateFlow<ScannerUiState> = _scannerState.asStateFlow()

    private val _selectedDevice = MutableStateFlow<DeviceSpec?>(null)
    val selectedDevice: StateFlow<DeviceSpec?> = _selectedDevice.asStateFlow()

    private val _comparePrimary = MutableStateFlow<DeviceSpec?>(null)
    val comparePrimary: StateFlow<DeviceSpec?> = _comparePrimary.asStateFlow()

    private val _compareSecondary = MutableStateFlow<DeviceSpec?>(null)
    val compareSecondary: StateFlow<DeviceSpec?> = _compareSecondary.asStateFlow()

    private val _compareState = MutableStateFlow<CompareUiState>(CompareUiState.Idle)
    val compareState: StateFlow<CompareUiState> = _compareState.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _isChatStreaming = MutableStateFlow(false)
    val isChatStreaming: StateFlow<Boolean> = _isChatStreaming.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (language.value == AppLanguage.ARABIC) AppLanguage.ENGLISH else AppLanguage.ARABIC
            preferences.setLanguage(next)
        }
    }

    fun toggleAutoSpeak() {
        viewModelScope.launch {
            val next = !autoSpeakVoice.value
            preferences.setAutoSpeak(next)
            if (!next) {
                voiceEngine.stopSpeaking()
            }
        }
    }

    fun scanImageUri(uri: Uri) {
        viewModelScope.launch {
            _scannerState.value = ScannerUiState.Compressing
            try {
                val compressed = imageCompressor.prepareFromUri(uri)
                analyzeCompressedBitmap(compressed.bitmap, compressed.savedFilePath)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to process gallery image", e)
                _scannerState.value = ScannerUiState.Error(
                    e.localizedMessage ?: "Failed to read selected image."
                )
            }
        }
    }

    fun scanCapturedFile(file: File) {
        viewModelScope.launch {
            _scannerState.value = ScannerUiState.Compressing
            try {
                val compressed = imageCompressor.prepareFromFile(file)
                analyzeCompressedBitmap(compressed.bitmap, compressed.savedFilePath)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to process captured photo", e)
                _scannerState.value = ScannerUiState.Error(
                    e.localizedMessage ?: "Failed to process captured photo."
                )
            }
        }
    }

    private suspend fun analyzeCompressedBitmap(
        bitmap: android.graphics.Bitmap,
        savedFilePath: String,
    ) {
        _scannerState.value = ScannerUiState.Analyzing
        try {
            val spec = aiRepository.identifyDeviceFromImage(
                bitmap = bitmap,
                savedImagePath = savedFilePath,
                language = language.value
            )
            cacheRepository.saveDevice(spec)
            _selectedDevice.value = spec
            if (_comparePrimary.value == null) {
                _comparePrimary.value = spec
            }
            _scannerState.value = ScannerUiState.Success(spec)
            _currentTab.value = AppTab.SPECS
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Device identification timed out", e)
            _scannerState.value = ScannerUiState.Error(timeoutMessage())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI hardware recognition failed", e)
            _scannerState.value = ScannerUiState.Error(
                e.localizedMessage ?: "AI hardware recognition failed."
            )
        }
    }

    fun lookupDeviceByName(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch {
            _scannerState.value = ScannerUiState.Analyzing
            try {
                val spec = aiRepository.lookupDeviceByName(trimmed, language.value)
                cacheRepository.saveDevice(spec)
                _selectedDevice.value = spec
                if (_comparePrimary.value == null) {
                    _comparePrimary.value = spec
                }
                _scannerState.value = ScannerUiState.Success(spec)
                _currentTab.value = AppTab.SPECS
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Device lookup timed out", e)
                _scannerState.value = ScannerUiState.Error(timeoutMessage())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Device lookup failed", e)
                _scannerState.value = ScannerUiState.Error(
                    e.localizedMessage ?: "Device lookup failed."
                )
            }
        }
    }

    fun openDeviceDetails(spec: DeviceSpec) {
        _selectedDevice.value = spec
        _scannerState.value = ScannerUiState.Success(spec)
        _currentTab.value = AppTab.SPECS
    }

    fun deleteCachedDevice(id: String) {
        viewModelScope.launch {
            cacheRepository.deleteDevice(id)
        }
    }

    fun dismissScannerError() {
        _scannerState.value = ScannerUiState.Idle
    }

    fun startComparingWith(device: DeviceSpec) {
        _comparePrimary.value = device
        _compareState.value = CompareUiState.Idle
        _currentTab.value = AppTab.COMPARE
    }

    fun setPrimaryCompareDevice(device: DeviceSpec) {
        _comparePrimary.value = device
        _compareState.value = CompareUiState.Idle
    }

    fun setSecondaryCompareDevice(device: DeviceSpec) {
        _compareSecondary.value = device
        _compareState.value = CompareUiState.Idle
    }

    fun compareWithTypedModel(opponentQuery: String) {
        val primary = _comparePrimary.value ?: _selectedDevice.value ?: return
        val trimmed = opponentQuery.trim()
        if (trimmed.isBlank()) return

        viewModelScope.launch {
            _compareState.value = CompareUiState.Loading
            try {
                val secondary = aiRepository.lookupDeviceByName(trimmed, language.value)
                cacheRepository.saveDevice(secondary)
                _comparePrimary.value = primary
                _compareSecondary.value = secondary
                val result = aiRepository.compareDevices(primary, secondary, language.value)
                _compareState.value = CompareUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Comparison timed out", e)
                _compareState.value = CompareUiState.Error(timeoutMessage())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Comparison failed", e)
                _compareState.value = CompareUiState.Error(
                    e.localizedMessage ?: "Comparison failed."
                )
            }
        }
    }

    fun runSelectedComparison() {
        val primary = _comparePrimary.value ?: return
        val secondary = _compareSecondary.value ?: return
        viewModelScope.launch {
            _compareState.value = CompareUiState.Loading
            try {
                val result = aiRepository.compareDevices(primary, secondary, language.value)
                _compareState.value = CompareUiState.Success(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Comparison timed out", e)
                _compareState.value = CompareUiState.Error(timeoutMessage())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Comparison failed", e)
                _compareState.value = CompareUiState.Error(
                    e.localizedMessage ?: "Comparison failed."
                )
            }
        }
    }

    fun openAssistantFor(device: DeviceSpec?) {
        if (device != null) {
            _selectedDevice.value = device
        }
        _currentTab.value = AppTab.ASSISTANT
    }

    fun sendChatMessage(text: String, fromVoice: Boolean = false) {
        val trimmed = text.trim()
        if (trimmed.isBlank() || _isChatStreaming.value) return

        voiceEngine.stopSpeaking()
        _chatError.value = null

        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = trimmed,
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val placeholderAssistant = ChatMessage(
            id = assistantMsgId,
            isUser = false,
            text = "",
            isStreaming = true,
        )

        val historySnapshot = _chatMessages.value
        _chatMessages.value = historySnapshot + userMsg + placeholderAssistant
        _isChatStreaming.value = true

        val activeCompare = (_compareState.value as? CompareUiState.Success)?.result

        viewModelScope.launch {
            var latestText = ""
            try {
                aiRepository.streamAssistantReply(
                    activeDevice = _selectedDevice.value,
                    activeComparison = activeCompare,
                    history = historySnapshot,
                    userMessage = trimmed,
                    language = language.value,
                ).collect { streamedText ->
                    latestText = streamedText
                    _chatMessages.update { list ->
                        list.map { msg ->
                            if (msg.id == assistantMsgId) {
                                msg.copy(text = streamedText, isStreaming = true)
                            } else msg
                        }
                    }
                }

                if (latestText.isBlank()) {
                    _chatMessages.update { list -> list.filterNot { it.id == assistantMsgId } }
                    _chatError.value = if (language.value == AppLanguage.ARABIC) {
                        "لم يتم استلام رد من المساعد."
                    } else {
                        "Model returned an empty response."
                    }
                } else {
                    _chatMessages.update { list ->
                        list.map { msg ->
                            if (msg.id == assistantMsgId) {
                                msg.copy(text = latestText, isStreaming = false)
                            } else msg
                        }
                    }
                    if (fromVoice || autoSpeakVoice.value) {
                        voiceEngine.speak(latestText, assistantMsgId, language.value)
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat timed out", e)
                _chatMessages.update { list -> list.filterNot { it.id == assistantMsgId } }
                _chatError.value = timeoutMessage()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat failed", e)
                _chatMessages.update { list -> list.filterNot { it.id == assistantMsgId } }
                _chatError.value = e.localizedMessage ?: "Assistant request failed."
            } finally {
                _isChatStreaming.value = false
            }
        }
    }

    fun startVoiceInput() {
        voiceEngine.clearError()
        voiceEngine.startListening(language.value) { transcript ->
            sendChatMessage(transcript, fromVoice = true)
        }
    }

    fun stopVoiceInput() {
        voiceEngine.stopListening()
    }

    fun speakMessage(message: ChatMessage) {
        voiceEngine.speak(message.text, message.id, language.value)
    }

    fun stopSpeaking() {
        voiceEngine.stopSpeaking()
    }

    fun clearVoiceError() {
        voiceEngine.clearError()
    }

    fun clearChatError() {
        _chatError.value = null
    }

    private fun timeoutMessage(): String {
        return if (language.value == AppLanguage.ARABIC) {
            "انتهت مهلة الاتصال بالذكاء الاصطناعي. يرجى المحاولة مرة أخرى."
        } else {
            "AI request timed out. Please try again."
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.release()
    }
}
