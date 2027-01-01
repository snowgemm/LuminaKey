package com.example.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.data.BottomKey
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardFieldType
import com.example.data.LandscapeNumberRow
import com.example.data.bottomKeys

/** Cửa sổ cao từ mức này thì hàng số đi theo công tắc, kể cả khi xoay ngang. */
private val ROOMY_HEIGHT = 480.dp

/** Bố cục thấp: cửa sổ nằm ngang, hoặc chia đôi màn hình nên còn quá thấp. */
internal fun usesLowLayout(space: DpSize): Boolean = space.width > space.height || space.height < ROOMY_HEIGHT

/** Hàng số trong bố cục thấp: chỉ khi cửa sổ đủ cao, điện thoại cầm ngang thì nhường chỗ cho app. */
internal fun lowLayoutWantsNumberRow(space: DpSize, userSwitch: Boolean, choice: LandscapeNumberRow = LandscapeNumberRow.AUTO): Boolean =
    when (choice) {
        LandscapeNumberRow.AUTO -> userSwitch && space.height >= ROOMY_HEIGHT
        LandscapeNumberRow.ON -> true
        LandscapeNumberRow.OFF -> false
    }

private const val ROW_WEIGHT = 10f
internal const val EDGE_KEY_WEIGHT = 1.5f

/**
 * Hằng số hình học cho bàn phím tách đôi đối xứng tuyệt đối 5.0u | khe giữa | 5.0u.
 * Mọi phím chữ đều dùng chung trọng số 1.0f để 5 cột trái và 5 cột phải thẳng hàng tăm tắp.
 */
internal object SplitLayoutGeometry {
    const val WING_UNITS = 5.0f
    const val LETTER_WEIGHT = 1.0f
    const val SHIFT_WEIGHT = 1.0f
    const val BACKSPACE_WEIGHT = 1.0f
    const val EDGE_BOTTOM_WEIGHT = 1.25f
    const val AUX_BOTTOM_WEIGHT = 1.0f
    const val SPACE_WING_WEIGHT = 2.75f

    fun leftWingBottomTotal(): Float = EDGE_BOTTOM_WEIGHT + AUX_BOTTOM_WEIGHT + SPACE_WING_WEIGHT
    fun rightWingBottomTotal(): Float = SPACE_WING_WEIGHT + AUX_BOTTOM_WEIGHT + EDGE_BOTTOM_WEIGHT
}

/** Phím cách lấp phần còn lại để hàng cuối luôn đủ 10 phần, thẳng mép với Shift và Xóa. */
internal fun spaceBarWeight(keys: List<BottomKey>): Float = ROW_WEIGHT - EDGE_KEY_WEIGHT * 2 - keys.count { !it.fixed }

/**
 * Hàng cuối cho ô đang gõ:
 * - Ô email và địa chỉ web luôn có phím @ hoặc / và dấu chấm, lớp ký hiệu cũng vậy.
 * - Trên lớp ký hiệu 123 ở ô nhập thường (không phải ô nhập số/SĐT), ẩn nút Bàn phím số
 *   thừa cạnh nút ABC để hàng cuối thoáng và phím cách rộng hơn (vẫn mở được Bàn số trong Công cụ).
 */
internal fun bottomRowFor(
    prefs: GboardFeaturePrefs,
    needsPunctuation: Boolean,
    isSymbolsLayer: Boolean = false,
    fieldType: KeyboardFieldType = KeyboardFieldType.NORMAL
): List<BottomKey> {
    val rawKeys = prefs.bottomKeys()
    val keys = when {
        isSymbolsLayer && fieldType != KeyboardFieldType.NUMBER_PHONE -> {
            rawKeys.filterNot { it == BottomKey.EMOJI }
        }
        isSymbolsLayer && fieldType == KeyboardFieldType.NUMBER_PHONE && BottomKey.EMOJI !in rawKeys -> {
            val insertAt = rawKeys.indexOf(BottomKey.SPACE).coerceAtLeast(1)
            rawKeys.take(insertAt) + BottomKey.EMOJI + rawKeys.drop(insertAt)
        }
        else -> rawKeys
    }
    if (!needsPunctuation || (BottomKey.COMMA in keys && BottomKey.PERIOD in keys)) return keys
    // Chỗ trên hàng có hạn, nên tạm bỏ các phím phụ người dùng thêm vào.
    val extras = setOf(BottomKey.MIC, BottomKey.CLIPBOARD, BottomKey.LEFT, BottomKey.RIGHT)
    val kept = keys.filter { it !in extras && it != BottomKey.COMMA && it != BottomKey.PERIOD }
    val at = kept.indexOf(BottomKey.SPACE)
    return kept.take(at) + BottomKey.COMMA + BottomKey.SPACE + BottomKey.PERIOD + kept.drop(at + 1)
}

/**
 * Giữ tọa độ bố cục dạng trường float nguyên thủy (không phải Compose State)
 * để onGloballyPositioned không bao giờ kích hoạt thêm lượt recompose thừa.
 */
internal class KeyLayoutAnchor {
    var left: Float = 0f
    var top: Float = 0f
    var right: Float = 0f
    var bottom: Float = 0f

    val centerX: Float get() = (left + right) * 0.5f
    val width: Float get() = right - left
    val height: Float get() = bottom - top

    fun update(l: Float, t: Float, r: Float, b: Float) {
        left = l
        top = t
        right = r
        bottom = b
    }

    fun updateOrigin(x: Float, y: Float) {
        left = x
        top = y
    }
}

/**
 * Bản đồ vùng phím dạng mảng phẳng kiểu Rust (SoA: CharArray + FloatArray[4 * N]).
 * - Không cấp phát HashMap.Entry, Iterator hay boxed Char khi quét cảm ứng 120Hz (keyAt).
 * - Khi [layout] đổi, bộ đếm [count] đặt về 0 ngay mà không cấp phát lại mảng.
 */
internal class KeyBoundsMap(initialCapacity: Int = 48) {
    private var keys = CharArray(initialCapacity)
    // Mỗi phím chiếm 4 float liên tiếp: [left, top, right, bottom]
    private var rects = FloatArray(initialCapacity * 4)
    private var count: Int = 0
    private var current: Any? = null

    val size: Int get() = count

    fun put(layout: Any, key: Char, rect: Rect) {
        put(layout, key, rect.left, rect.top, rect.right, rect.bottom)
    }

    fun put(layout: Any, key: Char, left: Float, top: Float, right: Float, bottom: Float) {
        if (layout != current) {
            count = 0
            current = layout
        }
        val n = count
        for (i in 0 until n) {
            if (keys[i] == key) {
                val base = i shl 2
                rects[base] = left
                rects[base + 1] = top
                rects[base + 2] = right
                rects[base + 3] = bottom
                return
            }
        }
        if (count >= keys.size) {
            val nextCap = keys.size * 2
            keys = keys.copyOf(nextCap)
            rects = rects.copyOf(nextCap * 4)
        }
        val idx = count++
        keys[idx] = key
        val base = idx shl 2
        rects[base] = left
        rects[base + 1] = top
        rects[base + 2] = right
        rects[base + 3] = bottom
    }

    fun keyAt(point: Offset): Char? = keyAt(point.x, point.y)

    fun keyAt(x: Float, y: Float): Char? {
        val n = count
        val r = rects
        val k = keys
        var i = 0
        var base = 0
        while (i < n) {
            if (x >= r[base] && x < r[base + 2] && y >= r[base + 1] && y < r[base + 3]) {
                return k[i]
            }
            i++
            base += 4
        }
        return null
    }
}

/**
 * Hình học định vị cho bàn phím nổi:
 * - Luôn giữ khoảng hở rõ ràng phía trên thanh điều hướng khi mở hoặc khi đang nghỉ,
 *   tránh tình trạng bàn phím nổi bị dính sát cạnh dưới màn hình.
 * - Khi người dùng chủ động kéo xuống sát mép dưới thì cho phép đi vào vùng gắn lại
 *   ([isNearBottomDock]), không tạo vùng chết overscroll và không ghi đè tọa độ nghỉ.
 */
internal object FloatingKeyboardGeometry {
    const val DEFAULT_X_FRACTION = 0.08f
    const val DEFAULT_Y_FRACTION = 0.42f
    const val TOP_MARGIN_DP = 20f
    const val STATUS_BAR_EXTRA_GAP_DP = 8f
    const val DRAG_BOTTOM_MARGIN_DP = 4f
    const val REST_EXTRA_BOTTOM_GAP_DP = 20f
    const val OPEN_EXTRA_BOTTOM_GAP_DP = 44f
    const val DOCK_TRIGGER_EXTRA_GAP_DP = 20f
    const val MIN_EXPANDED_HEIGHT_RATIO = 0.72f

    fun minTopPx(safeTopInsetPx: Float = 0f, density: Float): Float {
        val d = density.coerceAtLeast(1f)
        return maxOf(TOP_MARGIN_DP * d, safeTopInsetPx.coerceAtLeast(0f) + STATUS_BAR_EXTRA_GAP_DP * d)
    }

    /**
     * Chỉ tin chiều cao đo từ decorView/BoxWithConstraints khi cửa sổ nổi đã thật sự mở rộng
     * MATCH_PARENT (>= 72% chiều cao màn hình). Khi vừa chuyển từ chế độ gắn đáy (WRAP_CONTENT)
     * hoặc vừa hiện lại sau onWindowHidden, decorView.height vẫn là chiều cao bàn phím gắn đáy
     * (~950px); nếu dùng số đó sẽ nén floatingYFraction về ~0.06f làm bàn phím bay lên sát mép trên!
     */
    fun resolveViewportHeightPx(
        displayHeightPx: Float,
        measuredHeightPx: Float?,
        isWindowExpandedToMatchParent: Boolean
    ): Float {
        val dispH = displayHeightPx.coerceAtLeast(640f)
        val measured = measuredHeightPx ?: 0f
        return if (isWindowExpandedToMatchParent && measured >= dispH * MIN_EXPANDED_HEIGHT_RATIO) {
            measured
        } else {
            dispH
        }
    }

    /**
     * Chỉ tự động điều chỉnh tọa độ nghỉ khi màn hình đủ khoảng trống dọc (ví dụ xoay dọc).
     * Khi xoay ngang, bàn phím chiếm gần trọn chiều cao màn hình nên không được ghi đè
     * tọa độ dọc đã lưu của chế độ dọc (nếu ghi đè sẽ làm bay lên sát đỉnh khi xoay lại dọc).
     */
    fun hasVerticalRoomToLift(
        windowHeightPx: Float,
        keyboardHeightPx: Float,
        safeBottomInsetPx: Float,
        safeTopInsetPx: Float = 0f,
        density: Float
    ): Boolean {
        val d = density.coerceAtLeast(1f)
        val topMin = minTopPx(safeTopInsetPx = safeTopInsetPx, density = d)
        val availableTravel = windowHeightPx - keyboardHeightPx - safeBottomInsetPx.coerceAtLeast(0f) - topMin
        return availableTravel >= (OPEN_EXTRA_BOTTOM_GAP_DP + 48f) * d
    }

    fun estimateHeightPx(
        density: Float,
        showNumberRow: Boolean,
        heightScale: Float
    ): Float {
        val d = density.coerceAtLeast(1f)
        val scale = heightScale.coerceIn(0.72f, 1.28f)
        val rows = if (showNumberRow) 5 else 4
        val topAndFloatingChromeDp = 42f + 48f + 16f
        val keysDp = rows * (47f * scale + 6f)
        return (topAndFloatingChromeDp + keysDp) * d
    }

    fun maxTopPx(
        windowHeightPx: Float,
        keyboardHeightPx: Float,
        safeBottomInsetPx: Float,
        density: Float,
        extraBottomGapDp: Float,
        safeTopInsetPx: Float = 0f
    ): Float {
        val d = density.coerceAtLeast(1f)
        val topMin = minTopPx(safeTopInsetPx = safeTopInsetPx, density = d)
        val clearance = safeBottomInsetPx.coerceAtLeast(0f) + extraBottomGapDp * d
        return (windowHeightPx - keyboardHeightPx - clearance).coerceAtLeast(topMin)
    }

    fun resolveOffsetYPx(
        yFraction: Float,
        windowHeightPx: Float,
        keyboardHeightPx: Float,
        safeBottomInsetPx: Float,
        density: Float,
        isDragging: Boolean,
        safeTopInsetPx: Float = 0f
    ): Float {
        val d = density.coerceAtLeast(1f)
        val topMin = minTopPx(safeTopInsetPx = safeTopInsetPx, density = d)
        val maxY = maxTopPx(
            windowHeightPx = windowHeightPx,
            keyboardHeightPx = keyboardHeightPx,
            safeBottomInsetPx = safeBottomInsetPx,
            density = d,
            extraBottomGapDp = if (isDragging) DRAG_BOTTOM_MARGIN_DP else REST_EXTRA_BOTTOM_GAP_DP,
            safeTopInsetPx = safeTopInsetPx
        )
        return (yFraction * windowHeightPx).coerceIn(topMin, maxY)
    }

    /**
     * Khi mở chế độ bàn phím nổi (hoặc đặt lại vị trí), nếu vị trí đang lưu quá sát mép dưới
     * thì nâng lên để chừa khoảng hở thoáng phía trên thanh điều hướng.
     * Nếu người dùng đã đặt sẵn bàn phím nổi ở nửa trên thì giữ nguyên vị trí đó.
     * Khi [rescueTopStuck] bật (người dùng chủ động bật lại chế độ nổi) mà tọa độ đang bị kẹt sát
     * mép trên từ lỗi cũ, tự đưa về [DEFAULT_Y_FRACTION] ở nửa dưới thoáng mắt.
     */
    fun ensureOpenClearanceFraction(
        currentYFraction: Float,
        windowHeightPx: Float,
        keyboardHeightPx: Float,
        safeBottomInsetPx: Float,
        density: Float,
        safeTopInsetPx: Float = 0f,
        rescueTopStuck: Boolean = false
    ): Float {
        val safeH = windowHeightPx.coerceAtLeast(640f)
        val d = density.coerceAtLeast(1f)
        if (!hasVerticalRoomToLift(safeH, keyboardHeightPx, safeBottomInsetPx, safeTopInsetPx, d)) {
            return currentYFraction
        }
        val topMinPx = minTopPx(safeTopInsetPx = safeTopInsetPx, density = d)
        val topMinFrac = (topMinPx / safeH).coerceIn(0.02f, 0.25f)
        val maxOpenTopPx = maxTopPx(
            windowHeightPx = safeH,
            keyboardHeightPx = keyboardHeightPx,
            safeBottomInsetPx = safeBottomInsetPx,
            density = d,
            extraBottomGapDp = OPEN_EXTRA_BOTTOM_GAP_DP,
            safeTopInsetPx = safeTopInsetPx
        )
        val maxOpenFrac = (maxOpenTopPx / safeH).coerceAtLeast(topMinFrac)
        val topStuckCeilingFrac = ((topMinPx + 16f * d) / safeH).coerceAtMost(maxOpenFrac)
        val candidate = if (rescueTopStuck && currentYFraction <= topStuckCeilingFrac) {
            DEFAULT_Y_FRACTION
        } else {
            currentYFraction
        }
        return candidate.coerceIn(topMinFrac, maxOpenFrac)
    }

    fun clampDragYFraction(
        candidateYFraction: Float,
        windowHeightPx: Float,
        keyboardHeightPx: Float,
        safeBottomInsetPx: Float,
        density: Float,
        safeTopInsetPx: Float = 0f
    ): Float {
        val safeH = windowHeightPx.coerceAtLeast(640f)
        val d = density.coerceAtLeast(1f)
        val topMin = minTopPx(safeTopInsetPx = safeTopInsetPx, density = d)
        val maxDragY = maxTopPx(
            windowHeightPx = safeH,
            keyboardHeightPx = keyboardHeightPx,
            safeBottomInsetPx = safeBottomInsetPx,
            density = d,
            extraBottomGapDp = DRAG_BOTTOM_MARGIN_DP,
            safeTopInsetPx = safeTopInsetPx
        )
        return ((candidateYFraction * safeH).coerceIn(topMin, maxDragY) / safeH)
    }

    fun isNearBottomDock(
        yFraction: Float,
        windowHeightPx: Float,
        keyboardHeightPx: Float,
        safeBottomInsetPx: Float,
        density: Float,
        safeTopInsetPx: Float = 0f
    ): Boolean {
        val safeH = windowHeightPx.coerceAtLeast(640f)
        val d = density.coerceAtLeast(1f)
        val offsetY = resolveOffsetYPx(
            yFraction = yFraction,
            windowHeightPx = safeH,
            keyboardHeightPx = keyboardHeightPx,
            safeBottomInsetPx = safeBottomInsetPx,
            density = d,
            isDragging = true,
            safeTopInsetPx = safeTopInsetPx
        )
        val dockTriggerTop = maxTopPx(
            windowHeightPx = safeH,
            keyboardHeightPx = keyboardHeightPx,
            safeBottomInsetPx = safeBottomInsetPx,
            density = d,
            extraBottomGapDp = DOCK_TRIGGER_EXTRA_GAP_DP,
            safeTopInsetPx = safeTopInsetPx
        )
        val topMin = minTopPx(safeTopInsetPx = safeTopInsetPx, density = d)
        if (dockTriggerTop <= topMin + 4f * d) {
            val maxDragY = maxTopPx(
                windowHeightPx = safeH,
                keyboardHeightPx = keyboardHeightPx,
                safeBottomInsetPx = safeBottomInsetPx,
                density = d,
                extraBottomGapDp = DRAG_BOTTOM_MARGIN_DP,
                safeTopInsetPx = safeTopInsetPx
            )
            return offsetY >= maxDragY - 6f * d && maxDragY > topMin + 6f * d
        }
        return offsetY >= dockTriggerTop
    }
}
