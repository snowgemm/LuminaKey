package com.example

import com.example.engine.PersonalLearningEngine
import com.example.engine.VietnameseDictionary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalLearningAndEmoji2027Test {

    @Test
    fun personalLearningRanksByFrequencyRecencyAndTrigrams() {
        val engine = PersonalLearningEngine()
        val t0 = 1_700_000_000L

        // Learn Viet-Eng code-switching & trigrams
        engine.recordCommitted("mail", prevWord = "check", prevPrevWord = "em", nowEpochSec = t0)
        engine.recordCommitted("mail", prevWord = "check", prevPrevWord = "em", nowEpochSec = t0 + 10)
        engine.recordCommitted("lại", prevWord = "check", prevPrevWord = "anh", nowEpochSec = t0 + 20)

        val afterEmCheck = engine.topNextWords("check", "em", limit = 3, nowEpochSec = t0 + 30)
        assertEquals("mail", afterEmCheck.firstOrNull())

        val afterAnhCheck = engine.topNextWords("check", "anh", limit = 3, nowEpochSec = t0 + 30)
        assertEquals("lại", afterAnhCheck.firstOrNull())

        // Negative feedback demotion
        engine.demoteSuggestion("mail", prevWord = "check", nowEpochSec = t0 + 40)
        engine.demoteSuggestion("mail", prevWord = "check", nowEpochSec = t0 + 50)
        assertTrue(engine.isDemoted("mail"))
        val afterDemote = engine.topNextWords("check", "em", limit = 3, nowEpochSec = t0 + 60)
        assertFalse("mail" in afterDemote)
    }

    @Test
    fun personalLearningStrictPrivacyGuardBlocksOtpsUrlsEmailsAndPasswords() {
        assertFalse(PersonalLearningEngine.isSafeToLearn("123456"))
        assertFalse(PersonalLearningEngine.isSafeToLearn("user@gmail.com"))
        assertFalse(PersonalLearningEngine.isSafeToLearn("https://lumina.vn"))
        assertFalse(PersonalLearningEngine.isSafeToLearn("Pass@123!"))
        assertFalse(PersonalLearningEngine.isSafeToLearn("a"))
        assertTrue(PersonalLearningEngine.isSafeToLearn("LuminaKey"))
        assertTrue(PersonalLearningEngine.isSafeToLearn("trà"))
        assertTrue(PersonalLearningEngine.isSafeToLearn("你好"))
        assertTrue(PersonalLearningEngine.isSafeToLearn("감사합니다"))
    }

    @Test
    fun contextExtractorReadsLast3WordsWithoutCrossingSentenceBoundary() {
        assertEquals(
            listOf("chúc", "mừng", "năm"),
            PersonalLearningEngine.extractLastWordsBeforeCursor("Xin chào. chúc mừng năm ", 3)
        )
        assertEquals(
            listOf("đi", "chill"),
            PersonalLearningEngine.extractLastWordsBeforeCursor("Tối nay đi chill", 2)
        )
    }

    @Test
    fun emojiPredictionMatches1To4WordPhrasesWithExactReplaceLength() {
        // 1-word diacritic-strict match: trống -> 🥁, while trong -> null
        val drum = VietnameseDictionary.predictEmojiMatch("đánh ", "trống")
        assertNotNull(drum)
        assertEquals("🥁", drum!!.emoji)
        assertEquals("đánh trống", drum.matchedPhrase)
        assertEquals(2, drum.wordCount)

        val singleDrum = VietnameseDictionary.predictEmojiMatch("cái ", "trống")
        assertNotNull(singleDrum)
        assertEquals("🥁", singleDrum!!.emoji)
        assertEquals(1, singleDrum.wordCount)
        assertEquals("trống".length, singleDrum.replaceChars)

        assertNull(VietnameseDictionary.predictEmojiMatch("bên ", "trong"))

        // 2-word phrase: trà sữa -> 🧋
        val milkTea = VietnameseDictionary.predictEmojiMatch("đi uống trà ", "sữa")
        assertNotNull(milkTea)
        assertEquals("🧋", milkTea!!.emoji)
        assertEquals("uống trà sữa", milkTea.matchedPhrase)
        assertEquals(3, milkTea.wordCount)
        assertEquals("uống trà sữa".length, milkTea.replaceChars)

        // 4-word phrase: chúc mừng năm mới -> 🎆
        val newYear = VietnameseDictionary.predictEmojiMatch("chúc mừng năm ", "mới")
        assertNotNull(newYear)
        assertEquals("🎆", newYear!!.emoji)
        assertEquals("chúc mừng năm mới", newYear.matchedPhrase)
        assertEquals("chúc mừng năm mới".length, newYear.replaceChars)
    }
}
