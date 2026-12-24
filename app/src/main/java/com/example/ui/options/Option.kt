package com.example.ui.options

import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.ui.SettingsGroup
import kotlin.math.roundToInt

/** Mọi lựa chọn của người dùng, gộp phần đồng bộ và phần chỉ nằm trên máy. */
internal data class Choices(val s: KeyboardSettings, val p: GboardFeaturePrefs) {
    fun s(change: KeyboardSettings.() -> KeyboardSettings) = copy(s = s.change())
    fun p(change: GboardFeaturePrefs.() -> GboardFeaturePrefs) = copy(p = p.change())
    fun look(change: com.example.data.LookPrefs.() -> com.example.data.LookPrefs) = copy(p = p.copy(look = p.look.change()))
    fun keys(change: com.example.data.KeysPrefs.() -> com.example.data.KeysPrefs) = copy(p = p.copy(keys = p.keys.change()))

    companion object {
        val Default = Choices(KeyboardSettings(), GboardFeaturePrefs())
    }
}

/** Các thẻ của màn hình Chỉnh phím và chữ. */
internal enum class EditorTab(val title: String) { PHOTO("Nền"), COLOR("Màu"), KEYS("Phím"), TEXT("Chữ"), TOUCH("Chạm") }

/** Nơi duy nhất một tùy chọn xuất hiện. [more] là nằm dưới "Tùy chọn khác", [tile] là ô thứ mấy. */
internal data class Place(val group: SettingsGroup? = null, val tab: EditorTab? = null, val tile: Int = 0, val more: Boolean = false)

/**
 * Một tùy chọn. Màn hình, ô tìm kiếm, chấm "đã đổi", nút Đặt lại và bài kiểm tra đều đọc từ đây,
 * nên thêm một tùy chọn chỉ là thêm một dòng trong danh mục.
 */
internal sealed class Option {
    abstract val id: String
    abstract val title: String
    abstract val hint: String?
    abstract val alias: String
    abstract val place: Place
    abstract val shown: (Choices) -> Boolean
    abstract fun reset(now: Choices): Choices
    fun changed(now: Choices): Boolean = reset(now) != now
}

internal class Toggle(
    override val id: String, override val title: String, override val hint: String?, override val place: Place, override val alias: String = "",
    override val shown: (Choices) -> Boolean = { true },
    val get: (Choices) -> Boolean, val set: Choices.(Boolean) -> Choices
) : Option() {
    override fun reset(now: Choices) = now.set(get(Choices.Default))
}

/**
 * Thanh kéo. [get] là số đang có hiệu lực. [clear] đưa về "chưa chỉnh" khi mặc định không phải một số cố định.
 * [factor] đổi số lưu thành số người dùng thấy, ví dụ 0,65 thành 65.
 */
internal class Slide(
    override val id: String, override val title: String, override val hint: String?, override val place: Place, val range: ClosedFloatingPointRange<Float>,
    override val alias: String = "", val unit: String = "", val factor: Float = 1f, val decimals: Int = 0,
    override val shown: (Choices) -> Boolean = { true },
    val get: (Choices) -> Float, val set: Choices.(Float) -> Choices, val clear: (Choices.() -> Choices)? = null
) : Option() {
    override fun reset(now: Choices) = clear?.invoke(now) ?: now.set(get(Choices.Default))

    fun format(value: Float): String = number(value) + unit

    fun number(value: Float): String {
        val shown = value * factor
        if (decimals == 0) return shown.roundToInt().toString()
        val tenths = (shown * 10).roundToInt()
        return if (tenths % 10 == 0) (tenths / 10).toString() else "${if (tenths < 0) "-" else ""}${Math.abs(tenths) / 10},${Math.abs(tenths) % 10}"
    }

    /** Số người dùng gõ vào, kéo về trong khoảng cho phép. Null nếu không phải số. */
    fun parse(text: String): Float? =
        text.trim().removeSuffix(unit.trim()).trim().replace(',', '.').toFloatOrNull()?.takeIf { it.isFinite() }?.div(factor)?.coerceIn(range)
}

internal class Pick(
    override val id: String, override val title: String, override val hint: String?, override val place: Place, val options: List<Pair<String, String>>,
    override val alias: String = "",
    override val shown: (Choices) -> Boolean = { true },
    val hintFor: ((String) -> String)? = null,
    val get: (Choices) -> String, val set: Choices.(String) -> Choices, val clear: (Choices.() -> Choices)? = null
) : Option() {
    override fun reset(now: Choices) = clear?.invoke(now) ?: now.set(get(Choices.Default))
}

/** Tùy chọn có cách hiện riêng (danh sách kéo thả, bảng màu, bộ chọn tệp). Màn hình chứa nó tự vẽ. */
internal class Special(
    override val id: String, override val title: String, override val hint: String?, override val place: Place, override val alias: String = "",
    override val shown: (Choices) -> Boolean = { true },
    val clear: Choices.() -> Choices
) : Option() {
    override fun reset(now: Choices) = now.clear()
}
