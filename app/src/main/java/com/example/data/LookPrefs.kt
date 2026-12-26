package com.example.data

import androidx.compose.runtime.Immutable

/** Hình của phím. [corner] là góc khi người dùng chưa kéo thanh góc. */
enum class KeyOutline(val label: String, val corner: Float) {
    SOFT("Bo mềm", 12f),
    SQUARE("Vuông", 3f),
    ROUND("Bo tròn", 18f),
    PILL("Viên thuốc", 28f),
    ARCH("Vòm", 18f),
    LEAF("Chiếc lá", 18f),
    DROP("Giọt nước", 20f),
    CUT("Vát góc", 10f);

    companion object {
        fun fromRaw(raw: String?): KeyOutline? = entries.firstOrNull { it.name == raw }
    }
}

enum class KeyFill(val label: String) {
    SOLID("Đặc"),
    CLEAR("Trong"),
    OUTLINE("Viền"),
    GLOSS("Bóng"),
    TEXT_ONLY("Chỉ chữ"),
    ENTER_ONLY("Chỉ Enter có nền");

    companion object {
        fun fromRaw(raw: String?): KeyFill? = entries.firstOrNull { it.name == raw }
    }
}

enum class PressEffect(val label: String) {
    NONE("Không"), LIGHT("Sáng"), SINK("Lún"), GROW("Phóng nhẹ"), BOUNCE("Nảy"), RIPPLE("Gợn");

    companion object {
        fun fromRaw(raw: String?): PressEffect = entries.firstOrNull { it.name == raw } ?: LIGHT
    }
}

enum class LabelCase(val label: String) {
    SHIFT("Theo phím Shift"), LOWER("Luôn thường"), UPPER("Luôn hoa");

    companion object {
        fun fromRaw(raw: String?): LabelCase = entries.firstOrNull { it.name == raw } ?: SHIFT
    }
}

/**
 * Phần vẻ ngoài thêm từ bản 2.1. Chuỗi rỗng và [AUTO] nghĩa là chưa chỉnh, theo giao diện đang chọn,
 * nên máy đã cài từ trước không đổi gì sau khi cập nhật.
 */
@Immutable
data class LookPrefs(
    val keyOutline: String = "",
    val keyFill: String = "",
    val letterCornerDp: Float = AUTO,
    val fnCornerDp: Float = AUTO,
    val spaceCornerDp: Float = AUTO,
    val keyOpacity: Float = AUTO,
    val keyBorderDp: Float = AUTO,
    val keyShadowDp: Float = AUTO,
    val keyHex: String = "",
    val fnHex: String = "",
    val enterHex: String = "",
    val inkHex: String = "",
    val onEnterHex: String = "",
    val hintHex: String = "",
    val stripHex: String = "",
    val trailHex: String = "",
    val borderHex: String = "",
    val keepReadable: Boolean = true,
    /** Ảnh có sẵn chỉ theo các thanh chỉnh ảnh sau khi người dùng đã kéo một thanh. */
    val photoAdjusted: Boolean = false,
    val photoTintHex: String = "",
    val labelCase: String = LabelCase.SHIFT.name,
    val labelOffsetDp: Float = 0f,
    val hintStrength: Float = 1f,
    val pressEffect: String = PressEffect.LIGHT.name,
    val pressSpeed: Float = 1f,
    val popupScale: Float = 1f
) {
    /** Bỏ mọi màu riêng từng phần, giữ hình dáng phím và chữ. */
    fun withoutColors() = copy(
        keyHex = "", fnHex = "", enterHex = "", inkHex = "", onEnterHex = "", hintHex = "", stripHex = "", trailHex = "", borderHex = ""
    )

    companion object {
        const val AUTO = -1f

        internal val SPECS: List<PrefSpec<LookPrefs>> = listOf(
            textPref("look_key_outline", { it.keyOutline }, { copy(keyOutline = it) }),
            textPref("look_key_fill", { it.keyFill }, { copy(keyFill = it) }),
            floatPref("look_letter_corner_dp", 0f..28f, { it.letterCornerDp }, { copy(letterCornerDp = it) }, AUTO),
            floatPref("look_fn_corner_dp", 0f..28f, { it.fnCornerDp }, { copy(fnCornerDp = it) }, AUTO),
            floatPref("look_space_corner_dp", 0f..28f, { it.spaceCornerDp }, { copy(spaceCornerDp = it) }, AUTO),
            floatPref("look_key_opacity", 0f..1f, { it.keyOpacity }, { copy(keyOpacity = it) }, AUTO),
            floatPref("look_key_border_dp", 0f..3f, { it.keyBorderDp }, { copy(keyBorderDp = it) }, AUTO),
            floatPref("look_key_shadow_dp", 0f..5f, { it.keyShadowDp }, { copy(keyShadowDp = it) }, AUTO),
            textPref("look_key_hex", { it.keyHex }, { copy(keyHex = it) }),
            textPref("look_fn_hex", { it.fnHex }, { copy(fnHex = it) }),
            textPref("look_enter_hex", { it.enterHex }, { copy(enterHex = it) }),
            textPref("look_ink_hex", { it.inkHex }, { copy(inkHex = it) }),
            textPref("look_on_enter_hex", { it.onEnterHex }, { copy(onEnterHex = it) }),
            textPref("look_hint_hex", { it.hintHex }, { copy(hintHex = it) }),
            textPref("look_strip_hex", { it.stripHex }, { copy(stripHex = it) }),
            textPref("look_trail_hex", { it.trailHex }, { copy(trailHex = it) }),
            textPref("look_border_hex", { it.borderHex }, { copy(borderHex = it) }),
            flagPref("look_keep_readable", { it.keepReadable }, { copy(keepReadable = it) }),
            flagPref("look_photo_adjusted", { it.photoAdjusted }, { copy(photoAdjusted = it) }),
            textPref("look_photo_tint_hex", { it.photoTintHex }, { copy(photoTintHex = it) }),
            textPref("look_label_case", { it.labelCase }, { copy(labelCase = it) }),
            floatPref("look_label_offset_dp", -6f..6f, { it.labelOffsetDp }, { copy(labelOffsetDp = it) }),
            floatPref("look_hint_strength", 0.3f..1f, { it.hintStrength }, { copy(hintStrength = it) }),
            textPref("look_press_effect", { it.pressEffect }, { copy(pressEffect = it) }),
            floatPref("look_press_speed", 0.5f..2f, { it.pressSpeed }, { copy(pressSpeed = it) }),
            floatPref("look_popup_scale", 0.8f..1.5f, { it.popupScale }, { copy(popupScale = it) })
        )
    }
}
