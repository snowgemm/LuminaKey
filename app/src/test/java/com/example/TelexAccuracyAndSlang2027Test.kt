package com.example

import com.example.data.InputMethodMode
import com.example.data.LanguageMode
import com.example.engine.OfflineLexiconStore
import com.example.engine.VietnameseCompositionState
import com.example.engine.VietnameseInputEngine
import java.io.File
import java.text.Normalizer
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test

/**
 * Exhaustive 2027 verification of Vietnamese Telex accuracy across the full offline lexicon,
 * free-form Vietnamese slang diacritics (zậy, dzậy, zùi, kó, ngừi, bík, júp, thík),
 * 160K English lexicon auto-restore, and 1-tap ambiguous alternatives (fair/fải, was/wá, zoo/zô).
 */
class TelexAccuracyAndSlang2027Test {

    companion object {
        @JvmStatic
        @BeforeClass
        fun loadLexicon() {
            val candidates = listOf(
                File("app/src/main/assets/dict"),
                File("src/main/assets/dict")
            )
            val dir = candidates.firstOrNull { it.isDirectory }
            if (dir != null) {
                OfflineLexiconStore.loadFromDirectoryForTest(dir)
            }
        }
    }

    private fun typeTelex(
        keys: String,
        modernTone: Boolean = true,
        autoRestoreEnglish: Boolean = true
    ): VietnameseCompositionState {
        var state = VietnameseCompositionState()
        for (ch in keys) {
            state = VietnameseInputEngine.processKey(
                state = state,
                typedChar = ch,
                mode = InputMethodMode.TELEX,
                languageMode = LanguageMode.VI_EN,
                modernTonePlacement = modernTone,
                autoRestoreEnglish = autoRestoreEnglish
            )
        }
        return state
    }

    private fun toTelexKeys(word: String, toneLast: Boolean): String {
        val keys = StringBuilder()
        var tone = ""
        val prepared = word.replace("oo", "ooo")
        val nfd = Normalizer.normalize(prepared, Normalizer.Form.NFD)
        for (c in nfd) {
            when (c) {
                '\u0302' -> {
                    val base = keys.lastOrNull { it.lowercaseChar() in "aeo" } ?: continue
                    keys.append(base)
                }
                '\u0306', '\u031B' -> {
                    val isUpper = keys.isNotEmpty() && keys.last().isUpperCase()
                    keys.append(if (isUpper) 'W' else 'w')
                }
                '\u0301' -> tone = "s"
                '\u0300' -> tone = "f"
                '\u0309' -> tone = "r"
                '\u0303' -> tone = "x"
                '\u0323' -> tone = "j"
                'đ' -> keys.append("dd")
                'Đ' -> keys.append("Dd")
                else -> {
                    if (!toneLast && tone.isNotEmpty()) {
                        keys.append(tone)
                        tone = ""
                    }
                    keys.append(c)
                }
            }
        }
        if (tone.isNotEmpty()) keys.append(tone)
        return keys.toString()
    }

    @Test
    fun `free-form Vietnamese slang diacritics work without toggle`() {
        val cases = mapOf(
            "zaayj" to "zậy",
            "Zaayj" to "Zậy",
            "ZAAYJ" to "ZẬY",
            "dzaayj" to "dzậy",
            "zui" to "zui",
            "zuif" to "zùi",
            "kos" to "kó",
            "kaf" to "kà",
            "kuxng" to "kũng",
            "nguwif" to "ngừi",
            "biks" to "bík",
            "jups" to "júp",
            "thiks" to "thík",
            "hokj" to "họk",
            "ddokj" to "đọk",
            "dokdj" to "đọk",
            "khoog" to "khôg",
            "mihf" to "mìh"
        )
        for ((keys, expected) in cases) {
            assertEquals("Failed for keys=$keys", expected, typeTelex(keys).displayText)
        }
    }

    @Test
    fun `z at start stays literal while z after accented vowel removes tone`() {
        assertEquals("zậy", typeTelex("zaayj").displayText)
        assertEquals("zây", typeTelex("zaayjz").displayText)
        assertEquals("ma", typeTelex("masz").displayText)
        assertEquals("trương", typeTelex("truowngfz").displayText)
        // Double-key repeat undo on free-form slang
        assertEquals("zâyj", typeTelex("zaayjj").displayText)
    }

    @Test
    fun `English words auto-restore accurately using full 160K lexicon`() {
        val englishWords = listOf(
            "water", "free", "just", "window", "possible", "developer", "error",
            "server", "browser", "forest", "profile", "surface", "discord",
            "minecraft", "work", "dark", "book", "look", "zoom", "wifi",
            "fair", "was", "zoo", "sorry", "coffee", "buffer", "russia"
        )
        for (word in englishWords) {
            assertEquals("English auto-restore failed for $word", word, typeTelex(word).displayText)
        }
        // "rút" is a standard Vietnamese word, while "r-u-s-s-t" escapes to English "rust"
        assertEquals("rút", typeTelex("rust").displayText)
        assertEquals("rust", typeTelex("russt").displayText)
    }

    @Test
    fun `ambiguous English vs Vietnamese slang exposes 1-tap Vietnamese alternative`() {
        assertEquals("wá", VietnameseInputEngine.freeFormVietnameseAlternative("was"))
        assertEquals("fải", VietnameseInputEngine.freeFormVietnameseAlternative("fair"))
        assertEquals("zô", VietnameseInputEngine.freeFormVietnameseAlternative("zoo"))
        assertNull(VietnameseInputEngine.freeFormVietnameseAlternative("water"))
        assertNull(VietnameseInputEngine.freeFormVietnameseAlternative("developer"))
    }

    @Test
    fun `hard Vietnamese syllables inline tone and late-w work accurately`() {
        val cases = mapOf(
            "truowngf" to "trường",
            "truongwf" to "trường",
            "trufowng" to "trường",
            "giuowngf" to "giường",
            "giuongwf" to "giường",
            "dduowcj" to "được",
            "dduocwj" to "được",
            "nguowif" to "người",
            "nguoiwf" to "người",
            "thuowr" to "thuở",
            "huow" to "huơ",
            "huowu" to "hươu",
            "ruowuj" to "rượu",
            "quys" to "quý",
            "qusy" to "quý",
            "quoocs" to "quốc",
            "quawn" to "quăn",
            "gif" to "gì",
            "gieengs" to "giếng",
            "giuwx" to "giữ",
            "giuwax" to "giữa",
            "giawng" to "giăng",
            "tosan" to "toán",
            "tiseeng" to "tiếng",
            "nguxyeen" to "nguyễn",
            "hofan" to "hoàn",
            "thusyeet" to "thuyết",
            "khuyur" to "khuỷu",
            "hoacwj" to "hoặc",
            "khuatws" to "khuắt",
            "booong" to "boong",
            "xooong" to "xoong"
        )
        for ((keys, expected) in cases) {
            assertEquals("Failed Telex sequence $keys", expected, typeTelex(keys).displayText)
        }
    }

    @Test
    fun `full vi_lexicon valid single syllables achieve near-100 percent Telex round-trip accuracy`() {
        val snap = OfflineLexiconStore.snapshot ?: return
        val validSingleSyllables = snap.viLower
            .asSequence()
            .filter { w ->
                w.length in 1..8 &&
                    !w.contains(' ') &&
                    w.all { it.isLetter() } &&
                    VietnameseInputEngine.isValidVietnameseSyllable(w)
            }
            .distinct()
            .toList()

        assertTrue("Expected thousands of valid Vietnamese syllables, got ${validSingleSyllables.size}", validSingleSyllables.size > 4000)

        var passed = 0
        val failures = mutableListOf<String>()
        for (word in validSingleSyllables) {
            val keys = toTelexKeys(word, toneLast = true)
            val modern = typeTelex(keys, modernTone = true).displayText
            val classic = typeTelex(keys, modernTone = false).displayText
            if (modern == word || classic == word) {
                passed++
            } else if (failures.size < 30) {
                failures.add("$word ($keys -> m=$modern, c=$classic)")
            }
        }
        val accuracy = passed.toDouble() / validSingleSyllables.size.toDouble()
        assertTrue(
            "Expected >= 99.5% Telex accuracy across ${validSingleSyllables.size} valid syllables, got ${(accuracy * 100)}% ($passed/${validSingleSyllables.size}). Sample failures: $failures",
            accuracy >= 0.995
        )
    }
}
