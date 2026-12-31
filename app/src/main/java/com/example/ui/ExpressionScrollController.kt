package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp

internal enum class ExpressionTab(val label: String) {
    EMOJI("Emoji"),
    GIFS("GIF"),
    STICKERS("Sticker"),
    KAOMOJI("Kaomoji"),
    SYMBOLS("Ký hiệu")
}

@Immutable
internal data class ExpressionSectionAnchor(
    val id: String,
    val label: String,
    val headerIndex: Int
)

/**
 * Pure, deterministic mapper between continuous vertical grid sections and flat LazyVerticalGrid indices.
 */
internal object ExpressionSectionIndex {
    /**
     * Builds flat header indices given optional prefix items (e.g. Emoji Kitchen strip)
     * and an ordered list of (sectionId, sectionTitle, itemCount).
     */
    fun buildAnchors(
        prefixItemCount: Int,
        sections: List<Triple<String, String, Int>>
    ): List<ExpressionSectionAnchor> {
        val result = ArrayList<ExpressionSectionAnchor>(sections.size)
        var cursor = prefixItemCount.coerceAtLeast(0)
        for ((id, title, count) in sections) {
            if (count <= 0) continue
            result.add(ExpressionSectionAnchor(id = id, label = title, headerIndex = cursor))
            cursor += 1 + count // 1 full-span header + count grid items
        }
        return result
    }

    /**
     * Finds the currently active section ID for [firstVisibleItemIndex] in O(log S).
     */
    fun activeSectionId(
        anchors: List<ExpressionSectionAnchor>,
        firstVisibleItemIndex: Int
    ): String {
        if (anchors.isEmpty()) return ""
        if (firstVisibleItemIndex <= anchors.first().headerIndex) return anchors.first().id
        var lo = 0
        var hi = anchors.lastIndex
        var best = 0
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            if (anchors[mid].headerIndex <= firstVisibleItemIndex) {
                best = mid
                lo = mid + 1
            } else {
                hi = mid - 1
            }
        }
        return anchors[best].id
    }

    fun headerIndexFor(
        anchors: List<ExpressionSectionAnchor>,
        sectionId: String
    ): Int = anchors.firstOrNull { it.id == sectionId }?.headerIndex ?: 0
}

/**
 * Hysteresis scroll controller for the Expression Drawer bottom navigation bar:
 * - Scrolling content up continuously by >= [hideThresholdPx] (~28dp) hides the bottom bar
 *   to maximize vertical browsing space.
 * - Scrolling back down by >= [showThresholdPx] (~12dp), reaching the top, switching tabs,
 *   or toggling search immediately reveals the bottom bar so the user is never trapped.
 */
@Stable
internal class ExpressionBottomBarScrollState(
    private val hideThresholdPx: Float,
    private val showThresholdPx: Float
) {
    var isVisible by mutableStateOf(true)
        private set

    private var accumulatedUpPx: Float = 0f
    private var accumulatedDownPx: Float = 0f

    fun show() {
        isVisible = true
        accumulatedUpPx = 0f
        accumulatedDownPx = 0f
    }

    fun hide() {
        isVisible = false
        accumulatedUpPx = 0f
        accumulatedDownPx = 0f
    }

    /**
     * Consumes vertical scroll delta (in Compose NestedScroll coordinates:
     * negative deltaY means finger drags up / scrolling deeper down the list;
     * positive deltaY means finger drags down / scrolling back toward the top).
     */
    fun onScrollDelta(deltaY: Float, isAtTop: Boolean) {
        if (isAtTop) {
            show()
            return
        }
        if (deltaY < -0.5f) {
            accumulatedDownPx = 0f
            accumulatedUpPx += -deltaY
            if (isVisible && accumulatedUpPx >= hideThresholdPx) {
                isVisible = false
                accumulatedUpPx = 0f
            }
        } else if (deltaY > 0.5f) {
            accumulatedUpPx = 0f
            accumulatedDownPx += deltaY
            if (!isVisible && accumulatedDownPx >= showThresholdPx) {
                isVisible = true
                accumulatedDownPx = 0f
            }
        }
    }

    fun createNestedScrollConnection(isAtTop: () -> Boolean): NestedScrollConnection =
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) {
                    onScrollDelta(available.y, isAtTop())
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && isAtTop()) {
                    show()
                }
                return Offset.Zero
            }
        }
}

@Composable
internal fun rememberExpressionBottomBarScrollState(): ExpressionBottomBarScrollState {
    val density = LocalDensity.current
    val hidePx = with(density) { 28.dp.toPx() }
    val showPx = with(density) { 12.dp.toPx() }
    return remember(hidePx, showPx) {
        ExpressionBottomBarScrollState(hideThresholdPx = hidePx, showThresholdPx = showPx)
    }
}
