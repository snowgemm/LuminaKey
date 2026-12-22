package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.AiProviderMode
import com.example.data.LanguageMode
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val AI_TAG = "LuminaAiService"
private const val DEEP_PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val FAST_SUGGESTION_TIMEOUT_MS = 12_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class AiAssistAction(val label: String, val badge: String) {
    SPELL_GRAMMAR_CHECK("Sửa ngay (Chính tả & Ngữ pháp)", "Sửa ngay"),
    REWRITE_POLITE("Viết lại lịch sự", "Lịch sự"),
    REWRITE_PROFESSIONAL("Phong cách chuyên nghiệp", "Chuyên nghiệp"),
    REWRITE_FRIENDLY("Thân thiện tự nhiên", "Thân thiện"),
    REWRITE_CONCISE("Rút gọn súc tích", "Ngắn gọn"),
    ELABORATE("Mở rộng & chi tiết hóa", "Mở rộng"),
    EMOJIFY("Thêm biểu cảm Emoji", "Emoji"),
    TRANSLATE_BILINGUAL("Dịch Việt ↔ Anh", "Dịch"),
    SMART_CONTINUE("Hoàn thiện ý tiếp theo", "Viết tiếp"),
    VOICE_POLISH("Chuốt câu giọng nói (Rambler)", "Chuốt giọng"),
    CUSTOM_EDIT("Chỉnh sửa theo lệnh riêng", "Tùy chỉnh")
}

data class SmartSuggestionResult(
    val nextWords: List<String>,
    val spellFix: String? = null
)

sealed interface AiStreamEvent {
    data object Thinking : AiStreamEvent
    data class Chunk(val accumulatedText: String) : AiStreamEvent
    data class Completed(val finalText: String) : AiStreamEvent
}

enum class TranslateLanguage(val code: String, val displayLabel: String) {
    VI("vi", "Tiếng Việt"),
    EN("en", "Tiếng Anh"),
    JA("ja", "Tiếng Nhật"),
    KO("ko", "Tiếng Hàn"),
    ZH("zh", "Tiếng Trung"),
    FR("fr", "Tiếng Pháp")
}

class LuminaAiService {

    private val suggestionSchema = Schema.obj(
        properties = mapOf(
            "suggestions" to Schema.array(
                items = Schema.string(),
                description = "Up to 4 natural next words or short 2-word continuations matching the sentence language and tone"
            ),
            "correctedLastWord" to Schema.string(
                description = "Corrected spelling with proper Vietnamese diacritics for the last typed word if misspelled, otherwise empty string",
                nullable = true
            )
        ),
        optionalProperties = listOf("correctedLastWord")
    )

    private val writingSystemText = """
        Bạn là trợ lý ngôn ngữ tiếng Việt và song ngữ Anh–Việt tích hợp trong bàn phím thông minh LuminaKey.
        Quy tắc bắt buộc:
        - Trả về trực tiếp văn bản kết quả sẵn sàng chèn vào khung nhập liệu, không thêm lời chào, không bọc dấu ngoặc kép thừa, không dùng khung markdown.
        - Giữ đúng dấu thanh tiếng Việt chuẩn mực, ngữ điệu tự nhiên và sát nghĩa gốc.
        - Bảo toàn tên riêng, con số và định dạng xuống dòng hợp lý.
    """.trimIndent()

    private val writingSystemInstruction = content {
        text(writingSystemText)
    }

    // Fast high-quality rewriting, proofreading, and multilingual refinement model suitable for live IME use.
    private val deepThinkingModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            systemInstruction = writingSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    // Automatic failover model if deep-thinking model encounters transient 429/503/timeout.
    private val deepFallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = writingSystemInstruction,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    // Ultra-fast structured JSON model for real-time next-word suggestions & quick spell check.
    private val fastSuggestionModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = suggestionSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    suspend fun testOpenRouterConnection(
        openRouterApiKey: String,
        openRouterModel: String = OpenRouterClient.DEFAULT_FREE_MODEL
    ): Result<String> {
        return OpenRouterClient.testConnection(
            apiKey = openRouterApiKey,
            preferredModel = openRouterModel
        )
    }

    suspend fun fetchSmartSuggestions(
        contextText: String,
        currentWord: String,
        languageMode: LanguageMode,
        providerMode: AiProviderMode = AiProviderMode.AUTO_HYBRID,
        openRouterApiKey: String = "",
        openRouterModel: String = OpenRouterClient.DEFAULT_FREE_MODEL
    ): SmartSuggestionResult {
        val trimmedContext = contextText.takeLast(180).trim()
        val langHint = when (languageMode) {
            LanguageMode.VI -> "Vietnamese"
            LanguageMode.EN -> "English"
            LanguageMode.VI_EN -> "Vietnamese or English matching the user's sentence"
        }

        val hasOpenRouter = OpenRouterClient.hasConfiguredKey(openRouterApiKey)
        if (providerMode == AiProviderMode.OPENROUTER_FIRST && hasOpenRouter) {
            val orSuggestions = runCatching {
                OpenRouterClient.fetchSmartSuggestions(
                    recentContext = "$trimmedContext $currentWord".trim(),
                    languageHint = langHint,
                    apiKey = openRouterApiKey,
                    preferredModel = openRouterModel
                )
            }.getOrDefault(emptyList())
            if (orSuggestions.isNotEmpty()) {
                return SmartSuggestionResult(nextWords = orSuggestions, spellFix = null)
            }
        }

        val firebaseResult = runCatching {
            val prompt = """
                Keyboard prediction task ($langHint).
                Current sentence: "$trimmedContext"
                Current partial word: "$currentWord"
                Return JSON with:
                - suggestions: 3 to 4 concise next words or completions (each 1-2 words max)
                - correctedLastWord: corrected spelling with Vietnamese accents for the partial/last word only if it has a typo, else empty string.
            """.trimIndent()

            val jsonString = withTimeout(FAST_SUGGESTION_TIMEOUT_MS) {
                val buffer = StringBuilder()
                fastSuggestionModel.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                SmartSuggestionResult(emptyList(), null)
            } else {
                val json = JSONObject(jsonString)
                val arr = json.optJSONArray("suggestions")
                val suggestions = buildList {
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val item = arr.optString(i).trim()
                            if (item.isNotEmpty() && item.length <= 28) add(item)
                        }
                    }
                }.distinct().take(4)

                val fix = json.optString("correctedLastWord", "").trim()
                    .takeIf { it.isNotEmpty() && !it.equals(currentWord, ignoreCase = false) }
                SmartSuggestionResult(nextWords = suggestions, spellFix = fix)
            }
        }

        if (firebaseResult.isSuccess) {
            return firebaseResult.getOrThrow()
        }

        if (providerMode != AiProviderMode.FIREBASE_ONLY && hasOpenRouter) {
            val fallbackSuggestions = OpenRouterClient.fetchSmartSuggestions(
                recentContext = "$trimmedContext $currentWord".trim(),
                languageHint = langHint,
                apiKey = openRouterApiKey,
                preferredModel = openRouterModel
            )
            if (fallbackSuggestions.isNotEmpty()) {
                return SmartSuggestionResult(nextWords = fallbackSuggestions, spellFix = null)
            }
        }

        throw firebaseResult.exceptionOrNull()
            ?: IllegalStateException("Không thể lấy gợi ý AI.")
    }

    /**
     * Ultra-fast Gboard-style inline keyboard translation with dual-engine failover.
     */
    suspend fun translateInlineText(
        sourceText: String,
        sourceLang: TranslateLanguage,
        targetLang: TranslateLanguage,
        providerMode: AiProviderMode = AiProviderMode.AUTO_HYBRID,
        openRouterApiKey: String = "",
        openRouterModel: String = OpenRouterClient.DEFAULT_FREE_MODEL
    ): String {
        val clean = sourceText.trim()
        if (clean.isEmpty()) return ""
        if (sourceLang == targetLang) return clean

        val prompt = """
            Dịch chính xác và tự nhiên đoạn văn sau từ ${sourceLang.displayLabel} sang ${targetLang.displayLabel}.
            Chỉ trả về duy nhất văn bản đã dịch, không giải thích, không thêm dấu ngoặc kép thừa.
            Văn bản:
            $clean
        """.trimIndent()

        val hasOpenRouter = OpenRouterClient.hasConfiguredKey(openRouterApiKey)
        if (providerMode == AiProviderMode.OPENROUTER_FIRST && hasOpenRouter) {
            val orRes = OpenRouterClient.completeText(
                systemPrompt = writingSystemText,
                userPrompt = prompt,
                apiKey = openRouterApiKey,
                preferredModel = openRouterModel,
                maxTokens = 768
            )
            if (orRes.isSuccess) return orRes.getOrThrow().trim()
        }

        val fbRes = runCatching {
            withTimeout(FAST_SUGGESTION_TIMEOUT_MS) {
                val buffer = StringBuilder()
                deepFallbackModel.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString().trim()
            }
        }
        if (fbRes.isSuccess && fbRes.getOrThrow().isNotEmpty()) {
            return fbRes.getOrThrow()
        }

        if (providerMode != AiProviderMode.FIREBASE_ONLY && hasOpenRouter) {
            val orFallback = OpenRouterClient.completeText(
                systemPrompt = writingSystemText,
                userPrompt = prompt,
                apiKey = openRouterApiKey,
                preferredModel = openRouterModel,
                maxTokens = 768
            )
            if (orFallback.isSuccess) return orFallback.getOrThrow().trim()
        }

        throw fbRes.exceptionOrNull()
            ?: IllegalStateException("Không thể dịch lúc này. Hãy thử lại hoặc cấu hình OpenRouter Free.")
    }

    /**
     * Multimodal Vision OCR for Handwriting Canvas recognition and Scan Text from photos/screenshots.
     * Supports Firebase AI Logic + OpenRouter Gemma 3 Free Vision failover.
     */
    suspend fun recognizeHandwritingOrOcr(
        bitmap: Bitmap,
        isHandwriting: Boolean = true,
        providerMode: AiProviderMode = AiProviderMode.AUTO_HYBRID,
        openRouterApiKey: String = "",
        openRouterModel: String = OpenRouterClient.DEFAULT_FREE_MODEL
    ): String {
        val hasOpenRouter = OpenRouterClient.hasConfiguredKey(openRouterApiKey)
        if (providerMode == AiProviderMode.OPENROUTER_FIRST && hasOpenRouter) {
            val orVision = OpenRouterClient.recognizeVisionOcr(
                bitmap = bitmap,
                isHandwriting = isHandwriting,
                apiKey = openRouterApiKey,
                preferredModel = openRouterModel
            )
            if (orVision.isSuccess) return orVision.getOrThrow().trim()
        }

        val instruction = if (isHandwriting) {
            "Đọc chính xác chữ viết tay trong hình (ưu tiên tiếng Việt có dấu hoặc tiếng Anh/số). " +
                "Chỉ trả về duy nhất nội dung chữ đọc được, không giải thích, không thêm dấu ngoặc kép."
        } else {
            "Trích xuất toàn bộ văn bản rõ ràng từ hình ảnh này (giữ nguyên dấu tiếng Việt và xuống dòng tự nhiên). " +
                "Chỉ trả về văn bản trích xuất, không thêm lời bình."
        }

        val fbRes = runCatching {
            val inputContent = content {
                image(bitmap)
                text(instruction)
            }
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val buffer = StringBuilder()
                deepFallbackModel.generateContentStream(inputContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString().trim()
            }
        }
        if (fbRes.isSuccess && fbRes.getOrThrow().isNotEmpty()) {
            return fbRes.getOrThrow()
        }

        if (providerMode != AiProviderMode.FIREBASE_ONLY && hasOpenRouter) {
            val orVisionFallback = OpenRouterClient.recognizeVisionOcr(
                bitmap = bitmap,
                isHandwriting = isHandwriting,
                apiKey = openRouterApiKey,
                preferredModel = openRouterModel
            )
            if (orVisionFallback.isSuccess) return orVisionFallback.getOrThrow().trim()
        }

        throw fbRes.exceptionOrNull()
            ?: IllegalStateException("Không thể nhận dạng hình ảnh lúc này.")
    }

    fun streamCustomEdit(
        inputText: String,
        customInstruction: String,
        languageMode: LanguageMode,
        providerMode: AiProviderMode = AiProviderMode.AUTO_HYBRID,
        openRouterApiKey: String = "",
        openRouterModel: String = OpenRouterClient.DEFAULT_FREE_MODEL
    ): Flow<AiStreamEvent> {
        val langNote = when (languageMode) {
            LanguageMode.VI -> "Ngôn ngữ ưu tiên: Tiếng Việt."
            LanguageMode.EN -> "Preferred language: English."
            LanguageMode.VI_EN -> "Hỗ trợ tự nhiên cả Tiếng Việt và Tiếng Anh."
        }
        val prompt = """
            Yêu cầu chỉnh sửa từ người dùng: "${customInstruction.trim()}"
            $langNote
            Hãy thực hiện chính xác yêu cầu trên cho văn bản dưới đây và CHỈ trả về văn bản kết quả hoàn chỉnh:
            ${inputText.trim()}
        """.trimIndent()
        return streamWithDualEngine(
            prompt = prompt,
            providerMode = providerMode,
            openRouterApiKey = openRouterApiKey,
            openRouterModel = openRouterModel
        )
    }

    fun streamDeepAssist(
        inputText: String,
        action: AiAssistAction,
        languageMode: LanguageMode,
        providerMode: AiProviderMode = AiProviderMode.AUTO_HYBRID,
        openRouterApiKey: String = "",
        openRouterModel: String = OpenRouterClient.DEFAULT_FREE_MODEL
    ): Flow<AiStreamEvent> {
        val prompt = buildAssistPrompt(inputText.trim(), action, languageMode)
        return streamWithDualEngine(
            prompt = prompt,
            providerMode = providerMode,
            openRouterApiKey = openRouterApiKey,
            openRouterModel = openRouterModel
        )
    }

    private fun streamWithDualEngine(
        prompt: String,
        providerMode: AiProviderMode,
        openRouterApiKey: String,
        openRouterModel: String
    ): Flow<AiStreamEvent> = flow {
        emit(AiStreamEvent.Thinking)
        val hasOpenRouter = OpenRouterClient.hasConfiguredKey(openRouterApiKey)

        // Path A: User explicitly prefers OpenRouter Free first
        if (providerMode == AiProviderMode.OPENROUTER_FIRST && hasOpenRouter) {
            val orResult = runCatching {
                val acc = StringBuilder()
                OpenRouterClient.streamChatCompletion(
                    systemPrompt = writingSystemText,
                    userPrompt = prompt,
                    apiKey = openRouterApiKey,
                    preferredModel = openRouterModel
                ).collect { delta ->
                    acc.append(delta)
                    emit(AiStreamEvent.Chunk(acc.toString()))
                }
                acc.toString().trim()
            }
            if (orResult.isSuccess && orResult.getOrThrow().isNotEmpty()) {
                emit(AiStreamEvent.Completed(orResult.getOrThrow()))
                return@flow
            }
            // Fall through to Firebase AI Logic if OpenRouter fails
            emit(AiStreamEvent.Thinking)
        }

        // Path B: Firebase AI Logic (Primary + Flash-Lite failover)
        var firebaseError: Throwable? = null
        val firebaseText = try {
            try {
                withTimeout(DEEP_PRIMARY_TIMEOUT_MS) {
                    collectStream(deepThinkingModel, prompt) { partial ->
                        emit(AiStreamEvent.Chunk(partial))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(AI_TAG, "Deep thinking model timed out; falling back to flash-lite", e)
                emit(AiStreamEvent.Thinking)
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    collectStream(deepFallbackModel, prompt) { partial ->
                        emit(AiStreamEvent.Chunk(partial))
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (isTransientAiFailure(e)) {
                    Log.w(AI_TAG, "Deep thinking model hit transient error; falling back", e)
                    emit(AiStreamEvent.Thinking)
                    withTimeout(FALLBACK_TIMEOUT_MS) {
                        collectStream(deepFallbackModel, prompt) { partial ->
                            emit(AiStreamEvent.Chunk(partial))
                        }
                    }
                } else {
                    throw e
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            firebaseError = e
            Log.w(AI_TAG, "Firebase AI Logic failed (${e.message}); checking OpenRouter Free failover", e)
            ""
        }

        val cleanedFirebase = firebaseText.trim()
        if (cleanedFirebase.isNotEmpty()) {
            emit(AiStreamEvent.Completed(cleanedFirebase))
            return@flow
        }

        // Path C: Automatic OpenRouter Free Failover (so GitHub APKs / App Check failures never break AI!)
        if (providerMode != AiProviderMode.FIREBASE_ONLY && hasOpenRouter) {
            emit(AiStreamEvent.Thinking)
            val acc = StringBuilder()
            OpenRouterClient.streamChatCompletion(
                systemPrompt = writingSystemText,
                userPrompt = prompt,
                apiKey = openRouterApiKey,
                preferredModel = openRouterModel
            ).collect { delta ->
                acc.append(delta)
                emit(AiStreamEvent.Chunk(acc.toString()))
            }
            val cleanedOr = acc.toString().trim()
            if (cleanedOr.isNotEmpty()) {
                emit(AiStreamEvent.Completed(cleanedOr))
                return@flow
            }
        }

        val reason = if (!hasOpenRouter && providerMode != AiProviderMode.FIREBASE_ONLY) {
            "AI tạm thời chưa khả dụng (${firebaseError?.message ?: "lỗi kết nối"}). Bạn có thể nhập OpenRouter Free Key miễn phí trong Cài đặt → Trợ lý AI để dùng ổn định 100%."
        } else {
            firebaseError?.message ?: "Trợ lý AI không trả về nội dung. Vui lòng thử lại."
        }
        throw IllegalStateException(reason, firebaseError)
    }

    private suspend inline fun collectStream(
        model: GenerativeModel,
        prompt: String,
        crossinline onDelta: suspend (String) -> Unit
    ): String {
        val accumulated = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                accumulated.append(delta)
                onDelta(accumulated.toString())
            }
        }
        return accumulated.toString()
    }

    private fun buildAssistPrompt(
        text: String,
        action: AiAssistAction,
        languageMode: LanguageMode
    ): String {
        val langNote = when (languageMode) {
            LanguageMode.VI -> "Ngôn ngữ ưu tiên: Tiếng Việt."
            LanguageMode.EN -> "Preferred language: English."
            LanguageMode.VI_EN -> "Hỗ trợ tự nhiên cả Tiếng Việt và Tiếng Anh."
        }
        return when (action) {
            AiAssistAction.SPELL_GRAMMAR_CHECK -> """
                Hãy soát lỗi chính tả, bổ sung dấu thanh tiếng Việt còn thiếu, sửa lỗi đánh máy và tối ưu ngữ pháp tự nhiên cho đoạn văn sau. Chỉ trả về văn bản đã sửa hoàn chỉnh.
                $langNote
                Văn bản:
                $text
            """.trimIndent()

            AiAssistAction.REWRITE_POLITE -> """
                Hãy viết lại đoạn văn sau theo giọng điệu lịch sự, tôn trọng và tinh tế hơn nhưng giữ nguyên ý chính. Chỉ trả về kết quả.
                $langNote
                Văn bản:
                $text
            """.trimIndent()

            AiAssistAction.REWRITE_PROFESSIONAL -> """
                Hãy viết lại đoạn văn sau theo phong cách chuyên nghiệp, rõ ràng, phù hợp trao đổi công việc và email. Chỉ trả về kết quả.
                $langNote
                Văn bản:
                $text
            """.trimIndent()

            AiAssistAction.REWRITE_FRIENDLY -> """
                Hãy viết lại đoạn văn sau theo giọng điệu thân thiện, ấm áp và gần gũi tự nhiên. Chỉ trả về kết quả.
                $langNote
                Văn bản:
                $text
            """.trimIndent()

            AiAssistAction.REWRITE_CONCISE -> """
                Hãy rút gọn đoạn văn sau thật súc tích, rõ ý, loại bỏ từ thừa nhưng không làm mất thông tin quan trọng. Chỉ trả về kết quả.
                $langNote
                Văn bản:
                $text
            """.trimIndent()

            AiAssistAction.ELABORATE -> """
                Hãy mở rộng và diễn đạt chi tiết, mạch lạc, giàu ý hơn cho đoạn văn ngắn sau (thêm 1-2 câu tự nhiên, giữ đúng ý chính và văn phong phù hợp). Chỉ trả về văn bản kết quả.
                $langNote
                Văn bản:
                $text
            """.trimIndent()

            AiAssistAction.EMOJIFY -> """
                Hãy giữ nguyên nội dung chính và chèn thêm các Emoji biểu cảm phù hợp, tự nhiên, không lạm dụng quá mức cho đoạn văn sau. Chỉ trả về văn bản kết quả.
                $langNote
                Văn bản:
                $text
            """.trimIndent()

            AiAssistAction.TRANSLATE_BILINGUAL -> """
                Nếu văn bản chủ yếu là tiếng Việt, hãy dịch sang tiếng Anh thật tự nhiên; nếu chủ yếu là tiếng Anh, hãy dịch sang tiếng Việt chuẩn xác tự nhiên. Chỉ trả về bản dịch.
                Văn bản:
                $text
            """.trimIndent()

            AiAssistAction.SMART_CONTINUE -> """
                Hãy viết tiếp đoạn văn sau thêm 1-2 câu hoàn chỉnh, mạch lạc, đúng ngữ cảnh và đúng ngôn ngữ đang dùng. Trả về toàn bộ đoạn văn gồm phần gốc nối liền phần viết tiếp.
                Văn bản:
                $text
            """.trimIndent()

            AiAssistAction.VOICE_POLISH -> """
                Đoạn văn sau là bản ghi âm giọng nói tự nhiên nên có thể bị lặp từ, từ đệm (à, ừm, kiểu như, thì là) hoặc thiếu dấu câu. Hãy lọc từ thừa, bổ sung dấu chấm phẩy và chuốt lại thành câu hoàn chỉnh, tự nhiên, giữ trọn ý người nói. Chỉ trả về văn bản đã chuốt.
                $langNote
                Bản ghi âm:
                $text
            """.trimIndent()

            AiAssistAction.CUSTOM_EDIT -> """
                Hãy tối ưu và trau chuốt lại đoạn văn sau sao cho rõ ràng và tự nhiên nhất. Chỉ trả về kết quả.
                $langNote
                Văn bản:
                $text
            """.trimIndent()
        }
    }
}
