package com.example.ui

import com.example.data.bottomKeys
import com.example.data.LandscapeNumberRow
import com.example.data.GboardFeaturePrefs
import com.example.data.BottomKey
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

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

/** Phím cách lấp phần còn lại để hàng cuối luôn đủ 10 phần, thẳng mép với Shift và Xóa. */
internal fun spaceBarWeight(keys: List<BottomKey>): Float = ROW_WEIGHT - EDGE_KEY_WEIGHT * 2 - keys.count { !it.fixed }

/** Hàng cuối cho ô đang gõ: ô email và địa chỉ web luôn có phím @ hoặc / và dấu chấm, lớp ký hiệu cũng vậy. */
internal fun bottomRowFor(prefs: GboardFeaturePrefs, needsPunctuation: Boolean): List<BottomKey> {
    val keys = prefs.bottomKeys()
    if (!needsPunctuation || (BottomKey.COMMA in keys && BottomKey.PERIOD in keys)) return keys
    // Chỗ trên hàng có hạn, nên tạm bỏ các phím phụ người dùng thêm vào.
    val extras = setOf(BottomKey.MIC, BottomKey.CLIPBOARD, BottomKey.LEFT, BottomKey.RIGHT)
    val kept = keys.filter { it !in extras && it != BottomKey.COMMA && it != BottomKey.PERIOD }
    val at = kept.indexOf(BottomKey.SPACE)
    return kept.take(at) + BottomKey.COMMA + BottomKey.SPACE + BottomKey.PERIOD + kept.drop(at + 1)
}

/** Vị trí các phím chữ. Bố cục đổi ([layout] khác) thì vị trí cũ bị bỏ, không lẫn với bố cục mới. */
internal class KeyBoundsMap {
    private val bounds = HashMap<Char, Rect>(40)
    private var current: Any? = null

    fun put(layout: Any, key: Char, rect: Rect) {
        if (layout != current) {
            bounds.clear()
            current = layout
        }
        bounds[key] = rect
    }

    fun keyAt(point: Offset): Char? = bounds.entries.firstOrNull { it.value.contains(point) }?.key
}
