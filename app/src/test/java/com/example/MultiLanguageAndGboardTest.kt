package com.example

import androidx.compose.ui.unit.Density
import com.example.data.LanguageMode
import com.example.data.TextShortcut
import com.example.data.UpdateChecker
import com.example.engine.ChinesePinyinEngine
import com.example.engine.EmojiCatalog
import com.example.engine.Hangul2BeolsikEngine
import com.example.engine.JapaneseRomajiEngine
import com.example.engine.KeyboardLanguage
import com.example.engine.MultiLanguageLayouts
import com.example.engine.RichMediaGenerator
import com.example.engine.VietnameseDictionary
import com.example.ui.computePopupTrayMetrics
import com.example.ui.resolveTrayOptionIndex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiLanguageAndGboardTest {

    private fun typeHangul(jamos: String): String {
        var word = ""
        for (j in jamos) {
            word = Hangul2BeolsikEngine.processJamo(word, j)
        }
        return word
    }

    private fun typeJapanese(romaji: String, katakana: Boolean = false): String {
        var word = ""
        for (ch in romaji) {
            word = JapaneseRomajiEngine.processChar(word, ch, katakanaMode = katakana)
        }
        return JapaneseRomajiEngine.flushTrailingN(word, katakanaMode = katakana)
    }

    @Test
    fun koreanHangul2BeolsikComposesSplitsAndBackspacesByJamo() {
        // Basic composition: ㅎ + ㅏ + ㄴ -> 한
        assertEquals("한", typeHangul("ㅎㅏㄴ"))
        // Automatic syllable boundary split on incoming vowel: 한 + ㅏ -> 하나
        assertEquals("하나", typeHangul("ㅎㅏㄴㅏ"))
        // Compound vowel + compound final: ㄷ + ㅏ + ㄹ + ㄱ -> 닭
        assertEquals("닭", typeHangul("ㄷㅏㄹㄱ"))
        // Compound final split on incoming vowel: 닭 + ㅏ -> 달가
        assertEquals("달가", typeHangul("ㄷㅏㄹㄱㅏ"))
        // Jamo-by-Jamo Backspace decomposition: 닭 -> 달 -> 다 -> ㄷ -> ""
        val after1 = Hangul2BeolsikEngine.processBackspace("닭")
        assertEquals("달", after1)
        val after2 = Hangul2BeolsikEngine.processBackspace(after1)
        assertEquals("다", after2)
        val after3 = Hangul2BeolsikEngine.processBackspace(after2)
        assertEquals("ㄷ", after3)
        val after4 = Hangul2BeolsikEngine.processBackspace(after3)
        assertEquals("", after4)
    }

    @Test
    fun japaneseRomajiConvertsHiraganaKatakanaSokuonAndN() {
        assertEquals("ありがとう", typeJapanese("arigatou"))
        assertEquals("きって", typeJapanese("kitte"))
        assertEquals("かんたん", typeJapanese("kantan"))
        assertEquals("しちつ", typeJapanese("shichitsu"))
        assertEquals("きゃきゅきょ", typeJapanese("kyakyukyo"))
        assertEquals("カタカナ", typeJapanese("katakana", katakana = true))
    }

    @Test
    fun chinesePinyinReturnsExpectedHanziCandidates() {
        val nihao = ChinesePinyinEngine.getCandidates("nihao")
        assertTrue("Expected 你好 in $nihao", nihao.contains("你好"))

        val nv = ChinesePinyinEngine.getCandidates("nv")
        assertTrue("Expected 女 in $nv", nv.contains("女"))

        val woaini = ChinesePinyinEngine.getCandidates("woaini")
        assertTrue("Expected 我爱你 in $woaini", woaini.contains("我爱你"))
    }

    @Test
    fun allTenLanguagesHaveValidThreeRowLayouts() {
        assertEquals(10, KeyboardLanguage.entries.size)
        for (lang in KeyboardLanguage.entries) {
            val rows = MultiLanguageLayouts.rowsFor(lang, shifted = false)
            assertTrue("${lang.code} row1 non-empty", rows.row1.size >= 9)
            assertTrue("${lang.code} row2 non-empty", rows.row2.size >= 8)
            assertTrue("${lang.code} row3 non-empty", rows.row3.size >= 7)
        }
    }

    @Test
    fun inlineMathAndEmojiPredictionsWork() {
        assertEquals("500", VietnameseDictionary.evaluateInlineMath("125*4="))
        assertEquals("25", VietnameseDictionary.evaluateInlineMath("giá (10+15)="))
        assertEquals("3.5", VietnameseDictionary.evaluateInlineMath("7/2="))
        assertEquals(null, VietnameseDictionary.evaluateInlineMath("hello world"))

        assertNotNull(VietnameseDictionary.predictEmoji("cười", ""))
        assertNotNull(VietnameseDictionary.predictEmoji("tim", ""))
        assertTrue("Expected 9 emoji categories", EmojiCatalog.categories.size >= 9)
        assertTrue("Expected Vietnamese emoji search results", EmojiCatalog.search("tim").isNotEmpty())
        assertEquals(6, EmojiCatalog.skinToneVariants("👍").size)
    }

    @Test
    fun pureKotlinGif89aEncoderProducesValidAnimatedGifHeaderAndTrailer() {
        val w = 4
        val h = 4
        val frame1 = IntArray(w * h) { 0xFFFF0000.toInt() }
        val frame2 = IntArray(w * h) { 0xFF00FF00.toInt() }
        val bytes = RichMediaGenerator.encodeGif89a(
            frames = listOf(frame1, frame2),
            width = w,
            height = h,
            delayCs = 15
        )
        // Header: "GIF89a"
        assertEquals("GIF89a", String(bytes, 0, 6, Charsets.US_ASCII))
        // Trailer: 0x3B
        assertEquals(0x3B.toByte(), bytes.last())
        // NETSCAPE2.0 loop extension must be present
        val ascii = String(bytes, Charsets.ISO_8859_1)
        assertTrue("Expected NETSCAPE2.0 looping block", ascii.contains("NETSCAPE2.0"))
    }

    @Test
    fun semanticVersionComparisonInUpdateCheckerIsAccurate() {
        assertTrue(UpdateChecker.isNewerVersion("v1.0.1", "1.0"))
        assertTrue(UpdateChecker.isNewerVersion("2.0.0", "1.9.9"))
        assertTrue(UpdateChecker.isNewerVersion("1.10.0", "1.2.5"))
        assertFalse(UpdateChecker.isNewerVersion("1.0.0", "1.0"))
        assertFalse(UpdateChecker.isNewerVersion("0.9.9", "1.0"))
        assertFalse(UpdateChecker.isNewerVersion("v1.0", "1.0.0"))
    }

    @Test
    fun popupTrayTracksFingerOneToOneOnLeftCenterAndRightEdgeKeys() {
        val density = Density(3f)
        val boardW = 1080f
        val options = listOf("?", "!", ":", ";", "/")

        // Right-edge key centered near x = 980px
        val rightMetrics = computePopupTrayMetrics(
            options = options,
            centerXInRoot = 980f,
            containerLeftInRoot = 0f,
            containerWidthPx = boardW,
            density = density
        )
        // Default index should be the item closest to the pressed key (rightmost!)
        assertTrue("Right-edge defaultIndex should be >= 3, was ${rightMetrics.defaultIndex}", rightMetrics.defaultIndex >= 3)
        // Keeping finger on the key center selects defaultIndex
        assertEquals(rightMetrics.defaultIndex, resolveTrayOptionIndex(rightMetrics, options.size, 980f, 0f))
        // Sliding finger LEFT across the tray must select index 0 smoothly!
        assertEquals(0, resolveTrayOptionIndex(rightMetrics, options.size, rightMetrics.localX + rightMetrics.horizontalPaddingPx + 10f, 0f))
        assertEquals(2, resolveTrayOptionIndex(rightMetrics, options.size, rightMetrics.localX + rightMetrics.horizontalPaddingPx + rightMetrics.itemWidthPx * 2.5f, 0f))

        // Left-edge key centered near x = 54px
        val leftMetrics = computePopupTrayMetrics(
            options = options,
            centerXInRoot = 54f,
            containerLeftInRoot = 0f,
            containerWidthPx = boardW,
            density = density
        )
        assertEquals(0, leftMetrics.defaultIndex)
        assertEquals(0, resolveTrayOptionIndex(leftMetrics, options.size, 54f, 0f))
        // Sliding RIGHT selects the rightmost option cleanly
        assertEquals(options.lastIndex, resolveTrayOptionIndex(leftMetrics, options.size, leftMetrics.localX + leftMetrics.horizontalPaddingPx + rightMetrics.itemWidthPx * 4.5f, 0f))
    }

    @Test
    fun unicodeMathOperatorsAndDictionaryRankingWorkLikeGboard() {
        assertEquals("500", VietnameseDictionary.evaluateInlineMath("125×4="))
        assertEquals("25", VietnameseDictionary.evaluateInlineMath("100÷4="))
        assertEquals("300", VietnameseDictionary.evaluateInlineMath("(25+75)×3="))
        assertEquals("-15", VietnameseDictionary.evaluateInlineMath("10-25="))

        val shortcuts = listOf(TextShortcut(id = "s1", trigger = "ok", expansion = "Đồng ý nhé", enabled = true))
        val sug = VietnameseDictionary.getSuggestions(
            fullText = "",
            composingWord = "ok",
            shortcuts = shortcuts,
            languageMode = LanguageMode.VI_EN,
            autoSpellCheck = true,
            learnedWords = mapOf("okela" to 9),
            blockedWords = setOf("okela"),
            blockOffensive = true
        )
        assertEquals("Đồng ý nhé", sug.firstOrNull())
        assertFalse("Blocked word must not appear", sug.contains("okela"))
    }
}
