package com.example

import com.example.data.LandscapeLayoutMode
import com.example.ui.theme.AdaptiveKeyboardMetricsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Bàn phím xoay ngang: trải đầy ảnh nền sát mép, không quá nửa màn hình, phím tự né lỗ camera từng bên. */
class LandscapeGeometryTest {
    private val screens = listOf(640f to 360f, 850f to 390f, 915f to 412f)

    private fun compute(
        width: Float, height: Float, start: Float = 0f, end: Float = 0f,
        mode: LandscapeLayoutMode = LandscapeLayoutMode.FULL_WIDTH, numberRow: Boolean = false, scale: Float = 1f
    ) = AdaptiveKeyboardMetricsCalculator.compute(
        widthDp = width, viewportHeightDp = height, wantNumberRow = numberRow, heightScale = scale, rowGapDp = 4f,
        sideMarginDp = 4f, cutoutStartDp = start, cutoutEndDp = end, bottomPadDp = 4f, mode = mode, splitGapDp = 80f
    )

    @Test
    fun neverTallerThanHalfTheScreen() {
        for ((width, height) in screens) for (mode in LandscapeLayoutMode.entries) for (numberRow in listOf(false, true)) {
            val metrics = compute(width, height, start = 40f, mode = mode, numberRow = numberRow, scale = 1.3f)
            assertTrue("$width x $height $mode $numberRow: ${metrics.totalHeightDp}", metrics.totalHeightDp <= height * 0.5f)
            assertTrue("phím đủ cao để bấm: ${metrics.keyHeightDp}", metrics.keyHeightDp >= 24f)
        }
    }

    @Test
    fun compactTranslateBarStillFitsInHalfTheScreen() {
        for ((width, height) in screens) {
            val metrics = AdaptiveKeyboardMetricsCalculator.compute(
                widthDp = width, viewportHeightDp = height, wantNumberRow = false, heightScale = 1.3f, rowGapDp = 4f,
                sideMarginDp = 4f, cutoutStartDp = 40f, cutoutEndDp = 0f, bottomPadDp = 4f,
                mode = LandscapeLayoutMode.FULL_WIDTH, splitGapDp = 80f, topBarDp = 56f
            )
            assertTrue("$width x $height: ${metrics.totalHeightDp}", metrics.totalHeightDp <= height * 0.5f)
        }
    }

    @Test
    fun cutoutDodgesSymmetricallyWhileBedStaysFullWidth() {
        for ((width, height) in screens) {
            val leftCutout = compute(width, height, start = 40f, end = 0f)
            assertTrue(leftCutout.startInsetDp >= 40f)
            assertEquals(leftCutout.startInsetDp, leftCutout.endInsetDp, 0.01f)
            assertEquals(width, leftCutout.bedWidthDp, 0.01f)
            assertFalse(leftCutout.hugBedToContent)
            assertTrue(leftCutout.contentWidthDp <= AdaptiveKeyboardMetricsCalculator.MAX_LANDSCAPE_PHONE_WIDTH_DP)
            assertEquals(width, leftCutout.contentWidthDp + leftCutout.startInsetDp + leftCutout.endInsetDp, 0.05f)

            val rightCutout = compute(width, height, start = 0f, end = 40f)
            assertEquals(rightCutout.startInsetDp, rightCutout.endInsetDp, 0.01f)
            assertTrue(rightCutout.endInsetDp >= 40f)
            assertEquals(width, rightCutout.bedWidthDp, 0.01f)
            assertEquals(leftCutout.contentWidthDp, rightCutout.contentWidthDp, 0.01f)
        }
    }

    @Test
    fun fullWidthAndSplitThumbModesAndLegacyFallback() {
        val full = compute(915f, 412f, mode = LandscapeLayoutMode.FULL_WIDTH)
        assertEquals(AdaptiveKeyboardMetricsCalculator.MAX_LANDSCAPE_PHONE_WIDTH_DP, full.contentWidthDp, 0.01f)
        assertEquals(full.startInsetDp, full.endInsetDp, 0.01f)
        assertEquals(915f, full.contentWidthDp + full.startInsetDp + full.endInsetDp, 0.05f)
        assertEquals(0f, full.splitGapDp, 0.01f)
        assertEquals(915f, full.bedWidthDp, 0.01f)

        val tablet = compute(1280f, 800f, mode = LandscapeLayoutMode.FULL_WIDTH)
        assertEquals(AdaptiveKeyboardMetricsCalculator.MAX_LANDSCAPE_PHONE_WIDTH_DP, tablet.contentWidthDp, 0.01f)
        assertEquals(tablet.startInsetDp, tablet.endInsetDp, 0.01f)

        val split = compute(915f, 412f, mode = LandscapeLayoutMode.SPLIT_THUMB)
        assertEquals(915f, split.bedWidthDp, 0.01f)
        assertEquals(split.startInsetDp, split.endInsetDp, 0.01f)
        assertFalse(split.hugBedToContent)
        assertTrue("SPLIT_THUMB should reserve positive split gap", split.splitGapDp > 0f)

        // Legacy preference value falls back gracefully without crashing
        assertEquals(LandscapeLayoutMode.FULL_WIDTH, LandscapeLayoutMode.fromRaw("CENTERED_COMPACT"))
        assertEquals(LandscapeLayoutMode.FULL_WIDTH, LandscapeLayoutMode.fromRaw("UNKNOWN_MODE"))
        assertEquals(LandscapeLayoutMode.SPLIT_THUMB, LandscapeLayoutMode.fromRaw("SPLIT_THUMB"))
    }
}
