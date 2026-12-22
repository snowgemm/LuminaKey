package com.example

import androidx.compose.ui.graphics.luminance
import com.example.data.CuratedPresets
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.data.KeyboardVisualStyle
import com.example.data.ThemeMode
import com.example.ui.theme.resolveColorSchemeForTheme
import com.example.ui.theme.resolveEffectiveDark
import com.example.ui.theme.resolveIsLiteMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastAndLiteModeTest {

    @Test
    fun oledDarkForcesDarkPolarityEvenWithLightPreset() {
        val lightPreset = CuratedPresets.all.first { !it.darkSurface }
        val settings = KeyboardSettings(
            themeMode = ThemeMode.PRESET.name,
            selectedPresetId = lightPreset.id
        )
        val prefs = GboardFeaturePrefs(visualStyle = KeyboardVisualStyle.OLED_DARK.name)

        val effectiveDark = resolveEffectiveDark(settings, prefs, systemDarkTheme = false)
        assertTrue("OLED_DARK must always force dark polarity", effectiveDark)

        val scheme = resolveColorSchemeForTheme(settings, prefs, effectiveDark)
        assertTrue(
            "OLED_DARK onSurface must be bright light text (>0.7 luminance)",
            scheme.onSurface.luminance() > 0.7f
        )
        assertTrue(
            "OLED_DARK background must be pure/near black (<0.05 luminance)",
            scheme.background.luminance() < 0.05f
        )
    }

    @Test
    fun customThemeRespectsSavedDarkSurfaceFlag() {
        val settings = KeyboardSettings(
            themeMode = ThemeMode.CUSTOM.name,
            customAccentHex = "#2563EB"
        )
        val darkCustom = GboardFeaturePrefs(customThemeDarkSurface = true)
        val lightCustom = GboardFeaturePrefs(customThemeDarkSurface = false)

        assertTrue(resolveEffectiveDark(settings, darkCustom, systemDarkTheme = false))
        assertFalse(resolveEffectiveDark(settings, lightCustom, systemDarkTheme = true))
    }

    @Test
    fun highContrastSchemesGuaranteeMaximumContrast() {
        val settings = KeyboardSettings(themeMode = ThemeMode.SYSTEM_DYNAMIC.name)
        val prefs = GboardFeaturePrefs(visualStyle = KeyboardVisualStyle.HIGH_CONTRAST.name)

        val darkScheme = resolveColorSchemeForTheme(settings, prefs, effectiveDark = true)
        assertTrue(darkScheme.onSurface.luminance() > 0.9f)
        assertTrue(darkScheme.surface.luminance() < 0.05f)

        val lightScheme = resolveColorSchemeForTheme(settings, prefs, effectiveDark = false)
        assertTrue(lightScheme.onSurface.luminance() < 0.05f)
        assertTrue(lightScheme.surface.luminance() > 0.9f)
    }

    @Test
    fun liteModeIsStrictlyDecoupledFromEcoBatteryMode() {
        val ecoOnlyPrefs = GboardFeaturePrefs(
            litePerformanceMode = false,
            visualStyle = KeyboardVisualStyle.LIQUID_GLASS.name
        )
        assertFalse(
            "Disabling Lite Mode must NOT stay stuck in Lite Mode when Eco Battery is enabled",
            resolveIsLiteMode(ecoOnlyPrefs)
        )

        val liteEnabledPrefs = ecoOnlyPrefs.copy(litePerformanceMode = true)
        assertTrue(resolveIsLiteMode(liteEnabledPrefs))
    }

    @Test
    fun curatedPresetsIncludeFourVietnameseHeritageThemes() {
        val ids = CuratedPresets.all.map { it.id }.toSet()
        assertTrue("tet_blossom" in ids)
        assertTrue("lotus_pink" in ids)
        assertTrue("hoian_lantern" in ids)
        assertTrue("matcha_highland" in ids)
    }
}
