package com.example

import com.example.ai.LuminaAiService
import com.example.ai.OpenRouterClient
import com.example.data.AiProviderMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OpenRouterClientTest {

    @Test
    fun parseSseDeltaLineExtractsStreamingTokensAndIgnoresDone() {
        val line = """data: {"id":"gen-1","choices":[{"index":0,"delta":{"content":"Xin chào "}}]}"""
        assertEquals("Xin chào ", OpenRouterClient.parseSseDeltaLine(line))
        assertNull(OpenRouterClient.parseSseDeltaLine("data: [DONE]"))
        assertNull(OpenRouterClient.parseSseDeltaLine(": OPENROUTER PROCESSING"))
        assertNull(OpenRouterClient.parseSseDeltaLine(""))
    }

    @Test
    fun parseSseErrorLineDetectsEmbeddedErrorsInsideHttp200Stream() {
        val errLine = """data: {"error":{"code":429,"message":"Rate limit exceeded"}}"""
        val parsed = OpenRouterClient.parseSseErrorLine(errLine)
        assertNotNull(parsed)
        assertEquals(429, parsed!!.first)
        assertTrue(parsed.second.contains("Rate limit"))
        assertNull(OpenRouterClient.parseSseErrorLine("""data: {"choices":[{"delta":{"content":"Hi"}}]}"""))
    }

    @Test
    fun buildTextMessagesMergesSystemPromptForGemmaAndAutoFreeRouter() {
        val gemmaMsgs = OpenRouterClient.buildTextMessages(
            model = "google/gemma-3-27b-it:free",
            systemPrompt = "Trả lời ngắn gọn",
            userPrompt = "Xin chào"
        )
        assertEquals(1, gemmaMsgs.length())
        assertEquals("user", gemmaMsgs.getJSONObject(0).getString("role"))
        assertTrue(gemmaMsgs.getJSONObject(0).getString("content").contains("Trả lời ngắn gọn"))

        val autoFreeMsgs = OpenRouterClient.buildTextMessages(
            model = OpenRouterClient.DEFAULT_FREE_MODEL,
            systemPrompt = "Reply OK",
            userPrompt = "Ping"
        )
        assertEquals(1, autoFreeMsgs.length())
        assertEquals("user", autoFreeMsgs.getJSONObject(0).getString("role"))

        val llamaMsgs = OpenRouterClient.buildTextMessages(
            model = "meta-llama/llama-3.3-70b-instruct:free",
            systemPrompt = "System prompt",
            userPrompt = "User prompt"
        )
        assertEquals(2, llamaMsgs.length())
        assertEquals("system", llamaMsgs.getJSONObject(0).getString("role"))
        assertEquals("user", llamaMsgs.getJSONObject(1).getString("role"))
    }

    @Test
    fun sanitizeApiKeyStripsBearerPrefixAndWhitespace() {
        assertEquals("sk-or-v1-abc123", OpenRouterClient.sanitizeApiKey("  Bearer sk-or-v1-abc\n123  "))
        assertEquals("sk-or-v1-xyz", OpenRouterClient.sanitizeApiKey("sk-or-v1-xyz"))
    }

    @Test
    fun retryPolicySkipsAuthErrorsAndRetriesModelAndTransientErrors() {
        assertFalse(OpenRouterClient.shouldRetryWithNextModel(401))
        assertFalse(OpenRouterClient.shouldRetryWithNextModel(403))
        assertTrue(OpenRouterClient.shouldRetryWithNextModel(400))
        assertTrue(OpenRouterClient.shouldRetryWithNextModel(402))
        assertTrue(OpenRouterClient.shouldRetryWithNextModel(404))
        assertTrue(OpenRouterClient.shouldRetryWithNextModel(429))
        assertTrue(OpenRouterClient.shouldRetryWithNextModel(503))
    }

    @Test
    fun parseSuggestionsFromJsonHandlesMarkdownFencesAndCleanJson() {
        val fenced = """
            ```json
            {"suggestions": ["cảm ơn bạn", "rất vui", "hẹn gặp lại"]}
            ```
        """.trimIndent()
        val parsed = OpenRouterClient.parseSuggestionsFromJson(fenced)
        assertEquals(listOf("cảm ơn bạn", "rất vui", "hẹn gặp lại"), parsed)
    }

    @Test
    fun buildCandidateModelOrderRespectsPreferredModelAndFailoverChain() {
        val textChain = OpenRouterClient.buildCandidateModelOrder(
            preferredModel = "meta-llama/llama-3.3-70b-instruct:free",
            forVision = false
        )
        assertEquals("meta-llama/llama-3.3-70b-instruct:free", textChain.first())
        assertTrue("openrouter/free" in textChain)
        assertEquals(textChain.size, textChain.distinct().size)

        val visionChain = OpenRouterClient.buildCandidateModelOrder(
            preferredModel = "meta-llama/llama-3.3-70b-instruct:free",
            forVision = true
        )
        assertEquals("google/gemma-3-27b-it:free", visionChain.first())
    }

    @Test
    fun dualEngineErrorFormatterExplainsAppCheckForSideloadedApk() {
        val service = LuminaAiService()
        val msgNoFallback = service.formatDualEngineError(
            firebaseError = IllegalStateException("HTTP 403 App Check token is invalid"),
            openRouterError = null,
            hasOpenRouter = false,
            providerMode = AiProviderMode.AUTO_HYBRID
        )
        assertFalse(msgNoFallback.contains("openrouter.ai/keys"))
        assertTrue(msgNoFallback.contains("Trợ lý AI"))

        val msgWithFallback = service.formatDualEngineError(
            firebaseError = IllegalStateException("HTTP 403 App Check token is invalid"),
            openRouterError = null,
            hasOpenRouter = true,
            providerMode = AiProviderMode.AUTO_HYBRID
        )
        assertTrue(msgWithFallback.contains("Ưu tiên OpenRouter Free"))
        assertTrue(msgWithFallback.contains("Cài đặt"))
    }
}
