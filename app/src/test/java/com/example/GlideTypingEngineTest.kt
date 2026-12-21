package com.example

import com.example.data.LanguageMode
import com.example.engine.GlideTypingEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlideTypingEngineTest {

    @Test
    fun decodeVietnameseChaoWithDiacritics() {
        val result = GlideTypingEngine.decode(
            traversedKeys = listOf('c', 'v', 'g', 'h', 'j', 'a', 's', 'o'),
            languageMode = LanguageMode.VI,
            capitalizeFirst = false
        )
        assertTrue("Expected 'chào' in $result", result.contains("chào"))
        assertEquals("chào", result.first())
    }

    @Test
    fun decodeVietnameseVietCapitalized() {
        val result = GlideTypingEngine.decode(
            traversedKeys = listOf('v', 'i', 'e', 'r', 't'),
            languageMode = LanguageMode.VI,
            capitalizeFirst = true
        )
        assertTrue("Expected 'Việt' in $result", result.contains("Việt"))
        assertEquals("Việt", result.first())
    }

    @Test
    fun decodeEnglishHelloAndKeyboard() {
        val hello = GlideTypingEngine.decode(
            traversedKeys = listOf('h', 'e', 'r', 'l', 'o'),
            languageMode = LanguageMode.EN,
            capitalizeFirst = false
        )
        assertEquals("hello", hello.first())

        val keyboard = GlideTypingEngine.decode(
            traversedKeys = listOf('k', 'e', 'y', 'b', 'o', 'a', 'r', 'd'),
            languageMode = LanguageMode.EN,
            capitalizeFirst = false
        )
        assertEquals("keyboard", keyboard.first())
    }

    @Test
    fun singleKeyDoesNotEmitGlideWord() {
        val single = GlideTypingEngine.decode(
            traversedKeys = listOf('a'),
            languageMode = LanguageMode.VI_EN,
            capitalizeFirst = false
        )
        assertTrue(single.isEmpty())
    }
}
