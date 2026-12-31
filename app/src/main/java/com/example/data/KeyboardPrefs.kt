package com.example.data

import androidx.compose.runtime.Immutable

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
    WEB_SEARCH("Tìm web"),
    INCOGNITO("Ẩn danh"),
    EXAM_MODE("Chế độ thi"),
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
    FULL_WIDTH,
    SPLIT_THUMB;

    companion object {
        fun fromRaw(raw: String?): LandscapeLayoutMode =
            entries.firstOrNull { it.name == raw } ?: FULL_WIDTH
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
    HAND("Viết tay"),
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
    INTER("Inter", "Gọn, rõ ở cỡ nhỏ", FontCategory.SANS),
    PLUS_JAKARTA_SANS("Plus Jakarta Sans", "Mở, hiện đại", FontCategory.SANS),
    MANROPE("Manrope", "Đều, thoáng", FontCategory.SANS),
    BARLOW("Barlow", "Hẹp nhẹ, gọn", FontCategory.SANS),
    SIGNIKA("Signika", "Ấm, dễ nhìn", FontCategory.SANS),
    NUNITO("Nunito", "Bo tròn, mềm", FontCategory.ROUNDED),
    QUICKSAND("Quicksand", "Nét tròn, nhẹ", FontCategory.ROUNDED),
    COMFORTAA("Comfortaa", "Tròn hẳn, vui", FontCategory.ROUNDED),
    BALOO_2("Baloo 2", "Tròn trịa, vui mắt", FontCategory.ROUNDED),
    MONTSERRAT("Montserrat", "Đậm nét, gọn", FontCategory.GEOMETRIC),
    RALEWAY("Raleway", "Thanh, dáng cao", FontCategory.GEOMETRIC),
    JOSEFIN_SANS("Josefin Sans", "Kiểu xưa, thanh mảnh", FontCategory.GEOMETRIC),
    EXO_2("Exo 2", "Kiểu công nghệ", FontCategory.GEOMETRIC),
    SPACE_GROTESK("Space Grotesk", "Góc cạnh, lạ mắt", FontCategory.GEOMETRIC),
    OSWALD("Oswald", "Cao và hẹp", FontCategory.GEOMETRIC),
    BUNGEE("Bungee", "Biển hiệu, rất đậm", FontCategory.GEOMETRIC),
    DELA_GOTHIC_ONE("Dela Gothic One", "Dày, nổi bật", FontCategory.GEOMETRIC),
    LORA("Lora", "Có chân, kiểu sách", FontCategory.SERIF),
    BITTER("Bitter", "Có chân, chắc nét", FontCategory.SERIF),
    PLAYFAIR_DISPLAY("Playfair Display", "Có chân, trang trọng", FontCategory.SERIF),
    ROBOTO_SLAB("Roboto Slab", "Chân vuông, rõ", FontCategory.SERIF),
    DANCING_SCRIPT("Dancing Script", "Chữ viết bay bướm", FontCategory.HAND),
    PACIFICO("Pacifico", "Nét cọ, liền mạch", FontCategory.HAND),
    LOBSTER("Lobster", "Nét cọ, đậm", FontCategory.HAND),
    PATRICK_HAND("Patrick Hand", "Chữ viết tay gọn", FontCategory.HAND),
    ITIM("Itim", "Chữ viết tay tròn", FontCategory.HAND),
    MALI("Mali", "Chữ học trò", FontCategory.HAND),
    JETBRAINS_MONO("JetBrains Mono", "Đều nét, hợp gõ code", FontCategory.MONO),
    VT323("VT323", "Kiểu màn hình cũ", FontCategory.MONO),
    CUSTOM_UPLOADED("Font của bạn", "Tệp .ttf hoặc .otf", FontCategory.CUSTOM);

    /** Tên ghi khi chia sẻ giao diện: chỉ dùng các tên mà bản cũ của app đã biết. */
    val sharedName: String
        get() = if (this in SHARED_BEFORE) name else when (category) {
            FontCategory.ROUNDED -> NUNITO
            FontCategory.GEOMETRIC -> MONTSERRAT
            FontCategory.SERIF -> LORA
            FontCategory.MONO -> JETBRAINS_MONO
            else -> BE_VIETNAM
        }.name

    companion object {
        private val SHARED_BEFORE by lazy {
            setOf(BE_VIETNAM, ROBOTO, LEXEND, MONTSERRAT, NUNITO, BALOO_2, LORA, JETBRAINS_MONO, CUSTOM_UPLOADED)
        }

        /** Tên font đã bỏ vẫn có thể nằm trong cài đặt cũ hoặc chủ đề cộng đồng, nên quy về font gần nhất. */
        fun fromRaw(raw: String?): KeyFontStyle = when (raw) {
            "ROUNDED", "OUTFIT", "FREDOKA" -> NUNITO
            "PLUS_JAKARTA" -> PLUS_JAKARTA_SANS
            "PLAYFAIR" -> PLAYFAIR_DISPLAY
            "SERIF", "MERRIWEATHER" -> LORA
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


enum class KeySoundProfile(val label: String) {
    SYSTEM("Hệ thống"),
    MECHANICAL("Phím cơ êm"),
    WOOD("Gõ mộc"),
    BUBBLE("Giọt nước"),
    CUSTOM("Tiếng của bạn")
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

@Immutable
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

@Immutable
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
    val floatingYFraction: Float = 0.42f,
    val floatingWidthFraction: Float = 0.84f,
    val floatingHeightScale: Float = 1.0f,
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
    val wallpaperPresetId: String = "",
    val wallpaperBlurDp: Float = 8f,
    val wallpaperZoom: Float = 1.0f,
    val wallpaperOffsetY: Float = 0f,
    val wallpaperTintHex: String = "",
    val keyMaterialStyle: String = KeyMaterialStyle.LIQUID_GLASS.name,
    val keyFontWeightLevel: Int = 1,
    val keyGapDp: Float = 4.5f,
    val customKeyFillHex: String = "",
    val customKeyTextHex: String = "",
    val emojiSizeScale: Float = 1.0f,
    // Deep UX Settings & Production IME
    val recomposeOnCursorReturn: Boolean = true,
    val autocorrectLevel: Int = 0,
    val postCorrectionEnabled: Boolean = false,
    val splitMissingSpaceEnabled: Boolean = false,
    val keyRolloverEnabled: Boolean = true,
    val chordingEnabled: Boolean = true,
    val progressiveBackspaceEnabled: Boolean = true,
    val spacebarSensitivity: Float = 1.0f,
    val vibrationDurationMs: Int = 20,
    val writingAssistEnabled: Boolean = true,
    val landscapeLayout: String = LandscapeLayoutMode.FULL_WIDTH.name,
    val splitGapDp: Int = 44,
    val sideMarginDp: Int = 2,
    val clipboardTtlMinutes: Int = 60,
    val recentScreenshotsInClipboard: Boolean = false,
    val screenshotsTreeUri: String = "",
    val perAppProgrammerRowEnabled: Boolean = true,
    val nextWordPredictionEnabled: Boolean = true,
    val autoIncognitoPrivateBrowser: Boolean = true,
    // Pro Studio, Typography, Low-End Tier & Minimal-Delta Commit
    val customFontPath: String = "",
    val useComposingUnderline: Boolean = false,
    val keyVerticalGapDp: Float = 5.5f,
    val secondaryHintScale: Float = 1.0f,
    val keyLetterSpacingSp: Float = 0f,
    val wallpaperOffsetX: Float = 0f,
    val wallpaperSaturation: Float = 1.0f,
    val wallpaperTintAlpha: Float = 0.25f,
    val glideTrailThicknessDp: Float = 4.5f,
    val activeCommunityThemeId: String = "",
    val customFontDisplayName: String = "",
    val syncLearnedWordsEnabled: Boolean = true,
    val examAutoDetectEnabled: Boolean = true,
    val examBlockVoiceEnabled: Boolean = true,
    val examHideSuggestionsEnabled: Boolean = false,
    val examShowTimerEnabled: Boolean = true,
    val examCustomPackages: String = "",
    val look: LookPrefs = LookPrefs(),
    val keys: KeysPrefs = KeysPrefs()
)

/** Khóa dùng để gọi OpenRouter: khóa riêng trước, không có mới dùng khóa chung. */
val GboardFeaturePrefs.activeOpenRouterKey: String
    get() = openRouterApiKey.ifBlank { sharedOpenRouterApiKey }

/** Nhận khóa chung. Khóa đang lưu trùng khóa chung là do bản cũ chép vào, không phải khóa riêng. */
fun GboardFeaturePrefs.withSharedOpenRouterKey(shared: String): GboardFeaturePrefs = copy(
    openRouterApiKey = if (openRouterApiKey == shared) "" else openRouterApiKey,
    sharedOpenRouterApiKey = shared
)
