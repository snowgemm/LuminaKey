package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.example.data.LanguageMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

sealed interface VoiceInputState {
    data object Idle : VoiceInputState
    data class Listening(val rmsDb: Float = 0f, val partialText: String = "") : VoiceInputState
    data class Error(val message: String) : VoiceInputState
}

enum class VoiceCommand {
    DELETE_WORD,
    CLEAR_ALL,
    NEW_LINE
}

/**
 * Lifecycle-safe wrapper around Android's native SpeechRecognizer for Gboard-style Voice Typing.
 * Supports all 10 keyboard locales plus natural Vietnamese/English voice punctuation & commands.
 */
class VoiceInputController(
    private val context: Context,
    private val onFinalText: (String) -> Unit,
    private val onVoiceCommand: ((VoiceCommand) -> Unit)? = null
) {
    private val _state = MutableStateFlow<VoiceInputState>(VoiceInputState.Idle)
    val state: StateFlow<VoiceInputState> = _state.asStateFlow()

    private var recognizer: SpeechRecognizer? = null

    fun startListening(languageMode: LanguageMode, localeTagOverride: String? = null) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _state.value = VoiceInputState.Error("Thiết bị chưa có dịch vụ nhận diện giọng nói Google.")
            return
        }

        stopListening()

        val sr = try {
            SpeechRecognizer.createSpeechRecognizer(context)
        } catch (_: Exception) {
            _state.value = VoiceInputState.Error("Không thể khởi tạo micro giọng nói.")
            return
        }
        recognizer = sr

        val localeTag = localeTagOverride?.takeIf { it.isNotBlank() } ?: when (languageMode) {
            LanguageMode.EN -> "en-US"
            LanguageMode.VI, LanguageMode.VI_EN -> "vi-VN"
        }

        sr.setRecognitionListener(
            object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = VoiceInputState.Listening(rmsDb = 0f, partialText = "")
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {
                    val current = _state.value
                    if (current is VoiceInputState.Listening) {
                        _state.value = current.copy(rmsDb = rmsdB.coerceIn(0f, 12f))
                    }
                }

                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}

                override fun onError(error: Int) {
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Lỗi thu âm từ micro."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Chưa được cấp quyền Micro."
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Cần kết nối mạng hoặc gói giọng nói ngoại tuyến."
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Không nghe rõ giọng nói, hãy thử lại."
                        else -> "Tạm gián đoạn nhận diện giọng nói."
                    }
                    _state.value = VoiceInputState.Error(msg)
                    destroyRecognizer()
                }

                override fun onResults(results: Bundle?) {
                    val spoken = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    _state.value = VoiceInputState.Idle
                    destroyRecognizer()
                    if (spoken.isNotEmpty()) {
                        dispatchSpokenTranscript(spoken)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    val current = _state.value
                    if (current is VoiceInputState.Listening && partial.isNotEmpty()) {
                        _state.value = current.copy(partialText = partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            }
        )

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        _state.value = VoiceInputState.Listening(rmsDb = 0f, partialText = "")
        try {
            sr.startListening(intent)
        } catch (_: Exception) {
            _state.value = VoiceInputState.Error("Không thể bật micro lúc này.")
            destroyRecognizer()
        }
    }

    private fun dispatchSpokenTranscript(raw: String) {
        val lower = raw.lowercase(Locale.ROOT).trim()
        when (lower) {
            "xóa", "xoá", "xóa từ", "delete", "backspace" -> {
                onVoiceCommand?.invoke(VoiceCommand.DELETE_WORD)
                return
            }
            "xóa hết", "xoá hết", "clear all" -> {
                onVoiceCommand?.invoke(VoiceCommand.CLEAR_ALL)
                return
            }
            "xuống dòng", "new line", "enter" -> {
                onVoiceCommand?.invoke(VoiceCommand.NEW_LINE)
                return
            }
        }
        val formatted = applySpokenPunctuation(raw)
        if (formatted.isNotEmpty()) {
            onFinalText(formatted)
        }
    }

    fun stopListening() {
        try {
            recognizer?.stopListening()
        } catch (_: Exception) {
        }
        destroyRecognizer()
        _state.value = VoiceInputState.Idle
    }

    fun clearError() {
        if (_state.value is VoiceInputState.Error) {
            _state.value = VoiceInputState.Idle
        }
    }

    fun release() {
        destroyRecognizer()
        _state.value = VoiceInputState.Idle
    }

    private fun destroyRecognizer() {
        try {
            recognizer?.cancel()
            recognizer?.destroy()
        } catch (_: Exception) {
        }
        recognizer = null
    }

    companion object {
        fun applySpokenPunctuation(input: String): String {
            return input
                .replace(Regex("\\s*dấu chấm than\\s*", RegexOption.IGNORE_CASE), "! ")
                .replace(Regex("\\s*dấu chấm hỏi\\s*", RegexOption.IGNORE_CASE), "? ")
                .replace(Regex("\\s*dấu hỏi\\s*", RegexOption.IGNORE_CASE), "? ")
                .replace(Regex("\\s*dấu chấm\\s*", RegexOption.IGNORE_CASE), ". ")
                .replace(Regex("\\s*dấu phẩy\\s*", RegexOption.IGNORE_CASE), ", ")
                .replace(Regex("\\s*xuống dòng\\s*", RegexOption.IGNORE_CASE), "\n")
                .trim()
        }
    }
}
