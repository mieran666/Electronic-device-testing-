package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.model.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceAssistantEngine"

sealed interface VoiceState {
    data object Idle : VoiceState
    data class Listening(val partialText: String = "", val rmsDb: Float = 0f) : VoiceState
    data class Speaking(val messageId: String) : VoiceState
    data class Error(val message: String) : VoiceState
}

class VoiceAssistantEngine(context: Context) {
    private val appContext = context.applicationContext
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    private val _voiceState = MutableStateFlow<VoiceState>(VoiceState.Idle)
    val voiceState: StateFlow<VoiceState> = _voiceState.asStateFlow()

    init {
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isTtsReady = true
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _voiceState.value = VoiceState.Speaking(utteranceId.orEmpty())
                    }

                    override fun onDone(utteranceId: String?) {
                        if (_voiceState.value is VoiceState.Speaking) {
                            _voiceState.value = VoiceState.Idle
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        if (_voiceState.value is VoiceState.Speaking) {
                            _voiceState.value = VoiceState.Idle
                        }
                    }
                })
            } else {
                Log.w(TAG, "TextToSpeech initialization failed with status=$status")
            }
        }
    }

    fun isSpeechRecognitionAvailable(): Boolean {
        return SpeechRecognizer.isRecognitionAvailable(appContext)
    }

    fun startListening(
        language: AppLanguage,
        onFinalResult: (String) -> Unit,
    ) {
        stopSpeaking()
        if (!isSpeechRecognitionAvailable()) {
            _voiceState.value = VoiceState.Error(
                if (language == AppLanguage.ARABIC) {
                    "خدمة التعرف على الصوت غير متوفرة على هذا الجهاز."
                } else {
                    "On-device speech recognition is unavailable on this device."
                }
            )
            return
        }

        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(appContext).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _voiceState.value = VoiceState.Listening()
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {
                    val current = _voiceState.value
                    if (current is VoiceState.Listening) {
                        _voiceState.value = current.copy(rmsDb = rmsdB.coerceIn(0f, 12f))
                    }
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {}

                override fun onError(error: Int) {
                    val message = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> if (language == AppLanguage.ARABIC) {
                            "لم أسمع أي صوت واضح، حاول مرة أخرى."
                        } else {
                            "Didn't catch that. Please try speaking again."
                        }
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> if (language == AppLanguage.ARABIC) {
                            "يرجى منح صلاحية الميكروفون للتحدث."
                        } else {
                            "Microphone permission is required."
                        }
                        else -> if (language == AppLanguage.ARABIC) {
                            "تعذر الاستماع حالياً (رمز $error)."
                        } else {
                            "Voice recognition error ($error)."
                        }
                    }
                    _voiceState.value = VoiceState.Error(message)
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val transcript = matches?.firstOrNull()?.trim().orEmpty()
                    _voiceState.value = VoiceState.Idle
                    if (transcript.isNotBlank()) {
                        onFinalResult(transcript)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (partial.isNotBlank()) {
                        _voiceState.value = VoiceState.Listening(partialText = partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.speechLocale)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.speechLocale)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        try {
            _voiceState.value = VoiceState.Listening()
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start listening", e)
            _voiceState.value = VoiceState.Error(e.localizedMessage ?: "Failed to start microphone.")
        }
    }

    fun stopListening() {
        runCatching { speechRecognizer?.stopListening() }
        if (_voiceState.value is VoiceState.Listening) {
            _voiceState.value = VoiceState.Idle
        }
    }

    fun speak(
        text: String,
        messageId: String = UUID.randomUUID().toString(),
        language: AppLanguage,
    ) {
        if (!isTtsReady || text.isBlank()) return
        val cleanText = text
            .replace(Regex("[*_`#>]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleanText.isBlank()) return

        val targetLocale = if (language == AppLanguage.ARABIC) {
            Locale.forLanguageTag("ar")
        } else {
            Locale.US
        }
        val availability = tts?.isLanguageAvailable(targetLocale) ?: TextToSpeech.LANG_NOT_SUPPORTED
        if (availability >= TextToSpeech.LANG_AVAILABLE) {
            tts?.language = targetLocale
        } else {
            tts?.language = Locale.getDefault()
        }

        _voiceState.value = VoiceState.Speaking(messageId)
        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, messageId)
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
        if (_voiceState.value is VoiceState.Speaking) {
            _voiceState.value = VoiceState.Idle
        }
    }

    fun clearError() {
        if (_voiceState.value is VoiceState.Error) {
            _voiceState.value = VoiceState.Idle
        }
    }

    fun release() {
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
