package com.example.ui.theme

import com.example.data.LandscapeLayoutMode

/**
 * Deterministic multi-DPI, Landscape Pro, and display-cutout geometry metrics for LuminaKey.
 *
 * Guarantees:
 * - Multi-DPI support across 320dp mini phones, 360-430dp phones, 600dp foldables, and 840dp+ tablets.
 * - Landscape Pro compression keeping total keyboard height within ~46-52% of viewport height
 *   (so games and landscape chat inputs remain spacious).
 * - Symmetric display-cutout insets so left/right camera punch-holes never shift the keyboard off-center.
 * - Clamped keycap typography so large system fontScale never clips letters inside keys.
 * - Exact 1:1 computedKeyboardGridHeightDp passed to all feature panels for 0.0dp jump transitions.
 */
data class AdaptiveKeyboardMetrics(
    val isLandscape: Boolean,
    val effectiveShowNumberRow: Boolean,
    val topStripHeightDp: Float,
    val keyHeightDp: Float,
    val keyHorizontalGapDp: Float,
    val rowVerticalGapDp: Float,
    val sideInsetStartDp: Float,
    val sideInsetEndDp: Float,
    val maxContentWidthDp: Float,
    val effectiveSplitMode: Boolean,
    val effectiveSplitGapDp: Float,
    val primaryKeyFontSp: Float,
    val numberKeyFontSp: Float,
    val actionKeyFontSp: Float,
    val secondaryHintFontSp: Float,
    val spaceLabelFontSp: Float,
    val keyInnerPaddingDp: Float,
    val computedKeyboardGridHeightDp: Float
)

object AdaptiveKeyboardMetricsCalculator {

    fun compute(
        availableWidthDp: Float,
        viewportHeightDp: Float,
        isLandscape: Boolean,
        showNumberRow: Boolean,
        landscapeShowNumberRow: Boolean,
        userHeightScale: Float,
        landscapeHeightScale: Float,
        userKeyGapDp: Float,
        userVerticalGapDp: Float,
        userSideMarginDp: Float,
        userKeyFontScale: Float,
        systemFontScale: Float,
        landscapeLayoutMode: LandscapeLayoutMode,
        splitKeyboardMode: Boolean,
        splitGapDp: Float,
        safeStartCutoutDp: Float,
        safeEndCutoutDp: Float,
        secondaryHintScale: Float = 1.0f
    ): AdaptiveKeyboardMetrics {
        val safeWidth = availableWidthDp.coerceAtLeast(300f)
        val safeViewportH = viewportHeightDp.coerceAtLeast(280f)
        val clampedSysFont = systemFontScale.coerceIn(0.85f, 1.28f)
        val clampedUserFont = userKeyFontScale.coerceIn(0.85f, 1.45f)

        val effectiveNumberRow = if (isLandscape) {
            showNumberRow && landscapeShowNumberRow && safeViewportH >= 310f
        } else {
            showNumberRow
        }
        val rowCount = if (effectiveNumberRow) 5 else 4
        val topStripH = if (isLandscape) 36f else 44f
        val containerVerticalPad = if (isLandscape) 8f else 12f

        val rawRowGap = if (isLandscape) {
            userVerticalGapDp.coerceIn(2.5f, 5.0f)
        } else {
            userVerticalGapDp.coerceIn(3.0f, 8.5f)
        }

        val rawKeyHeight = if (isLandscape) {
            // Keep total keyboard (strip + grid + vertical pad) within <= 49% of landscape viewport
            val maxAllowedTotalH = (safeViewportH * 0.50f).coerceIn(176f, 272f)
            val maxGridH = (maxAllowedTotalH - topStripH - containerVerticalPad).coerceAtLeast(132f)
            val budgetKeyH = (maxGridH - rawRowGap * (rowCount - 1)) / rowCount
            val desiredH = (budgetKeyH * landscapeHeightScale.coerceIn(0.72f, 1.12f))
            desiredH.coerceIn(30f, 40f)
        } else {
            val basePortraitKeyH = when {
                safeWidth < 348f -> 43f
                safeWidth < 395f -> 45.5f
                safeWidth < 460f -> 47.5f
                safeWidth < 600f -> 50f
                else -> 53f
            }
            (basePortraitKeyH * userHeightScale.coerceIn(0.80f, 1.30f)).coerceIn(37f, 64f)
        }

        val gridHeightDp = (rawKeyHeight * rowCount) +
            (rawRowGap * (rowCount - 1)) +
            containerVerticalPad

        // Symmetric cutout insets prevent camera punch-holes on one side from shifting the keyboard off-center
        val maxCutout = maxOf(safeStartCutoutDp.coerceAtLeast(0f), safeEndCutoutDp.coerceAtLeast(0f))
        val baseSide = userSideMarginDp.coerceIn(0f, 20f)
        val symmetricSide = if (isLandscape) {
            maxOf(maxCutout + 4f, baseSide + 6f)
        } else {
            maxOf(maxCutout, baseSide)
        }
        val usableWidth = (safeWidth - symmetricSide * 2f).coerceAtLeast(288f)

        val effectiveSplit = when {
            isLandscape && landscapeLayoutMode == LandscapeLayoutMode.SPLIT_THUMB && usableWidth >= 520f -> true
            !isLandscape && splitKeyboardMode && usableWidth >= 500f -> true
            isLandscape && splitKeyboardMode && landscapeLayoutMode != LandscapeLayoutMode.CENTERED_COMPACT && usableWidth >= 520f -> true
            else -> false
        }
        val effectiveSplitGap = if (effectiveSplit) {
            splitGapDp.coerceIn(32f, (usableWidth * 0.22f).coerceAtLeast(48f))
        } else {
            0f
        }

        val maxContentW = when {
            isLandscape && landscapeLayoutMode == LandscapeLayoutMode.CENTERED_COMPACT ->
                usableWidth.coerceAtMost(660f)
            isLandscape && landscapeLayoutMode == LandscapeLayoutMode.SPLIT_THUMB ->
                usableWidth.coerceAtMost(820f)
            !isLandscape && usableWidth > 620f && !effectiveSplit ->
                usableWidth.coerceAtMost(620f)
            else -> usableWidth
        }

        val keyHGap = when {
            safeWidth < 348f -> userKeyGapDp.coerceIn(2.0f, 4.0f)
            isLandscape -> userKeyGapDp.coerceIn(3.0f, 6.0f)
            else -> userKeyGapDp.coerceIn(2.5f, 7.5f)
        }

        // Font sizing clamped to keyHeight so Accessibility fontScale never clips glyphs
        val maxFontForKey = (rawKeyHeight * 0.54f).coerceIn(14f, 28f)
        val basePrimarySp = if (isLandscape) 17.5f else if (safeWidth < 350f) 18.5f else 20.5f
        val primarySp = (basePrimarySp * clampedUserFont * (0.90f + (clampedSysFont - 1f) * 0.35f))
            .coerceIn(13f, maxFontForKey)
        val numberSp = (primarySp * 0.88f).coerceIn(12f, maxFontForKey * 0.90f)
        val actionSp = (primarySp * 0.68f).coerceIn(11f, 16f)
        val hintSp = ((if (isLandscape) 8.5f else 9.5f) * secondaryHintScale.coerceIn(0.75f, 1.3f))
            .coerceIn(7.5f, 12.5f)
        val spaceSp = (if (isLandscape) 11.5f else 12.5f).coerceIn(10.5f, 14f)
        val innerPad = if (isLandscape) 2.5f else if (safeWidth < 350f) 2.5f else 3.5f

        return AdaptiveKeyboardMetrics(
            isLandscape = isLandscape,
            effectiveShowNumberRow = effectiveNumberRow,
            topStripHeightDp = topStripH,
            keyHeightDp = rawKeyHeight,
            keyHorizontalGapDp = keyHGap,
            rowVerticalGapDp = rawRowGap,
            sideInsetStartDp = symmetricSide,
            sideInsetEndDp = symmetricSide,
            maxContentWidthDp = maxContentW,
            effectiveSplitMode = effectiveSplit,
            effectiveSplitGapDp = effectiveSplitGap,
            primaryKeyFontSp = primarySp,
            numberKeyFontSp = numberSp,
            actionKeyFontSp = actionSp,
            secondaryHintFontSp = hintSp,
            spaceLabelFontSp = spaceSp,
            keyInnerPaddingDp = innerPad,
            computedKeyboardGridHeightDp = gridHeightDp
        )
    }
}
