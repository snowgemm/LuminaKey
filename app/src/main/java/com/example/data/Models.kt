package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class InputMethodMode(val label: String) {
    TELEX("Telex"),
    VNI("VNI");

    companion object {
        fun fromRaw(raw: String?): InputMethodMode =
            entries.firstOrNull { it.name == raw } ?: TELEX
    }
}

enum class LanguageMode(val shortLabel: String, val displayLabel: String) {
    VI("VI", "Tiếng Việt"),
    EN("EN", "English"),
    VI_EN("VI·EN", "Song ngữ Việt - Anh");

    companion object {
        fun fromRaw(raw: String?): LanguageMode =
            entries.firstOrNull { it.name == raw } ?: VI_EN
    }
}

enum class ThemeMode(val displayLabel: String) {
    SYSTEM_DYNAMIC("Tự động theo hệ thống"),
    PRESET("Chủ đề kính lỏng"),
    CUSTOM("Màu sắc tự chọn");

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM_DYNAMIC
    }
}

enum class OneHandedMode(val displayLabel: String) {
    NONE("Đầy đủ"),
    LEFT("Một tay trái"),
    RIGHT("Một tay phải");

    companion object {
        fun fromRaw(raw: String?): OneHandedMode =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class ShortcutCategory(val displayLabel: String) {
    CHAT("Trò chuyện"),
    WORK("Công việc"),
    PERSONAL("Cá nhân"),
    GENERAL("Chung");

    companion object {
        fun fromRaw(raw: String?): ShortcutCategory =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

@Keep
@IgnoreExtraProperties
data class KeyboardSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val inputMethod: String = InputMethodMode.TELEX.name,
    val languageMode: String = LanguageMode.VI_EN.name,
    val themeMode: String = ThemeMode.SYSTEM_DYNAMIC.name,
    val selectedPresetId: String = "arctic_crystal",
    val customAccentHex: String = "#0E7490",
    val glassOpacity: Double = 0.72,
    val keyCornerRadiusDp: Double = 14.0,
    val keyboardHeightScale: Double = 1.0,
    val oneHandedMode: String = OneHandedMode.NONE.name,
    val showNumberRow: Boolean = true,
    val autoSpellCheck: Boolean = true,
    val hapticFeedback: Boolean = true,
    val ecoBatteryMode: Boolean = false,
    val incognitoMode: Boolean = false,
    val offlinePrivacyMode: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TextShortcut(
    @DocumentId val id: String = "",
    val userId: String = "",
    val trigger: String = "",
    val expansion: String = "",
    val category: String = ShortcutCategory.CHAT.name,
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomThemePreset(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val accentHex: String = "#0E7490",
    val tintHex: String = "#E0F2FE",
    val glassOpacity: Double = 0.72,
    val darkSurface: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CuratedGlassPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val accentHex: String,
    val tintHex: String,
    val glassOpacity: Double,
    val darkSurface: Boolean
)

object CuratedPresets {
    val all: List<CuratedGlassPreset> = listOf(
        CuratedGlassPreset(
            id = "arctic_crystal",
            name = "Pha lê băng",
            subtitle = "Sáng trong, phản chiếu xanh ngọc",
            accentHex = "#0E7490",
            tintHex = "#E0F2FE",
            glassOpacity = 0.74,
            darkSurface = false
        ),
        CuratedGlassPreset(
            id = "obsidian_liquid",
            name = "Hắc diện thạch",
            subtitle = "Nền tối sâu, viền ánh lam dịu",
            accentHex = "#38BDF8",
            tintHex = "#0F172A",
            glassOpacity = 0.68,
            darkSurface = true
        ),
        CuratedGlassPreset(
            id = "aurora_prism",
            name = "Cực quang lăng kính",
            subtitle = "Chuyển sắc chàm ngọc thanh thoát",
            accentHex = "#6366F1",
            tintHex = "#EEF2FF",
            glassOpacity = 0.72,
            darkSurface = false
        ),
        CuratedGlassPreset(
            id = "jade_mist",
            name = "Sương ngọc bích",
            subtitle = "Sắc xanh dịu mắt tối ưu ban ngày",
            accentHex = "#059669",
            tintHex = "#ECFDF5",
            glassOpacity = 0.75,
            darkSurface = false
        ),
        CuratedGlassPreset(
            id = "amber_glass",
            name = "Hổ phách đêm",
            subtitle = "Ánh vàng ấm trên kính tối sang trọng",
            accentHex = "#F59E0B",
            tintHex = "#1C1917",
            glassOpacity = 0.70,
            darkSurface = true
        ),
        CuratedGlassPreset(
            id = "tet_blossom",
            name = "Tết Hoa Đào",
            subtitle = "Sắc đỏ son & mai vàng rực rỡ bản sắc Việt",
            accentHex = "#E11D48",
            tintHex = "#FFF1F2",
            glassOpacity = 0.78,
            darkSurface = false
        ),
        CuratedGlassPreset(
            id = "lotus_pink",
            name = "Sen Hồng Tây Hồ",
            subtitle = "Hồng sen dịu mắt, thanh nhã chuẩn Laban",
            accentHex = "#DB2777",
            tintHex = "#FDF2F8",
            glassOpacity = 0.76,
            darkSurface = false
        ),
        CuratedGlassPreset(
            id = "hoian_lantern",
            name = "Đèn Lồng Hội An",
            subtitle = "Đêm phố cổ ấm áp với ánh vàng đèn lồng",
            accentHex = "#FBBF24",
            tintHex = "#1E1612",
            glassOpacity = 0.74,
            darkSurface = true
        ),
        CuratedGlassPreset(
            id = "matcha_highland",
            name = "Trà Xanh Bảo Lộc",
            subtitle = "Xanh lục cao nguyên dịu nhẹ khi gõ lâu",
            accentHex = "#15803D",
            tintHex = "#F0FDF4",
            glassOpacity = 0.76,
            darkSurface = false
        )
    )

    fun findById(id: String): CuratedGlassPreset? = all.firstOrNull { it.id == id }
}

object DefaultVietnameseShortcuts {
    val seeds: List<Triple<String, String, ShortcutCategory>> = listOf(
        Triple("ko", "không", ShortcutCategory.CHAT),
        Triple("dc", "được", ShortcutCategory.CHAT),
        Triple("ng", "người", ShortcutCategory.GENERAL),
        Triple("tks", "cảm ơn bạn nhiều nhé", ShortcutCategory.CHAT),
        Triple("hnay", "hôm nay", ShortcutCategory.GENERAL),
        Triple("mn", "mọi người", ShortcutCategory.CHAT),
        Triple("trc", "trước", ShortcutCategory.GENERAL),
        Triple("bh", "bây giờ", ShortcutCategory.CHAT),
        Triple("cccd", "Căn cước công dân", ShortcutCategory.WORK),
        Triple("tt", "Trân trọng,", ShortcutCategory.WORK)
    )
}
