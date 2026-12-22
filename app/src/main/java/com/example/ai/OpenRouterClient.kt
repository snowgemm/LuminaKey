package com.example.ai

import android.graphics.Bitmap
import android.util.Base64
import com.example.BuildConfig
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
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
        "openrouter/free" to "Auto Free Router (Khuyên dùng)",
        "google/gemma-3-27b-it:free" to "Gemma 3 27B Free (Đa năng + Ảnh)",
        "meta-llama/llama-3.3-70b-instruct:free" to "Llama 3.3 70B Free (Văn bản)",
        "qwen/qwen3-next-80b-a3b-instruct:free" to "Qwen 3 Next 80B Free (Tiếng Việt tốt)"
    )

    private val TEXT_FAILOVER_CHAIN = listOf(
        "openrouter/free",
        "google/gemma-3-27b-it:free",
        "meta-llama/llama-3.3-70b-instruct:free",
        "qwen/qwen3-next-80b-a3b-instruct:free"
    )

    private val VISION_FAILOVER_CHAIN = listOf(
        "google/gemma-3-27b-it:free",
        "openrouter/free"
    )

    fun resolveApiKey(localOverrideKey: String): String {
        val local = localOverrideKey.trim()
        if (local.isNotEmpty() && local != PLACEHOLDER_KEY) return local
        val baked = runCatching { BuildConfig.OPENROUTER_API_KEY.trim() }.getOrDefault("")
        if (baked.isNotEmpty() && baked != PLACEHOLDER_KEY) return baked
        return ""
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

    fun streamChatCompletion(
        systemPrompt: String,
        userPrompt: String,
        apiKey: String,
        preferredModel: String = DEFAULT_FREE_MODEL,
        maxTokens: Int = 1024
    ): Flow<String> = flow {
        val resolvedKey = resolveApiKey(apiKey)
        if (resolvedKey.isEmpty()) {
            throw IllegalStateException("Chưa cấu hình OpenRouter API Key.")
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
                    put("temperature", 0.45)
                    put(
                        "messages",
                        JSONArray().apply {
                            if (systemPrompt.isNotBlank()) {
                                put(JSONObject().put("role", "system").put("content", systemPrompt))
                            }
                            put(JSONObject().put("role", "user").put("content", userPrompt))
                        }
                    )
                }

                val conn = openConnection(resolvedKey, connectTimeoutMs = 10_000, readTimeoutMs = 30_000)
                try {
                    OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                        writer.write(payload.toString())
                        writer.flush()
                    }
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        val errBody = readErrorBody(conn)
                        val ex = IllegalStateException("OpenRouter HTTP $code ($model): $errBody")
                        if (shouldRetryWithNextModel(code)) {
                            lastError = ex
                            continue
                        }
                        throw ex
                    }

                    BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                        var line: String? = reader.readLine()
                        while (line != null) {
                            val delta = parseSseDeltaLine(line)
                            if (delta != null) {
                                emittedAny = true
                                emit(delta)
                            }
                            line = reader.readLine()
                        }
                    }
                    if (emittedAny) return@flow
                } finally {
                    conn.disconnect()
                }
            } catch (t: Throwable) {
                lastError = t
                if (emittedAny) throw t
            }
        }

        throw lastError ?: IllegalStateException("OpenRouter Free không phản hồi.")
    }.flowOn(Dispatchers.IO)

    suspend fun completeText(
        systemPrompt: String,
        userPrompt: String,
        apiKey: String,
        preferredModel: String = DEFAULT_FREE_MODEL,
        maxTokens: Int = 1024
    ): Result<String> = withContext(Dispatchers.IO) {
        val resolvedKey = resolveApiKey(apiKey)
        if (resolvedKey.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Chưa cấu hình OpenRouter API Key."))
        }

        val models = buildCandidateModelOrder(preferredModel, forVision = false)
        var lastError: Throwable? = null

        for (model in models) {
            try {
                val payload = JSONObject().apply {
                    put("model", model)
                    put("stream", false)
                    put("max_tokens", maxTokens)
                    put("temperature", 0.3)
                    put(
                        "messages",
                        JSONArray().apply {
                            if (systemPrompt.isNotBlank()) {
                                put(JSONObject().put("role", "system").put("content", systemPrompt))
                            }
                            put(JSONObject().put("role", "user").put("content", userPrompt))
                        }
                    )
                }
                val result = executeJsonRequest(resolvedKey, payload, model)
                if (result.isSuccess) return@withContext result
                val err = result.exceptionOrNull()
                lastError = err
                if (err is OpenRouterHttpException && !shouldRetryWithNextModel(err.code)) {
                    return@withContext Result.failure(err)
                }
            } catch (t: Throwable) {
                lastError = t
            }
        }
        Result.failure(lastError ?: IllegalStateException("OpenRouter không phản hồi."))
    }

    suspend fun fetchSmartSuggestions(
        recentContext: String,
        languageHint: String,
        apiKey: String,
        preferredModel: String = DEFAULT_FREE_MODEL
    ): List<String> {
        val systemPrompt = """
            You are a lightning-fast predictive keyboard assistant.
            Return ONLY a JSON object with a single key "suggestions" containing an array of 3 concise next-word or short phrase continuations (1 to 3 words each) matching the user's language ($languageHint).
            No markdown fences, no commentary.
        """.trimIndent()
        val res = completeText(
            systemPrompt = systemPrompt,
            userPrompt = "Context: \"$recentContext\"",
            apiKey = apiKey,
            preferredModel = preferredModel,
            maxTokens = 160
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
            return@withContext Result.failure(IllegalStateException("Chưa cấu hình OpenRouter API Key."))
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
            } catch (t: Throwable) {
                lastError = t
            }
        }
        Result.failure(lastError ?: IllegalStateException("OpenRouter Vision không phản hồi."))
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
            maxTokens = 16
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
            // Fallback: newline or comma separated plain suggestions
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
        val conn = openConnection(apiKey, connectTimeoutMs = 10_000, readTimeoutMs = 25_000)
        return try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                val errBody = readErrorBody(conn)
                return Result.failure(OpenRouterHttpException(code, "OpenRouter HTTP $code ($model): $errBody"))
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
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

    internal fun extractNonStreamingContent(responseBody: String): String {
        return runCatching {
            val root = JSONObject(responseBody)
            val choices = root.optJSONArray("choices") ?: return ""
            if (choices.length() == 0) return ""
            val message = choices.optJSONObject(0)?.optJSONObject("message") ?: return ""
            message.optString("content", "").trim()
        }.getOrDefault("")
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

    private fun readErrorBody(conn: HttpURLConnection): String {
        return runCatching {
            conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?.take(220)
                ?: conn.responseMessage
                ?: "Unknown error"
        }.getOrDefault("Unknown error")
    }

    private fun shouldRetryWithNextModel(httpCode: Int): Boolean {
        return httpCode == 404 || httpCode == 408 || httpCode == 429 || httpCode >= 500
    }

    private class OpenRouterHttpException(val code: Int, message: String) : IllegalStateException(message)
}
