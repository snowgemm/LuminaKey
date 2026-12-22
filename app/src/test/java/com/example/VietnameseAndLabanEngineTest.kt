package com.example

import com.example.data.InputMethodMode
import com.example.data.LanguageMode
import com.example.engine.VietnameseCompositionState
import com.example.engine.VietnameseInputEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VietnameseAndLabanEngineTest {

    private fun typeWithOptions(
        input: String,
        telexAdvanced: Boolean = false,
        consonantShorthand: Boolean = false
    ): String {
        var state = VietnameseCompositionState()
        for (ch in input) {
            state = VietnameseInputEngine.processKey(
                state = state,
                typedChar = ch,
                mode = InputMethodMode.TELEX,
                languageMode = LanguageMode.VI_EN,
                modernTonePlacement = true,
                autoRestoreEnglish = true,
                telexAdvancedEnabled = telexAdvanced,
                consonantShorthandEnabled = consonantShorthand
            )
        }
        return state.displayText
    }

    @Test
    fun kBeforeYIsValidWhileGhAndNghRejectY() {
        // Bug #4 fix: k pairs with e/ê/i/y (kỹ), whereas gh/ngh strictly pair with e/ê/i (nghĩ), never y
        assertEquals("kỹ", typeWithOptions("kyx"))
        assertEquals("nghĩ", typeWithOptions("nghix"))
        assertEquals(false, VietnameseInputEngine.isValidVietnameseSyllable("nghỹ"))
        assertEquals(false, VietnameseInputEngine.isValidVietnameseSyllable("ghy"))
    }

    @Test
    fun shiftCaseCyclingWorksWithVietnameseDiacritics() {
        assertEquals("Xin Chào Việt Nam", VietnameseInputEngine.cycleTextCase("xin chào việt nam"))
        assertEquals("XIN CHÀO VIỆT NAM", VietnameseInputEngine.cycleTextCase("Xin Chào Việt Nam"))
        assertEquals("xin chào việt nam", VietnameseInputEngine.cycleTextCase("XIN CHÀO VIỆT NAM"))
    }

    @Test
    fun autoBracketsWrapsSelectionCleanly() {
        assertEquals("(LuminaKey)", VietnameseInputEngine.wrapWithBrackets("LuminaKey", '('))
        assertEquals("\"Xin chào\"", VietnameseInputEngine.wrapWithBrackets("Xin chào", '"'))
        assertEquals("[VIP]", VietnameseInputEngine.wrapWithBrackets("VIP", '['))
        assertNull(VietnameseInputEngine.wrapWithBrackets("test", 'a'))
    }

    @Test
    fun labanTelexAdvancedConvertsDoubleOnsetsAndEscapesOnThirdTap() {
        assertEquals("chào", typeWithOptions("ccaof", telexAdvanced = true))
        assertEquals("không", typeWithOptions("kkoong", telexAdvanced = true))
        assertEquals("người", typeWithOptions("nnuowif", telexAdvanced = true))
        assertEquals("thành", typeWithOptions("ttanhf", telexAdvanced = true))
        assertEquals("phải", typeWithOptions("ppair", telexAdvanced = true))
        // 3rd tap escapes cc+c -> cc
        assertEquals("cc", typeWithOptions("ccc", telexAdvanced = true))
    }

    @Test
    fun labanConsonantShorthandsExpandInitialAndFinalConsonants() {
        // Initial shorthands: f->ph, j->gi, w->qu
        assertEquals("phải", typeWithOptions("fair", consonantShorthand = true))
        assertEquals("gì", typeWithOptions("jif", consonantShorthand = true))
        assertEquals("quá", typeWithOptions("was", consonantShorthand = true))

        // Final shorthands on word commit: g->ng, h->nh, k->ch
        assertEquals("không", VietnameseInputEngine.expandFinalConsonantShorthand("khôg"))
        assertEquals("mình", VietnameseInputEngine.expandFinalConsonantShorthand("mìh"))
        assertEquals("thích", VietnameseInputEngine.expandFinalConsonantShorthand("thík"))
    }

    @Test
    fun labanDirectAccentBarAppliesTonesAndModifiers() {
        assertEquals("má", VietnameseInputEngine.applyDirectAccent("ma", 's'))
        assertEquals("mà", VietnameseInputEngine.applyDirectAccent("ma", 'f'))
        assertEquals("ma", VietnameseInputEngine.applyDirectAccent("má", 'z'))
        assertEquals("mô", VietnameseInputEngine.applyDirectAccent("mo", '^'))
        assertEquals("đang", VietnameseInputEngine.applyDirectAccent("dang", 'd'))
    }
}
