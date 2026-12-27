package com.example

import com.example.engine.DynamicHitboxDecoder
import com.example.engine.FastTextTables
import com.example.engine.PersonalizedSpatialModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class FastTextTablesTest {

    @Test
    fun asciiInputReturnsSameReferenceWithoutAllocation() {
        val plain = "hello_world"
        assertSame(plain, FastTextTables.stripDiacriticsFast(plain))
    }

    @Test
    fun vietnameseDiacriticsAndExoticUnicodeStripAccurately() {
        assertEquals("Tieng Viet", FastTextTables.stripDiacriticsFast("Tiếng Việt"))
        assertEquals("Duong di", FastTextTables.stripDiacriticsFast("Đường đi"))
        assertEquals("duoc nguoi", FastTextTables.stripDiacriticsFast("được người"))
        assertEquals("cafe resume", FastTextTables.stripDiacriticsFast("café résumé"))
    }

    @Test
    fun backwardSliceHelpersMatchExpectedTokens() {
        assertEquals("chào", FastTextTables.lastWordTrimmed("  Xin chào!!!  "))
        assertEquals("", FastTextTables.lastWordTrimmed("   ...   "))
        assertEquals("xin chào" to "bạn xin chào", FastTextTables.extractLast2And3WordsLower("  Bạn   Xin  Chào  "))
        assertEquals("xin chào" to "", FastTextTables.extractLast2And3WordsLower("Xin chào"))
        assertNull(FastTextTables.extractLast2And3WordsLower("chào"))
        assertTrue(FastTextTables.hasAtLeastWords("một hai ba", 3))
        assertFalse(FastTextTables.hasAtLeastWords("một   hai", 3))
        assertTrue(FastTextTables.combinedEndsWithEquals("125*4", "=  "))
        assertFalse(FastTextTables.combinedEndsWithEquals("125*4", "5"))
    }

    @Test
    fun flatDistanceMatrixAndSpatialModelRemainAccurate() {
        assertEquals(0f, DynamicHitboxDecoder.keyDistance('a', 'a'), 0.0001f)
        assertEquals(0f, DynamicHitboxDecoder.keyDistance('đ', 'd'), 0.0001f)
        assertEquals(
            DynamicHitboxDecoder.keyDistance('q', 'w'),
            DynamicHitboxDecoder.keyDistance('w', 'q'),
            0.0001f
        )
        assertEquals(1.0f, DynamicHitboxDecoder.keyDistance('q', 'w'), 0.001f)

        val model = PersonalizedSpatialModel()
        model.recordTapOffset('a', 0.2f, -0.1f)
        val exported = model.exportOffsets()
        assertEquals(1, exported.size)
        assertTrue(exported.containsKey('a'))
        assertTrue(model.gaussianProximity('a', 's') > model.gaussianProximity('a', 'p'))
    }
}
