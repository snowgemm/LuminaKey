package com.example.ui

import android.graphics.Rect as AndroidRect
import android.os.Build
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

/**
 * Pure Kotlin helpers for IME system gesture exclusion, stable viewport sizing,
 * Android 7–16 nav bar compatibility, live swipe-delete preview spans, and line jumps.
 */
internal object KeyboardGesturesAndShield {

    /**
     * Android 10+ (API 29+) exempts InputMethodService from the 200dp vertical cap on
     * systemGestureExclusionRects, so excluding the full keyboard rect protects Row 1,
     * Number Row, TopStrip, Clipboard, and Backspace edge swipes from accidental system Back.
     */
    fun exclusionRectsFor(
        widthPx: Int,
        heightPx: Int,
        isFloating: Boolean,
        floatingRect: AndroidRect? = null
    ): List<AndroidRect> {
        if (isFloating) {
            val rect = floatingRect
            return if (rect != null && !rect.isEmpty) listOf(AndroidRect(rect)) else emptyList()
        }
        if (widthPx <= 0 || heightPx <= 0) return emptyList()
        return listOf(AndroidRect(0, 0, widthPx, heightPx))
    }

    /**
     * Resolves the true viewport space for docked IME layout without ever reading
     * the IME window's own WRAP_CONTENT height (~280–340dp) as screen height.
     */
    fun resolveImeViewportSpace(
        maxWidthDp: Dp,
        displayHeightPx: Int,
        density: Float
    ): DpSize {
        val safeDensity = density.coerceAtLeast(1f)
        val screenHeightDp = (displayHeightPx / safeDensity).coerceAtLeast(320f).dp
        return DpSize(maxWidthDp, screenHeightDp)
    }

    /**
     * Android 7.0–7.1 (API 24–25) does not support dark navigation bar icons
     * (SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR was added in API 26), so light themes need
     * a subtle dark scrim under the navigation bar to keep 3-button icons legible.
     */
    fun needsLegacyLightNavScrim(sdkInt: Int, bottomStripIsLight: Boolean): Boolean =
        sdkInt < Build.VERSION_CODES.O && bottomStripIsLight

    /**
     * Computes the exact [start, end) range of [wordCount] words before [cursorPos]
     * for live Backspace left-swipe highlighting. Returns null if no characters to select.
     */
    fun swipeDeletePreviewRange(beforeText: String, wordCount: Int, cursorPos: Int): IntRange? {
        if (wordCount <= 0 || beforeText.isEmpty() || cursorPos <= 0) return null
        var idx = beforeText.length
        var remaining = wordCount
        while (remaining > 0 && idx > 0) {
            while (idx > 0 && beforeText[idx - 1].isWhitespace()) idx--
            while (idx > 0 && !beforeText[idx - 1].isWhitespace()) idx--
            remaining--
        }
        val deleteLen = beforeText.length - idx
        if (deleteLen <= 0) return null
        val start = (cursorPos - deleteLen).coerceAtLeast(0)
        return if (start < cursorPos) start until cursorPos else null
    }

    /**
     * Computes exact cursor offset for start-of-line (HOME) or end-of-line (END)
     * based on surrounding text, so line navigation works reliably even in apps that
     * ignore KEYCODE_MOVE_HOME / KEYCODE_MOVE_END.
     */
    fun lineBoundaryOffset(
        beforeText: String,
        afterText: String,
        cursorPos: Int,
        toEnd: Boolean
    ): Int? {
        if (cursorPos < 0) return null
        return if (!toEnd) {
            val nl = beforeText.lastIndexOf('\n')
            val charsToLineStart = if (nl >= 0) beforeText.length - nl - 1 else beforeText.length
            (cursorPos - charsToLineStart).coerceAtLeast(0)
        } else {
            val nl = afterText.indexOf('\n')
            val charsToLineEnd = if (nl >= 0) nl else afterText.length
            cursorPos + charsToLineEnd
        }
    }

    /**
     * True when inserting a suggestion/autocorrect should omit a trailing space because
     * the character immediately after the cursor is already whitespace.
     */
    fun shouldAppendTrailingSpace(afterCursor: String): Boolean {
        val next = afterCursor.firstOrNull() ?: return true
        return !next.isWhitespace()
    }
}
