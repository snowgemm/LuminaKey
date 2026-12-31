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
    SPELL_GRAMMAR_CHECK("Sửa chính tả và ngữ pháp", "Sửa ngữ pháp"),
    REWRITE_HUMANIZE("Viết tự nhiên như người", "Tự nhiên"),
    REWRITE_POLITE("Viết lại lịch sự", "Lịch sự"),
    REWRITE_PROFESSIONAL("Phong cách chuyên nghiệp", "Chuyên nghiệp"),
    REWRITE_FRIENDLY("Thân thiện tự nhiên", "Thân thiện"),
    REWRITE_CONCISE("Rút gọn súc tích", "Ngắn gọn"),
    ELABORATE("Mở rộng chi tiết", "Mở rộng"),
    EMOJIFY("Thêm biểu cảm Emoji", "Emoji"),
    TRANSLATE_BILINGUAL("Dịch Việt - Anh chuẩn", "Dịch Việt-Anh"),
    SMART_CONTINUE("Hoàn thiện ý tiếp theo", "Viết tiếp"),
    VOICE_POLISH("Chuốt câu giọng nói", "Chuốt giọng"),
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
    AUTO("auto", "Tự nhận diện"),
    VI("vi", "Tiếng Việt"),
    EN("en", "Tiếng Anh"),
    JA("ja", "Tiếng Nhật"),
    KO("ko", "Tiếng Hàn"),
    ZH("zh", "Tiếng Trung"),
    FR("fr", "Tiếng Pháp");

    companion object {
        val targetLanguages: List<TranslateLanguage> = entries.filter { it != AUTO }
    }
}

enum class TranslateTone(val label: String, val promptGuidance: String) {
    NATURAL(
        label = "Tự nhiên",
        promptGuidance = "Giọng điệu tự nhiên, mượt mà, đúng cách diễn đạt bản xứ trong giao tiếp hàng ngày."
    ),
    FORMAL(
        label = "Chuyên nghiệp",
        promptGuidance = "Giọng điệu trang trọng, lịch sự, chuẩn mực cho email, báo cáo và công việc (tiếng Nhật dùng thể lịch sự です/ます, tiếng Hàn dùng 해요체/하십시오체)."
    ),
    CASUAL(
        label = "Thân mật",
        promptGuidance = "Giọng điệu gần gũi, tự nhiên, ngắn gọn như trò chuyện với bạn bè."
    )
}

/**
 * Pure output sanitizer ensuring both Gemini and OpenRouter Free responses
 * are clean, punctuation-standardized, and ready to commit directly into any chat/editor.
 */
object AiOutputSanitizer {
    private val PREAMBLE_REGEX = Regex(
        pattern = "^(?:(?:dưới đây là|đây là)\\s+)?(?:bản dịch(?:\\s+sang\\s+[^:\\n]+)?|văn bản đã sửa|văn bản hoàn chỉnh|câu đã sửa|kết quả|gợi ý|translation|translated text|corrected text|revised text|here is the (?:translation|corrected text|revised text))\\s*[:\\-]\\s*",
        options = setOf(RegexOption.IGNORE_CASE)
    )
    private val SPACE_BEFORE_PUNCT_REGEX = Regex("(?<=\\S)[ \\t]+([,.;!?])")
    private val MULTI_HORIZONTAL_SPACE_REGEX = Regex("[ \\t]{2,}")

    fun clean(rawText: String, preserveLineBreaks: Boolean = true): String {
        var text = rawText.trim()
        if (text.isEmpty()) return ""

        // Strip enclosing markdown code fences (```text ... ```)
        if (text.startsWith("```") && text.endsWith("```") && text.length >= 6) {
            text = text
                .removePrefix("```")
                .let { body ->
                    val firstNewline = body.indexOf('\n')
                    if (firstNewline in 0..20 && body.substring(0, firstNewline).trim().all { it.isLetterOrDigit() || it == '-' }) {
                        body.substring(firstNewline + 1)
                    } else {
                        body
                    }
                }
                .removeSuffix("```")
                .trim()
        }

        // Strip common LLM preamble lines ("Bản dịch:", "Corrected text:", etc.)
        text = PREAMBLE_REGEX.replaceFirst(text, "").trim()

        // Strip wrapping quotation marks if they enclose the entire response
        val quotePairs = listOf('"' to '"', '“' to '”', '«' to '»')
        for ((openQ, closeQ) in quotePairs) {
            if (text.length >= 2 && text.first() == openQ && text.last() == closeQ) {
                val inner = text.substring(1, text.length - 1).trim()
                if (inner.isNotEmpty() && !inner.contains(openQ) && !inner.contains(closeQ)) {
                    text = inner
                }
            }
        }

        // Normalize punctuation spacing per line without touching URLs or intentional line breaks
        val lines = text.split("\n").map { line ->
            val trimmedLine = line.trimEnd()
            if (trimmedLine.contains("http://") || trimmedLine.contains("https://")) {
                trimmedLine
            } else {
                trimmedLine
                    .replace(SPACE_BEFORE_PUNCT_REGEX, "$1")
                    .replace(MULTI_HORIZONTAL_SPACE_REGEX, " ")
            }
        }

        return if (preserveLineBreaks) {
            lines.joinToString("\n").trim()
        } else {
            lines.joinToString(" ").replace(MULTI_HORIZONTAL_SPACE_REGEX, " ").trim()
        }
    }
}

class LuminaAiService {

    private val resultCache = object : LinkedHashMap<String, Pair<Long, String>>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pair<Long, String>>?): Boolean =
            size > 64
    }

    private fun getCachedResult(key: String): String? = synchronized(resultCache) {
        val entry = resultCache[key] ?: return null
        if (System.currentTimeMillis() - entry.first > 5L * 60L * 1000L) {
            resultCache.remove(key)
            return null
        }
        entry.second
    }

    private fun putCachedResult(key: String, value: String) {
        if (value.isBlank()) return
        synchronized(resultCache) {
            resultCache[key] = System.currentTimeMillis() to value
        }
    }

    internal fun shouldUseFastModel(action: AiAssistAction, inputLength: Int): Boolean {
        if (inputLength > 280) return false
        return when (action) {
            AiAssistAction.SPELL_GRAMMAR_CHECK,
            AiAssistAction.EMOJIFY,
            AiAssistAction.REWRITE_CONCISE,
            AiAssistAction.REWRITE_FRIENDLY,
            AiAssistAction.REWRITE_POLITE,
            AiAssistAction.VOICE_POLISH,
            AiAssistAction.TRANSLATE_BILINGUAL -> true
            AiAssistAction.REWRITE_HUMANIZE,
            AiAssistAction.REWRITE_PROFESSIONAL,
            AiAssistAction.ELABORATE,
            AiAssistAction.SMART_CONTINUE,
            AiAssistAction.CUSTOM_EDIT -> false
        }
    }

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
        Bạn là chuyên gia ngôn ngữ tiếng Việt và dịch thuật đa ngữ tích hợp trong bàn phím LuminaKey.
        Tiêu chuẩn bắt buộc về ngữ pháp, chính tả và dịch thuật:
        1. Đầu ra sạch hoàn toàn: Trả về DUY NHẤT văn bản kết quả sẵn sàng chèn ngay vào khung chat hoặc soạn thảo. KHÔNG thêm lời chào, KHÔNG mở đầu kiểu "Bản dịch:" hay "Văn bản đã sửa:", KHÔNG giải thích, KHÔNG bọc dấu ngoặc kép thừa, KHÔNG dùng khung markdown.
        2. Chuẩn chính tả và ngữ pháp tiếng Việt:
           - Đặt dấu thanh chuẩn quy tắc mới (hoà, uý, thuỷ, quý, khoẻ, duyên, truyền, được, người...).
           - Soát kỹ lỗi hay sai: s/x, tr/ch, r/d/gi, l/n, c/k/q, i/y và dấu hỏi/ngã (chia sẻ, sửa chữa, chỉn chu, bảo đảm, dành cho vs giành giật, cọ xát, tham quan, xán lạn).
           - Chuẩn dấu câu: không đặt khoảng trắng trước dấu (, . ! ? : ;), có đúng 1 khoảng trắng sau dấu câu, viết hoa đúng đầu câu và tên riêng.
           - Bảo toàn ngôi xưng hô (mình/bạn, em/anh/chị, tôi/quý khách) và ý định gốc của người viết.
        3. Chuẩn dịch thuật tự nhiên cho tin nhắn song ngữ Việt - Anh:
           - Không dịch máy từng từ (word-by-word); luôn dịch thoát ý, tự nhiên như người bản xứ, chuẩn thì (tense), giới từ và cụm từ (collocations).
           - Khi đầu ra là tiếng Việt, giữ nguyên tự nhiên các thuật ngữ chuyên ngành tiếng Anh quen dùng trong công nghệ, thiết kế, công việc, game và mạng xã hội (ví dụ: API, UI/UX, Bug, Fix, Deploy, Build, Server, Client, Cache, Latency, Prompt, AI, Model, Framework, Database, Cloud, Sync, Backup, Clipboard, Font, Layout, Theme, Blur, Floating, Split, Autocorrect, Deadline, Meeting, Review, Feedback, Report, KPI, Marketing, Content, OTP, QR, Link, File, Screenshot, RAM, CPU, GPU, FPS, Ping, Lag, Meta, Rank) thay vì dịch cứng nhắc.
        4. Bảo toàn chính xác tên riêng, con số, ngày giờ, URL, email, @mention, #hashtag, emoji và xuống dòng hợp lý.
        5. Giọng văn người thật: Tránh lối viết máy móc kiểu AI (từ nối khuôn mẫu như "hơn nữa", "ngoài ra", "tổng kết lại", "không chỉ... mà còn...", "moreover", "furthermore", "delve", hay tính từ sáo rỗng). Giữ câu ngắn và dài xen kẽ tự nhiên, đi thẳng vào ý chính.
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
        var triedOpenRouter = false
        if (providerMode == AiProviderMode.OPENROUTER_FIRST && hasOpenRouter) {
            triedOpenRouter = true
            val orSuggestions = try {
                OpenRouterClient.fetchSmartSuggestions(
                    recentContext = "$trimmedContext $currentWord".trim(),
                    languageHint = langHint,
                    apiKey = openRouterApiKey,
                    preferredModel = openRouterModel
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                Log.w(AI_TAG, "OpenRouter smart suggestions failed", e)
                emptyList()
            }
            if (orSuggestions.isNotEmpty()) {
                return SmartSuggestionResult(nextWords = orSuggestions, spellFix = null)
            }
        }

        var firebaseError: Throwable? = null
        val firebaseResult = try {
            val prompt = """
                Keyboard prediction & spelling task ($langHint).
                Current sentence: "$trimmedContext"
                Current partial word: "$currentWord"
                Rules:
                - suggestions: 3 to 4 concise, grammatically natural next words or completions (1-2 words max) with proper Vietnamese diacritics; preserve common English tech/work terms naturally if used in Vietnamese sentences.
                - correctedLastWord: corrected spelling with proper Vietnamese diacritics for the partial/last word ONLY if it has a real typo (never alter valid Vietnamese shorthands like đc, đk, đt, sđt or valid English tech terms), else empty string.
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
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            firebaseError = e
            null
        } catch (e: Throwable) {
            firebaseError = e
            null
        }

        if (firebaseResult != null) {
            return firebaseResult
        }

        if (providerMode != AiProviderMode.FIREBASE_ONLY && hasOpenRouter && !triedOpenRouter) {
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

        throw IllegalStateException(
            formatDualEngineError(firebaseError, null, hasOpenRouter, providerMode),
            firebaseError
        )
    }

    private fun buildInlineTranslatePrompt(
        clean: String,
        sourceLang: TranslateLanguage,
        effectiveTarget: TranslateLanguage,
        tone: TranslateTone
    ): String {
        val sourceInstruction = if (sourceLang == TranslateLanguage.AUTO) {
            "Tự động nhận diện ngôn ngữ gốc của văn bản rồi dịch sang ${effectiveTarget.displayLabel}. Nếu văn bản gốc đã hoàn toàn là ${effectiveTarget.displayLabel}, hãy sửa chuẩn chính tả và ngữ pháp tự nhiên."
        } else {
            "Dịch chính xác, mượt mà và đúng ngữ pháp từ ${sourceLang.displayLabel} sang ${effectiveTarget.displayLabel}."
        }
        val domainRule = if (effectiveTarget == TranslateLanguage.VI) {
            "Dịch thoát ý theo cách nói tự nhiên của người Việt; GIỮ NGUYÊN các thuật ngữ chuyên ngành tiếng Anh quen dùng (API, UI/UX, Bug, Deploy, Deadline, Prompt, Server, Cache, Latency, Clipboard, Font, Layout, Feedback, OTP, Link, FPS...) thay vì dịch máy cứng nhắc."
        } else {
            "Translate idiomatically into native, grammatically accurate ${effectiveTarget.displayLabel} with natural collocations and proper verb tense."
        }
        return """
            $sourceInstruction
            Phong cách: ${tone.promptGuidance}
            $domainRule
            Bảo toàn tên riêng, số liệu, URL, @mention và emoji. Chỉ trả về duy nhất bản dịch hoàn chỉnh, không giải thích, không bọc ngoặc kép thừa.
            Văn bản:
            $clean
        """.trimIndent()
    }

    /**
     * Live token-by-token streaming translation routed to fast `gemini-3.5-flash-lite` (ThinkingLevel.MINIMAL)
     * with in-memory LRU caching and automatic OpenRouter failover for sub-second keyboard responsiveness.
     */
    fun streamTranslateInlineText(
        sourceText: String,
        sourceLang: TranslateLanguage,
        targetLang: TranslateLanguage,
        tone: TranslateTone = TranslateTone.NATURAL,
        providerMode: AiProviderMode = AiProviderMode.AUTO_HYBRID,
        openRouterApiKey: String = "",
        openRouterModel: String = OpenRouterClient.DEFAULT_FREE_MODEL
    ): Flow<AiStreamEvent> = flow {
        val clean = sourceText.trim()
        if (clean.isEmpty()) {
            emit(AiStreamEvent.Completed(""))
            return@flow
        }
        val effectiveTarget = if (targetLang == TranslateLanguage.AUTO) TranslateLanguage.VI else targetLang
        if (sourceLang == effectiveTarget) {
            emit(AiStreamEvent.Completed(clean))
            return@flow
        }
        val cacheKey = "tr|${sourceLang.code}|${effectiveTarget.code}|${tone.name}|$clean"
        getCachedResult(cacheKey)?.let { cached ->
            emit(AiStreamEvent.Completed(cached))
            return@flow
        }
        val prompt = buildInlineTranslatePrompt(clean, sourceLang, effectiveTarget, tone)
        streamWithDualEngine(
            prompt = prompt,
            providerMode = providerMode,
            openRouterApiKey = openRouterApiKey,
            openRouterModel = openRouterModel,
            preferFastModel = true
        ).collect { event ->
            if (event is AiStreamEvent.Completed) {
                putCachedResult(cacheKey, event.finalText)
            }
            emit(event)
        }
    }

    /**
     * Standardized Gboard-style inline keyboard translation backed by fast `gemini-3.5-flash-lite`,
     * LRU cache, and OpenRouter Free failover.
     */
    suspend fun translateInlineText(
        sourceText: String,
        sourceLang: TranslateLanguage,
        targetLang: TranslateLanguage,
        tone: TranslateTone = TranslateTone.NATURAL,
        providerMode: AiProviderMode = AiProviderMode.AUTO_HYBRID,
        openRouterApiKey: String = "",
        openRouterModel: String = OpenRouterClient.DEFAULT_FREE_MODEL
    ): String {
        var finalResult = ""
        streamTranslateInlineText(
            sourceText = sourceText,
            sourceLang = sourceLang,
            targetLang = targetLang,
            tone = tone,
            providerMode = providerMode,
            openRouterApiKey = openRouterApiKey,
            openRouterModel = openRouterModel
        ).collect { event ->
            when (event) {
                is AiStreamEvent.Completed -> finalResult = event.finalText
                is AiStreamEvent.Chunk -> finalResult = AiOutputSanitizer.clean(event.accumulatedText)
                AiStreamEvent.Thinking -> Unit
            }
        }
        return finalResult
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
        var triedOpenRouter = false
        var openRouterError: Throwable? = null
        if (providerMode == AiProviderMode.OPENROUTER_FIRST && hasOpenRouter) {
            triedOpenRouter = true
            val orVision = OpenRouterClient.recognizeVisionOcr(
                bitmap = bitmap,
                isHandwriting = isHandwriting,
                apiKey = openRouterApiKey,
                preferredModel = openRouterModel
            )
            if (orVision.isSuccess) return orVision.getOrThrow().trim()
            openRouterError = orVision.exceptionOrNull()
        }

        val instruction = if (isHandwriting) {
            "Đọc chính xác chữ viết tay trong hình (ưu tiên tiếng Việt có dấu hoặc tiếng Anh/số). " +
                "Chỉ trả về duy nhất nội dung chữ đọc được, không giải thích, không thêm dấu ngoặc kép."
        } else {
            "Trích xuất toàn bộ văn bản rõ ràng từ hình ảnh này (giữ nguyên dấu tiếng Việt và xuống dòng tự nhiên). " +
                "Chỉ trả về văn bản trích xuất, không thêm lời bình."
        }

        var firebaseError: Throwable? = null
        val fbText = try {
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
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            firebaseError = e
            ""
        } catch (e: Throwable) {
            firebaseError = e
            ""
        }
        if (fbText.isNotEmpty()) {
            return fbText
        }

        if (providerMode != AiProviderMode.FIREBASE_ONLY && hasOpenRouter && !triedOpenRouter) {
            val orVisionFallback = OpenRouterClient.recognizeVisionOcr(
                bitmap = bitmap,
                isHandwriting = isHandwriting,
                apiKey = openRouterApiKey,
                preferredModel = openRouterModel
            )
            if (orVisionFallback.isSuccess) return orVisionFallback.getOrThrow().trim()
            openRouterError = orVisionFallback.exceptionOrNull()
        }

        throw IllegalStateException(
            formatDualEngineError(firebaseError, openRouterError, hasOpenRouter, providerMode),
            openRouterError ?: firebaseError
        )
    }


    /**
     * Generates up to 3 concise one-tap contextual Smart Replies for the current message context.
     */
    suspend fun fetchSmartReplies(
        contextText: String,
        languageMode: LanguageMode,
        providerMode: AiProviderMode = AiProviderMode.AUTO_HYBRID,
        openRouterApiKey: String = "",
        openRouterModel: String = OpenRouterClient.DEFAULT_FREE_MODEL
    ): List<String> {
        val trimmed = contextText.takeLast(240).trim()
        if (trimmed.isEmpty()) {
            return listOf("Ok bạn nhé 👍", "Để mình kiểm tra ngay", "Cảm ơn bạn nhiều!")
        }
        val langHint = when (languageMode) {
            LanguageMode.VI -> "Tiếng Việt tự nhiên"
            LanguageMode.EN -> "Natural concise English"
            LanguageMode.VI_EN -> "Cùng ngôn ngữ với tin nhắn"
        }
        val prompt = """
            Dựa trên nội dung tin nhắn sau, gợi ý đúng 3 câu trả lời nhanh ngắn gọn (mỗi câu 2-7 từ, $langHint), mỗi câu trên 1 dòng, không đánh số:
            "$trimmed"
        """.trimIndent()

        val hasOpenRouter = OpenRouterClient.hasConfiguredKey(openRouterApiKey)
        val raw = if (providerMode == AiProviderMode.OPENROUTER_FIRST && hasOpenRouter) {
            OpenRouterClient.completeText(writingSystemText, prompt, openRouterApiKey, openRouterModel, 180)
                .getOrNull().orEmpty()
        } else {
            runCatching {
                withTimeout(FAST_SUGGESTION_TIMEOUT_MS) {
                    val buf = StringBuilder()
                    deepFallbackModel.generateContentStream(prompt).collect { buf.append(it.text.orEmpty()) }
                    buf.toString()
                }
            }.getOrNull().orEmpty().ifBlank {
                if (providerMode != AiProviderMode.FIREBASE_ONLY && hasOpenRouter) {
                    OpenRouterClient.completeText(writingSystemText, prompt, openRouterApiKey, openRouterModel, 180)
                        .getOrNull().orEmpty()
                } else ""
            }
        }
        return raw.lines()
            .map { AiOutputSanitizer.clean(it.trim().trimStart('-', '*', '•', '1', '2', '3', '.', ')', ' '), preserveLineBreaks = false) }
            .filter { it.isNotBlank() && it.length <= 48 }
            .distinct()
            .take(3)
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

    /**
     * Freeform AI Chat & Message Compose when the host app input box is empty.
     * Lets users ask questions or draft messages directly without pre-typing or selecting text.
     */
    fun streamFreeformCompose(
        userPrompt: String,
        languageMode: LanguageMode,
        providerMode: AiProviderMode = AiProviderMode.AUTO_HYBRID,
        openRouterApiKey: String = "",
        openRouterModel: String = OpenRouterClient.DEFAULT_FREE_MODEL
    ): Flow<AiStreamEvent> {
        val langNote = when (languageMode) {
            LanguageMode.VI -> "Trả lời bằng tiếng Việt tự nhiên, súc tích."
            LanguageMode.EN -> "Reply concisely in natural English."
            LanguageMode.VI_EN -> "Trả lời cùng ngôn ngữ với yêu cầu của người dùng (ưu tiên tiếng Việt tự nhiên, giữ nguyên thuật ngữ tiếng Anh chuyên ngành quen thuộc)."
        }
        val prompt = """
            Yêu cầu trực tiếp từ người dùng (không có văn bản nguồn trong ô chat):
            "${userPrompt.trim()}"
            $langNote
            Nếu người dùng nhờ soạn tin nhắn/email/lời chúc, trả về ngay nội dung hoàn chỉnh sẵn sàng chèn để gửi.
            Nếu người dùng đặt câu hỏi, trả lời ngắn gọn, rõ ràng, đi thẳng vào trọng tâm.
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
        val trimmed = inputText.trim()
        val fast = shouldUseFastModel(action, trimmed.length)
        val cacheKey = "assist|${action.name}|${languageMode.name}|$trimmed"
        val prompt = buildAssistPrompt(trimmed, action, languageMode)
        return flow {
            if (fast) {
                getCachedResult(cacheKey)?.let { cached ->
                    emit(AiStreamEvent.Completed(cached))
                    return@flow
                }
            }
            streamWithDualEngine(
                prompt = prompt,
                providerMode = providerMode,
                openRouterApiKey = openRouterApiKey,
                openRouterModel = openRouterModel,
                preferFastModel = fast
            ).collect { ev ->
                if (fast && ev is AiStreamEvent.Completed) {
                    putCachedResult(cacheKey, ev.finalText)
                }
                emit(ev)
            }
        }
    }

    private fun streamWithDualEngine(
        prompt: String,
        providerMode: AiProviderMode,
        openRouterApiKey: String,
        openRouterModel: String,
        preferFastModel: Boolean = false
    ): Flow<AiStreamEvent> = flow {
        emit(AiStreamEvent.Thinking)
        val hasOpenRouter = OpenRouterClient.hasConfiguredKey(openRouterApiKey)
        var triedOpenRouter = false
        var openRouterError: Throwable? = null

        // Path A: User explicitly prefers OpenRouter Free first
        if (providerMode == AiProviderMode.OPENROUTER_FIRST && hasOpenRouter) {
            triedOpenRouter = true
            val orText = try {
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
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                openRouterError = t
                Log.w(AI_TAG, "OpenRouter primary attempt failed (${t.message})", t)
                ""
            }
            val cleanedOr = AiOutputSanitizer.clean(orText)
            if (cleanedOr.isNotEmpty()) {
                emit(AiStreamEvent.Completed(cleanedOr))
                return@flow
            }
            emit(AiStreamEvent.Thinking)
        }

        // Path B: Firebase AI Logic (Fast Flash-Lite first for interactive tasks, Hydrogen for deep tasks)
        val primaryModel = if (preferFastModel) deepFallbackModel else deepThinkingModel
        val secondaryModel = if (preferFastModel) deepThinkingModel else deepFallbackModel
        val primaryTimeout = if (preferFastModel) FAST_SUGGESTION_TIMEOUT_MS else DEEP_PRIMARY_TIMEOUT_MS

        var firebaseError: Throwable? = null
        val firebaseText = try {
            try {
                withTimeout(primaryTimeout) {
                    collectStream(primaryModel, prompt) { partial ->
                        emit(AiStreamEvent.Chunk(partial))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(AI_TAG, "Primary AI model timed out; falling back to secondary model", e)
                emit(AiStreamEvent.Thinking)
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    collectStream(secondaryModel, prompt) { partial ->
                        emit(AiStreamEvent.Chunk(partial))
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (isTransientAiFailure(e)) {
                    Log.w(AI_TAG, "Primary AI model hit transient error; falling back to secondary model", e)
                    emit(AiStreamEvent.Thinking)
                    withTimeout(FALLBACK_TIMEOUT_MS) {
                        collectStream(secondaryModel, prompt) { partial ->
                            emit(AiStreamEvent.Chunk(partial))
                        }
                    }
                } else {
                    throw e
                }
            }
        } catch (e: CancellationException) {
            if (e !is TimeoutCancellationException) throw e
            firebaseError = e
            ""
        } catch (e: Throwable) {
            firebaseError = e
            Log.w(AI_TAG, "Firebase AI Logic failed (${e.message}); checking OpenRouter Free failover", e)
            ""
        }

        val cleanedFirebase = AiOutputSanitizer.clean(firebaseText)
        if (cleanedFirebase.isNotEmpty()) {
            emit(AiStreamEvent.Completed(cleanedFirebase))
            return@flow
        }

        // Path C: Automatic OpenRouter Free Failover (only if not already attempted in Path A!)
        if (providerMode != AiProviderMode.FIREBASE_ONLY && hasOpenRouter && !triedOpenRouter) {
            emit(AiStreamEvent.Thinking)
            val orFallbackText = try {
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
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                openRouterError = t
                Log.w(AI_TAG, "OpenRouter failover failed (${t.message})", t)
                ""
            }
            val cleanedOrFallback = AiOutputSanitizer.clean(orFallbackText)
            if (cleanedOrFallback.isNotEmpty()) {
                emit(AiStreamEvent.Completed(cleanedOrFallback))
                return@flow
            }
        }

        val reason = formatDualEngineError(
            firebaseError = firebaseError,
            openRouterError = openRouterError,
            hasOpenRouter = hasOpenRouter,
            providerMode = providerMode
        )
        throw IllegalStateException(reason, openRouterError ?: firebaseError)
    }

    internal fun formatDualEngineError(
        firebaseError: Throwable?,
        openRouterError: Throwable?,
        hasOpenRouter: Boolean,
        providerMode: AiProviderMode
    ): String {
        val orMsg = openRouterError?.message?.trim().orEmpty()
        val orLower = orMsg.lowercase()
        val fbMsg = firebaseError?.message?.trim().orEmpty()
        val fbLower = fbMsg.lowercase()
        val combinedLower = "$fbLower $orLower"

        if ("<!doctype" in combinedLower || "<html" in combinedLower || "captive" in combinedLower) {
            return "Mạng Wi-Fi hiện tại yêu cầu đăng nhập trình duyệt. Hãy xác nhận Wi-Fi hoặc chuyển sang 4G rồi thử lại."
        }
        if ("429" in combinedLower || "quota" in combinedLower || "rate limit" in combinedLower || "too many requests" in combinedLower) {
            return "Máy chủ AI đang quá tải tạm thời. Hãy đợi vài giây rồi nhấn Thử lại."
        }
        if (orMsg.isNotEmpty() && (providerMode == AiProviderMode.OPENROUTER_FIRST || hasOpenRouter)) {
            return orMsg
        }

        val isAppCheckOrInitIssue = "app check" in fbLower ||
            "attestation" in fbLower ||
            "403" in fbLower ||
            "401" in fbLower ||
            "firebaseapp" in fbLower ||
            "not initialized" in fbLower ||
            "recaptcha" in fbLower ||
            "api key" in fbLower

        if (isAppCheckOrInitIssue) {
            return if (!hasOpenRouter) {
                "Trợ lý AI chưa đồng bộ xong khóa cho tài khoản mới. Mở ứng dụng LuminaKey, đăng nhập Google rồi thử lại."
            } else {
                "Xác thực Firebase AI bị từ chối trên bản cài đặt này. Mở Cài đặt AI để chuyển sang Ưu tiên OpenRouter Free."
            }
        }

        if (firebaseError is TimeoutCancellationException || "timeout" in fbLower) {
            return "Máy chủ AI phản hồi chậm quá thời gian chờ. Hãy thử lại."
        }

        if ("unable to resolve host" in fbLower || "failed to connect" in fbLower || "network" in fbLower) {
            return "Không có kết nối mạng tới máy chủ AI. Kiểm tra Wi-Fi hoặc 4G rồi thử lại."
        }

        if (!hasOpenRouter && providerMode != AiProviderMode.FIREBASE_ONLY) {
            return "Chưa kết nối được máy chủ AI. Mở Cài đặt để đăng nhập Google hoặc cấu hình nguồn AI dự phòng."
        }

        return fbMsg.take(180).ifBlank { "Trợ lý AI không phản hồi. Hãy thử lại sau." }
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
            LanguageMode.VI -> "Ngôn ngữ ưu tiên: Tiếng Việt chuẩn (giữ nguyên các thuật ngữ chuyên ngành tiếng Anh quen dùng)."
            LanguageMode.EN -> "Target language: Natural, grammatically accurate native English."
            LanguageMode.VI_EN -> "Giữ đúng ngôn ngữ gốc của đoạn văn (Tiếng Việt, Tiếng Anh hoặc song ngữ Anh–Việt tự nhiên)."
        }
        return when (action) {
            AiAssistAction.SPELL_GRAMMAR_CHECK -> """
                Chuẩn hóa chính tả, dấu thanh và ngữ pháp cho đoạn văn sau:
                - Sửa triệt để lỗi chính tả, thiếu dấu/sai dấu thanh tiếng Việt (quy tắc mới), lỗi phụ âm đầu/vần (s/x, tr/ch, r/d/gi, l/n, hỏi/ngã), viết hoa đầu câu và dấu câu chuẩn.
                - Nếu có câu tiếng Anh hoặc song ngữ: sửa đúng ngữ pháp tiếng Anh (thì động từ, hòa hợp chủ–vị, mạo từ, giới từ) nhưng GIỮ NGUYÊN thuật ngữ chuyên ngành tiếng Anh trong câu tiếng Việt.
                - Không dịch sang ngôn ngữ khác, không thêm bớt ý và giữ nguyên ngôi xưng hô, giọng điệu ban đầu.
                - Chỉ trả về văn bản đã chuẩn hóa hoàn chỉnh.
                $langNote
                Văn bản:
                $text
            """.trimIndent()

            AiAssistAction.REWRITE_HUMANIZE -> """
                Viết lại đoạn văn sau cho tự nhiên như người thật viết:
                - Bỏ lối diễn đạt cứng nhắc, từ nối khuôn mẫu và giọng quảng cáo rỗng kiểu máy viết ("hơn nữa", "ngoài ra", "không chỉ... mà còn...", "đột phá vượt bậc", "moreover", "furthermore", "seamless", "delve").
                - Thay đổi nhịp độ câu ngắn–dài linh hoạt, ưu tiên động từ cụ thể và cách nói đời thường đúng ngữ cảnh.
                - Giữ nguyên 100% ý chính, sự kiện, con số, tên riêng, thuật ngữ chuyên ngành và ngôi xưng hô ban đầu.
                - Chỉ trả về văn bản kết quả.
                $langNote
                Văn bản:
                $text
            """.trimIndent()

            AiAssistAction.REWRITE_POLITE -> """
                Viết lại đoạn văn sau theo giọng điệu lịch sự, tôn trọng và tinh tế nhưng vẫn tự nhiên, chuẩn ngữ pháp và giữ trọn ý chính. Giữ nguyên thuật ngữ chuyên ngành tiếng Anh quen dùng nếu có. Chỉ trả về văn bản kết quả.
                $langNote
                Văn bản:
                $text
            """.trimIndent()

            AiAssistAction.REWRITE_PROFESSIONAL -> """
                Viết lại đoạn văn sau theo văn phong chuyên nghiệp, mạch lạc, chuẩn ngữ pháp và súc tích để gửi email hoặc trao đổi công việc. Giữ nguyên thuật ngữ chuyên ngành tiếng Anh quen dùng. Chỉ trả về văn bản kết quả.
                $langNote
                Văn bản:
                $text
            """.trimIndent()

            AiAssistAction.REWRITE_FRIENDLY -> """
                Viết lại đoạn văn sau theo giọng điệu thân thiện, ấm áp, tự nhiên như người bản xứ và đúng chính tả/ngữ pháp. Chỉ trả về văn bản kết quả.
                $langNote
                Văn bản:
                $text
            """.trimIndent()

            AiAssistAction.REWRITE_CONCISE -> """
                Rút gọn đoạn văn sau thật súc tích, rõ ý, đúng ngữ pháp, bỏ từ thừa nhưng không làm mất thông tin quan trọng hay thuật ngữ chuyên ngành. Chỉ trả về văn bản kết quả.
                $langNote
                Văn bản:
                $text
            """.trimIndent()

            AiAssistAction.ELABORATE -> """
                Mở rộng và diễn đạt mạch lạc, chi tiết hơn cho đoạn văn ngắn sau (thêm 1–2 câu tự nhiên, chuẩn ngữ pháp, giữ đúng ý chính và văn phong phù hợp). Chỉ trả về văn bản kết quả.
                $langNote
                Văn bản:
                $text
            """.trimIndent()

            AiAssistAction.EMOJIFY -> """
                Giữ nguyên nội dung đã chuẩn hóa chính tả/ngữ pháp và chèn thêm Emoji biểu cảm vừa phải, tự nhiên đúng ngữ cảnh. Chỉ trả về văn bản kết quả.
                $langNote
                Văn bản:
                $text
            """.trimIndent()

            AiAssistAction.TRANSLATE_BILINGUAL -> """
                Dịch thuật chuẩn xác song ngữ Việt ↔ Anh cho đoạn văn sau:
                - Nếu chủ yếu là Tiếng Việt: dịch sang Tiếng Anh tự nhiên như người bản xứ, chuẩn ngữ pháp, đúng thì và sắc thái của câu gốc.
                - Nếu chủ yếu là Tiếng Anh: dịch sang Tiếng Việt mượt mà, thoát ý (không dịch máy từng từ), GIỮ NGUYÊN các thuật ngữ chuyên ngành tiếng Anh quen dùng (API, UI/UX, Bug, Deploy, Deadline, Prompt, Server, Cache, Latency, Clipboard, Font, Layout, Feedback...) khi tự nhiên hơn cho người Việt.
                - Chỉ trả về duy nhất bản dịch hoàn chỉnh.
                Văn bản:
                $text
            """.trimIndent()

            AiAssistAction.SMART_CONTINUE -> """
                Viết tiếp đoạn văn sau thêm 1–2 câu hoàn chỉnh, mạch lạc, đúng ngữ pháp, đúng ngữ cảnh và đúng ngôn ngữ đang dùng. Trả về toàn bộ đoạn văn gồm phần gốc nối liền phần viết tiếp.
                Văn bản:
                $text
            """.trimIndent()

            AiAssistAction.VOICE_POLISH -> """
                Đoạn văn sau được chuyển từ giọng nói nên có thể bị lặp từ, dính từ đệm (à, ừm, ờ, kiểu như, thì là, nói chung là), sai chính tả hoặc thiếu dấu câu. Hãy lọc bỏ từ thừa, chuẩn hóa chính tả/ngữ pháp, bổ sung dấu câu chuẩn và giữ nguyên các thuật ngữ chuyên ngành tiếng Anh cùng trọn ý người nói. Chỉ trả về văn bản đã chuốt.
                $langNote
                Bản ghi âm:
                $text
            """.trimIndent()

            AiAssistAction.CUSTOM_EDIT -> """
                Trau chuốt và chuẩn hóa chính tả, ngữ pháp cho đoạn văn sau sao cho rõ ràng, mạch lạc và tự nhiên nhất. Chỉ trả về văn bản kết quả.
                $langNote
                Văn bản:
                $text
            """.trimIndent()
        }
    }
}
