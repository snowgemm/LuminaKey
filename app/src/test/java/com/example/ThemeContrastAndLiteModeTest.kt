package com.example

import com.example.ui.options.EditorTab
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import com.example.data.CuratedCommunityThemes
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.data.KeyboardVisualStyle
import com.example.data.PhotoPixels
import com.example.data.ThemeMode
import com.example.ui.SettingsGroup
import com.example.ui.SettingsIndex
import com.example.ui.theme.LuminaThemes
import com.example.ui.theme.LuminaTokens
import com.example.ui.theme.MIN_TEXT_CONTRAST
import com.example.ui.theme.ThemeChoice
import com.example.ui.theme.contrast
import com.example.ui.theme.deriveTokens
import com.example.ui.theme.photoCrop
import com.example.ui.theme.photoShade
import com.example.ui.theme.TextBand
import com.example.ui.theme.shadeColor
import com.example.ui.theme.resolveIsLiteMode
import com.example.ui.theme.resolveKeyboardTokens
import com.example.ui.theme.themeChoice
import com.example.ui.theme.toHex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastAndLiteModeTest {

    private fun assertReadable(name: String, t: LuminaTokens, bed: Color = t.bed) {
        val pairs = listOf(
            Triple("chữ trên phím", t.ink, t.key.compositeOver(bed)),
            Triple("chữ trên phím chức năng", t.ink, t.fnKey.compositeOver(bed)),
            Triple("chữ trên nền", t.ink, bed),
            Triple("chữ phụ trên nền", t.ink2, bed),
            Triple("chữ phụ trên phím", t.ink2, t.key.compositeOver(bed)),
            Triple("màu nhấn", t.onAccent, t.accent)
        )
        pairs.forEach { (what, text, back) ->
            val ratio = contrast(text, back)
            assertTrue("$name, $what: ${"%.2f".format(ratio)}", ratio >= MIN_TEXT_CONTRAST)
        }
    }

    @Test
    fun appAndFlatColorsAreReadable() {
        assertReadable("Phẳng sáng", LuminaThemes.flatLight)
        assertReadable("Phẳng tối", LuminaThemes.flatDark)
        LuminaThemes.all.forEach {
            assertReadable("App sáng với ${it.id}", LuminaThemes.app(dark = false, keyboard = it.tokens))
            assertReadable("App tối với ${it.id}", LuminaThemes.app(dark = true, keyboard = it.tokens))
        }
    }

    @Test
    fun photoThemeIsReadableOnAnyPhoto() {
        listOf(Color.White, Color(0xFFFFF176), Color(0xFF80DEEA), Color.Gray, Color.Black).forEach { photo ->
            listOf(0.05f, 0.36f, 0.85f).forEach { wanted ->
                val tokens = LuminaThemes.userPhoto(GboardFeaturePrefs(wallpaperImagePath = "/anh.jpg", wallpaperDimAlpha = wanted))
                val pixels = PhotoPixels(8, 8, IntArray(64) { photo.toArgb() })
                val band = TextBand(0f, 1f, tokens.ink2, listOf(Color.Transparent, tokens.key, tokens.fnKey))
                photoShade(pixels, photoCrop(8, 8, 8f, 8f, 0.5f, 1f), tokens, wanted, wanted, listOf(band)).forEach { (_, alpha) ->
                    assertTrue(alpha >= wanted - 0.001f)
                    assertReadable("Ảnh ${photo.toHex()} phủ $wanted", tokens, shadeColor(tokens).copy(alpha = alpha).compositeOver(photo))
                }
            }
        }
    }

    @Test
    fun anyChosenColorsStayReadable() {
        val colors = listOf(
            Color.White, Color.Black, Color.Gray, Color.Red, Color.Yellow, Color.Blue, Color(0xFF7F8C8D), Color(0xFFDDE5F1), Color(0xFF24365C)
        )
        for (bed in colors) for (key in colors) for (accent in colors) for (ink in listOf(Color.White, Color.Black, Color.Gray)) {
            assertReadable("${bed.toHex()} ${key.toHex()} ${accent.toHex()}", deriveTokens(bed, key, accent, ink))
        }
        CuratedCommunityThemes.featured.forEach { theme ->
            val settings = KeyboardSettings(themeMode = ThemeMode.CUSTOM.name, customAccentHex = theme.accentHex)
            val prefs = GboardFeaturePrefs(
                wallpaperTintHex = theme.tintHex, customKeyFillHex = theme.keyFillHex, customKeyTextHex = theme.keyTextHex
            )
            assertReadable(theme.name, resolveKeyboardTokens(settings, prefs, systemDark = false))
        }
    }

    @Test
    fun themesSavedByOldVersionsMapToTheNearestOne() {
        val expected = mapOf(
            "den_vang" to "a_vang", "men_lam" to "d_xanh", "la_chuoi" to "a_luc", "hoa_sen" to "b_hong", "than" to "c_den", "gach_nung" to "a_luc",
            "arctic_crystal" to "d_xanh", "obsidian_liquid" to "c_den", "jade_mist" to "a_luc", "tet_blossom" to "a_luc",
            "lotus_pink" to "b_hong", "amber_glass" to "a_vang", "không có thật" to "a_luc", "" to "a_luc"
        )
        expected.forEach { (old, new) ->
            val settings = KeyboardSettings(themeMode = ThemeMode.PRESET.name, selectedPresetId = old)
            assertEquals(ThemeChoice.Row(LuminaThemes.byId(new)), themeChoice(settings, GboardFeaturePrefs()))
            assertEquals(new, LuminaThemes.byId(old).id)
        }
        val oled = GboardFeaturePrefs(visualStyle = KeyboardVisualStyle.OLED_DARK.name)
        assertEquals(LuminaThemes.byId("c_den").tokens, resolveKeyboardTokens(KeyboardSettings(), oled, systemDark = false))
        // Ảnh có sẵn của bản cũ không còn nên không được rơi vào chủ đề ảnh trống.
        val lostPhoto = GboardFeaturePrefs(visualStyle = KeyboardVisualStyle.CUSTOM_WALLPAPER.name, wallpaperPresetId = "aurora_glass")
        assertEquals(ThemeChoice.Row(LuminaThemes.default), themeChoice(KeyboardSettings(), lostPhoto))
    }

    @Test
    fun customThemeKeepsItsSavedDarkness() {
        val settings = KeyboardSettings(themeMode = ThemeMode.CUSTOM.name, customAccentHex = "#2563EB")
        assertTrue(resolveKeyboardTokens(settings, GboardFeaturePrefs(customThemeDarkSurface = true), systemDark = false).isDark)
        assertFalse(resolveKeyboardTokens(settings, GboardFeaturePrefs(customThemeDarkSurface = false), systemDark = true).isDark)
    }

    @Test
    fun newInstallsStartWithTheGreenPhoto() {
        assertEquals("a_luc", LuminaThemes.default.id)
        listOf(true, false).forEach { dark ->
            assertEquals(LuminaThemes.default.tokens, resolveKeyboardTokens(KeyboardSettings(), GboardFeaturePrefs(), systemDark = dark))
        }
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
    fun settingsSearchIgnoresDiacritics() {
        assertEquals(EditorTab.TOUCH, SettingsIndex.find("rung").first().tab)
        assertEquals(SettingsIndex.find("bỏ dấu"), SettingsIndex.find("bo dau"))
        assertTrue(SettingsIndex.find("BO DAU").any { it.title == "Bỏ dấu kiểu mới" })
        assertTrue(SettingsIndex.find("đăng nhập").any { it.group == SettingsGroup.PRIVACY })
        assertTrue(SettingsIndex.find("  ").isEmpty())
    }
}
