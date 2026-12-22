package com.example

import com.example.data.LanguageMode
import com.example.engine.DynamicHitboxDecoder
import com.example.engine.GlideTypingEngine
import com.example.engine.MorseCodeEngine
import com.example.engine.VietnameseDictionary
import com.example.ui.computePopupTrayMetricsPx
import com.example.ui.resolveTrayOptionIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartEnginesTest {

    @Test
    fun vietnameseDictionarySmartComposePersonalBigramsAndSlang() {
        val phrase = VietnameseDictionary.suggestPhraseCompletion("Cảm ơn bạn", LanguageMode.VI_EN)
        assertNotNull("Expected Smart Compose phrase completion after 'Cảm ơn bạn'", phrase)

        val slangSuggestions = VietnameseDictionary.getSuggestions(
            fullText = "",
            composingWord = "ko",
            shortcuts = emptyList(),
            languageMode = LanguageMode.VI_EN,
            autoSpellCheck = true,
            vietnameseSlangExpandEnabled = true
        )
        assertTrue("Expected 'không' for Vietnamese slang 'ko'", "không" in slangSuggestions)

        val personalSuggestions = VietnameseDictionary.getSuggestions(
            fullText = "chào ",
            composingWord = "",
            shortcuts = emptyList(),
            languageMode = LanguageMode.VI_EN,
            autoSpellCheck = true,
            personalBigrams = mapOf("chào" to mapOf("LuminaKey" to 9))
        )
        assertEquals("LuminaKey", personalSuggestions.firstOrNull())
    }

    @Test
    fun dynamicHitboxDecoderRecoversAdjacentKeySlips() {
        assertEquals(
            "không",
            DynamicHitboxDecoder.correctAdjacentKeySlip("khpng", LanguageMode.VI_EN)
        )
        assertEquals(
            "được",
            DynamicHitboxDecoder.correctAdjacentKeySlip("dupc", LanguageMode.VI_EN)
        )
        assertEquals(
            "hello",
            DynamicHitboxDecoder.correctAdjacentKeySlip("helo", LanguageMode.EN)
        )
    }

    @Test
    fun glideTypingDecodesDoubleLetterWordsAndRespectsPersonalBigrams() {
        val helloCandidates = GlideTypingEngine.decode(
            traversedKeys = listOf('h', 'e', 'l', 'o'),
            languageMode = LanguageMode.EN
        )
        assertTrue("Expected 'hello' in glide candidates for h-e-l-o: $helloCandidates", "hello" in helloCandidates)

        val goodCandidates = GlideTypingEngine.decode(
            traversedKeys = listOf('g', 'o', 'd'),
            languageMode = LanguageMode.EN,
            previousWord = "very",
            personalBigrams = mapOf("very" to mapOf("good" to 12))
        )
        assertTrue("Expected 'good' in glide candidates for g-o-d: $goodCandidates", "good" in goodCandidates)
    }

    @Test
    fun morseCodeEngineDecodesInternationalAndVietnameseSequences() {
        assertEquals("a", MorseCodeEngine.decode(".-"))
        assertEquals("s", MorseCodeEngine.decode("..."))
        assertEquals("o", MorseCodeEngine.decode("---"))
        assertEquals("đ", MorseCodeEngine.decode("-..--"))
        assertEquals("ă", MorseCodeEngine.decode("•—•—"))
    }

    @Test
    fun popupTrayMetricsClampsNarrow360dpScreenAndTracks1To1() {
        // Simulate 10 options on a 360px container with 40px desired item width -> must shrink renderedItemWidthPx cleanly
        val options = (1..10).map { it.toString() }
        val metrics = computePopupTrayMetricsPx(
            options = options,
            centerXInRoot = 180f,
            containerLeftInRoot = 0f,
            containerWidthPx = 360f,
            desiredItemWidthPx = 44f,
            gapPx = 2f,
            hPadPx = 6f,
            marginPx = 4f
        )
        assertTrue("Tray must fit within 360px container width", metrics.widthPx <= 352.1f)
        assertTrue("Rendered item width must shrink below desired 44px", metrics.renderedItemWidthPx < 44f)

        // Finger at the center of the last option (index 9) must resolve to index 9 (1:1 tracking)
        val lastItemCenterX = metrics.localX + metrics.horizontalPaddingPx + (9 * metrics.itemWidthPx) + (metrics.renderedItemWidthPx / 2f)
        val resolved = resolveTrayOptionIndex(
            metrics = metrics,
            optionCount = options.size,
            fingerXInRoot = lastItemCenterX,
            containerLeftInRoot = 0f
        )
        assertEquals(9, resolved)
    }
}
