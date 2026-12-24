package com.example.data

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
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
    SYSTEM_DYNAMIC("Material You hệ thống"),
    PRESET("Chủ đề kính lỏng"),
    CUSTOM("Phối màu chuyên sâu");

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
    LIQUID_GLASS("Liquid Glass"),
    AMOLED("AMOLED"),
    PASTEL("Pastel"),
    MINIMAL("Tối giản"),
    ARTISTIC("Nghệ thuật");

    companion object {
        fun fromRaw(raw: String?): CommunityThemeCategory =
            entries.firstOrNull { it.name == raw } ?: LIQUID_GLASS
    }
}

data class BuiltInWallpaperPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    @DrawableRes val drawableRes: Int?,
    val isDark: Boolean,
    val accentHex: String
)

object BuiltInWallpapers {
    val all: List<BuiltInWallpaperPreset> = listOf(
        BuiltInWallpaperPreset(
            id = "",
            name = "Không ảnh nền",
            subtitle = "Nền kính lỏng thuần khiết",
            drawableRes = null,
            isDark = false,
            accentHex = "#0E7490"
        ),
        BuiltInWallpaperPreset(
            id = "aurora_glass",
            name = "Cực Quang Kính Lỏng",
            subtitle = "Lụa ánh sáng lam-tím sâu",
            drawableRes = R.drawable.img_bg_aurora_glass_1797939628900,
            isDark = true,
            accentHex = "#38BDF8"
        ),
        BuiltInWallpaperPreset(
            id = "sakura_mist",
            name = "Sương Mai Anh Đào",
            subtitle = "Hồng ngọc trai khúc xạ sáng",
            drawableRes = R.drawable.img_bg_sakura_mist_1797939627259,
            isDark = false,
            accentHex = "#DB2777"
        ),
        BuiltInWallpaperPreset(
            id = "emerald_dusk",
            name = "Hoàng Hôn Ngọc Bích",
            subtitle = "Núi sương chiều êm dịu",
            drawableRes = R.drawable.img_bg_emerald_dusk_1797939628906,
            isDark = true,
            accentHex = "#34D399"
        ),
        BuiltInWallpaperPreset(
            id = "obsidian_wave",
            name = "Sóng Hắc Diện",
            subtitle = "Kính tối chiều sâu sang trọng",
            drawableRes = R.drawable.img_glass_dark_backdrop_1797846484574,
            isDark = true,
            accentHex = "#6366F1"
        ),
        BuiltInWallpaperPreset(
            id = "arctic_prism",
            name = "Lăng Kính Băng",
            subtitle = "Pha lê sáng thanh thoát",
            drawableRes = R.drawable.img_glass_hero_backdrop_1797846486248,
            isDark = false,
            accentHex = "#0EA5E9"
        )
    )

    fun findById(id: String): BuiltInWallpaperPreset? = all.firstOrNull { it.id == id }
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
data class UserAiConfig(
    @DocumentId val id: String = "openrouter",
    val userId: String = "",
    val openRouterApiKey: String = "",
    val openRouterModel: String = LocalKeyboardMirror.DEFAULT_OPENROUTER_MODEL,
    val aiProviderMode: String = AiProviderMode.AUTO_HYBRID.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

const val APP_OWNER_EMAIL = "sn2429490@gmail.com"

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
    val wallpaperPresetId: String = "aurora_glass",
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
            authorName = "LuminaKey Studio",
            name = "Cực Quang Liquid Glass",
            description = "Hiệu ứng Liquid Glass trong suốt trên nền cực quang xanh-tím sâu thẳm",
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
            wallpaperPresetId = "aurora_glass",
            likesCount = 248,
            downloadsCount = 910
        ),
        CommunityTheme(
            id = "featured_sakura_crystal",
            authorUid = "luminakey_studio",
            authorName = "Minh Anh",
            name = "Pha Lê Sương Anh Đào",
            description = "Kính pha lê sáng thanh thoát, nút viên thuốc pastel dịu mắt",
            category = CommunityThemeCategory.PASTEL.name,
            accentHex = "#DB2777",
            tintHex = "#FFF1F7",
            keyFillHex = "#FFFFFF",
            keyTextHex = "#1E1B2E",
            glassOpacity = 0.68,
            glassBlurDp = 14.0,
            darkSurface = false,
            keyShapeStyle = KeyShapeStyle.PILL.name,
            keyMaterialStyle = KeyMaterialStyle.FROSTED_CRYSTAL.name,
            keyFontStyle = KeyFontStyle.OUTFIT.name,
            wallpaperPresetId = "sakura_mist",
            likesCount = 192,
            downloadsCount = 674
        ),
        CommunityTheme(
            id = "featured_emerald_dusk",
            authorUid = "luminakey_studio",
            authorName = "Đức Huy",
            name = "Hoàng Hôn Ngọc Bích",
            description = "Phong cảnh núi sương êm dịu với nút kính lỏng ánh ngọc",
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
            keyFontStyle = KeyFontStyle.PLUS_JAKARTA.name,
            wallpaperPresetId = "emerald_dusk",
            likesCount = 165,
            downloadsCount = 520
        ),
        CommunityTheme(
            id = "featured_cyber_amoled",
            authorUid = "luminakey_studio",
            authorName = "Tuấn Kiệt",
            name = "AMOLED Viền Sáng Neon",
            description = "Đen tuyệt đối tiết kiệm pin kèm viền phản quang công nghệ",
            category = CommunityThemeCategory.AMOLED.name,
            accentHex = "#22D3EE",
            tintHex = "#000000",
            keyFillHex = "#0D1117",
            keyTextHex = "#E2F8FF",
            glassOpacity = 0.84,
            glassBlurDp = 4.0,
            darkSurface = true,
            keyShapeStyle = KeyShapeStyle.FLAT.name,
            keyMaterialStyle = KeyMaterialStyle.LUMINOUS_OUTLINE.name,
            keyFontStyle = KeyFontStyle.SPACE_GROTESK.name,
            wallpaperPresetId = "",
            likesCount = 214,
            downloadsCount = 785
        ),
        CommunityTheme(
            id = "featured_minimal_paper",
            authorUid = "luminakey_studio",
            authorName = "Thảo Vy",
            name = "Tối Giản Không Viền",
            description = "Siêu thoáng sạch chuẩn Bắc Âu, chữ đậm sắc nét gõ siêu êm",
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
            wallpaperPresetId = "arctic_prism",
            likesCount = 143,
            downloadsCount = 490
        ),
        CommunityTheme(
            id = "featured_dev_mono",
            authorUid = "luminakey_studio",
            authorName = "Khánh Dev",
            name = "Studio Lập Trình 3D",
            description = "Phím nổi 3D cơ học cùng font JetBrains Mono chuẩn lập trình viên",
            category = CommunityThemeCategory.AMOLED.name,
            accentHex = "#A78BFA",
            tintHex = "#0F101A",
            keyFillHex = "#1E2030",
            keyTextHex = "#E2E8F0",
            glassOpacity = 0.82,
            glassBlurDp = 10.0,
            darkSurface = true,
            keyShapeStyle = KeyShapeStyle.SQUIRCLE.name,
            keyMaterialStyle = KeyMaterialStyle.SOFT_3D.name,
            keyFontStyle = KeyFontStyle.JETBRAINS_MONO.name,
            wallpaperPresetId = "obsidian_wave",
            likesCount = 179,
            downloadsCount = 612
        )
    )
}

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
    val darkSurface: Boolean,
    val wallpaperPresetId: String = ""
)

object CuratedPresets {
    val all: List<CuratedGlassPreset> = listOf(
        CuratedGlassPreset(
            id = "arctic_crystal",
            name = "Pha lê băng",
            subtitle = "Sáng trong, phản chiếu xanh ngọc",
            accentHex = "#0E7490",
            tintHex = "#E0F2FE",
            glassOpacity = 0.68,
            darkSurface = false,
            wallpaperPresetId = "arctic_prism"
        ),
        CuratedGlassPreset(
            id = "obsidian_liquid",
            name = "Hắc diện thạch",
            subtitle = "Nền tối sâu, viền ánh lam dịu",
            accentHex = "#38BDF8",
            tintHex = "#0F172A",
            glassOpacity = 0.60,
            darkSurface = true,
            wallpaperPresetId = "aurora_glass"
        ),
        CuratedGlassPreset(
            id = "aurora_prism",
            name = "Cực quang lăng kính",
            subtitle = "Chuyển sắc chàm ngọc thanh thoát",
            accentHex = "#6366F1",
            tintHex = "#EEF2FF",
            glassOpacity = 0.66,
            darkSurface = false,
            wallpaperPresetId = "aurora_glass"
        ),
        CuratedGlassPreset(
            id = "jade_mist",
            name = "Sương ngọc bích",
            subtitle = "Sắc xanh dịu mắt tối ưu ban ngày",
            accentHex = "#059669",
            tintHex = "#ECFDF5",
            glassOpacity = 0.70,
            darkSurface = false,
            wallpaperPresetId = "emerald_dusk"
        ),
        CuratedGlassPreset(
            id = "amber_glass",
            name = "Hổ phách đêm",
            subtitle = "Ánh vàng ấm trên kính tối sang trọng",
            accentHex = "#F59E0B",
            tintHex = "#1C1917",
            glassOpacity = 0.65,
            darkSurface = true,
            wallpaperPresetId = "obsidian_wave"
        ),
        CuratedGlassPreset(
            id = "tet_blossom",
            name = "Tết Hoa Đào",
            subtitle = "Sắc đỏ son & mai vàng rực rỡ bản sắc Việt",
            accentHex = "#E11D48",
            tintHex = "#FFF1F2",
            glassOpacity = 0.72,
            darkSurface = false,
            wallpaperPresetId = "sakura_mist"
        ),
        CuratedGlassPreset(
            id = "lotus_pink",
            name = "Sen Hồng Tây Hồ",
            subtitle = "Hồng sen dịu mắt, thanh nhã chuẩn Laban",
            accentHex = "#DB2777",
            tintHex = "#FDF2F8",
            glassOpacity = 0.70,
            darkSurface = false,
            wallpaperPresetId = "sakura_mist"
        ),
        CuratedGlassPreset(
            id = "hoian_lantern",
            name = "Đèn Lồng Hội An",
            subtitle = "Đêm phố cổ ấm áp với ánh vàng đèn lồng",
            accentHex = "#FBBF24",
            tintHex = "#1E1612",
            glassOpacity = 0.68,
            darkSurface = true,
            wallpaperPresetId = "emerald_dusk"
        ),
        CuratedGlassPreset(
            id = "matcha_highland",
            name = "Trà Xanh Bảo Lộc",
            subtitle = "Xanh lục cao nguyên dịu nhẹ khi gõ lâu",
            accentHex = "#15803D",
            tintHex = "#F0FDF4",
            glassOpacity = 0.72,
            darkSurface = false,
            wallpaperPresetId = "emerald_dusk"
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
