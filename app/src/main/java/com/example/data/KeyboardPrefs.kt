package com.example.data

enum class GboardToolId(val label: String) {
    CLIPBOARD("Bảng nhớ"),
    TRANSLATE("Dịch"),
    AI_ASSIST("Viết lại"),
    TEXT_EDIT("Con trỏ"),
    OCR_SCAN("Quét chữ"),
    UNDO("Hoàn tác"),
    REDO("Làm lại"),
    ONE_HANDED("Một tay"),
    FLOATING("Phím nổi"),
    SPLIT("Tách đôi"),
    RESIZE("Chiều cao"),
    NUMPAD("Bàn số"),
    HANDWRITING("Viết tay"),
    QUICK_SHORTCUTS("Gõ tắt"),
    INCOGNITO("Ẩn danh"),
    SETTINGS("Cài đặt")
}

enum class KeyboardVisualStyle(val label: String, val subtitle: String) {
    LIQUID_GLASS("Trong mờ", "Nền trong mờ, viền phím sáng nhẹ"),
    GBOARD_MATERIAL("Material You", "Đổi màu theo hình nền máy"),
    OLED_DARK("Đen than", "Nền đen sâu, giúp tiết kiệm pin cho màn hình"),
    HIGH_CONTRAST("Tương phản cao", "Chữ to, độ tương phản cao, dễ nhìn"),
    CUSTOM_WALLPAPER("Ảnh nền của bạn", "Chọn ảnh từ máy hoặc bộ ảnh có sẵn làm nền phím")
}

/** Cách xếp phím khi xoay ngang máy. Dùng bởi AdaptiveKeyboardMetrics. */
enum class LandscapeLayoutMode {
    CENTERED_COMPACT,
    SPLIT_THUMB,
    FULL_WIDTH;

    companion object {
        fun fromRaw(raw: String?): LandscapeLayoutMode =
            entries.firstOrNull { it.name == raw } ?: CENTERED_COMPACT
    }
}

enum class LatinKeyboardLayout(val label: String, val subtitle: String) {
    QWERTY("QWERTY", "Bố cục phổ biến nhất"),
    QWERTZ("QWERTZ", "Chuẩn Trung Âu"),
    AZERTY("AZERTY", "Chuẩn Pháp"),
    PC("Kiểu máy tính", "Có sẵn hàng số trên cùng như bàn phím máy tính"),
    DVORAK("Dvorak", "Bố trí phím giúp đỡ mỏi tay khi gõ nhiều"),
    COLEMAK("Colemak", "Dễ làm quen, vẫn giữ cụm phím Z, X, C, V")
}

enum class KeyShapeStyle(val label: String) {
    SQUIRCLE("Bo góc mềm"),
    ROUNDED("Bo tròn vừa"),
    PILL("Viên thuốc"),
    FLAT("Phẳng gọn"),
    CIRCLE("Tròn nổi");

    companion object {
        fun fromRaw(raw: String?): KeyShapeStyle =
            entries.firstOrNull { it.name == raw } ?: SQUIRCLE
    }
}

enum class KeyMaterialStyle(val label: String) {
    LIQUID_GLASS("Trong mờ"),
    BORDERLESS("Không viền");

    companion object {
        fun fromRaw(raw: String?): KeyMaterialStyle =
            entries.firstOrNull { it.name == raw } ?: LIQUID_GLASS
    }
}

enum class FontCategory(val label: String) {
    SANS("Cơ bản"),
    ROUNDED("Bo tròn"),
    GEOMETRIC("Cá tính"),
    SERIF("Cổ điển"),
    MONO("Lập trình"),
    CUSTOM("Tải lên")
}

enum class KeyFontStyle(
    val label: String,
    val previewSample: String,
    val category: FontCategory
) {
    BE_VIETNAM("Be Vietnam Pro", "Rõ dấu, cân đối", FontCategory.SANS),
    ROBOTO("Theo máy", "Dùng font hệ thống", FontCategory.SANS),
    LEXEND("Lexend", "Rộng rãi, dễ đọc", FontCategory.SANS),
    MONTSERRAT("Montserrat", "Đậm nét, gọn", FontCategory.GEOMETRIC),
    NUNITO("Nunito", "Bo tròn, mềm", FontCategory.ROUNDED),
    BALOO_2("Baloo 2", "Tròn trịa, vui mắt", FontCategory.ROUNDED),
    LORA("Lora", "Có chân, kiểu sách", FontCategory.SERIF),
    JETBRAINS_MONO("JetBrains Mono", "Đều nét, hợp gõ code", FontCategory.MONO),
    CUSTOM_UPLOADED("Font của bạn", "Tệp .ttf hoặc .otf", FontCategory.CUSTOM);

    companion object {
        /** Tên font đã bỏ vẫn có thể nằm trong cài đặt cũ hoặc chủ đề cộng đồng, nên quy về font gần nhất. */
        fun fromRaw(raw: String?): KeyFontStyle = when (raw) {
            "ROUNDED", "QUICKSAND", "OUTFIT", "FREDOKA", "COMFORTAA" -> NUNITO
            "MANROPE", "SPACE_GROTESK", "JOSEFIN_SANS", "PLUS_JAKARTA" -> MONTSERRAT
            "SERIF", "PLAYFAIR", "MERRIWEATHER" -> LORA
            "MONO", "FIRA_CODE" -> JETBRAINS_MONO
            else -> entries.firstOrNull { it.name == raw } ?: BE_VIETNAM
        }
    }
}

enum class PerformanceTier(val label: String, val subtitle: String) {
    AUTO("Tự động", "Tự chỉnh theo cấu hình máy của bạn"),
    LITE("Nhẹ cho máy yếu", "Tắt hiệu ứng mờ, nén ảnh nền cho đỡ giật"),
    BALANCED("Cân bằng", "Giữ hiệu ứng vừa phải, đỡ tốn RAM và pin"),
    ULTRA("Đầy đủ", "Bật đủ hiệu ứng và bóng phím");

    companion object {
        fun fromRaw(raw: String?): PerformanceTier =
            entries.firstOrNull { it.name == raw } ?: AUTO
    }
}


enum class TopStripStyle(val label: String) {
    CLEAN("Gọn nhẹ"),
    PILL("Viên thuốc"),
    GLASS("Kính liền");

    companion object {
        fun fromRaw(raw: String?): TopStripStyle =
            entries.firstOrNull { it.name == raw } ?: CLEAN
    }
}

enum class KeySoundProfile(val label: String) {
    SYSTEM("Hệ thống"),
    MECHANICAL("Phím cơ êm"),
    WOOD("Gõ mộc"),
    BUBBLE("Giọt nước")
}

enum class AiProviderMode(val label: String, val subtitle: String) {
    AUTO_HYBRID("Tự động", "Dùng Firebase trước, lỗi thì tự chuyển sang OpenRouter"),
    OPENROUTER_FIRST("Ưu tiên OpenRouter", "Gọi thẳng OpenRouter miễn phí (hợp với bản APK tải từ GitHub)"),
    FIREBASE_ONLY("Chỉ dùng Firebase", "Chỉ kết nối qua Firebase")
}

enum class KeyboardFieldType {
    NORMAL,
    EMAIL,
    URI,
    NUMBER_PHONE
}

enum class KeyboardImeAction {
    NEWLINE,
    SEARCH,
    SEND,
    GO,
    NEXT,
    DONE
}

data class ClipboardItem(
    val id: String,
    val text: String,
    val createdAtMillis: Long,
    val isPinned: Boolean = false,
    val imagePath: String? = null,
    val mimeType: String? = null
) {
    val isImage: Boolean get() = !imagePath.isNullOrBlank()
}

data class GboardFeaturePrefs(
    val glideTypingEnabled: Boolean = true,
    val voiceButtonEnabled: Boolean = true,
    val clipboardHistoryEnabled: Boolean = true,
    val floatingKeyboardMode: Boolean = false,
    val modernTonePlacement: Boolean = true,
    val autoRestoreEnglish: Boolean = true,
    val doubleSpacePeriod: Boolean = true,
    val smartPunctuationSpacing: Boolean = true,
    val undoAutoCorrectOnBackspace: Boolean = true,
    val autoCapitalization: Boolean = true,
    val autoReturnFromSymbols: Boolean = true,
    val blockOffensiveWords: Boolean = true,
    val emojiSuggestionsEnabled: Boolean = true,
    val emojiFastAccessBar: Boolean = false,
    val showKeyBorders: Boolean = true,
    val showKeyPopupPreview: Boolean = true,
    val showSecondaryHints: Boolean = false,
    val keypressSoundEnabled: Boolean = false,
    val longPressDelayMs: Int = 260,
    val showGlideTrail: Boolean = true,
    val spacebarCursorEnabled: Boolean = true,
    val gestureDeleteEnabled: Boolean = true,
    val splitKeyboardMode: Boolean = false,
    val litePerformanceMode: Boolean = false,
    val visualStyle: String = KeyboardVisualStyle.LIQUID_GLASS.name,
    val wallpaperImagePath: String = "",
    val wallpaperDimAlpha: Float = 0.36f,
    val floatingXFraction: Float = 0.08f,
    val floatingYFraction: Float = 0.52f,
    val floatingWidthFraction: Float = 0.84f,
    val pinnedToolbarTools: List<String> = LocalKeyboardMirror.DEFAULT_PINNED_TOOLS,
    val enabledLanguages: List<String> = LocalKeyboardMirror.DEFAULT_ENABLED_LANGUAGES,
    val activeLanguageCode: String = "vi",
    val katakanaMode: Boolean = false,
    val autoCheckUpdates: Boolean = true,
    val updateRepoSlug: String = LocalKeyboardMirror.DEFAULT_UPDATE_REPO,
    val includePreReleases: Boolean = true,
    val customThemeDarkSurface: Boolean = false,
    val keyFontScale: Float = 1.0f,
    val bottomLiftDp: Int = 0,
    val flickKeysEnabled: Boolean = true,
    val hideCommaPeriod: Boolean = false,
    val vibrationStrength: Float = 0.65f,
    val keypressVolume: Float = 0.55f,
    val keySoundProfile: String = KeySoundProfile.SYSTEM.name,
    val showGlobeKey: Boolean = false,
    val showEmojisInSymbols: Boolean = true,
    val dynamicPasswordNumberRow: Boolean = true,
    val latinLayout: String = LatinKeyboardLayout.QWERTY.name,
    val keyShapeStyle: String = KeyShapeStyle.SQUIRCLE.name,
    val keyFontStyle: String = KeyFontStyle.BE_VIETNAM.name,
    val globalEmojiSkinTone: String = "",
    val telexAdvancedEnabled: Boolean = false,
    val consonantShorthandEnabled: Boolean = false,
    val labanAccentBarEnabled: Boolean = false,
    val vietnameseSlangExpandEnabled: Boolean = true,
    val aiProviderMode: String = AiProviderMode.AUTO_HYBRID.name,
    /** Khóa người dùng tự nhập, chỉ nằm trên máy. */
    val openRouterApiKey: String = "",
    /** Khóa chủ app chia sẻ, dùng khi người dùng không có khóa riêng. */
    val sharedOpenRouterApiKey: String = "",
    val openRouterModel: String = LocalKeyboardMirror.DEFAULT_OPENROUTER_MODEL,
    // Deep Liquid Glass Optics & Studio
    val glassBlurDp: Float = 14f,
    val specularRimIntensity: Float = 0.85f,
    val wallpaperPresetId: String = "",
    val wallpaperBlurDp: Float = 8f,
    val wallpaperZoom: Float = 1.0f,
    val wallpaperOffsetY: Float = 0f,
    val wallpaperTintHex: String = "",
    val keyMaterialStyle: String = KeyMaterialStyle.LIQUID_GLASS.name,
    val keyFontWeightLevel: Int = 1,
    val keyGapDp: Float = 4.5f,
    val keyboardCornerRadiusDp: Float = 20f,
    val customKeyFillHex: String = "",
    val customActionKeyHex: String = "",
    val customKeyTextHex: String = "",
    val customGlideTrailHex: String = "",
    val emojiSizeScale: Float = 1.0f,
    // Deep UX Settings & Production IME
    val recomposeOnCursorReturn: Boolean = true,
    val autocorrectLevel: Int = 0,
    val postCorrectionEnabled: Boolean = false,
    val splitMissingSpaceEnabled: Boolean = false,
    val keyRolloverEnabled: Boolean = true,
    val edgePalmRejectionDp: Int = 10,
    val chordingEnabled: Boolean = true,
    val progressiveBackspaceEnabled: Boolean = true,
    val spacebarSensitivity: Float = 1.0f,
    val vibrationDurationMs: Int = 20,
    val autoFloatOnLandscape: Boolean = true,
    val writingAssistEnabled: Boolean = true,
    val landscapeLayout: String = LandscapeLayoutMode.CENTERED_COMPACT.name,
    val splitGapDp: Int = 44,
    val sideMarginDp: Int = 2,
    val clipboardTtlMinutes: Int = 60,
    val recentScreenshotsInClipboard: Boolean = false,
    val screenshotsTreeUri: String = "",
    val perAppProgrammerRowEnabled: Boolean = true,
    val smartVoiceRamblerEnabled: Boolean = true,
    val openRouterCloudSyncEnabled: Boolean = true,
    val nextWordPredictionEnabled: Boolean = true,
    val autoIncognitoPrivateBrowser: Boolean = true,
    // Pro Studio, Typography, Low-End Tier & Minimal-Delta Commit
    val customFontPath: String = "",
    val syncFontToCompanionApp: Boolean = true,
    val useComposingUnderline: Boolean = false,
    val performanceTier: String = PerformanceTier.AUTO.name,
    val keyShadowElevationDp: Float = 1.5f,
    val keyVerticalGapDp: Float = 5.5f,
    val actionKeyCornerRadiusDp: Float = 24f,
    val secondaryHintScale: Float = 1.0f,
    val secondaryHintAlpha: Float = 0.48f,
    val keyLetterSpacingSp: Float = 0f,
    val gradientEnabled: Boolean = false,
    val gradientStartHex: String = "",
    val gradientEndHex: String = "",
    val gradientAngleDeg: Float = 135f,
    val wallpaperOffsetX: Float = 0f,
    val wallpaperSaturation: Float = 1.0f,
    val wallpaperTintAlpha: Float = 0.25f,
    val wallpaperTopFade: Boolean = true,
    val customKeyBorderHex: String = "",
    val customKeyBorderWidthDp: Float = 0.8f,
    val customToolbarHex: String = "",
    val customSecondaryTextHex: String = "",
    val topStripStyle: String = TopStripStyle.CLEAN.name,
    val glideTrailThicknessDp: Float = 4.5f,
    val activeCommunityThemeId: String = "",
    val customFontDisplayName: String = ""
)

/** Khóa dùng để gọi OpenRouter: khóa riêng trước, không có mới dùng khóa chung. */
val GboardFeaturePrefs.activeOpenRouterKey: String
    get() = openRouterApiKey.ifBlank { sharedOpenRouterApiKey }

/** Nhận khóa chung. Khóa đang lưu trùng khóa chung là do bản cũ chép vào, không phải khóa riêng. */
fun GboardFeaturePrefs.withSharedOpenRouterKey(shared: String): GboardFeaturePrefs = copy(
    openRouterApiKey = if (openRouterApiKey == shared) "" else openRouterApiKey,
    sharedOpenRouterApiKey = shared
)
