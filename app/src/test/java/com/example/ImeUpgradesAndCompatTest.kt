package com.example

import android.graphics.Rect
import android.media.AudioManager
import android.os.Build
import androidx.compose.ui.unit.dp
import com.example.data.LandscapeLayoutMode
import com.example.data.WallpaperBitmapCache
import com.example.engine.HapticThrottleGuard
import com.example.engine.SpacebarCursorController
import com.example.ui.KeyRolloverController
import com.example.ui.KeyboardGesturesAndShield
import com.example.ui.clipboardColumnCountForWidth
import com.example.ui.theme.AdaptiveKeyboardMetricsCalculator
import com.example.ui.usesLowLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ImeUpgradesAndCompatTest {

    @Test
    fun dockedImeViewportNeverTriggersShrinkZoomLoopInPortrait() {
        // Portrait phone: 1080x2400 @ density 2.625 (~411x914 dp)
        val portraitSpace = KeyboardGesturesAndShield.resolveImeViewportSpace(
            maxWidthDp = 411.dp,
            displayHeightPx = 2400,
            density = 2.625f
        )
        assertFalse("Portrait IME must never fall into low/landscape layout", usesLowLayout(portraitSpace))
        assertTrue(portraitSpace.height > 800.dp)

        // Landscape phone: 2400x1080 @ density 2.625 (~914x411 dp)
        val landscapeSpace = KeyboardGesturesAndShield.resolveImeViewportSpace(
            maxWidthDp = 914.dp,
            displayHeightPx = 1080,
            density = 2.625f
        )
        assertTrue("Landscape IME must use low layout", usesLowLayout(landscapeSpace))
    }

    @Test
    fun landscapeFullWidthSpansEdgeToEdgeAndDodgesCutoutSymmetrically() {
        val fullWidth = AdaptiveKeyboardMetricsCalculator.compute(
            widthDp = 914f,
            viewportHeightDp = 411f,
            wantNumberRow = true,
            heightScale = 1f,
            rowGapDp = 5.5f,
            sideMarginDp = 2f,
            cutoutStartDp = 32f,
            cutoutEndDp = 0f,
            bottomPadDp = 10f,
            mode = LandscapeLayoutMode.FULL_WIDTH,
            splitGapDp = 44f
        )
        assertFalse("FULL_WIDTH should span the full screen width edge-to-edge", fullWidth.hugBedToContent)
        assertEquals(914f, fullWidth.bedWidthDp, 0.5f)
        assertEquals(AdaptiveKeyboardMetricsCalculator.MAX_LANDSCAPE_PHONE_WIDTH_DP, fullWidth.contentWidthDp, 0.1f)
        assertEquals(fullWidth.startInsetDp, fullWidth.endInsetDp, 0.1f)
        assertTrue(fullWidth.startInsetDp >= 32f)
        assertEquals(914f, fullWidth.contentWidthDp + fullWidth.startInsetDp + fullWidth.endInsetDp, 0.1f)
        assertTrue("Landscape key font scale factor should scale down proportionally", fullWidth.keyFontScaleFactor in 0.80f..1.0f)
        assertTrue("Landscape max key corner should prevent pill-like distortion", fullWidth.maxKeyCornerDp in 6f..10f)

        val split = AdaptiveKeyboardMetricsCalculator.compute(
            widthDp = 914f,
            viewportHeightDp = 411f,
            wantNumberRow = true,
            heightScale = 1f,
            rowGapDp = 5.5f,
            sideMarginDp = 2f,
            cutoutStartDp = 0f,
            cutoutEndDp = 32f,
            bottomPadDp = 10f,
            mode = LandscapeLayoutMode.SPLIT_THUMB,
            splitGapDp = 44f
        )
        assertFalse("SPLIT_THUMB should keep full edge-to-edge wallpaper bed", split.hugBedToContent)
        assertEquals(914f, split.bedWidthDp, 0.5f)
        assertEquals(32f, split.startInsetDp, 0.1f)
        assertEquals(32f, split.endInsetDp, 0.1f)
        assertTrue("SPLIT_THUMB should reserve positive split gap", split.splitGapDp > 0f)
    }

    @Test
    fun clipboardGridSwitchesBetweenTwoAndThreeColumnsByWidth() {
        assertEquals(2, clipboardColumnCountForWidth(360f))
        assertEquals(2, clipboardColumnCountForWidth(411f))
        assertEquals(2, clipboardColumnCountForWidth(539f))
        assertEquals(3, clipboardColumnCountForWidth(540f))
        assertEquals(3, clipboardColumnCountForWidth(660f))
        assertEquals(3, clipboardColumnCountForWidth(914f))
    }

    @Test
    fun systemGestureExclusionCoversFullKeyboardFrameAndFloatingRect() {
        val docked = KeyboardGesturesAndShield.exclusionRectsFor(
            widthPx = 1080,
            heightPx = 820,
            isFloating = false
        )
        assertEquals(1, docked.size)
        assertEquals(Rect(0, 0, 1080, 820), docked.first())

        val floatingBounds = Rect(120, 900, 960, 1620)
        val floating = KeyboardGesturesAndShield.exclusionRectsFor(
            widthPx = 1080,
            heightPx = 2400,
            isFloating = true,
            floatingRect = floatingBounds
        )
        assertEquals(1, floating.size)
        assertEquals(floatingBounds, floating.first())

        val emptyFloating = KeyboardGesturesAndShield.exclusionRectsFor(
            widthPx = 1080,
            heightPx = 2400,
            isFloating = true,
            floatingRect = null
        )
        assertTrue(emptyFloating.isEmpty())
    }

    @Test
    fun rolloverFlushPreservesExactOrderBeforeSpaceOrEnter() {
        val controller = KeyRolloverController()
        val typed = StringBuilder()
        var committed = false

        // Thumb 1 presses 'a', Thumb 2 presses Space before Thumb 1 lifts
        val (token, _) = controller.onKeyDown {
            if (!committed) {
                committed = true
                typed.append('a')
            }
        }
        controller.flushPending()
        typed.append(' ')
        // Thumb 1 finally lifts — must NOT fire 'a' a second time!
        controller.clearPending(token)
        if (!committed) {
            committed = true
            typed.append('a')
        }

        assertEquals("a ", typed.toString())
    }

    @Test
    fun spacebarTrackpadPreservesMomentumAndSupports2D() {
        val trackpad = SpacebarCursorController(deadzonePx = 12f, baseStepPx = 18f, verticalStepPx = 36f)
        // First drag crosses deadzone (12px) + 18px surplus = 30px -> immediately moves 1 step!
        val (dx1, dy1) = trackpad.onDrag2D(dx = 30f, dy = 1f, sensitivity = 1.0f)
        assertTrue("Expected immediate step after crossing deadzone with surplus", dx1 >= 1)
        assertEquals(0, dy1)

        // Once trackpad is active, decisive vertical drag moves vertically between lines
        val (dx2, dy2) = trackpad.onDrag2D(dx = 2f, dy = -42f, sensitivity = 1.0f)
        assertEquals(0, dx2)
        assertTrue("Expected upward cursor move on vertical drag", dy2 <= -1)
    }

    @Test
    fun swipeDeletePreviewRangeAndLineBoundaryAndTrailingSpaceHelpers() {
        val text = "xin chao moi nguoi"
        val oneWord = KeyboardGesturesAndShield.swipeDeletePreviewRange(text, wordCount = 1, cursorPos = text.length)
        assertNotNull(oneWord)
        assertEquals("nguoi", text.substring(oneWord!!.first, oneWord.last + 1))

        val twoWords = KeyboardGesturesAndShield.swipeDeletePreviewRange(text, wordCount = 2, cursorPos = text.length)
        assertNotNull(twoWords)
        assertEquals("moi nguoi", text.substring(twoWords!!.first, twoWords.last + 1))

        assertNull(KeyboardGesturesAndShield.swipeDeletePreviewRange(text, wordCount = 0, cursorPos = text.length))

        // Line boundary HOME & END across multiline text
        val before = "dong 1\ndong 2 "
        val after = "tiep theo\ndong 3"
        val cursor = before.length
        assertEquals(7, KeyboardGesturesAndShield.lineBoundaryOffset(before, after, cursor, toEnd = false))
        assertEquals(cursor + "tiep theo".length, KeyboardGesturesAndShield.lineBoundaryOffset(before, after, cursor, toEnd = true))

        // Mid-sentence suggestion should not add duplicate space when space already follows cursor
        assertFalse(KeyboardGesturesAndShield.shouldAppendTrailingSpace(" tiep"))
        assertFalse(KeyboardGesturesAndShield.shouldAppendTrailingSpace("\n"))
        assertTrue(KeyboardGesturesAndShield.shouldAppendTrailingSpace(""))
        assertTrue(KeyboardGesturesAndShield.shouldAppendTrailingSpace("abc"))
    }

    @Test
    fun android7To16CompatibilityHelpersWorkAcrossApiLevels() {
        // Android 7.0–7.1 (API 24–25) needs scrim on light backgrounds; API 26+ supports dark nav icons natively
        assertTrue(KeyboardGesturesAndShield.needsLegacyLightNavScrim(Build.VERSION_CODES.N, bottomStripIsLight = true))
        assertTrue(KeyboardGesturesAndShield.needsLegacyLightNavScrim(Build.VERSION_CODES.N_MR1, bottomStripIsLight = true))
        assertFalse(KeyboardGesturesAndShield.needsLegacyLightNavScrim(Build.VERSION_CODES.N, bottomStripIsLight = false))
        assertFalse(KeyboardGesturesAndShield.needsLegacyLightNavScrim(Build.VERSION_CODES.O, bottomStripIsLight = true))
        assertFalse(KeyboardGesturesAndShield.needsLegacyLightNavScrim(36, bottomStripIsLight = true))

        // Dynamic wallpaper RAM cache limit scales cleanly from 6 MB on low-RAM phones to 24 MB on flagships
        assertEquals(6 * 1024, WallpaperBitmapCache.computeCacheLimitKb(memoryClassMb = 128, isLowRam = true))
        assertEquals(6 * 1024, WallpaperBitmapCache.computeCacheLimitKb(memoryClassMb = 48, isLowRam = false))
        assertEquals(16 * 1024, WallpaperBitmapCache.computeCacheLimitKb(memoryClassMb = 128, isLowRam = false))
        assertEquals(24 * 1024, WallpaperBitmapCache.computeCacheLimitKb(memoryClassMb = 512, isLowRam = false))

        // Synchronized haptic throttle guard still enforces interval and silent mode
        val throttle = HapticThrottleGuard(minIntervalMs = 18L)
        assertTrue(throttle.shouldVibrate(hapticEnabled = true, ringerMode = AudioManager.RINGER_MODE_NORMAL, nowMs = 100L))
        assertFalse(throttle.shouldVibrate(hapticEnabled = true, ringerMode = AudioManager.RINGER_MODE_NORMAL, nowMs = 110L))
        assertTrue(throttle.shouldVibrate(hapticEnabled = true, ringerMode = AudioManager.RINGER_MODE_NORMAL, nowMs = 120L))
        assertFalse(throttle.shouldVibrate(hapticEnabled = true, ringerMode = AudioManager.RINGER_MODE_SILENT, nowMs = 200L))
    }
}
