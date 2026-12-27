package com.example

import com.example.data.InputMethodMode
import com.example.data.LanguageMode
import com.example.data.TextShortcut
import com.example.engine.VietnameseCompositionState
import com.example.engine.VietnameseInputEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VietnameseInputEngineTest {

    private fun typeStateful(
        input: String,
        mode: InputMethodMode = InputMethodMode.TELEX,
        languageMode: LanguageMode = LanguageMode.VI_EN,
        modernTonePlacement: Boolean = true,
        autoRestoreEnglish: Boolean = true
    ): String {
        var state = VietnameseCompositionState()
        for (ch in input) {
            state = VietnameseInputEngine.processKey(
                state = state,
                typedChar = ch,
                mode = mode,
                languageMode = languageMode,
                modernTonePlacement = modernTonePlacement,
                autoRestoreEnglish = autoRestoreEnglish
            )
        }
        return state.displayText
    }

    @Test
    fun fixesRootCauseChuawAndUaClusters() {
        // Core bug reported by user: "chuaw" MUST become "chưa", NEVER "chuă"!
        assertEquals("chưa", typeStateful("chuaw"))
        assertEquals("chwa", typeStateful("chwa"))
        assertEquals("mưa", typeStateful("muaw"))
        assertEquals("nữa", typeStateful("nuawx"))
        assertEquals("cửa", typeStateful("cuawr"))
        assertEquals("sữa", typeStateful("suawx"))
        assertEquals("giữa", typeStateful("giuawx"))
        assertEquals("lửa", typeStateful("luawr"))
        assertEquals("thừa", typeStateful("thuawf"))
        assertEquals("ngựa", typeStateful("nguawj"))
        assertEquals("Chưa", typeStateful("Chuaw"))
    }

    @Test
    fun quAndKhuGlidesPreserveUAndApplyBreveOrHornCorrectly() {
        assertEquals("quăn", typeStateful("quawn"))
        assertEquals("quắc", typeStateful("quawcs"))
        assertEquals("quắt", typeStateful("quawts"))
        assertEquals("khuắt", typeStateful("khuawts"))
        assertEquals("quơ", typeStateful("quow"))
        assertEquals("quở", typeStateful("quowr"))
    }

    @Test
    fun uoUuAndComplexTriphthongsTransformAccurately() {
        assertEquals("lưu", typeStateful("luuw"))
        assertEquals("cứu", typeStateful("cuuws"))
        assertEquals("thuở", typeStateful("thuowr"))
        assertEquals("huơ", typeStateful("huow"))
        assertEquals("được", typeStateful("dduwowcj"))
        assertEquals("được", typeStateful("dduowcj"))
        assertEquals("được", typeStateful("dduocwj"))
        assertEquals("người", typeStateful("nguwoif"))
        assertEquals("người", typeStateful("nguowif"))
        assertEquals("người", typeStateful("nguwowif"))
        assertEquals("ngwoif", typeStateful("ngwoif"))
        assertEquals("hươu", typeStateful("huouw"))
        assertEquals("hươu", typeStateful("huowu"))
        assertEquals("rượu", typeStateful("ruouwj"))
        assertEquals("tư", typeStateful("tuw"))
        assertEquals("tự", typeStateful("tuwj"))
        assertEquals("ư", typeStateful("uw"))
        assertEquals("w", typeStateful("w"))
        assertEquals("www", typeStateful("www"))
    }

    @Test
    fun telexCommonWordsAndCircumflexHornSwitching() {
        assertEquals("tiếng", typeStateful("tieengs"))
        assertEquals("Việt", typeStateful("Vieetj"))
        assertEquals("ăn", typeStateful("awn"))
        assertEquals("đẹp", typeStateful("ddepj"))
        assertEquals("tốt", typeStateful("toots"))
        assertEquals("bình", typeStateful("binhf"))
        assertEquals("thường", typeStateful("thuongwf"))
        assertEquals("không", typeStateful("khoong"))
        assertEquals("nhưng", typeStateful("nhuwng"))
        // Switching circumflex <-> breve/horn cleanly without corrupting syllable
        assertEquals("ăn", typeStateful("aawn"))
        assertEquals("ân", typeStateful("awan"))
        assertEquals("ơ", typeStateful("oow"))
        assertEquals("ô", typeStateful("owo"))
    }

    @Test
    fun modernVsClassicTonePlacementToggle() {
        // Modern (kiểu mới): hoà, thuỷ, uý, toà, loà
        assertEquals("hoà", typeStateful("hoaf", modernTonePlacement = true))
        assertEquals("thuỷ", typeStateful("thuyr", modernTonePlacement = true))
        assertEquals("uý", typeStateful("uys", modernTonePlacement = true))
        assertEquals("toà", typeStateful("toaf", modernTonePlacement = true))

        // Classic (kiểu cũ): hòa, thủy, úy, tòa
        assertEquals("hòa", typeStateful("hoaf", modernTonePlacement = false))
        assertEquals("thủy", typeStateful("thuyr", modernTonePlacement = false))
        assertEquals("úy", typeStateful("uys", modernTonePlacement = false))
        assertEquals("tòa", typeStateful("toaf", modernTonePlacement = false))
    }

    @Test
    fun vniVietnameseWordsTransformAccurately() {
        assertEquals("tiếng", typeStateful("tie6ng1", mode = InputMethodMode.VNI))
        assertEquals("Việt", typeStateful("Vie6t5", mode = InputMethodMode.VNI))
        assertEquals("được", typeStateful("d9uo7c5", mode = InputMethodMode.VNI))
        assertEquals("người", typeStateful("nguo7i2", mode = InputMethodMode.VNI))
        assertEquals("ăn", typeStateful("a8n", mode = InputMethodMode.VNI))
        assertEquals("chưa", typeStateful("chua7", mode = InputMethodMode.VNI))
        assertEquals("lưu", typeStateful("luu7", mode = InputMethodMode.VNI))
        assertEquals("quăn", typeStateful("qua8n", mode = InputMethodMode.VNI))
    }

    @Test
    fun englishWordsAutoRestoreInTelexBilingualMode() {
        val englishSamples = listOf(
            "water", "word", "window", "google", "good", "pass", "free", "text",
            "fix", "screen", "status", "firefox", "github", "android", "twitter",
            "sweet", "welcome", "facts", "script", "system", "world", "work",
            "power", "software", "developer"
        )
        for (word in englishSamples) {
            assertEquals(
                "Expected English auto-restore for '$word'",
                word,
                typeStateful(word, mode = InputMethodMode.TELEX, autoRestoreEnglish = true)
            )
        }
    }

    @Test
    fun shiftCaseCyclingAndSmartPunctuationWork() {
        assertEquals("Hello", VietnameseInputEngine.cycleTextCase("hello"))
        assertEquals("HELLO", VietnameseInputEngine.cycleTextCase("Hello"))
        assertEquals("hello", VietnameseInputEngine.cycleTextCase("HELLO"))
        assertEquals("Xin Chào", VietnameseInputEngine.cycleTextCase("xin chào"))
        assertEquals("XIN CHÀO", VietnameseInputEngine.cycleTextCase("Xin Chào"))

        assertTrue(VietnameseInputEngine.shouldStripPrecedingSpace("."))
        assertTrue(VietnameseInputEngine.shouldStripPrecedingSpace(","))
        assertTrue(VietnameseInputEngine.shouldStripPrecedingSpace("!"))
        assertTrue(VietnameseInputEngine.shouldStripPrecedingSpace("?"))
        assertFalse(VietnameseInputEngine.shouldStripPrecedingSpace("("))
    }

    @Test
    fun shortcutMatchingFindsEnabledEntry() {
        val shortcuts = listOf(
            TextShortcut(id = "1", trigger = "dc", expansion = "được", enabled = true),
            TextShortcut(id = "2", trigger = "ko", expansion = "không", enabled = false)
        )
        val matched = VietnameseInputEngine.findMatchingShortcut("DC", shortcuts)
        assertNotNull(matched)
        assertEquals("được", matched?.expansion)
        assertEquals(null, VietnameseInputEngine.findMatchingShortcut("ko", shortcuts))
    }

    @Test
    fun giAndQuClustersPlaceTonesLikeGboardAndUniKey() {
        // 'gi' consonant cluster vs standalone 'gi' + tone
        assertEquals("gì", typeStateful("gif"))
        assertEquals("gỉ", typeStateful("gir"))
        assertEquals("gí", typeStateful("gis"))
        assertEquals("gìn", typeStateful("ginf"))
        assertEquals("ghi", typeStateful("ghi"))
        assertEquals("nghĩ", typeStateful("nghix"))
        assertEquals("giá", typeStateful("gias"))
        assertEquals("già", typeStateful("giaf"))
        assertEquals("gió", typeStateful("gios"))
        assertEquals("giữ", typeStateful("giuwx"))
        assertEquals("giữa", typeStateful("giuawx"))
        assertEquals("giếng", typeStateful("gieengs"))
        assertEquals("giỏi", typeStateful("gioir"))
        assertEquals("giấy", typeStateful("giaays"))
        assertEquals("giày", typeStateful("giayf"))
        assertEquals("giặt", typeStateful("giawtj"))

        // 'qu' consonant cluster (tone ALWAYS skips 'u' onto following vowel!)
        assertEquals("quá", typeStateful("quas"))
        assertEquals("quả", typeStateful("quar"))
        assertEquals("quê", typeStateful("quee"))
        assertEquals("quý", typeStateful("quys"))
        assertEquals("quyết", typeStateful("quyeets"))
        assertEquals("quyền", typeStateful("quyeenf"))
        assertEquals("quốc", typeStateful("quoocs"))
        assertEquals("quân", typeStateful("quaan"))
        assertEquals("quần", typeStateful("quaanf"))
        assertEquals("quên", typeStateful("queen"))
        assertEquals("quảng", typeStateful("quangr"))
    }

    @Test
    fun triphthongsDiphthongsAndToneRelocationStressTest() {
        assertEquals("nguyên", typeStateful("nguyeen"))
        assertEquals("Nguyễn", typeStateful("Nguyeenx"))
        assertEquals("tuyệt", typeStateful("tuyeetj"))
        assertEquals("khuyên", typeStateful("khuyeen"))
        assertEquals("chuyện", typeStateful("chuyeenj"))
        assertEquals("khuya", typeStateful("khuya"))
        assertEquals("khuỷu", typeStateful("khuyur"))
        assertEquals("tươi", typeStateful("tuwoi"))
        assertEquals("mười", typeStateful("muwoif"))
        assertEquals("bưởi", typeStateful("buwoir"))
        assertEquals("cười", typeStateful("cuwoif"))
        assertEquals("nghiêng", typeStateful("nghieeng"))
        assertEquals("chiến", typeStateful("chieens"))
        assertEquals("hiểu", typeStateful("hieeur"))
        assertEquals("yêu", typeStateful("yeeu"))
        // Typing tone BEFORE finishing coda must relocate tone onto correct nucleus!
        assertEquals("toán", typeStateful("toasn"))
        assertEquals("tiếng", typeStateful("tieseng"))
        assertEquals("bước", typeStateful("buwocs"))
    }

    @Test
    fun telexDoubleKeyUndoToneRemovalAndBackspaceWorkCleanly() {
        // Double-key undo in Telex (authentic UniKey/Gboard behavior)
        assertEquals("aa", typeStateful("aaa"))
        assertEquals("ee", typeStateful("eee"))
        assertEquals("oo", typeStateful("ooo"))
        assertEquals("dd", typeStateful("ddd"))
        // Tone removal with 'z' in Telex and '0' in VNI
        assertEquals("a", typeStateful("asz"))
        assertEquals("tiêng", typeStateful("tieengsz"))
        assertEquals("tiêng", typeStateful("tie6ng10", mode = InputMethodMode.VNI))
        assertEquals("Nguyễn", typeStateful("Nguye6n4", mode = InputMethodMode.VNI))
        assertEquals("quyết", typeStateful("quye6t1", mode = InputMethodMode.VNI))
        assertEquals("rượu", typeStateful("ruo7u5", mode = InputMethodMode.VNI))

        // Mid-word backspace + resume typing
        var st = VietnameseCompositionState()
        for (c in "tieengs") {
            st = VietnameseInputEngine.processKey(st, c, InputMethodMode.TELEX, LanguageMode.VI_EN)
        }
        assertEquals("tiếng", st.displayText)
        st = VietnameseInputEngine.processBackspace(st)
        assertEquals("tiến", st.displayText)
        st = VietnameseInputEngine.processKey(st, 'g', InputMethodMode.TELEX, LanguageMode.VI_EN)
        assertEquals("tiếng", st.displayText)
    }

    @Test
    fun telexAndVniRepeatUndoDoNotProduceRusstAndPreserveDoubleLetterEnglish() {
        // Core bug: r-u-s-s-t (Telex repeat-undo on sắc) MUST produce "rust", NEVER "russt"
        var rustState = VietnameseCompositionState()
        for (ch in "russt") {
            rustState = VietnameseInputEngine.processKey(rustState, ch, InputMethodMode.TELEX, LanguageMode.VI_EN)
        }
        assertEquals("rust", rustState.displayText)
        assertEquals(null, com.example.engine.TypingAssists.rawKeysChoice(rustState.displayText, rustState.rawKeys))

        assertEquals("test", typeStateful("tesst"))
        assertEquals("list", typeStateful("lisst"))
        assertEquals("best", typeStateful("besst"))
        assertEquals("host", typeStateful("hosst"))
        assertEquals("most", typeStateful("mosst"))
        assertEquals("cost", typeStateful("cosst"))
        assertEquals("lost", typeStateful("losst"))
        assertEquals("user", typeStateful("usser"))
        assertEquals("troop", typeStateful("trooop"))
        assertEquals("seed", typeStateful("seeed"))
        assertEquals("ru1t", typeStateful("ru11t", mode = InputMethodMode.VNI))
        assertEquals("tro6p", typeStateful("tro66p", mode = InputMethodMode.VNI))

        // Post-backspace repeat-undo: r-u-s-t ("rút") -> Backspace ("rú") -> s ("rus") -> t ("rust")
        var bsState = VietnameseCompositionState()
        for (ch in "rust") {
            bsState = VietnameseInputEngine.processKey(bsState, ch, InputMethodMode.TELEX, LanguageMode.VI_EN)
        }
        assertEquals("rút", bsState.displayText)
        assertEquals("rust", com.example.engine.TypingAssists.rawKeysChoice(bsState.displayText, bsState.rawKeys))
        bsState = VietnameseInputEngine.processBackspace(bsState)
        assertEquals("rú", bsState.displayText)
        bsState = VietnameseInputEngine.processKey(bsState, 's', InputMethodMode.TELEX, LanguageMode.VI_EN)
        assertEquals("rus", bsState.displayText)
        bsState = VietnameseInputEngine.processKey(bsState, 't', InputMethodMode.TELEX, LanguageMode.VI_EN)
        assertEquals("rust", bsState.displayText)

        // Authentic natural English double-letter words MUST NOT lose their doubled consonant
        val doubleLetterEnglish = listOf(
            "message", "possible", "session", "lesson", "coffee", "buffer",
            "error", "sorry", "issue", "classic", "pass", "boss", "class",
            "miss", "less", "russia"
        )
        for (word in doubleLetterEnglish) {
            assertEquals(
                "Expected double-letter English word '$word'",
                word,
                typeStateful(word, mode = InputMethodMode.TELEX, autoRestoreEnglish = true)
            )
        }
    }

    @Test
    fun emptyInputProducesNoStaticGreetingSuggestions() {
        for (lang in LanguageMode.entries) {
            val emptySuggestions = com.example.engine.VietnameseDictionary.getSuggestions(
                fullText = "",
                composingWord = "",
                shortcuts = emptyList(),
                languageMode = lang,
                autoSpellCheck = true
            )
            assertTrue(
                "Blank input ($lang) should return empty suggestions instead of static greetings, got $emptySuggestions",
                emptySuggestions.isEmpty()
            )
            val whitespaceSuggestions = com.example.engine.VietnameseDictionary.getSuggestions(
                fullText = "   ",
                composingWord = "",
                shortcuts = emptyList(),
                languageMode = lang,
                autoSpellCheck = true
            )
            assertTrue(
                "Whitespace input ($lang) should return empty suggestions, got $whitespaceSuggestions",
                whitespaceSuggestions.isEmpty()
            )
        }
    }
}

