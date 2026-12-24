package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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
    NEW_LINE,
    SEND,
    NEXT_FIELD,
    STOP
}

/**
 * Lifecycle-safe wrapper around Android's native SpeechRecognizer for Gboard-style Voice Typing.
 * Features automatic 3.5s error auto-dismiss, full VI/EN voice commands (Send, Next, Stop, Delete,
 * Clear, Newline), spoken punctuation, and spoken emoji shortcuts.
 */
class VoiceInputController(
    private val context: Context,
    private val onFinalText: (String) -> Unit,
    private val onVoiceCommand: ((VoiceCommand) -> Unit)? = null
) {
    private val _state = MutableStateFlow<VoiceInputState>(VoiceInputState.Idle)
    val state: StateFlow<VoiceInputState> = _state.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingErrorClear: Runnable? = null
    private var recognizer: SpeechRecognizer? = null

    fun startListening(languageMode: LanguageMode, localeTagOverride: String? = null) {
        cancelErrorAutoDismiss()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            emitError("Máy chưa có nhận diện giọng nói của Google. Hãy cài hoặc bật ứng dụng Google.")
            return
        }

        stopListening()

        val sr = try {
            SpeechRecognizer.createSpeechRecognizer(context)
        } catch (_: Exception) {
            emitError("Không bật được micro. Bạn thử lại nhé.")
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
                        SpeechRecognizer.ERROR_AUDIO -> "Micro không thu được tiếng. Kiểm tra lại rồi thử nhé."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Chưa có quyền micro. Vào Cài đặt để bật cho bàn phím nhé."
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Mất mạng nên chưa nghe được. Bật mạng hoặc tải gói giọng nói tiếng Việt nhé."
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Không nghe rõ. Bạn nói lại nhé."
                        else -> "Nhận diện giọng nói bị gián đoạn. Bạn thử nói lại nhé."
                    }
                    destroyRecognizer()
                    emitError(msg)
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
            destroyRecognizer()
            emitError("Chưa bật được micro lúc này. Bạn thử lại sau nhé.")
        }
    }

    private fun dispatchSpokenTranscript(raw: String) {
        val lower = raw.lowercase(Locale.ROOT).trim()
        when (lower) {
            "xóa", "xoá", "xóa từ", "xoá từ", "delete", "delete word", "backspace" -> {
                onVoiceCommand?.invoke(VoiceCommand.DELETE_WORD)
                return
            }
            "xóa hết", "xoá hết", "xóa tất cả", "clear", "clear all" -> {
                onVoiceCommand?.invoke(VoiceCommand.CLEAR_ALL)
                return
            }
            "xuống dòng", "new line", "newline", "enter" -> {
                onVoiceCommand?.invoke(VoiceCommand.NEW_LINE)
                return
            }
            "gửi", "gửi tin nhắn", "send", "send message" -> {
                onVoiceCommand?.invoke(VoiceCommand.SEND)
                return
            }
            "tiếp theo", "ô tiếp theo", "next", "next field" -> {
                onVoiceCommand?.invoke(VoiceCommand.NEXT_FIELD)
                return
            }
            "dừng lại", "dừng thu âm", "tắt mic", "stop", "stop listening" -> {
                onVoiceCommand?.invoke(VoiceCommand.STOP)
                return
            }
        }
        val formatted = applySpokenPunctuation(raw)
        if (formatted.isNotEmpty()) {
            onFinalText(formatted)
        }
    }

    fun stopListening() {
        cancelErrorAutoDismiss()
        try {
            recognizer?.stopListening()
        } catch (_: Exception) {
        }
        destroyRecognizer()
        _state.value = VoiceInputState.Idle
    }

    fun clearError() {
        cancelErrorAutoDismiss()
        if (_state.value is VoiceInputState.Error) {
            _state.value = VoiceInputState.Idle
        }
    }

    fun release() {
        cancelErrorAutoDismiss()
        destroyRecognizer()
        _state.value = VoiceInputState.Idle
    }

    private fun emitError(message: String) {
        cancelErrorAutoDismiss()
        _state.value = VoiceInputState.Error(message)
        val task = Runnable {
            if (_state.value is VoiceInputState.Error) {
                _state.value = VoiceInputState.Idle
            }
        }
        pendingErrorClear = task
        mainHandler.postDelayed(task, 3_500L)
    }

    private fun cancelErrorAutoDismiss() {
        pendingErrorClear?.let { mainHandler.removeCallbacks(it) }
        pendingErrorClear = null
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
                // Vietnamese spoken punctuation
                .replace(Regex("\\s*dấu chấm than\\s*", RegexOption.IGNORE_CASE), "! ")
                .replace(Regex("\\s*dấu chấm hỏi\\s*", RegexOption.IGNORE_CASE), "? ")
                .replace(Regex("\\s*dấu hỏi\\s*", RegexOption.IGNORE_CASE), "? ")
                .replace(Regex("\\s*dấu chấm phẩy\\s*", RegexOption.IGNORE_CASE), "; ")
                .replace(Regex("\\s*dấu hai chấm\\s*", RegexOption.IGNORE_CASE), ": ")
                .replace(Regex("\\s*dấu chấm\\s*", RegexOption.IGNORE_CASE), ". ")
                .replace(Regex("\\s*dấu phẩy\\s*", RegexOption.IGNORE_CASE), ", ")
                .replace(Regex("\\s*mở ngoặc\\s*", RegexOption.IGNORE_CASE), " (")
                .replace(Regex("\\s*đóng ngoặc\\s*", RegexOption.IGNORE_CASE), ") ")
                .replace(Regex("\\s*xuống dòng\\s*", RegexOption.IGNORE_CASE), "\n")
                // English spoken punctuation
                .replace(Regex("\\s*exclamation mark\\s*", RegexOption.IGNORE_CASE), "! ")
                .replace(Regex("\\s*question mark\\s*", RegexOption.IGNORE_CASE), "? ")
                .replace(Regex("\\s*semicolon\\s*", RegexOption.IGNORE_CASE), "; ")
                .replace(Regex("\\s*colon\\s*", RegexOption.IGNORE_CASE), ": ")
                .replace(Regex("\\s*period\\s*", RegexOption.IGNORE_CASE), ". ")
                .replace(Regex("\\s*comma\\s*", RegexOption.IGNORE_CASE), ", ")
                .replace(Regex("\\s*new line\\s*", RegexOption.IGNORE_CASE), "\n")
                // Spoken Emoji shortcuts
                .replace(Regex("\\s*(?:cười emoji|laugh emoji)\\s*", RegexOption.IGNORE_CASE), " 😂 ")
                .replace(Regex("\\s*(?:tim emoji|heart emoji)\\s*", RegexOption.IGNORE_CASE), " ❤️ ")
                .replace(Regex("\\s*(?:ok emoji|like emoji)\\s*", RegexOption.IGNORE_CASE), " 👍 ")
                .replace(Regex("\\s*(?:khóc emoji|cry emoji)\\s*", RegexOption.IGNORE_CASE), " 😢 ")
                .replace(Regex("\\s*(?:vỗ tay emoji|clap emoji)\\s*", RegexOption.IGNORE_CASE), " 👏 ")
                .replace(Regex(" {2,}"), " ")
                .trim()
        }
    }
}
