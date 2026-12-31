package com.example

import android.view.inputmethod.EditorInfo
import com.example.data.ClipboardSmartChipType
import com.example.data.ClipboardSmartExtractor
import com.example.data.DailyPreset
import com.example.data.GboardFeaturePrefs
import com.example.data.GboardToolId
import com.example.data.KeyboardRepository
import com.example.data.KeyboardSettings
import com.example.data.KeyboardVisualStyle
import com.example.data.LandscapeLayoutMode
import com.example.data.LanguageMode
import com.example.data.ThemeMode
import com.example.data.community.SharedLookCodec
import com.example.engine.InputConnectionQuirks
import com.example.engine.VietnameseDictionary
import com.example.ui.ToolDragSource
import com.example.ui.ToolsDragCoordinator
import com.example.ui.theme.AdaptiveKeyboardMetricsCalculator
import com.example.ui.theme.ThemeChoice
import com.example.ui.theme.themeChoice
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SymmetryAndFixesTest {

    @Test
    fun diagnosticReportAndIsoDatesDoNotProduceFalseOtpOrDateChips() {
        val diagnostic = """
            === LuminaKey Diagnostic Report ===
            App: 2.0.2 (code 20036)
            Android: 13 (API 33)
            Device: OPPO CPH2237
            SafeMode: false (auto=false)
            Entries: 9
            --- #1 [HANDLED] 2026-12-28 01:24:29 (NavigationBarStyle.measure) ---
            LeftCompositionCancellationException: The coroutine scope left the composition
        """.trimIndent()

        val chips = ClipboardSmartExtractor.extractSmartChips(diagnostic)
        assertTrue("Long diagnostic log must not produce false OTP chips", chips.none { it.type == ClipboardSmartChipType.OTP })
        assertTrue("ISO date 2026-12-28 must not produce false date chip 12-28", chips.none { it.pastePayload == "12-28" })

        val (freshLabel, freshPayload) = ClipboardSmartExtractor.buildFreshBarChip(diagnostic)
        assertEquals(diagnostic, freshPayload)
        assertTrue(freshLabel.isNotBlank())
        assertFalse("Fresh clipboard chip should never be mislabeled as OTP", freshLabel.startsWith("OTP:"))
    }

    @Test
    fun realOtpSmsStillExtractsOtpCleanly() {
        val sms = "Ma xac thuc OTP cua ban la 482910. Khong chia se ma nay."
        val chips = ClipboardSmartExtractor.extractSmartChips(sms)
        val otp = chips.firstOrNull { it.type == ClipboardSmartChipType.OTP }
        assertEquals("482910", otp?.pastePayload)
    }

    @Test
    fun vietnameseBigramsAndMidSentenceContinuationNeverCollapseToEmpty() {
        val afterTrai = VietnameseDictionary.getSuggestions(
            fullText = "trải ",
            composingWord = "",
            shortcuts = emptyList(),
            languageMode = LanguageMode.VI,
            autoSpellCheck = true
        )
        assertTrue("Expected 'nghiệm' after 'trải', got $afterTrai", afterTrai.contains("nghiệm"))

        val afterNguoi = VietnameseDictionary.getSuggestions(
            fullText = "người ",
            composingWord = "",
            shortcuts = emptyList(),
            languageMode = LanguageMode.VI,
            autoSpellCheck = true
        )
        assertTrue("Expected 'dùng' after 'người', got $afterNguoi", afterNguoi.contains("dùng"))

        val afterUnknownMidSentence = VietnameseDictionary.getSuggestions(
            fullText = "xyzquang ",
            composingWord = "",
            shortcuts = emptyList(),
            languageMode = LanguageMode.VI,
            autoSpellCheck = true
        )
        assertTrue("Mid-sentence fallback must keep suggestion bar active", afterUnknownMidSentence.isNotEmpty())

        val afterSentenceEnd = VietnameseDictionary.getSuggestions(
            fullText = "xong. ",
            composingWord = "",
            shortcuts = emptyList(),
            languageMode = LanguageMode.VI,
            autoSpellCheck = true
        )
        assertTrue("After sentence punctuation, next-word suggestions may be empty", afterSentenceEnd.isEmpty())

        assertNull("Vinglish 'rust' should not be auto-corrected", VietnameseDictionary.suggestAutoCorrection("rust", LanguageMode.VI_EN))
        assertNull("Vinglish 'lag' should not be auto-corrected", VietnameseDictionary.suggestAutoCorrection("lag", LanguageMode.VI_EN))
    }

    @Test
    fun incognitoEditorDetectionWorksAcrossFlagsAndPrivateOptions() {
        val flagOnly = EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
        assertTrue(InputConnectionQuirks.isPrivateIncognitoEditor(flagOnly, null, sdkInt = 33))
        assertFalse(InputConnectionQuirks.isPrivateIncognitoEditor(0, null, sdkInt = 33))
        assertTrue(InputConnectionQuirks.isPrivateIncognitoEditor(0, "com.android.chrome.incognito", sdkInt = 33))
        assertTrue(InputConnectionQuirks.isPrivateIncognitoEditor(0, "org.mozilla.fenix.private_mode=true", sdkInt = 33))
        assertTrue(InputConnectionQuirks.isPrivateIncognitoEditor(0, "noPersonalizedLearning", sdkInt = 25))
    }

    @Test
    fun landscapeMetricsUseBalancedSymmetricWidthAndDodgeCutoutSymmetrically() {
        val m = AdaptiveKeyboardMetricsCalculator.compute(
            widthDp = 880f,
            viewportHeightDp = 390f,
            wantNumberRow = true,
            heightScale = 1.0f,
            rowGapDp = 4f,
            sideMarginDp = 8f,
            cutoutStartDp = 24f,
            cutoutEndDp = 0f,
            bottomPadDp = 8f,
            mode = LandscapeLayoutMode.FULL_WIDTH,
            splitGapDp = 64f
        )
        assertEquals(m.startInsetDp, m.endInsetDp, 0.01f)
        assertTrue(m.startInsetDp >= 24f)
        assertEquals(AdaptiveKeyboardMetricsCalculator.MAX_LANDSCAPE_PHONE_WIDTH_DP, m.contentWidthDp, 0.01f)
        assertEquals(880f, m.contentWidthDp + m.startInsetDp + m.endInsetDp, 0.05f)
        assertEquals(880f, m.bedWidthDp, 0.01f)
        assertTrue(m.maxKeyCornerDp in 6f..10f)
    }

    @Test
    fun quickToolsDragResolveDropHandlesPinReorderUnpinAndGridSwap() {
        val initialPinned = listOf(GboardToolId.CLIPBOARD, GboardToolId.NUMPAD)
        val initialOrder = GboardToolId.entries.toList()

        // 1. Drag from Grid onto TopStrip at slot 1 -> pins tool at slot 1
        val pinned = ToolsDragCoordinator.resolveDrop(
            tool = GboardToolId.TRANSLATE,
            source = ToolDragSource.TOOLS_GRID,
            targetStripSlot = 1,
            targetGridTool = null,
            unpinToGrid = false,
            currentPinned = initialPinned,
            currentOrder = initialOrder
        )!!
        assertEquals(listOf(GboardToolId.CLIPBOARD, GboardToolId.TRANSLATE, GboardToolId.NUMPAD), pinned.first)

        // 2. Reorder inside TopStrip
        val reordered = ToolsDragCoordinator.resolveDrop(
            tool = GboardToolId.NUMPAD,
            source = ToolDragSource.TOP_STRIP,
            targetStripSlot = 0,
            targetGridTool = null,
            unpinToGrid = false,
            currentPinned = pinned.first,
            currentOrder = initialOrder
        )!!
        assertEquals(listOf(GboardToolId.NUMPAD, GboardToolId.CLIPBOARD, GboardToolId.TRANSLATE), reordered.first)

        // 3. Unpin from TopStrip to Grid (never drops below 1)
        val unpinned = ToolsDragCoordinator.resolveDrop(
            tool = GboardToolId.TRANSLATE,
            source = ToolDragSource.TOP_STRIP,
            targetStripSlot = null,
            targetGridTool = null,
            unpinToGrid = true,
            currentPinned = reordered.first,
            currentOrder = initialOrder
        )!!
        assertEquals(listOf(GboardToolId.NUMPAD, GboardToolId.CLIPBOARD), unpinned.first)

        val cannotUnpinLast = ToolsDragCoordinator.resolveDrop(
            tool = GboardToolId.CLIPBOARD,
            source = ToolDragSource.TOP_STRIP,
            targetStripSlot = null,
            targetGridTool = null,
            unpinToGrid = true,
            currentPinned = listOf(GboardToolId.CLIPBOARD),
            currentOrder = initialOrder
        )
        assertEquals(null, cannotUnpinLast)
    }

    @Test
    fun dailyPresetsApplyAndMatchWithoutOverwritingUserTheme() {
        val customSettings = KeyboardSettings(
            themeMode = ThemeMode.CUSTOM.name,
            selectedPresetId = "b_hong",
            customAccentHex = "#FF8800"
        )
        val customPrefs = GboardFeaturePrefs(
            visualStyle = KeyboardVisualStyle.CUSTOM_WALLPAPER.name,
            wallpaperImagePath = "/tmp/my_photo.jpg",
            wallpaperTintHex = "#112233"
        )

        DailyPreset.entries.forEach { preset ->
            val nextS = preset.applyTo(customSettings)
            val nextP = preset.applyTo(customPrefs)
            assertTrue("Preset ${preset.name} must match after apply", preset.matches(nextS, nextP))
            assertEquals(ThemeMode.CUSTOM.name, nextS.themeMode)
            assertEquals("#FF8800", nextS.customAccentHex)
            assertEquals("/tmp/my_photo.jpg", nextP.wallpaperImagePath)
        }
    }

    @Test
    fun customPhotoCommunityShareNeverFallsBackToStaleBuiltInPreset() {
        val settings = KeyboardSettings(
            themeMode = ThemeMode.PRESET.name,
            selectedPresetId = "a_vang",
            customAccentHex = "#FFC27A"
        )
        val prefs = GboardFeaturePrefs(
            visualStyle = KeyboardVisualStyle.CUSTOM_WALLPAPER.name,
            wallpaperImagePath = "/data/user/0/app/files/my_wallpaper.webp",
            wallpaperTintHex = "#202826",
            customKeyFillHex = "#34423E",
            customKeyTextHex = "#FFFFFF"
        )

        val encoded = SharedLookCodec.encode("Anh rieng", settings, prefs)
        val decoded = com.example.data.community.SharedLook(
            theme = com.example.data.CommunityTheme(),
            look = encoded
        ).saved()!!
        assertEquals(ThemeMode.CUSTOM.name, decoded.settings.themeMode)
        assertEquals("", decoded.settings.selectedPresetId)

        // Even before photo chunks download (blank wallpaperImagePath), themeChoice must resolve to Custom, never Row("a_vang")
        val previewChoice = themeChoice(decoded.settings, decoded.prefs.copy(wallpaperImagePath = ""))
        assertEquals(ThemeChoice.Custom, previewChoice)
        assertNotEquals(ThemeChoice.Photo, previewChoice)
    }

    @Test
    fun dualAdminEmailsRequireVerifiedEmailAndCaseInsensitiveMatch() {
        assertTrue(KeyboardRepository.isAppAdminEmail("drakevnmc1@gmail.com", emailVerified = true))
        assertTrue(KeyboardRepository.isAppAdminEmail("SN2429490@GMAIL.COM", emailVerified = true))
        assertFalse(KeyboardRepository.isAppAdminEmail("drakevnmc1@gmail.com", emailVerified = false))
        assertFalse(KeyboardRepository.isAppAdminEmail("other@gmail.com", emailVerified = true))
        assertFalse(KeyboardRepository.isAppAdminEmail(null, emailVerified = true))
    }
}
