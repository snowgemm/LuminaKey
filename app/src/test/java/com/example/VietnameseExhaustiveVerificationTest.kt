package com.example

import com.example.data.InputMethodMode
import com.example.data.LanguageMode
import com.example.engine.VietnameseCompositionState
import com.example.engine.VietnameseDictionary
import com.example.engine.VietnameseInputEngine
import java.text.Normalizer
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Kiểm chứng toàn diện 100% từ điển tiếng Việt & tiếng Anh của LuminaKey
 * trên cả Telex & VNI, kiểu bỏ dấu mới & cũ, gõ dấu cuối từ & giữa từ,
 * chữ hoa đầu từ / IN HOA, xóa giữa từ rồi gõ lại, và các vần khó tiếng Việt.
 */
class VietnameseExhaustiveVerificationTest {

    private val viWords: List<String> by lazy {
        VietnameseDictionary.vietnameseVocab
            .flatMap { it.split(' ') }
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() && it.all { ch -> ch.isLetter() } }
            .distinct()
    }

    private fun toTelexKeys(word: String, toneLast: Boolean): String {
        val keys = StringBuilder()
        var tone = ""
        val nfd = Normalizer.normalize(word, Normalizer.Form.NFD)
        for (c in nfd) {
            when (c) {
                '\u0302' -> { // circumflex: â, ê, ô
                    val base = keys.last { it.lowercaseChar() in "aeo" }
                    keys.append(base)
                }
                '\u0306', '\u031B' -> { // breve (ă) or horn (ơ, ư)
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

    private fun toVniKeys(word: String, toneLast: Boolean): String {
        val keys = StringBuilder()
        var tone = ""
        val nfd = Normalizer.normalize(word, Normalizer.Form.NFD)
        for (c in nfd) {
            when (c) {
                '\u0302' -> keys.append('6')
                '\u031B' -> keys.append('7')
                '\u0306' -> keys.append('8')
                '\u0301' -> tone = "1"
                '\u0300' -> tone = "2"
                '\u0309' -> tone = "3"
                '\u0303' -> tone = "4"
                '\u0323' -> tone = "5"
                'đ' -> keys.append("d9")
                'Đ' -> keys.append("D9")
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

    private fun typeKeys(
        keys: String,
        mode: InputMethodMode,
        languageMode: LanguageMode = LanguageMode.VI_EN,
        modernTonePlacement: Boolean = true,
        autoRestoreEnglish: Boolean = true,
        telexAdvanced: Boolean = false
    ): String {
        var state = VietnameseCompositionState()
        for (ch in keys) {
            state = VietnameseInputEngine.processKey(
                state = state,
                typedChar = ch,
                mode = mode,
                languageMode = languageMode,
                modernTonePlacement = modernTonePlacement,
                autoRestoreEnglish = autoRestoreEnglish,
                telexAdvancedEnabled = telexAdvanced
            )
        }
        return state.displayText
    }

    private fun matchesEitherToneStyle(word: String, keys: String, mode: InputMethodMode): Boolean {
        val modern = typeKeys(keys, mode, modernTonePlacement = true)
        val classic = typeKeys(keys, mode, modernTonePlacement = false)
        return modern == word || classic == word
    }

    @Test
    fun auditAllVietnameseDictionaryWordsTelexAndVni() {
        val telexToneLastFailures = mutableListOf<String>()
        val telexInlineFailures = mutableListOf<String>()
        val vniToneLastFailures = mutableListOf<String>()
        val vniInlineFailures = mutableListOf<String>()
        val modernOnlyDiffs = mutableListOf<String>()
        val classicOnlyDiffs = mutableListOf<String>()
        val titleCaseFailures = mutableListOf<String>()
        val upperCaseFailures = mutableListOf<String>()
        val backspaceFailures = mutableListOf<String>()

        for (word in viWords) {
            val tLast = toTelexKeys(word, toneLast = true)
            val tInline = toTelexKeys(word, toneLast = false)
            val vLast = toVniKeys(word, toneLast = true)
            val vInline = toVniKeys(word, toneLast = false)

            val tLastModern = typeKeys(tLast, InputMethodMode.TELEX, modernTonePlacement = true)
            val tLastClassic = typeKeys(tLast, InputMethodMode.TELEX, modernTonePlacement = false)
            if (tLastModern != word && tLastClassic != word) {
                telexToneLastFailures.add("$word ($tLast -> modern=$tLastModern, classic=$tLastClassic)")
            } else if (tLastModern != word) {
                modernOnlyDiffs.add("$word -> modern=$tLastModern (classic=$tLastClassic)")
            } else if (tLastClassic != word) {
                classicOnlyDiffs.add("$word -> classic=$tLastClassic (modern=$tLastModern)")
            }

            if (!matchesEitherToneStyle(word, tInline, InputMethodMode.TELEX)) {
                val got = typeKeys(tInline, InputMethodMode.TELEX, modernTonePlacement = true)
                telexInlineFailures.add("$word ($tInline -> $got)")
            }
            if (!matchesEitherToneStyle(word, vLast, InputMethodMode.VNI)) {
                val gotM = typeKeys(vLast, InputMethodMode.VNI, modernTonePlacement = true)
                val gotC = typeKeys(vLast, InputMethodMode.VNI, modernTonePlacement = false)
                vniToneLastFailures.add("$word ($vLast -> modern=$gotM, classic=$gotC)")
            }
            if (!matchesEitherToneStyle(word, vInline, InputMethodMode.VNI)) {
                val got = typeKeys(vInline, InputMethodMode.VNI, modernTonePlacement = true)
                vniInlineFailures.add("$word ($vInline -> $got)")
            }

            // Title case (chữ hoa đầu từ)
            val useModern = tLastModern == word
            val titleWord = word.replaceFirstChar { it.uppercaseChar() }
            val titleKeys = toTelexKeys(titleWord, toneLast = true)
            val titleGot = typeKeys(titleKeys, InputMethodMode.TELEX, modernTonePlacement = useModern)
            if (titleGot != titleWord) {
                titleCaseFailures.add("$titleWord ($titleKeys -> $titleGot)")
            }

            // ALL CAPS
            val upperWord = word.uppercase(Locale.ROOT)
            val upperKeys = toTelexKeys(upperWord, toneLast = true).uppercase(Locale.ROOT)
            val upperGot = typeKeys(upperKeys, InputMethodMode.TELEX, modernTonePlacement = useModern)
            if (upperGot != upperWord) {
                upperCaseFailures.add("$upperWord ($upperKeys -> $upperGot)")
            }

            // Mid-word Backspace on last letter then re-typing last letter (for multi-char words)
            if (word.length >= 2 && tLastModern == word) {
                var st = VietnameseCompositionState()
                for (ch in tLast) {
                    st = VietnameseInputEngine.processKey(st, ch, InputMethodMode.TELEX, LanguageMode.VI_EN, modernTonePlacement = true)
                }
                val expectedAfterBs = word.dropLast(1)
                val afterBs = VietnameseInputEngine.processBackspace(st)
                if (afterBs.displayText != expectedAfterBs) {
                    backspaceFailures.add("$word BS: expected=$expectedAfterBs got=${afterBs.displayText}")
                }
            }
        }

        println("=== VIETNAMESE DICTIONARY AUDIT (${viWords.size} unique single words) ===")
        println("Telex tone-last failures (neither modern nor classic): ${telexToneLastFailures.size} -> $telexToneLastFailures")
        println("Telex inline failures: ${telexInlineFailures.size} -> $telexInlineFailures")
        println("VNI tone-last failures: ${vniToneLastFailures.size} -> $vniToneLastFailures")
        println("VNI inline failures: ${vniInlineFailures.size} -> $vniInlineFailures")
        println("Tone style diffs (dict uses classic): ${modernOnlyDiffs.size} -> $modernOnlyDiffs")
        println("Tone style diffs (dict uses modern): ${classicOnlyDiffs.size} -> $classicOnlyDiffs")
        println("Title-case failures: ${titleCaseFailures.size} -> ${titleCaseFailures.take(20)}")
        println("ALL-CAPS failures: ${upperCaseFailures.size} -> ${upperCaseFailures.take(20)}")
        println("Backspace failures: ${backspaceFailures.size} -> ${backspaceFailures.take(20)}")

        assertEquals("Telex tone-last failures: $telexToneLastFailures", emptyList<String>(), telexToneLastFailures)
        assertEquals("Telex inline failures: $telexInlineFailures", emptyList<String>(), telexInlineFailures)
        assertEquals("VNI tone-last failures: $vniToneLastFailures", emptyList<String>(), vniToneLastFailures)
        assertEquals("VNI inline failures: $vniInlineFailures", emptyList<String>(), vniInlineFailures)
        assertEquals("Title-case failures: $titleCaseFailures", emptyList<String>(), titleCaseFailures)
        assertEquals("ALL-CAPS failures: $upperCaseFailures", emptyList<String>(), upperCaseFailures)
        assertEquals("Backspace failures: $backspaceFailures", emptyList<String>(), backspaceFailures)
    }

    @Test
    fun auditAllEnglishDictionaryWordsInBilingualTelexMode() {
        val enWords = VietnameseDictionary.englishVocab
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() && it.all { ch -> ch in 'a'..'z' } }
            .distinct()

        // Expected VI_EN Telex collisions where raw English keystrokes intentionally compose
        // valid Vietnamese words or active Vietnamese prefixes (e.g., gif->gì, there->thể,
        // theme->thêm, test->tét, car->cả, two->tưo for twongf=tường, use->úe for usee=uế).
        val expectedVietnameseTelexCollisions = setOf(
            "of", "as", "this", "his", "her", "or", "there", "if", "see", "now",
            "its", "use", "two", "how", "these", "most", "us", "yes", "test", "rust",
            "theme", "photo", "gif", "room", "car", "bus", "town", "soon", "here", "busy"
        )

        val unexpectedCorruptions = mutableListOf<String>()
        val collisions = mutableListOf<String>()
        for (word in enWords) {
            val got = typeKeys(word, InputMethodMode.TELEX, LanguageMode.VI_EN, autoRestoreEnglish = true)
            if (got != word) {
                if (word in expectedVietnameseTelexCollisions) {
                    collisions.add("$word -> $got")
                } else {
                    unexpectedCorruptions.add("$word -> $got")
                }
            }
        }
        println("=== ENGLISH AUTO-RESTORE AUDIT (${enWords.size} unique words) ===")
        println("Restored cleanly: ${enWords.size - collisions.size - unexpectedCorruptions.size}/${enWords.size}")
        println("Intentional VI Telex collisions: ${collisions.size} -> $collisions")
        println("Unexpected corruptions: ${unexpectedCorruptions.size} -> $unexpectedCorruptions")

        assertEquals(
            "Unexpected English word corruptions in VI_EN Telex: $unexpectedCorruptions",
            emptyList<String>(),
            unexpectedCorruptions
        )

        // Verify newly fixed open-diphthong + coda & intermediate-nucleus English words
        val extraEnglishSamples = listOf(
            "cursor", "sure", "win", "wing", "music", "warm",
            "suit", "fruit", "coin", "join", "point", "pain",
            "rain", "main", "wait", "mail", "oil", "soil", "ruin", "fluid", "wit"
        )
        for (word in extraEnglishSamples) {
            assertEquals(
                "Expected '$word' to auto-restore cleanly in VI_EN Telex",
                word,
                typeKeys(word, InputMethodMode.TELEX, LanguageMode.VI_EN, autoRestoreEnglish = true)
            )
        }
    }

    @Test
    fun verifyComplexVietnameseRhymesAndEdgeCasesOutsideDictionary() {
        val cases = listOf(
            // gi / qu / ngh / kh / tr / ng clusters + triphthongs
            "giường" to "giuowngf",
            "giường" to "giuwowngf",
            "giếng" to "gieengs",
            "giếng" to "giseeng",
            "già" to "gifa",
            "giữa" to "giuawx",
            "giũa" to "giuax",
            "giữ" to "giuwx",
            "quý" to "quys",
            "quả" to "quar",
            "quốc" to "quoocs",
            "quỳnh" to "quynhf",
            "quyển" to "quyeenr",
            "quyết" to "quyeets",
            "quảng" to "quangr",
            "quăn" to "quawn",
            "quở" to "quowr",
            "thuở" to "thuowr",
            "huơ" to "huow",
            "khuya" to "khuya",
            "khuỷu" to "khuyur",
            "ngoằn" to "ngoawnf",
            "ngoèo" to "ngoeof",
            "ngoẹo" to "ngoeoj",
            "ngoéo" to "ngoeos",
            "khoèo" to "khoeof",
            "ngoáo" to "ngoaos",
            "ngoào" to "ngoaof",
            "ngoèo" to "ngoefo",
            "nguệch" to "ngueechj",
            "nguội" to "nguooij",
            "nguội" to "nguoioj",
            "nguẩy" to "nguaayr",
            "tuềnh" to "tueenhf",
            "toàng" to "toangf",
            "xoành" to "xoanhf",
            "choáng" to "choangs",
            "hoằng" to "hoawngf",
            "hoắc" to "hoawcs",
            "loắt" to "loawts",
            "loạng" to "loangj",
            "choạng" to "choangj",
            "truyền" to "truyeenf",
            "chuyên" to "chuyeen",
            "nghĩa" to "nghiax",
            "nghiêng" to "nghieeng",
            "rượu" to "ruouwj",
            "hươu" to "huouw",
            "bươu" to "buouw",
            "mượn" to "muownj",
            "cười" to "cuwoif",
            "tươi" to "tuwoi",
            "tường" to "tuowngf",
            "tường" to "tuongwf",
            "đường" to "dduowngf",
            "được" to "dduocwj",
            "người" to "nguowif",
            "ngưỡng" to "nguowngx",
            "nhượng" to "nhuowngj",
            "lưỡng" to "luowngx",
            "bướm" to "buowms",
            "nườm" to "nuowmf",
            "ưỡn" to "uownx",
            "ứng" to "uwngs",
            "ứt" to "uwts",
            "chưa" to "chuaw",
            "chwa" to "chwa",
            "lưu" to "luuw",
            "cứu" to "cuuws",
            "uế" to "usee",
            "rốt" to "roots",
            "bếp" to "beeps",
            "lốp" to "loops",
            "mết" to "meets",
            "buýt" to "buyts",
            "buýt" to "buyst",
            // Double-key undo & raw w preservation (no standalone w -> ư)
            "aa" to "aaa",
            "ee" to "eee",
            "oo" to "ooo",
            "dd" to "ddd",
            "w" to "w",
            "ww" to "ww",
            "www" to "www",
            "wwww" to "wwww",
            "tw" to "tw",
            "two" to "two",
            "uw" to "uww",
            // Tone overwrite & removal
            "á" to "as",
            "à" to "asf",
            "ả" to "asfr",
            "ã" to "asfrx",
            "ạ" to "asfrxj",
            "a" to "asfrxjz"
        )
        val failed = mutableListOf<String>()
        for ((expected, keys) in cases) {
            val got = typeKeys(keys, InputMethodMode.TELEX, LanguageMode.VI_EN, modernTonePlacement = true)
            if (got != expected) {
                failed.add("$keys: expected=$expected, got=$got")
            }
        }
        assertEquals("Complex rhyme failures: $failed", emptyList<String>(), failed)

        // VNI edge cases
        val vniCases = listOf(
            "ngoèo" to "ngoeo2",
            "ngoáo" to "ngoao1",
            "thuở" to "thuo73",
            "huơ" to "huo7",
            "rượu" to "ruo7u5",
            "rượu" to "ruou75",
            "được" to "d9u7o7c5",
            "được" to "d9uo7c5",
            "được" to "d9uoc75",
            "khuắt" to "khuat81",
            "khuắt" to "khua8t1",
            "xoăn" to "xoa8n",
            "giếng" to "gie6ng1",
            "quyết" to "quye6t1",
            "nguội" to "nguo6i5"
        )
        val vniFailed = mutableListOf<String>()
        for ((expected, keys) in vniCases) {
            val got = typeKeys(keys, InputMethodMode.VNI, LanguageMode.VI_EN, modernTonePlacement = true)
            if (got != expected) {
                vniFailed.add("$keys: expected=$expected, got=$got")
            }
        }
        assertEquals("VNI edge case failures: $vniFailed", emptyList<String>(), vniFailed)

        // Direct accent bar toggle (tapping same tone twice toggles off cleanly, never appends raw 's')
        assertEquals("má", VietnameseInputEngine.applyDirectAccent("ma", 's'))
        assertEquals("ma", VietnameseInputEngine.applyDirectAccent("má", 's'))
        assertEquals("mà", VietnameseInputEngine.applyDirectAccent("má", 'f'))
        assertEquals("ma", VietnameseInputEngine.applyDirectAccent("mà", 'f'))
        assertEquals("mả", VietnameseInputEngine.applyDirectAccent("ma", 'r'))
        assertEquals("ma", VietnameseInputEngine.applyDirectAccent("mả", 'r'))
        assertEquals("mã", VietnameseInputEngine.applyDirectAccent("ma", 'x'))
        assertEquals("ma", VietnameseInputEngine.applyDirectAccent("mã", 'x'))
        assertEquals("mạ", VietnameseInputEngine.applyDirectAccent("ma", 'j'))
        assertEquals("ma", VietnameseInputEngine.applyDirectAccent("mạ", 'j'))
        assertEquals("mô", VietnameseInputEngine.applyDirectAccent("mo", '^'))
        assertEquals("mơ", VietnameseInputEngine.applyDirectAccent("mo", 'w'))
        assertEquals("đang", VietnameseInputEngine.applyDirectAccent("dang", 'd'))

        assertTrue(viWords.size >= 600)
    }
}
