package com.example

import com.example.data.InputMethodMode
import com.example.data.LanguageMode
import com.example.engine.HardwareKey
import com.example.engine.TypingAssists
import com.example.engine.VietnameseCompositionState
import com.example.engine.VietnameseInputEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class TypingFixesTest {

    private fun telex(input: String, shorthand: Boolean = false): String {
        var state = VietnameseCompositionState()
        for (ch in input) {
            state = VietnameseInputEngine.processKey(
                state, ch, InputMethodMode.TELEX, LanguageMode.VI_EN,
                consonantShorthandEnabled = shorthand
            )
        }
        return state.displayText
    }

    @Test
    fun finalGAbbreviationsKeepTheirMarks() {
        for (shorthand in listOf(false, true)) {
            assertEquals("đag", telex("ddag", shorthand))
            assertEquals("khôg", telex("khoog", shorthand))
            assertEquals("cũg", telex("cuxg", shorthand))
            assertEquals("ôg", telex("oog", shorthand))
            assertEquals("Đag", telex("Ddag", shorthand))
            assertEquals("KHÔG", telex("KHOOG", shorthand))
        }
    }

    @Test
    fun englishWordsStayUntouched() {
        for (word in listOf("google", "book", "zoom", "windows", "keyboard", "Google")) {
            assertEquals(word, telex(word))
        }
    }

    @Test
    fun amountsGetAThousandsSeparatorChip() {
        fun chip(text: String) = TypingAssists.amount(text)?.formatted
        assertEquals("150.000đ", chip("150k"))
        assertEquals("2.500.000đ", chip("giá 2tr5"))
        assertEquals("1.500.000đ", chip("1,5tr"))
        assertEquals("150.000đ", chip("150000đ"))
        assertEquals("150.000đ", chip("trả 150000 vnd"))
        assertEquals("150000 vnd", TypingAssists.amount("trả 150000 vnd")?.typed)
    }

    @Test
    fun phoneOtpAndAccountNumbersGetNoChip() {
        for (text in listOf("0912345678", "0912345678đ", "482913", "19036512345678", "abc150k", "số 4k3m", "")) {
            assertEquals(text, null, TypingAssists.amount(text))
        }
    }

    @Test
    fun rawKeysAreOfferedAndRememberedAsExceptions() {
        assertEquals("max", TypingAssists.rawKeysChoice("mã", "max"))
        assertEquals("test", TypingAssists.rawKeysChoice("tét", "test"))
        assertEquals(null, TypingAssists.rawKeysChoice("xin", "xin"))
        assertEquals("Max", TypingAssists.shownWord("Mã", "Max", setOf("max")))
        assertEquals("mã", TypingAssists.shownWord("mã", "max", emptySet()))
        assertEquals("ĐƯỜNG", telex("DDUWOWNGF"))
    }

    @Test
    fun hardwareKeysComposeAndShortcutsPassThrough() {
        fun route(c: Char, composing: Boolean = true, vni: Boolean = false, command: Boolean = false) =
            TypingAssists.routeHardware(c.code, isBackspace = false, command = command, composing = composing, vni = vni)
        assertEquals(HardwareKey.LETTER, route('a', composing = false))
        assertEquals(HardwareKey.PASS, route('c', command = true))
        assertEquals(HardwareKey.SPACE, route(' '))
        assertEquals(HardwareKey.PASS, route(' ', composing = false))
        assertEquals(HardwareKey.SYMBOL, route('.'))
        assertEquals(HardwareKey.PASS, route('.', composing = false))
        assertEquals(HardwareKey.LETTER, route('1', vni = true))
        assertEquals(HardwareKey.SYMBOL, route('1'))
        assertEquals(
            HardwareKey.BACKSPACE,
            TypingAssists.routeHardware(0, isBackspace = true, command = false, composing = true, vni = false)
        )
    }
}
