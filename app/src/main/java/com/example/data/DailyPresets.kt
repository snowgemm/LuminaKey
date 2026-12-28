package com.example.data

import kotlin.math.abs

/**
 * Bộ cài đặt sẵn cho nhu cầu gõ hằng ngày.
 * Chỉ đổi các thông số gõ và kích thước; luôn giữ nguyên chủ đề, ảnh nền, ngôn ngữ và tài khoản của người dùng.
 */
enum class DailyPreset(
    val title: String,
    val subtitle: String,
    val badge: String
) {
    DAILY_CHAT(
        title = "Nhắn tin hằng ngày",
        subtitle = "Phím cân đối, gợi ý từ và rung nhẹ",
        badge = "Mặc định"
    ),
    FAST_COMPACT(
        title = "Gõ nhanh gọn",
        subtitle = "Có hàng số, phím gọn vừa tầm tay",
        badge = "Gọn nhẹ"
    ),
    LARGE_CLEAR(
        title = "Chữ to dễ bấm",
        subtitle = "Phím cao, chữ lớn và viền phím rõ",
        badge = "Dễ nhìn"
    ),
    ONE_HAND_LIGHT(
        title = "Một tay gọn nhẹ",
        subtitle = "Thu phím sang phải, vừa tầm ngón cái",
        badge = "Một tay"
    );

    fun applyTo(settings: KeyboardSettings): KeyboardSettings = when (this) {
        DAILY_CHAT -> settings.copy(
            showNumberRow = false,
            keyboardHeightScale = 1.0,
            hapticFeedback = true,
            autoSpellCheck = true,
            oneHandedMode = OneHandedMode.NONE.name
        )
        FAST_COMPACT -> settings.copy(
            showNumberRow = true,
            keyboardHeightScale = 0.92,
            hapticFeedback = true,
            autoSpellCheck = true,
            oneHandedMode = OneHandedMode.NONE.name
        )
        LARGE_CLEAR -> settings.copy(
            showNumberRow = true,
            keyboardHeightScale = 1.18,
            hapticFeedback = true,
            autoSpellCheck = true,
            oneHandedMode = OneHandedMode.NONE.name
        )
        ONE_HAND_LIGHT -> settings.copy(
            showNumberRow = false,
            keyboardHeightScale = 1.0,
            hapticFeedback = true,
            autoSpellCheck = true,
            oneHandedMode = OneHandedMode.RIGHT.name
        )
    }

    fun applyTo(prefs: GboardFeaturePrefs): GboardFeaturePrefs = when (this) {
        DAILY_CHAT -> prefs.copy(
            splitKeyboardMode = false,
            floatingKeyboardMode = false,
            keyFontScale = 1.0f,
            autocorrectLevel = 2,
            clipboardHistoryEnabled = true,
            glideTypingEnabled = true
        )
        FAST_COMPACT -> prefs.copy(
            splitKeyboardMode = false,
            floatingKeyboardMode = false,
            keyFontScale = 0.95f,
            autocorrectLevel = 2,
            glideTypingEnabled = true
        )
        LARGE_CLEAR -> prefs.copy(
            splitKeyboardMode = false,
            floatingKeyboardMode = false,
            keyFontScale = 1.20f,
            showKeyBorders = true,
            autocorrectLevel = 2
        )
        ONE_HAND_LIGHT -> prefs.copy(
            splitKeyboardMode = false,
            floatingKeyboardMode = false,
            keyFontScale = 1.0f,
            glideTypingEnabled = true
        )
    }

    fun matches(settings: KeyboardSettings, prefs: GboardFeaturePrefs): Boolean {
        if (prefs.splitKeyboardMode || prefs.floatingKeyboardMode) return false
        val oneHand = OneHandedMode.fromRaw(settings.oneHandedMode)
        return when (this) {
            DAILY_CHAT -> !settings.showNumberRow &&
                abs(settings.keyboardHeightScale - 1.0) <= 0.03 &&
                abs(prefs.keyFontScale - 1.0f) <= 0.03f &&
                oneHand == OneHandedMode.NONE
            FAST_COMPACT -> settings.showNumberRow &&
                abs(settings.keyboardHeightScale - 0.92) <= 0.03 &&
                abs(prefs.keyFontScale - 0.95f) <= 0.03f &&
                oneHand == OneHandedMode.NONE
            LARGE_CLEAR -> settings.showNumberRow &&
                abs(settings.keyboardHeightScale - 1.18) <= 0.03 &&
                abs(prefs.keyFontScale - 1.20f) <= 0.04f &&
                prefs.showKeyBorders &&
                oneHand == OneHandedMode.NONE
            ONE_HAND_LIGHT -> !settings.showNumberRow &&
                abs(settings.keyboardHeightScale - 1.0) <= 0.03 &&
                oneHand == OneHandedMode.RIGHT
        }
    }
}
