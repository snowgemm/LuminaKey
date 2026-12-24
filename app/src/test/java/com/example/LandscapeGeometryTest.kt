package com.example

import com.example.data.LandscapeLayoutMode
import com.example.ui.theme.AdaptiveKeyboardMetricsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Bàn phím xoay ngang: không quá nửa màn hình, hai lề bằng nhau, né lỗ camera 40dp ở bất kỳ bên nào. */
class LandscapeGeometryTest {
    private val screens = listOf(640f to 360f, 850f to 390f, 915f to 412f)

    private fun compute(
        width: Float, height: Float, start: Float = 0f, end: Float = 0f,
        mode: LandscapeLayoutMode = LandscapeLayoutMode.CENTERED_COMPACT, numberRow: Boolean = false, scale: Float = 1f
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
                mode = LandscapeLayoutMode.CENTERED_COMPACT, splitGapDp = 80f, topBarDp = 56f
            )
            assertTrue("$width x $height: ${metrics.totalHeightDp}", metrics.totalHeightDp <= height * 0.5f)
        }
    }

    @Test
    fun cutoutOnEitherSideGivesEqualInsetsThatClearIt() {
        for ((width, height) in screens) {
            val left = compute(width, height, start = 40f)
            val right = compute(width, height, end = 40f)
            assertEquals(left, right)
            assertEquals(40f, left.sideInsetDp, 0.01f)
            assertTrue(left.contentWidthDp <= width - 80f)
        }
    }

    @Test
    fun centeredCompactLimitsWidthAndFullUsesIt() {
        assertEquals(660f, compute(915f, 412f).contentWidthDp, 0.01f)
        assertEquals(915f - 8f, compute(915f, 412f, mode = LandscapeLayoutMode.FULL_WIDTH).contentWidthDp, 0.01f)
    }
}
