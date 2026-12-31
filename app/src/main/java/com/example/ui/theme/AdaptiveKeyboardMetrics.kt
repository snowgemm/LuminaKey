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
    val maxKeyCornerDp: Float = 16f,
    val startInsetDp: Float = sideInsetDp,
    val endInsetDp: Float = sideInsetDp
)

object AdaptiveKeyboardMetricsCalculator {
    const val NUMBER_ROW_RATIO = 0.8f
    private const val STRIP = 34f
    private const val MIN_KEY = 25f
    private const val MAX_KEY = 36f
    const val MAX_LANDSCAPE_PHONE_WIDTH_DP = 610f
    const val LANDSCAPE_CENTER_WIDTH_RATIO = 0.76f
    const val LANDSCAPE_HEIGHT_BUDGET_RATIO = 0.44f

    /**
     * Bố cục xoay ngang cân xứng kiểu Gboard:
     * - Cả bàn phím (thanh gợi ý 34 dp, các hàng phím, lề dưới) gọn trong ~44% chiều cao màn hình.
     * - Nền luôn trải kín 100% mép màn hình (kể cả vùng đục lỗ camera).
     * - Cụm phím + thanh gợi ý căn giữa màn hình (~76% bề rộng, giới hạn tối đa ~610 dp trên điện thoại),
     *   chừa lề đều hai bên trên nền tràn viền.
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
        val gap = rowGapDp.coerceIn(2.5f, 3.5f)
        val room = viewportHeightDp * LANDSCAPE_HEIGHT_BUDGET_RATIO - topBarDp - bottomPadDp
        fun keyFor(numberRow: Boolean): Float {
            val rows = if (numberRow) 4f + NUMBER_ROW_RATIO else 4f
            val gaps = (if (numberRow) 5 else 4) * gap
            val fit = (room - gaps) / rows
            return (fit * heightScale.coerceIn(0.75f, 1.05f)).coerceIn(MIN_KEY, MAX_KEY)
        }
        // Hàng số chỉ hiện khi phím vẫn còn đủ cao để bấm trúng; khi tự ẩn sẽ bật gợi ý số phụ 1..0 trên hàng Q-P.
        val numberRow = wantNumberRow && (forceNumberRow || keyFor(true) >= 27f)
        val key = keyFor(numberRow)
        val grid = key * 4 + gap * 4 + if (numberRow) key * NUMBER_ROW_RATIO + gap else 0f

        val margin = sideMarginDp.coerceIn(4f, 18f)
        val symmetricSafe = maxOf(cutoutStartDp.coerceAtLeast(0f), cutoutEndDp.coerceAtLeast(0f), margin)
        val rawUsable = (widthDp - symmetricSafe * 2f).coerceAtLeast(320f)
        val useSplit = mode == LandscapeLayoutMode.SPLIT_THUMB && rawUsable >= 520f
        val contentWidth = if (useSplit) {
            rawUsable
        } else {
            val centeredTarget = (widthDp * LANDSCAPE_CENTER_WIDTH_RATIO).coerceAtMost(MAX_LANDSCAPE_PHONE_WIDTH_DP)
            rawUsable.coerceAtMost(centeredTarget.coerceAtLeast(minOf(rawUsable, 460f)))
        }
        val extraCenterInset = ((rawUsable - contentWidth) / 2f).coerceAtLeast(0f)
        val finalSymmetricInset = symmetricSafe + extraCenterInset
        val split = if (useSplit) {
            splitGapDp.coerceIn(48f, contentWidth * 0.24f)
        } else {
            0f
        }
        val fontFactor = (key / 38f).coerceIn(0.84f, 1.0f)
        val maxCorner = (key * 0.24f).coerceIn(6f, 8f)
        return AdaptiveKeyboardMetrics(
            topStripHeightDp = STRIP,
            keyHeightDp = key,
            rowGapDp = gap,
            showNumberRow = numberRow,
            sideInsetDp = finalSymmetricInset,
            contentWidthDp = contentWidth,
            splitGapDp = split,
            totalHeightDp = topBarDp + grid + bottomPadDp,
            bedWidthDp = widthDp,
            hugBedToContent = false,
            keyFontScaleFactor = fontFactor,
            maxKeyCornerDp = maxCorner,
            startInsetDp = finalSymmetricInset,
            endInsetDp = finalSymmetricInset
        )
    }
}
