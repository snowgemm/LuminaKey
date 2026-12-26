package com.example.ui.theme

import androidx.compose.runtime.Immutable
import com.example.data.LandscapeLayoutMode

/** Kích thước bàn phím khi xoay ngang (đơn vị dp). */
@Immutable
data class AdaptiveKeyboardMetrics(
    val topStripHeightDp: Float,
    val keyHeightDp: Float,
    val rowGapDp: Float,
    val showNumberRow: Boolean,
    val sideInsetDp: Float,
    val contentWidthDp: Float,
    val splitGapDp: Float,
    val totalHeightDp: Float,
    val bedWidthDp: Float = contentWidthDp,
    val hugBedToContent: Boolean = false,
    val keyFontScaleFactor: Float = 1f,
    val maxKeyCornerDp: Float = 16f
)

object AdaptiveKeyboardMetricsCalculator {
    const val NUMBER_ROW_RATIO = 0.8f
    private const val STRIP = 36f
    private const val MIN_KEY = 24f
    private const val MAX_KEY = 40f

    /**
     * Cả bàn phím (thanh gợi ý, các hàng phím, lề dưới) không quá nửa màn hình.
     * Lề hai bên bằng nhau, đủ né lỗ camera ở bất kỳ bên nào.
     */
    fun compute(
        widthDp: Float,
        viewportHeightDp: Float,
        wantNumberRow: Boolean,
        heightScale: Float,
        rowGapDp: Float,
        sideMarginDp: Float,
        cutoutStartDp: Float,
        cutoutEndDp: Float,
        bottomPadDp: Float,
        mode: LandscapeLayoutMode,
        splitGapDp: Float,
        /** Chiều cao phần nằm trên hàng phím: thanh gợi ý, hoặc ô Dịch và Viết lại thu gọn. */
        topBarDp: Float = STRIP,
        /** Người dùng chọn luôn hiện hàng số: chấp nhận phím thấp hơn. */
        forceNumberRow: Boolean = false
    ): AdaptiveKeyboardMetrics {
        val gap = rowGapDp.coerceIn(2.5f, 5f)
        val room = viewportHeightDp * 0.5f - topBarDp - bottomPadDp
        fun keyFor(numberRow: Boolean): Float {
            val rows = if (numberRow) 4f + NUMBER_ROW_RATIO else 4f
            val gaps = (if (numberRow) 5 else 4) * gap
            val fit = (room - gaps) / rows
            return (fit * heightScale.coerceIn(0.7f, 1f)).coerceIn(MIN_KEY, MAX_KEY)
        }
        // Hàng số chỉ hiện khi phím vẫn còn đủ cao để bấm trúng.
        val numberRow = wantNumberRow && (forceNumberRow || keyFor(true) >= 28f)
        val key = keyFor(numberRow)
        val grid = key * 4 + gap * 4 + if (numberRow) key * NUMBER_ROW_RATIO + gap else 0f

        val cutout = maxOf(cutoutStartDp, cutoutEndDp, 0f)
        val side = maxOf(cutout, sideMarginDp.coerceIn(0f, 20f))
        val usable = (widthDp - side * 2f).coerceAtLeast(320f)
        val content = when (mode) {
            LandscapeLayoutMode.CENTERED_COMPACT -> usable.coerceAtMost(660f)
            else -> usable
        }
        val split = if (mode == LandscapeLayoutMode.SPLIT_THUMB && usable >= 520f) {
            splitGapDp.coerceIn(32f, usable * 0.22f)
        } else {
            0f
        }
        val hugBed = mode == LandscapeLayoutMode.CENTERED_COMPACT && (content + 24f) < widthDp
        val bedWidth = if (hugBed) (content + 16f).coerceAtMost(widthDp) else widthDp
        val fontFactor = (key / 42f).coerceIn(0.76f, 1.0f)
        val maxCorner = (key * 0.42f).coerceIn(6f, 16f)
        return AdaptiveKeyboardMetrics(
            topStripHeightDp = STRIP,
            keyHeightDp = key,
            rowGapDp = gap,
            showNumberRow = numberRow,
            sideInsetDp = side,
            contentWidthDp = content,
            splitGapDp = split,
            totalHeightDp = topBarDp + grid + bottomPadDp,
            bedWidthDp = bedWidth,
            hugBedToContent = hugBed,
            keyFontScaleFactor = fontFactor,
            maxKeyCornerDp = maxCorner
        )
    }
}
