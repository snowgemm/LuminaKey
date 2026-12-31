package com.example

import com.example.engine.KeyboardLanguage
import com.example.engine.MultiLangLexiconStore
import com.example.engine.RustCore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RustCoreFallbackTest {

    @Test
    fun shortKeysStayOnTheKotlinPath() {
        assertNull(RustCore.normalizeEuropeanKey("école"))
        assertNull(RustCore.normalizeEuropeanKey("für"))
    }

    @Test
    fun rejectsUnknownNativeApiVersions() {
        assertTrue(RustCore.isCompatibleApi(RustCore.API_VERSION))
        assertFalse(RustCore.isCompatibleApi(null))
        assertFalse(RustCore.isCompatibleApi(0))
        assertFalse(RustCore.isCompatibleApi(RustCore.API_VERSION + 1))
    }

    @Test
    fun rejectsUnpairedUtf16SurrogatesBeforeCrossingJni() {
        assertFalse(RustCore.isWellFormedUtf16("long phrase with lone \uD800 surrogate"))
        assertFalse(RustCore.isWellFormedUtf16("long phrase with lone \uDC00 surrogate"))
        assertTrue(RustCore.isWellFormedUtf16("long phrase with 🙂 valid pair"))
    }

    @Test
    fun longFrenchKeyFallsBackToKotlinWhenNativeLibraryIsUnavailable() {
        val input = "français déjà vu café crème; l'œuvre coûte €"
        assertEquals(
            "francais deja vu cafe creme; l'oeuvre coute €",
            MultiLangLexiconStore.normalizeKeyForIndex(KeyboardLanguage.FR, input)
        )
    }

    @Test
    fun longGermanKeyPreservesExpansionBehavior() {
        val input = "straße für große öl und schönheit"
        assertEquals(
            "strasse fur grosse ol und schonheit",
            MultiLangLexiconStore.normalizeKeyForIndex(KeyboardLanguage.DE, input)
        )
    }

    @Test
    fun longSpanishKeyPreservesTildeAndDiaeresisMapping() {
        val input = "mañana pingüino corazón y canción"
        assertEquals(
            "manana pinguino corazon y cancion",
            MultiLangLexiconStore.normalizeKeyForIndex(KeyboardLanguage.ES, input)
        )
    }


    @Test
    fun longPredictionQueryStaysOnTheKotlinPath() {
        val input = "français déjà vu café crème; l'œuvre coûte €"
        assertEquals(
            "francais deja vu cafe creme; l'oeuvre coute €",
            MultiLangLexiconStore.normalizeKey(KeyboardLanguage.FR, input)
        )
    }

    @Test
    fun nonEuropeanLanguagesKeepTheirCurrentNormalization() {
        val input = "français mañana pingüino corazón"
        assertEquals(input, MultiLangLexiconStore.normalizeKeyForIndex(KeyboardLanguage.ZH, input))
    }
}
