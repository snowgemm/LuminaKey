package com.example

import com.example.data.InputMethodMode
import com.example.data.LanguageMode
import com.example.data.TextShortcut
import com.example.engine.VietnameseInputEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class VietnameseInputEngineTest {

    private fun typeWord(input: String, mode: InputMethodMode): String {
        var word = ""
        for (ch in input) {
            word = VietnameseInputEngine.processChar(word, ch, mode, LanguageMode.VI)
        }
        return word
    }

    @Test
    fun telexVietnameseWordsTransformAccurately() {
        assertEquals("tiếng", typeWord("tieengs", InputMethodMode.TELEX))
        assertEquals("Việt", typeWord("Vieetj", InputMethodMode.TELEX))
        assertEquals("được", typeWord("dduwowcj", InputMethodMode.TELEX))
        assertEquals("được", typeWord("dduowcj", InputMethodMode.TELEX))
        assertEquals("người", typeWord("nguwoif", InputMethodMode.TELEX))
        assertEquals("người", typeWord("nguowif", InputMethodMode.TELEX))
        assertEquals("người", typeWord("nguwowif", InputMethodMode.TELEX))
        assertEquals("hoà", typeWord("hoaf", InputMethodMode.TELEX))
        assertEquals("ăn", typeWord("awn", InputMethodMode.TELEX))
        assertEquals("đẹp", typeWord("ddepj", InputMethodMode.TELEX))
    }

    @Test
    fun vniVietnameseWordsTransformAccurately() {
        assertEquals("tiếng", typeWord("tie6ng1", InputMethodMode.VNI))
        assertEquals("Việt", typeWord("Vie6t5", InputMethodMode.VNI))
        assertEquals("được", typeWord("d9uo7c5", InputMethodMode.VNI))
        assertEquals("người", typeWord("nguo7i2", InputMethodMode.VNI))
        assertEquals("ăn", typeWord("a8n", InputMethodMode.VNI))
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
}
