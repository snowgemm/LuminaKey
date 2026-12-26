package com.example.data

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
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
    SYSTEM_DYNAMIC("Theo máy"),
    PRESET("Chủ đề có sẵn"),
    CUSTOM("Tự phối màu");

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

enum class CommunityThemeCategory(val displayLabel: String) {
    LIQUID_GLASS("Nhiều màu"),
    AMOLED("AMOLED"),
    PASTEL("Pastel"),
    MINIMAL("Tối giản"),
    ARTISTIC("Nghệ thuật");

    companion object {
        fun fromRaw(raw: String?): CommunityThemeCategory =
            entries.firstOrNull { it.name == raw } ?: LIQUID_GLASS
    }
}

/** Màu Lục, xem ui/theme/LuminaThemes.kt. */
const val DEFAULT_THEME_ID = "a_luc"

@Keep
@Immutable
@IgnoreExtraProperties
data class KeyboardSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val inputMethod: String = InputMethodMode.TELEX.name,
    val languageMode: String = LanguageMode.VI_EN.name,
    val themeMode: String = ThemeMode.PRESET.name,
    val selectedPresetId: String = DEFAULT_THEME_ID,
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
data class SharedOpenRouterConfig(
    @DocumentId val id: String = "openrouter",
    val openRouterApiKey: String = "",
    val defaultModel: String = LocalKeyboardMirror.DEFAULT_OPENROUTER_MODEL,
    val enabled: Boolean = true,
    val updatedByUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class AppAnnouncement(
    val enabled: Boolean = false,
    val id: String = "",
    val type: String = "info",
    val title: String = "",
    val message: String = "",
    val actionLabel: String = "",
    val actionUrl: String = "",
    val dismissible: Boolean = true,
    val minVersionCode: Int = 0,
    val maxVersionCode: Int = 0
) {
    fun shouldShowFor(versionCode: Int, dismissedId: String): Boolean {
        if (!enabled || id.isBlank() || (title.isBlank() && message.isBlank())) return false
        if (dismissible && dismissedId == id) return false
        if (minVersionCode > 0 && versionCode < minVersionCode) return false
        if (maxVersionCode > 0 && versionCode > maxVersionCode) return false
        return true
    }

    fun safeActionUrl(): String? {
        val clean = actionUrl.trim()
        return clean.takeIf { it.startsWith("https://", ignoreCase = true) && !it.any(Char::isWhitespace) }
    }
}

@Keep
@Immutable
@IgnoreExtraProperties
data class AppRemoteControls(
    val aiEnabled: Boolean = true,
    val communityEnabled: Boolean = true,
    val minSupportedVersionCode: Int = 0,
    val defaultUpdateRepo: String = "",
    val maintenanceMessage: String = ""
)

@Keep
@Immutable
@IgnoreExtraProperties
data class CommunityTheme(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = CommunityThemeCategory.LIQUID_GLASS.name,
    val accentHex: String = "#38BDF8",
    val tintHex: String = "#0F172A",
    val keyFillHex: String = "#1E293B",
    val keyTextHex: String = "#F8FAFC",
    val glassOpacity: Double = 0.64,
    val glassBlurDp: Double = 16.0,
    val darkSurface: Boolean = true,
    val keyShapeStyle: String = KeyShapeStyle.SQUIRCLE.name,
    val keyMaterialStyle: String = KeyMaterialStyle.LIQUID_GLASS.name,
    val keyFontStyle: String = KeyFontStyle.BE_VIETNAM.name,
    val wallpaperPresetId: String = "",
    val likesCount: Long = 0L,
    val downloadsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object CuratedCommunityThemes {
    val featured: List<CommunityTheme> = listOf(
        CommunityTheme(
            id = "featured_aurora_liquid",
            authorUid = "luminakey_studio",
            authorName = "LuminaKey",
            name = "Đêm lam",
            description = "Nền xanh đêm, nút Enter xanh da trời",
            category = CommunityThemeCategory.LIQUID_GLASS.name,
            accentHex = "#38BDF8",
            tintHex = "#0B1220",
            keyFillHex = "#1E293B",
            keyTextHex = "#F8FAFC",
            glassOpacity = 0.58,
            glassBlurDp = 16.0,
            darkSurface = true,
            keyShapeStyle = KeyShapeStyle.SQUIRCLE.name,
            keyMaterialStyle = KeyMaterialStyle.LIQUID_GLASS.name,
            keyFontStyle = KeyFontStyle.BE_VIETNAM.name,
            wallpaperPresetId = "",
            likesCount = 0
        ),
        CommunityTheme(
            id = "featured_sakura_crystal",
            authorUid = "luminakey_studio",
            authorName = "LuminaKey",
            name = "Anh đào",
            description = "Nền hồng nhạt, phím trắng bo tròn",
            category = CommunityThemeCategory.PASTEL.name,
            accentHex = "#DB2777",
            tintHex = "#FFF1F7",
            keyFillHex = "#FFFFFF",
            keyTextHex = "#1E1B2E",
            glassOpacity = 0.68,
            glassBlurDp = 14.0,
            darkSurface = false,
            keyShapeStyle = KeyShapeStyle.PILL.name,
            keyMaterialStyle = KeyMaterialStyle.LIQUID_GLASS.name,
            keyFontStyle = KeyFontStyle.NUNITO.name,
            wallpaperPresetId = "",
            likesCount = 0
        ),
        CommunityTheme(
            id = "featured_emerald_dusk",
            authorUid = "luminakey_studio",
            authorName = "LuminaKey",
            name = "Ngọc bích",
            description = "Nền xanh rêu đậm, nút Enter xanh ngọc",
            category = CommunityThemeCategory.ARTISTIC.name,
            accentHex = "#34D399",
            tintHex = "#091B17",
            keyFillHex = "#132E28",
            keyTextHex = "#ECFDF5",
            glassOpacity = 0.60,
            glassBlurDp = 12.0,
            darkSurface = true,
            keyShapeStyle = KeyShapeStyle.ROUNDED.name,
            keyMaterialStyle = KeyMaterialStyle.LIQUID_GLASS.name,
            keyFontStyle = KeyFontStyle.MONTSERRAT.name,
            wallpaperPresetId = "",
            likesCount = 0
        ),
        CommunityTheme(
            id = "featured_cyber_amoled",
            authorUid = "luminakey_studio",
            authorName = "LuminaKey",
            name = "Đen xanh lơ",
            description = "Nền đen hẳn, nút Enter xanh lơ",
            category = CommunityThemeCategory.AMOLED.name,
            accentHex = "#22D3EE",
            tintHex = "#000000",
            keyFillHex = "#0D1117",
            keyTextHex = "#E2F8FF",
            glassOpacity = 0.84,
            glassBlurDp = 4.0,
            darkSurface = true,
            keyShapeStyle = KeyShapeStyle.FLAT.name,
            keyMaterialStyle = KeyMaterialStyle.LIQUID_GLASS.name,
            keyFontStyle = KeyFontStyle.LEXEND.name,
            wallpaperPresetId = "",
            likesCount = 0
        ),
        CommunityTheme(
            id = "featured_minimal_paper",
            authorUid = "luminakey_studio",
            authorName = "LuminaKey",
            name = "Không nền phím",
            description = "Chữ nằm thẳng trên nền sáng",
            category = CommunityThemeCategory.MINIMAL.name,
            accentHex = "#2563EB",
            tintHex = "#F4F7FB",
            keyFillHex = "#FFFFFF",
            keyTextHex = "#0F172A",
            glassOpacity = 0.88,
            glassBlurDp = 8.0,
            darkSurface = false,
            keyShapeStyle = KeyShapeStyle.ROUNDED.name,
            keyMaterialStyle = KeyMaterialStyle.BORDERLESS.name,
            keyFontStyle = KeyFontStyle.BE_VIETNAM.name,
            wallpaperPresetId = "",
            likesCount = 0
        ),
        CommunityTheme(
            id = "featured_dev_mono",
            authorUid = "luminakey_studio",
            authorName = "LuminaKey",
            name = "Gõ code",
            description = "Nền tối, chữ đều nét JetBrains Mono",
            category = CommunityThemeCategory.AMOLED.name,
            accentHex = "#A78BFA",
            tintHex = "#0F101A",
            keyFillHex = "#1E2030",
            keyTextHex = "#E2E8F0",
            glassOpacity = 0.82,
            glassBlurDp = 10.0,
            darkSurface = true,
            keyShapeStyle = KeyShapeStyle.SQUIRCLE.name,
            keyMaterialStyle = KeyMaterialStyle.LIQUID_GLASS.name,
            keyFontStyle = KeyFontStyle.JETBRAINS_MONO.name,
            wallpaperPresetId = "",
            likesCount = 0
        )
    )
}

@Keep
@Immutable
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
@Immutable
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
