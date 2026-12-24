package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyOutline
import com.example.data.KeyboardSettings
import com.example.data.LabelCase
import com.example.data.PressEffect

/** Hình dáng và chuyển động của phím. Giá trị mặc định là phím bo mềm, sáng lên khi chạm. */
@Immutable
data class KeyStyle(
    val outline: KeyOutline = KeyOutline.SOFT,
    val gloss: Boolean = false,
    val border: Color = Color.Transparent,
    val borderDp: Float = 0f,
    /** Âm: theo giao diện, 1 dp trên nền màu và không có trên ảnh. */
    val shadowDp: Float = -1f,
    /** false: Enter cũng chỉ có biểu tượng. */
    val enterBackground: Boolean = true,
    val press: PressEffect = PressEffect.LIGHT,
    val pressSpeed: Float = 1f,
    val labelCase: LabelCase = LabelCase.SHIFT,
    val labelOffsetDp: Float = 0f
)

/** Góc của ba loại phím. */
@Immutable
data class KeyCorners(val letter: Dp, val function: Dp, val space: Dp, val enter: Dp)

/** Enter là viên thuốc cho tới khi người dùng chọn một hình phím khác. */
private val PILL = 99.dp

fun resolveKeyCorners(settings: KeyboardSettings, prefs: GboardFeaturePrefs): KeyCorners {
    val look = prefs.look
    val outline = KeyOutline.fromRaw(look.keyOutline)
    val base = outline?.corner?.dp ?: resolveKeyCorner(settings, prefs)
    fun pick(own: Float) = if (own >= 0f) own.dp else base
    val function = pick(look.fnCornerDp)
    return KeyCorners(pick(look.letterCornerDp), function, pick(look.spaceCornerDp), if (outline == null) PILL else function)
}

/** Đường viền của một phím. [radius] đã giới hạn trong nửa cạnh ngắn. */
fun keyPath(outline: KeyOutline, size: Size, radius: Float, inset: Float = 0f): Path {
    val area = Rect(inset, inset, size.width - inset, size.height - inset)
    val r = (radius - inset).coerceIn(0f, area.minDimension.coerceAtLeast(0f) / 2f)
    val path = Path()
    fun corners(topLeft: Float, topRight: Float, bottomRight: Float, bottomLeft: Float) = path.addRoundRect(
        RoundRect(area, CornerRadius(topLeft), CornerRadius(topRight), CornerRadius(bottomRight), CornerRadius(bottomLeft))
    )
    when (outline) {
        KeyOutline.SOFT, KeyOutline.SQUARE, KeyOutline.ROUND, KeyOutline.PILL -> corners(r, r, r, r)
        KeyOutline.ARCH -> corners(r, r, r * 0.2f, r * 0.2f)
        KeyOutline.LEAF -> corners(r, r * 0.15f, r, r * 0.15f)
        KeyOutline.DROP -> corners(r, r, r * 0.1f, r)
        KeyOutline.CUT -> path.apply {
            moveTo(area.left + r, area.top)
            lineTo(area.right - r, area.top)
            lineTo(area.right, area.top + r)
            lineTo(area.right, area.bottom - r)
            lineTo(area.right - r, area.bottom)
            lineTo(area.left + r, area.bottom)
            lineTo(area.left, area.bottom - r)
            lineTo(area.left, area.top + r)
            close()
        }
    }
    return path
}

/** Bốn góc giống nhau thì vẽ thẳng hình bo góc, nhanh hơn vẽ theo đường. */
val KeyOutline.isPlainRound: Boolean
    get() = this == KeyOutline.SOFT || this == KeyOutline.SQUARE || this == KeyOutline.ROUND || this == KeyOutline.PILL

/** Chữ hiện trên phím. Chỉ đổi cách hiện, chữ gõ ra vẫn theo Shift. */
fun LabelCase.show(label: String): String = when {
    label.length != 1 || !label[0].isLetter() -> label
    this == LabelCase.UPPER -> label.uppercase()
    this == LabelCase.LOWER -> label.lowercase()
    else -> label
}
