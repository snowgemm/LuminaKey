package com.example

import com.example.ai.OpenRouterClient
import org.junit.Assert.assertEquals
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
}
