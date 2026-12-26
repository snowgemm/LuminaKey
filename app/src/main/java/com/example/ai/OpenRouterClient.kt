package com.example.ai

import android.graphics.Bitmap
import android.util.Base64
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight zero-dependency OpenRouter Free API client with automatic
 * free-model failover (openrouter/free + curated free instruct/vision models).
 *
 * Uses either a user-entered local device key (Settings) or BuildConfig.OPENROUTER_API_KEY
 * configured via AI Studio Secrets (.env.example).
 */
object OpenRouterClient {

    private const val ENDPOINT = "https://openrouter.ai/api/v1/chat/completions"
    private const val REFERER = "https://github.com/snowgemm/LuminaKey"
    private const val APP_TITLE = "LuminaKey Keyboard"
    private const val PLACEHOLDER_KEY = "OPENROUTER_API_KEY_DEFAULT_VALUE"

    const val DEFAULT_FREE_MODEL = "openrouter/free"

    val FREE_MODEL_PRESETS: List<Pair<String, String>> = listOf(
        "openrouter/free" to "Tự chọn",
        "google/gemma-3-27b-it:free" to "Gemma 3",
        "meta-llama/llama-3.3-70b-instruct:free" to "Llama 3.3",
        "qwen/qwen3-next-80b-a3b-instruct:free" to "Qwen 3"
    )

    private val TEXT_FAILOVER_CHAIN = listOf(
        "openrouter/free",
        "meta-llama/llama-3.3-70b-instruct:free",
        "google/gemma-3-27b-it:free",
        "mistralai/mistral-small-3.1-24b-instruct:free",
        "qwen/qwen3-next-80b-a3b-instruct:free"
    )

    private val VISION_FAILOVER_CHAIN = listOf(
        "google/gemma-3-27b-it:free",
        "openrouter/free"
    )

    /**
     * Resolves the shared OpenRouter Free API key synced at runtime from Firebase Firestore
     * (`/appConfig/openrouter`). Zero API keys are hardcoded or baked into the APK.
     */
    fun resolveApiKey(syncedFirebaseKey: String = ""): String {
        val cleaned = sanitizeApiKey(syncedFirebaseKey)
        if (cleaned.isNotEmpty() && cleaned != PLACEHOLDER_KEY) return cleaned
        return ""
    }

    internal fun sanitizeApiKey(raw: String): String {
        var cleaned = raw.trim()
        if (cleaned.startsWith("Bearer ", ignoreCase = true)) {
            cleaned = cleaned.substring(7).trim()
        }
        // Strip accidental line breaks/spaces introduced when copying from mobile browsers
        return cleaned.replace(Regex("\\s+"), "")
    }

    fun hasConfiguredKey(localOverrideKey: String): Boolean {
        return resolveApiKey(localOverrideKey).isNotEmpty()
    }

    fun buildCandidateModelOrder(preferredModel: String, forVision: Boolean = false): List<String> {
        val base = if (forVision) VISION_FAILOVER_CHAIN else TEXT_FAILOVER_CHAIN
        val cleanPref = preferredModel.trim()
        return buildList {
            if (cleanPref.isNotEmpty() && (!forVision || cleanPref.contains("gemma", ignoreCase = true) || cleanPref == DEFAULT_FREE_MODEL)) {
                add(cleanPref)
            }
            base.forEach { if (it !in this) add(it) }
        }
    }

    /**
     * Gemma 3 models on OpenRouter (Google AI Studio backend) reject `"role": "system"` with
     * HTTP 400 (`Developer instruction is not enabled`), and `openrouter/free` can dynamically
     * route to Gemma 3 or models without system-role support. Merging instructions into the
     * user prompt keeps requests 100% compatible across all free providers.
     */
    internal fun shouldMergeSystemIntoUser(model: String): Boolean {
        val normalized = model.trim().lowercase()
        return normalized == DEFAULT_FREE_MODEL ||
            normalized.contains("gemma") ||
            normalized.contains("o1-")
    }

    internal fun buildTextMessages(
        model: String,
        systemPrompt: String,
        userPrompt: String,
        forceMergeSystem: Boolean = false
    ): JSONArray {
        val arr = JSONArray()
        val sys = systemPrompt.trim()
        val usr = userPrompt.trim()
        if (sys.isNotEmpty() && (forceMergeSystem || shouldMergeSystemIntoUser(model))) {
            arr.put(
                JSONObject()
                    .put("role", "user")
                    .put("content", "$sys\n\n$usr")
            )
        } else {
            if (sys.isNotEmpty()) {
                arr.put(JSONObject().put("role", "system").put("content", sys))
            }
            arr.put(JSONObject().put("role", "user").put("content", usr))
        }
        return arr
    }

    fun streamChatCompletion(
        systemPrompt: String,
        userPrompt: String,
        apiKey: String,
        preferredModel: String = DEFAULT_FREE_MODEL,
        maxTokens: Int = 1536
    ): Flow<String> = flow {
        val resolvedKey = resolveApiKey(apiKey)
        if (resolvedKey.isEmpty()) {
            throw IllegalStateException("Chưa có khóa OpenRouter Free trên Firebase (/appConfig/openrouter).")
        }

        val models = buildCandidateModelOrder(preferredModel, forVision = false)
        var lastError: Throwable? = null

        for (model in models) {
            var emittedAny = false
            try {
                val payload = JSONObject().apply {
                    put("model", model)
                    put("stream", true)
                    put("max_tokens", maxTokens)
                    put("temperature", 0.30)
                    put("messages", buildTextMessages(model, systemPrompt, userPrompt))
                }

                val conn = openConnection(resolvedKey, connectTimeoutMs = 12_000, readTimeoutMs = 35_000)
                try {
                    OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                        writer.write(payload.toString())
                        writer.flush()
                    }
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        val errBody = readErrorBody(conn)
                        val ex = OpenRouterHttpException(
                            code = code,
                            message = formatHttpError(code, errBody, model)
                        )
                        if (shouldRetryWithNextModel(code)) {
                            lastError = ex
                            continue
                        }
                        throw ex
                    }

                    var sseError: OpenRouterHttpException? = null
                    BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                        var line: String? = reader.readLine()
                        while (line != null) {
                            val streamErr = parseSseErrorLine(line)
                            if (streamErr != null) {
                                sseError = OpenRouterHttpException(
                                    code = streamErr.first,
                                    message = formatHttpError(streamErr.first, streamErr.second, model)
                                )
                                break
                            }
                            val delta = parseSseDeltaLine(line)
                            if (delta != null) {
                                emittedAny = true
                                emit(delta)
                            }
                            line = reader.readLine()
                        }
                    }
                    if (emittedAny) return@flow

                    val streamFailure = sseError
                    if (streamFailure != null) {
                        lastError = streamFailure
                        if (!shouldRetryWithNextModel(streamFailure.code)) {
                            throw streamFailure
                        }
                        continue
                    }

                    // Model returned 200 SSE with 0 content tokens (e.g., reasoning-only or upstream drop)
                    lastError = IllegalStateException("Mô hình miễn phí ($model) không trả về nội dung.")
                } finally {
                    conn.disconnect()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                lastError = t
                if (emittedAny) throw t
                if (t is OpenRouterHttpException && !shouldRetryWithNextModel(t.code)) {
                    throw t
                }
            }
        }

        // Last-resort non-streaming fallback if SSE failed/returned empty across models
        val nonStreamRes = completeText(
            systemPrompt = systemPrompt,
            userPrompt = userPrompt,
            apiKey = resolvedKey,
            preferredModel = preferredModel,
            maxTokens = maxTokens
        )
        if (nonStreamRes.isSuccess) {
            val text = nonStreamRes.getOrThrow().trim()
            if (text.isNotEmpty()) {
                emit(text)
                return@flow
            }
        }

        throw normalizeThrowable(lastError ?: nonStreamRes.exceptionOrNull())
    }.flowOn(Dispatchers.IO)

    suspend fun completeText(
        systemPrompt: String,
        userPrompt: String,
        apiKey: String,
        preferredModel: String = DEFAULT_FREE_MODEL,
        maxTokens: Int = 1536
    ): Result<String> = withContext(Dispatchers.IO) {
        val resolvedKey = resolveApiKey(apiKey)
        if (resolvedKey.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Chưa có khóa OpenRouter Free trên Firebase (/appConfig/openrouter)."))
        }

        val models = buildCandidateModelOrder(preferredModel, forVision = false)
        var lastError: Throwable? = null

        for (model in models) {
            try {
                val payload = JSONObject().apply {
                    put("model", model)
                    put("stream", false)
                    put("max_tokens", maxTokens)
                    put("temperature", 0.22)
                    put("messages", buildTextMessages(model, systemPrompt, userPrompt))
                }
                val result = executeJsonRequest(resolvedKey, payload, model)
                if (result.isSuccess) return@withContext result
                val err = result.exceptionOrNull()
                lastError = err
                if (err is OpenRouterHttpException && !shouldRetryWithNextModel(err.code)) {
                    return@withContext Result.failure(err)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                lastError = t
            }
        }
        Result.failure(normalizeThrowable(lastError))
    }

    suspend fun fetchSmartSuggestions(
        recentContext: String,
        languageHint: String,
        apiKey: String,
        preferredModel: String = DEFAULT_FREE_MODEL
    ): List<String> {
        val systemPrompt = """
            You are a lightning-fast Vietnamese & bilingual predictive keyboard assistant.
            Return ONLY a JSON object with a single key "suggestions" containing an array of 3 concise, grammatically natural next-word or short phrase continuations (1 to 3 words each) matching the user's language ($languageHint).
            Use proper Vietnamese diacritics (modern tone placement) and preserve common English technical/work terms naturally. No markdown fences, no commentary.
        """.trimIndent()
        val res = completeText(
            systemPrompt = systemPrompt,
            userPrompt = "Context: \"$recentContext\"",
            apiKey = apiKey,
            preferredModel = preferredModel,
            maxTokens = 384
        )
        return res.getOrNull()?.let { parseSuggestionsFromJson(it) } ?: emptyList()
    }

    suspend fun recognizeVisionOcr(
        bitmap: Bitmap,
        isHandwriting: Boolean,
        apiKey: String,
        preferredModel: String = DEFAULT_FREE_MODEL
    ): Result<String> = withContext(Dispatchers.IO) {
        val resolvedKey = resolveApiKey(apiKey)
        if (resolvedKey.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Chưa có khóa OpenRouter Free trên Firebase (/appConfig/openrouter)."))
        }

        val jpegBytes = ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            out.toByteArray()
        }
        val base64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
        val prompt = if (isHandwriting) {
            "Recognize the handwritten Vietnamese or English text in this image. Return ONLY the exact plain text with proper Vietnamese diacritics, no explanations."
        } else {
            "Extract all readable text (Vietnamese and English) from this image accurately. Return ONLY the extracted plain text without commentary or markdown."
        }

        val models = buildCandidateModelOrder(preferredModel, forVision = true)
        var lastError: Throwable? = null

        for (model in models) {
            try {
                val contentArray = JSONArray().apply {
                    put(JSONObject().put("type", "text").put("text", prompt))
                    put(
                        JSONObject()
                            .put("type", "image_url")
                            .put(
                                "image_url",
                                JSONObject().put("url", "data:image/jpeg;base64,$base64")
                            )
                    )
                }
                val payload = JSONObject().apply {
                    put("model", model)
                    put("stream", false)
                    put("max_tokens", 1024)
                    put(
                        "messages",
                        JSONArray().put(
                            JSONObject()
                                .put("role", "user")
                                .put("content", contentArray)
                        )
                    )
                }
                val result = executeJsonRequest(resolvedKey, payload, model)
                if (result.isSuccess) return@withContext result
                val err = result.exceptionOrNull()
                lastError = err
                if (err is OpenRouterHttpException && !shouldRetryWithNextModel(err.code)) {
                    return@withContext Result.failure(err)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                lastError = t
            }
        }
        Result.failure(normalizeThrowable(lastError))
    }

    suspend fun testConnection(
        apiKey: String,
        preferredModel: String = DEFAULT_FREE_MODEL
    ): Result<String> {
        val result = completeText(
            systemPrompt = "Reply with exactly: OK",
            userPrompt = "Ping",
            apiKey = apiKey,
            preferredModel = preferredModel,
            maxTokens = 256
        )
        return result.map { text ->
            val preview = text.trim().take(40).ifEmpty { "OK" }
            "Kết nối thành công ($preferredModel): $preview"
        }
    }

    /**
     * Pure parser for OpenRouter/OpenAI SSE stream lines (`data: {...}`).
     * Exposed as internal for unit testing.
     */
    internal fun parseSseDeltaLine(line: String): String? {
        val trimmed = line.trim()
        if (!trimmed.startsWith("data:")) return null
        val data = trimmed.removePrefix("data:").trim()
        if (data.isEmpty() || data == "[DONE]") return null
        return runCatching {
            val root = JSONObject(data)
            val choices = root.optJSONArray("choices") ?: return null
            if (choices.length() == 0) return null
            val first = choices.optJSONObject(0) ?: return null
            val delta = first.optJSONObject("delta")
            val content = delta?.optString("content", "")?.ifEmpty { null }
                ?: first.optJSONObject("message")?.optString("content", "")?.ifEmpty { null }
            content
        }.getOrNull()
    }

    /**
     * Detects error payloads embedded inside HTTP 200 SSE streams (`data: {"error": {...}}`)
     * or raw JSON error lines returned by OpenRouter upstream providers.
     */
    internal fun parseSseErrorLine(line: String): Pair<Int, String>? {
        val trimmed = line.trim()
        val jsonPayload = when {
            trimmed.startsWith("data:") -> trimmed.removePrefix("data:").trim()
            trimmed.startsWith("{") -> trimmed
            else -> return null
        }
        if (jsonPayload.isEmpty() || jsonPayload == "[DONE]") return null
        return runCatching {
            val root = JSONObject(jsonPayload)
            val errObj = root.optJSONObject("error") ?: return null
            val code = errObj.optInt("code", 502)
            val msg = errObj.optString("message", "").ifBlank { "Upstream provider error" }
            code to msg
        }.getOrNull()
    }

    /**
     * Pure parser for structured JSON suggestions returned by OpenRouter models,
     * tolerating optional ```json markdown fences.
     */
    internal fun parseSuggestionsFromJson(raw: String): List<String> {
        val cleaned = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val jsonCandidate = cleaned.indexOf('{').let { start ->
            val end = cleaned.lastIndexOf('}')
            if (start >= 0 && end > start) cleaned.substring(start, end + 1) else cleaned
        }
        return runCatching {
            val obj = JSONObject(jsonCandidate)
            val arr = obj.optJSONArray("suggestions") ?: return emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val item = arr.optString(i).trim()
                    if (item.isNotEmpty() && item.length <= 36) add(item)
                }
            }.distinct().take(3)
        }.getOrElse {
            cleaned.lines()
                .map { it.trim().trimStart('-', '*', '•', '1', '2', '3', '.', ' ') }
                .filter { it.isNotEmpty() && it.length <= 30 && !it.startsWith("{") }
                .distinct()
                .take(3)
        }
    }

    private fun executeJsonRequest(
        apiKey: String,
        payload: JSONObject,
        model: String
    ): Result<String> {
        val conn = openConnection(apiKey, connectTimeoutMs = 12_000, readTimeoutMs = 30_000)
        return try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                val errBody = readErrorBody(conn)
                return Result.failure(OpenRouterHttpException(code, formatHttpError(code, errBody, model)))
            }
            val body = readBoundedText(conn.inputStream, MAX_RESPONSE_BYTES)
            val embeddedErr = extractBodyError(body)
            if (embeddedErr != null) {
                return Result.failure(
                    OpenRouterHttpException(
                        code = embeddedErr.first,
                        message = formatHttpError(embeddedErr.first, embeddedErr.second, model)
                    )
                )
            }
            val content = extractNonStreamingContent(body)
            if (content.isBlank()) {
                Result.failure(IllegalStateException("OpenRouter trả về nội dung rỗng ($model)."))
            } else {
                Result.success(content)
            }
        } finally {
            conn.disconnect()
        }
    }

    internal fun extractBodyError(responseBody: String): Pair<Int, String>? {
        return runCatching {
            val root = JSONObject(responseBody)
            val err = root.optJSONObject("error") ?: return null
            val code = err.optInt("code", 502)
            val message = err.optString("message", "").ifBlank { "Lỗi máy chủ OpenRouter" }
            code to message
        }.getOrNull()
    }

    internal fun extractNonStreamingContent(responseBody: String): String {
        return runCatching {
            val root = JSONObject(responseBody)
            val choices = root.optJSONArray("choices") ?: return ""
            if (choices.length() == 0) return ""
            val message = choices.optJSONObject(0)?.optJSONObject("message") ?: return ""
            message.optString("content", "").trim()
        }.getOrDefault("")
    }

    internal fun formatHttpError(httpCode: Int, rawBody: String, model: String): String {
        val extracted = runCatching {
            val obj = JSONObject(rawBody)
            obj.optJSONObject("error")?.optString("message", "")?.ifBlank { null }
        }.getOrNull() ?: rawBody.take(140)

        return when (httpCode) {
            401 -> "Khóa kết nối OpenRouter Free dùng chung tạm thời bị từ chối (HTTP 401). Vui lòng thử lại sau."
            402 -> "Tài khoản OpenRouter đã hết hạn mức miễn phí (HTTP 402). Hãy thử lại sau hoặc đổi sang openrouter/free."
            403 -> "OpenRouter từ chối quyền truy cập (HTTP 403): $extracted"
            429 -> "Mô hình miễn phí trên OpenRouter đang quá tải lượt gọi (HTTP 429). Vui lòng thử lại sau vài giây."
            404 -> "Mô hình $model hiện không khả dụng trên OpenRouter (HTTP 404)."
            in 500..599 -> "Máy chủ OpenRouter ($model) tạm bận (HTTP $httpCode). Vui lòng thử lại."
            else -> "OpenRouter HTTP $httpCode ($model): $extracted"
        }
    }

    private fun normalizeThrowable(t: Throwable?): Throwable {
        return when (t) {
            null -> IllegalStateException("OpenRouter Free không phản hồi. Hãy thử lại.")
            is UnknownHostException, is ConnectException -> IllegalStateException(
                "Không thể kết nối đến openrouter.ai. Kiểm tra Wi-Fi/4G hoặc VPN rồi thử lại.",
                t
            )
            is SocketTimeoutException -> IllegalStateException(
                "OpenRouter phản hồi quá lâu (hết thời gian chờ). Vui lòng thử lại.",
                t
            )
            else -> t
        }
    }

    private fun openConnection(
        apiKey: String,
        connectTimeoutMs: Int,
        readTimeoutMs: Int
    ): HttpURLConnection {
        val conn = (URL(ENDPOINT).openConnection() as HttpURLConnection)
        conn.requestMethod = "POST"
        conn.connectTimeout = connectTimeoutMs
        conn.readTimeout = readTimeoutMs
        conn.doOutput = true
        conn.setRequestProperty("Authorization", "Bearer $apiKey")
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        conn.setRequestProperty("HTTP-Referer", REFERER)
        conn.setRequestProperty("X-Title", APP_TITLE)
        return conn
    }

    private const val MAX_RESPONSE_BYTES = 2 * 1024 * 1024
    private const val MAX_ERROR_BYTES = 8 * 1024

    internal fun readBoundedText(input: java.io.InputStream, maxBytes: Int): String {
        input.use { stream ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(4096)
            var remaining = maxBytes
            while (remaining > 0) {
                val n = stream.read(buf, 0, minOf(buf.size, remaining))
                if (n <= 0) break
                out.write(buf, 0, n)
                remaining -= n
            }
            return out.toString(Charsets.UTF_8.name())
        }
    }

    private fun readErrorBody(conn: HttpURLConnection): String {
        return runCatching {
            conn.errorStream?.let { readBoundedText(it, MAX_ERROR_BYTES) }
                ?.take(260)
                ?: conn.responseMessage
                ?: "Unknown error"
        }.getOrDefault("Unknown error")
    }

    internal fun shouldRetryWithNextModel(httpCode: Int): Boolean {
        // Never retry invalid/unauthorized keys (401/403); retry model-specific or transient issues.
        return httpCode == 400 ||
            httpCode == 402 ||
            httpCode == 404 ||
            httpCode == 408 ||
            httpCode == 429 ||
            httpCode >= 500
    }

    private class OpenRouterHttpException(val code: Int, message: String) : IllegalStateException(message)
}
