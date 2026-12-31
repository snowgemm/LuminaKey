package com.example.data

import android.content.SharedPreferences
import com.example.data.LocalKeyboardMirror.Companion.DEFAULT_ENABLED_LANGUAGES
import com.example.data.LocalKeyboardMirror.Companion.DEFAULT_OPENROUTER_MODEL
import com.example.data.LocalKeyboardMirror.Companion.DEFAULT_PINNED_TOOLS
import com.example.data.LocalKeyboardMirror.Companion.DEFAULT_UPDATE_REPO
import com.example.data.LocalKeyboardMirror.Companion.KEY_ACTIVE_COMMUNITY_THEME_ID
import com.example.data.LocalKeyboardMirror.Companion.KEY_ACTIVE_LANGUAGE
import com.example.data.LocalKeyboardMirror.Companion.KEY_AI_PROVIDER_MODE
import com.example.data.LocalKeyboardMirror.Companion.KEY_AUTOCORRECT_LEVEL
import com.example.data.LocalKeyboardMirror.Companion.KEY_AUTOCORRECT_MIGRATED_V2
import com.example.data.LocalKeyboardMirror.Companion.KEY_AUTO_CAP
import com.example.data.LocalKeyboardMirror.Companion.KEY_AUTO_CHECK_UPDATES
import com.example.data.LocalKeyboardMirror.Companion.KEY_AUTO_INCOGNITO_PRIVATE
import com.example.data.LocalKeyboardMirror.Companion.KEY_AUTO_RESTORE_EN
import com.example.data.LocalKeyboardMirror.Companion.KEY_AUTO_RETURN_SYM
import com.example.data.LocalKeyboardMirror.Companion.KEY_BLOCK_OFFENSIVE
import com.example.data.LocalKeyboardMirror.Companion.KEY_BOTTOM_LIFT_DP
import com.example.data.LocalKeyboardMirror.Companion.KEY_CHORDING_ENABLED
import com.example.data.LocalKeyboardMirror.Companion.KEY_CLIPBOARD_ENABLED
import com.example.data.LocalKeyboardMirror.Companion.KEY_CLIPBOARD_TTL_MINUTES
import com.example.data.LocalKeyboardMirror.Companion.KEY_CONSONANT_SHORTHAND
import com.example.data.LocalKeyboardMirror.Companion.KEY_CUSTOM_DARK_SURFACE
import com.example.data.LocalKeyboardMirror.Companion.KEY_CUSTOM_FONT_DISPLAY_NAME
import com.example.data.LocalKeyboardMirror.Companion.KEY_CUSTOM_FONT_PATH
import com.example.data.LocalKeyboardMirror.Companion.KEY_CUSTOM_KEY_FILL_HEX
import com.example.data.LocalKeyboardMirror.Companion.KEY_CUSTOM_KEY_TEXT_HEX
import com.example.data.LocalKeyboardMirror.Companion.KEY_DOUBLE_SPACE_PERIOD
import com.example.data.LocalKeyboardMirror.Companion.KEY_DYNAMIC_PWD_NUMBER_ROW
import com.example.data.LocalKeyboardMirror.Companion.KEY_EMOJI_FAST_BAR
import com.example.data.LocalKeyboardMirror.Companion.KEY_EMOJI_SIZE_SCALE
import com.example.data.LocalKeyboardMirror.Companion.KEY_EMOJI_SUGGESTIONS
import com.example.data.LocalKeyboardMirror.Companion.KEY_ENABLED_LANGUAGES
import com.example.data.LocalKeyboardMirror.Companion.KEY_EXAM_AUTO_DETECT
import com.example.data.LocalKeyboardMirror.Companion.KEY_EXAM_BLOCK_VOICE
import com.example.data.LocalKeyboardMirror.Companion.KEY_EXAM_CUSTOM_PACKAGES
import com.example.data.LocalKeyboardMirror.Companion.KEY_EXAM_HIDE_SUGGESTIONS
import com.example.data.LocalKeyboardMirror.Companion.KEY_EXAM_SHOW_TIMER
import com.example.data.LocalKeyboardMirror.Companion.KEY_FLICK_KEYS
import com.example.data.LocalKeyboardMirror.Companion.KEY_FLOATING_H
import com.example.data.LocalKeyboardMirror.Companion.KEY_FLOATING_MODE
import com.example.data.LocalKeyboardMirror.Companion.KEY_FLOATING_W
import com.example.data.LocalKeyboardMirror.Companion.KEY_FLOATING_X
import com.example.data.LocalKeyboardMirror.Companion.KEY_FLOATING_Y
import com.example.data.LocalKeyboardMirror.Companion.KEY_FONT_SCALE
import com.example.data.LocalKeyboardMirror.Companion.KEY_FONT_STYLE
import com.example.data.LocalKeyboardMirror.Companion.KEY_FONT_WEIGHT_LEVEL
import com.example.data.LocalKeyboardMirror.Companion.KEY_GESTURE_DELETE
import com.example.data.LocalKeyboardMirror.Companion.KEY_GLASS_BLUR_DP
import com.example.data.LocalKeyboardMirror.Companion.KEY_GLIDE_THICKNESS_DP
import com.example.data.LocalKeyboardMirror.Companion.KEY_GLIDE_TRAIL
import com.example.data.LocalKeyboardMirror.Companion.KEY_GLIDE_TYPING
import com.example.data.LocalKeyboardMirror.Companion.KEY_GLOBAL_SKIN_TONE
import com.example.data.LocalKeyboardMirror.Companion.KEY_HIDE_COMMA_PERIOD
import com.example.data.LocalKeyboardMirror.Companion.KEY_INCLUDE_PRERELEASES
import com.example.data.LocalKeyboardMirror.Companion.KEY_KATAKANA_MODE
import com.example.data.LocalKeyboardMirror.Companion.KEY_KEYPRESS_SOUND
import com.example.data.LocalKeyboardMirror.Companion.KEY_KEYPRESS_VOLUME
import com.example.data.LocalKeyboardMirror.Companion.KEY_KEY_BORDERS
import com.example.data.LocalKeyboardMirror.Companion.KEY_KEY_GAP_DP
import com.example.data.LocalKeyboardMirror.Companion.KEY_KEY_MATERIAL_STYLE
import com.example.data.LocalKeyboardMirror.Companion.KEY_KEY_POPUP_PREVIEW
import com.example.data.LocalKeyboardMirror.Companion.KEY_KEY_ROLLOVER
import com.example.data.LocalKeyboardMirror.Companion.KEY_LABAN_ACCENT_BAR
import com.example.data.LocalKeyboardMirror.Companion.KEY_LANDSCAPE_LAYOUT
import com.example.data.LocalKeyboardMirror.Companion.KEY_LATIN_LAYOUT
import com.example.data.LocalKeyboardMirror.Companion.KEY_LETTER_SPACING_SP
import com.example.data.LocalKeyboardMirror.Companion.KEY_LITE_PERFORMANCE
import com.example.data.LocalKeyboardMirror.Companion.KEY_LONG_PRESS_MS
import com.example.data.LocalKeyboardMirror.Companion.KEY_MODERN_TONE
import com.example.data.LocalKeyboardMirror.Companion.KEY_NEXT_WORD_PRED
import com.example.data.LocalKeyboardMirror.Companion.KEY_OPENROUTER_API_KEY
import com.example.data.LocalKeyboardMirror.Companion.KEY_OPENROUTER_MODEL
import com.example.data.LocalKeyboardMirror.Companion.KEY_OPENROUTER_SHARED_KEY
import com.example.data.LocalKeyboardMirror.Companion.KEY_PER_APP_PROGRAMMER_ROW
import com.example.data.LocalKeyboardMirror.Companion.KEY_PINNED_TOOLS
import com.example.data.LocalKeyboardMirror.Companion.KEY_POST_CORRECTION
import com.example.data.LocalKeyboardMirror.Companion.KEY_PROGRESSIVE_BS
import com.example.data.LocalKeyboardMirror.Companion.KEY_RECENT_SCREENSHOTS
import com.example.data.LocalKeyboardMirror.Companion.KEY_RECOMPOSE_ON_CURSOR
import com.example.data.LocalKeyboardMirror.Companion.KEY_SCREENSHOTS_TREE_URI
import com.example.data.LocalKeyboardMirror.Companion.KEY_SECONDARY_HINTS
import com.example.data.LocalKeyboardMirror.Companion.KEY_SECONDARY_HINT_SCALE
import com.example.data.LocalKeyboardMirror.Companion.KEY_SHAPE_STYLE
import com.example.data.LocalKeyboardMirror.Companion.KEY_SHOW_EMOJIS_IN_SYMBOLS
import com.example.data.LocalKeyboardMirror.Companion.KEY_SHOW_GLOBE_KEY
import com.example.data.LocalKeyboardMirror.Companion.KEY_SIDE_MARGIN_DP
import com.example.data.LocalKeyboardMirror.Companion.KEY_SMART_PUNCTUATION
import com.example.data.LocalKeyboardMirror.Companion.KEY_SOUND_PROFILE
import com.example.data.LocalKeyboardMirror.Companion.KEY_SPACEBAR_CURSOR
import com.example.data.LocalKeyboardMirror.Companion.KEY_SPACEBAR_SENSITIVITY
import com.example.data.LocalKeyboardMirror.Companion.KEY_SPLIT_GAP_DP
import com.example.data.LocalKeyboardMirror.Companion.KEY_SPLIT_KEYBOARD
import com.example.data.LocalKeyboardMirror.Companion.KEY_SPLIT_MISSING_SPACE
import com.example.data.LocalKeyboardMirror.Companion.KEY_SYNC_LEARNED_WORDS
import com.example.data.LocalKeyboardMirror.Companion.KEY_TELEX_ADVANCED
import com.example.data.LocalKeyboardMirror.Companion.KEY_UNDO_AUTOCORRECT_BS
import com.example.data.LocalKeyboardMirror.Companion.KEY_UPDATE_REPO_SLUG
import com.example.data.LocalKeyboardMirror.Companion.KEY_USE_COMPOSING_UNDERLINE
import com.example.data.LocalKeyboardMirror.Companion.KEY_VERTICAL_GAP_DP
import com.example.data.LocalKeyboardMirror.Companion.KEY_VIBRATION_DURATION_MS
import com.example.data.LocalKeyboardMirror.Companion.KEY_VIBRATION_STRENGTH
import com.example.data.LocalKeyboardMirror.Companion.KEY_VISUAL_STYLE
import com.example.data.LocalKeyboardMirror.Companion.KEY_VI_SLANG_EXPAND
import com.example.data.LocalKeyboardMirror.Companion.KEY_VOICE_BUTTON
import com.example.data.LocalKeyboardMirror.Companion.KEY_WALLPAPER_BLUR_DP
import com.example.data.LocalKeyboardMirror.Companion.KEY_WALLPAPER_DIM
import com.example.data.LocalKeyboardMirror.Companion.KEY_WALLPAPER_OFFSET_X
import com.example.data.LocalKeyboardMirror.Companion.KEY_WALLPAPER_OFFSET_Y
import com.example.data.LocalKeyboardMirror.Companion.KEY_WALLPAPER_PATH
import com.example.data.LocalKeyboardMirror.Companion.KEY_WALLPAPER_PRESET_ID
import com.example.data.LocalKeyboardMirror.Companion.KEY_WALLPAPER_SATURATION
import com.example.data.LocalKeyboardMirror.Companion.KEY_WALLPAPER_TINT_ALPHA
import com.example.data.LocalKeyboardMirror.Companion.KEY_WALLPAPER_TINT_HEX
import com.example.data.LocalKeyboardMirror.Companion.KEY_WALLPAPER_ZOOM
import com.example.data.LocalKeyboardMirror.Companion.KEY_WRITING_ASSIST
import com.example.data.LocalKeyboardMirror.Companion.LEGACY_UPDATE_REPO

/** Đọc mọi tùy chọn. [prefs] là kho thật của máy, hoặc kho tạm khi nhập từ tệp. */
internal fun readFeaturePrefs(
    prefs: SharedPreferences,
    sensitivePrefs: SharedPreferences = prefs
): GboardFeaturePrefs {
    val pinnedRaw = prefs.getString(KEY_PINNED_TOOLS, null)
    val pinnedTools = if (pinnedRaw.isNullOrBlank()) {
        DEFAULT_PINNED_TOOLS
    } else {
        pinnedRaw.split(",").filter { it.isNotBlank() }.take(5).ifEmpty { DEFAULT_PINNED_TOOLS }
    }
    val langsRaw = prefs.getString(KEY_ENABLED_LANGUAGES, null)
    val enabledLanguages = if (langsRaw.isNullOrBlank()) {
        DEFAULT_ENABLED_LANGUAGES
    } else {
        langsRaw.split(",").filter { it.isNotBlank() }.distinct().ifEmpty { DEFAULT_ENABLED_LANGUAGES }
    }

    val storedRepo = prefs.getString(KEY_UPDATE_REPO_SLUG, DEFAULT_UPDATE_REPO)?.trim().orEmpty()
    val resolvedRepo = if (storedRepo.isBlank() || storedRepo.equals(LEGACY_UPDATE_REPO, ignoreCase = true)) {
        if (storedRepo.equals(LEGACY_UPDATE_REPO, ignoreCase = true)) {
            prefs.edit().putString(KEY_UPDATE_REPO_SLUG, DEFAULT_UPDATE_REPO).apply()
        }
        DEFAULT_UPDATE_REPO
    } else {
        storedRepo
    }

    return GboardFeaturePrefs(
        glideTypingEnabled = prefs.getBoolean(KEY_GLIDE_TYPING, true),
        voiceButtonEnabled = prefs.getBoolean(KEY_VOICE_BUTTON, true),
        clipboardHistoryEnabled = prefs.getBoolean(KEY_CLIPBOARD_ENABLED, true),
        floatingKeyboardMode = prefs.getBoolean(KEY_FLOATING_MODE, false),
        modernTonePlacement = prefs.getBoolean(KEY_MODERN_TONE, true),
        autoRestoreEnglish = prefs.getBoolean(KEY_AUTO_RESTORE_EN, true),
        doubleSpacePeriod = prefs.getBoolean(KEY_DOUBLE_SPACE_PERIOD, true),
        smartPunctuationSpacing = prefs.getBoolean(KEY_SMART_PUNCTUATION, true),
        undoAutoCorrectOnBackspace = prefs.getBoolean(KEY_UNDO_AUTOCORRECT_BS, true),
        autoCapitalization = prefs.getBoolean(KEY_AUTO_CAP, true),
        autoReturnFromSymbols = prefs.getBoolean(KEY_AUTO_RETURN_SYM, true),
        blockOffensiveWords = prefs.getBoolean(KEY_BLOCK_OFFENSIVE, true),
        emojiSuggestionsEnabled = prefs.getBoolean(KEY_EMOJI_SUGGESTIONS, true),
        emojiFastAccessBar = prefs.getBoolean(KEY_EMOJI_FAST_BAR, false),
        showKeyBorders = prefs.getBoolean(KEY_KEY_BORDERS, true),
        showKeyPopupPreview = prefs.getBoolean(KEY_KEY_POPUP_PREVIEW, true),
        showSecondaryHints = prefs.getBoolean(KEY_SECONDARY_HINTS, false),
        keypressSoundEnabled = prefs.getBoolean(KEY_KEYPRESS_SOUND, false),
        longPressDelayMs = prefs.getInt(KEY_LONG_PRESS_MS, 260).coerceIn(150, 600),
        showGlideTrail = prefs.getBoolean(KEY_GLIDE_TRAIL, true),
        spacebarCursorEnabled = prefs.getBoolean(KEY_SPACEBAR_CURSOR, true),
        gestureDeleteEnabled = prefs.getBoolean(KEY_GESTURE_DELETE, true),
        splitKeyboardMode = prefs.getBoolean(KEY_SPLIT_KEYBOARD, false),
        litePerformanceMode = prefs.getBoolean(KEY_LITE_PERFORMANCE, false),
        visualStyle = prefs.getString(KEY_VISUAL_STYLE, KeyboardVisualStyle.LIQUID_GLASS.name)
            ?: KeyboardVisualStyle.LIQUID_GLASS.name,
        wallpaperImagePath = prefs.getString(KEY_WALLPAPER_PATH, "") ?: "",
        wallpaperDimAlpha = prefs.getFloat(KEY_WALLPAPER_DIM, 0.36f).coerceIn(0.05f, 0.85f),
        floatingXFraction = prefs.getFloat(KEY_FLOATING_X, 0.08f).coerceIn(0f, 0.65f),
        floatingYFraction = prefs.getFloat(KEY_FLOATING_Y, 0.42f).coerceIn(0.05f, 0.85f),
        floatingWidthFraction = prefs.getFloat(KEY_FLOATING_W, 0.84f).coerceIn(0.52f, 0.96f),
        floatingHeightScale = prefs.getFloat(KEY_FLOATING_H, 1.0f).coerceIn(0.72f, 1.28f),
        pinnedToolbarTools = pinnedTools,
        enabledLanguages = enabledLanguages,
        activeLanguageCode = prefs.getString(KEY_ACTIVE_LANGUAGE, enabledLanguages.first())
            ?: enabledLanguages.first(),
        katakanaMode = prefs.getBoolean(KEY_KATAKANA_MODE, false),
        autoCheckUpdates = prefs.getBoolean(KEY_AUTO_CHECK_UPDATES, true),
        updateRepoSlug = resolvedRepo,
        includePreReleases = prefs.getBoolean(KEY_INCLUDE_PRERELEASES, true),
        customThemeDarkSurface = prefs.getBoolean(KEY_CUSTOM_DARK_SURFACE, false),
        keyFontScale = prefs.getFloat(KEY_FONT_SCALE, 1.0f).coerceIn(0.85f, 1.60f),
        bottomLiftDp = prefs.getInt(KEY_BOTTOM_LIFT_DP, 0).coerceIn(0, 56),
        flickKeysEnabled = prefs.getBoolean(KEY_FLICK_KEYS, true),
        hideCommaPeriod = prefs.getBoolean(KEY_HIDE_COMMA_PERIOD, false),
        vibrationStrength = prefs.getFloat(KEY_VIBRATION_STRENGTH, 0.65f).coerceIn(0f, 1f),
        keypressVolume = prefs.getFloat(KEY_KEYPRESS_VOLUME, 0.55f).coerceIn(0f, 1f),
        keySoundProfile = prefs.getString(KEY_SOUND_PROFILE, KeySoundProfile.SYSTEM.name)
            ?: KeySoundProfile.SYSTEM.name,
        showGlobeKey = prefs.getBoolean(KEY_SHOW_GLOBE_KEY, false),
        showEmojisInSymbols = prefs.getBoolean(KEY_SHOW_EMOJIS_IN_SYMBOLS, true),
        dynamicPasswordNumberRow = prefs.getBoolean(KEY_DYNAMIC_PWD_NUMBER_ROW, true),
        latinLayout = prefs.getString(KEY_LATIN_LAYOUT, LatinKeyboardLayout.QWERTY.name)
            ?: LatinKeyboardLayout.QWERTY.name,
        keyShapeStyle = prefs.getString(KEY_SHAPE_STYLE, KeyShapeStyle.SQUIRCLE.name)
            ?: KeyShapeStyle.SQUIRCLE.name,
        keyFontStyle = prefs.getString(KEY_FONT_STYLE, KeyFontStyle.BE_VIETNAM.name)
            ?: KeyFontStyle.BE_VIETNAM.name,
        globalEmojiSkinTone = prefs.getString(KEY_GLOBAL_SKIN_TONE, "") ?: "",
        telexAdvancedEnabled = prefs.getBoolean(KEY_TELEX_ADVANCED, false),
        consonantShorthandEnabled = prefs.getBoolean(KEY_CONSONANT_SHORTHAND, false),
        labanAccentBarEnabled = prefs.getBoolean(KEY_LABAN_ACCENT_BAR, false),
        vietnameseSlangExpandEnabled = prefs.getBoolean(KEY_VI_SLANG_EXPAND, true),
        aiProviderMode = prefs.getString(KEY_AI_PROVIDER_MODE, AiProviderMode.AUTO_HYBRID.name)
            ?: AiProviderMode.AUTO_HYBRID.name,
        openRouterApiKey = sensitivePrefs.getString(KEY_OPENROUTER_API_KEY, "") ?: "",
        sharedOpenRouterApiKey = sensitivePrefs.getString(KEY_OPENROUTER_SHARED_KEY, "") ?: "",
        openRouterModel = prefs.getString(KEY_OPENROUTER_MODEL, DEFAULT_OPENROUTER_MODEL)
            ?.ifBlank { DEFAULT_OPENROUTER_MODEL } ?: DEFAULT_OPENROUTER_MODEL,
        // Deep Liquid Glass Optics & Studio
        glassBlurDp = prefs.getFloat(KEY_GLASS_BLUR_DP, 14f).coerceIn(0f, 24f),
        wallpaperPresetId = prefs.getString(KEY_WALLPAPER_PRESET_ID, "") ?: "",
        wallpaperBlurDp = prefs.getFloat(KEY_WALLPAPER_BLUR_DP, 8f).coerceIn(0f, 24f),
        wallpaperZoom = prefs.getFloat(KEY_WALLPAPER_ZOOM, 1.0f).coerceIn(1f, 2.2f),
        wallpaperOffsetY = prefs.getFloat(KEY_WALLPAPER_OFFSET_Y, 0f).coerceIn(-0.45f, 0.45f),
        wallpaperTintHex = prefs.getString(KEY_WALLPAPER_TINT_HEX, "") ?: "",
        keyMaterialStyle = prefs.getString(KEY_KEY_MATERIAL_STYLE, KeyMaterialStyle.LIQUID_GLASS.name)
            ?: KeyMaterialStyle.LIQUID_GLASS.name,
        keyFontWeightLevel = prefs.getInt(KEY_FONT_WEIGHT_LEVEL, 1).coerceIn(0, 3),
        keyGapDp = prefs.getFloat(KEY_KEY_GAP_DP, 4.5f).coerceIn(2f, 9f),
        customKeyFillHex = prefs.getString(KEY_CUSTOM_KEY_FILL_HEX, "") ?: "",
        customKeyTextHex = prefs.getString(KEY_CUSTOM_KEY_TEXT_HEX, "") ?: "",
        emojiSizeScale = prefs.getFloat(KEY_EMOJI_SIZE_SCALE, 1.0f).coerceIn(0.8f, 1.4f),
        // Deep UX Settings & Production IME
        recomposeOnCursorReturn = prefs.getBoolean(KEY_RECOMPOSE_ON_CURSOR, true),
        autocorrectLevel = run {
            if (!prefs.getBoolean(KEY_AUTOCORRECT_MIGRATED_V2, false)) {
                prefs.edit()
                    .putBoolean(KEY_AUTOCORRECT_MIGRATED_V2, true)
                    .putInt(KEY_AUTOCORRECT_LEVEL, 0)
                    .putBoolean(KEY_POST_CORRECTION, false)
                    .putBoolean(KEY_SPLIT_MISSING_SPACE, false)
                    .apply()
                0
            } else {
                prefs.getInt(KEY_AUTOCORRECT_LEVEL, 0).coerceIn(0, 3)
            }
        },
        postCorrectionEnabled = prefs.getBoolean(KEY_POST_CORRECTION, false),
        splitMissingSpaceEnabled = prefs.getBoolean(KEY_SPLIT_MISSING_SPACE, false),
        keyRolloverEnabled = prefs.getBoolean(KEY_KEY_ROLLOVER, true),
        chordingEnabled = prefs.getBoolean(KEY_CHORDING_ENABLED, true),
        progressiveBackspaceEnabled = prefs.getBoolean(KEY_PROGRESSIVE_BS, true),
        spacebarSensitivity = prefs.getFloat(KEY_SPACEBAR_SENSITIVITY, 1.0f).coerceIn(0.5f, 2.0f),
        vibrationDurationMs = prefs.getInt(KEY_VIBRATION_DURATION_MS, 20).coerceIn(8, 60),
        landscapeLayout = LandscapeLayoutMode.fromRaw(prefs.getString(KEY_LANDSCAPE_LAYOUT, null)).name,
        writingAssistEnabled = prefs.getBoolean(KEY_WRITING_ASSIST, true),
        splitGapDp = prefs.getInt(KEY_SPLIT_GAP_DP, 44).coerceIn(24, 96),
        sideMarginDp = prefs.getInt(KEY_SIDE_MARGIN_DP, 2).coerceIn(0, 20),
        clipboardTtlMinutes = prefs.getInt(KEY_CLIPBOARD_TTL_MINUTES, 60),
        recentScreenshotsInClipboard = prefs.getBoolean(KEY_RECENT_SCREENSHOTS, false),
        screenshotsTreeUri = prefs.getString(KEY_SCREENSHOTS_TREE_URI, "") ?: "",
        perAppProgrammerRowEnabled = prefs.getBoolean(KEY_PER_APP_PROGRAMMER_ROW, true),
        nextWordPredictionEnabled = prefs.getBoolean(KEY_NEXT_WORD_PRED, true),
        autoIncognitoPrivateBrowser = prefs.getBoolean(KEY_AUTO_INCOGNITO_PRIVATE, true),
        // Pro Studio, Typography, Low-End Tier & Minimal-Delta Commit
        customFontPath = prefs.getString(KEY_CUSTOM_FONT_PATH, "") ?: "",
        useComposingUnderline = prefs.getBoolean(KEY_USE_COMPOSING_UNDERLINE, false),
        keyVerticalGapDp = prefs.getFloat(KEY_VERTICAL_GAP_DP, 5.5f).coerceIn(2f, 10f),
        secondaryHintScale = prefs.getFloat(KEY_SECONDARY_HINT_SCALE, 1.0f).coerceIn(0.75f, 1.35f),
        keyLetterSpacingSp = prefs.getFloat(KEY_LETTER_SPACING_SP, 0f).coerceIn(-0.5f, 1.5f),
        wallpaperOffsetX = prefs.getFloat(KEY_WALLPAPER_OFFSET_X, 0f).coerceIn(-0.45f, 0.45f),
        wallpaperSaturation = prefs.getFloat(KEY_WALLPAPER_SATURATION, 1.0f).coerceIn(0f, 1.8f),
        wallpaperTintAlpha = prefs.getFloat(KEY_WALLPAPER_TINT_ALPHA, 0.25f).coerceIn(0f, 0.85f),
        glideTrailThicknessDp = prefs.getFloat(KEY_GLIDE_THICKNESS_DP, 4.5f).coerceIn(2f, 10f),
        activeCommunityThemeId = prefs.getString(KEY_ACTIVE_COMMUNITY_THEME_ID, "") ?: "",
        customFontDisplayName = prefs.getString(KEY_CUSTOM_FONT_DISPLAY_NAME, "") ?: "",
        syncLearnedWordsEnabled = prefs.getBoolean(KEY_SYNC_LEARNED_WORDS, true),
        examAutoDetectEnabled = prefs.getBoolean(KEY_EXAM_AUTO_DETECT, true),
        examBlockVoiceEnabled = prefs.getBoolean(KEY_EXAM_BLOCK_VOICE, true),
        examHideSuggestionsEnabled = prefs.getBoolean(KEY_EXAM_HIDE_SUGGESTIONS, false),
        examShowTimerEnabled = prefs.getBoolean(KEY_EXAM_SHOW_TIMER, true),
        examCustomPackages = (prefs.getString(KEY_EXAM_CUSTOM_PACKAGES, "") ?: "").take(500),
        look = LookPrefs.SPECS.readAll(prefs, LookPrefs()),
        keys = KeysPrefs.SPECS.readAll(prefs, KeysPrefs())
    )
}

internal fun writeFeaturePrefs(
    editor: SharedPreferences.Editor,
    featurePrefs: GboardFeaturePrefs,
    sensitiveEditor: SharedPreferences.Editor = editor
) {
    editor
        .putBoolean(KEY_GLIDE_TYPING, featurePrefs.glideTypingEnabled)
        .putBoolean(KEY_VOICE_BUTTON, featurePrefs.voiceButtonEnabled)
        .putBoolean(KEY_CLIPBOARD_ENABLED, featurePrefs.clipboardHistoryEnabled)
        .putBoolean(KEY_FLOATING_MODE, featurePrefs.floatingKeyboardMode)
        .putBoolean(KEY_MODERN_TONE, featurePrefs.modernTonePlacement)
        .putBoolean(KEY_AUTO_RESTORE_EN, featurePrefs.autoRestoreEnglish)
        .putBoolean(KEY_DOUBLE_SPACE_PERIOD, featurePrefs.doubleSpacePeriod)
        .putBoolean(KEY_SMART_PUNCTUATION, featurePrefs.smartPunctuationSpacing)
        .putBoolean(KEY_UNDO_AUTOCORRECT_BS, featurePrefs.undoAutoCorrectOnBackspace)
        .putBoolean(KEY_AUTO_CAP, featurePrefs.autoCapitalization)
        .putBoolean(KEY_AUTO_RETURN_SYM, featurePrefs.autoReturnFromSymbols)
        .putBoolean(KEY_BLOCK_OFFENSIVE, featurePrefs.blockOffensiveWords)
        .putBoolean(KEY_EMOJI_SUGGESTIONS, featurePrefs.emojiSuggestionsEnabled)
        .putBoolean(KEY_EMOJI_FAST_BAR, featurePrefs.emojiFastAccessBar)
        .putBoolean(KEY_KEY_BORDERS, featurePrefs.showKeyBorders)
        .putBoolean(KEY_KEY_POPUP_PREVIEW, featurePrefs.showKeyPopupPreview)
        .putBoolean(KEY_SECONDARY_HINTS, featurePrefs.showSecondaryHints)
        .putBoolean(KEY_KEYPRESS_SOUND, featurePrefs.keypressSoundEnabled)
        .putInt(KEY_LONG_PRESS_MS, featurePrefs.longPressDelayMs)
        .putBoolean(KEY_GLIDE_TRAIL, featurePrefs.showGlideTrail)
        .putBoolean(KEY_SPACEBAR_CURSOR, featurePrefs.spacebarCursorEnabled)
        .putBoolean(KEY_GESTURE_DELETE, featurePrefs.gestureDeleteEnabled)
        .putBoolean(KEY_SPLIT_KEYBOARD, featurePrefs.splitKeyboardMode)
        .putBoolean(KEY_LITE_PERFORMANCE, featurePrefs.litePerformanceMode)
        .putString(KEY_VISUAL_STYLE, featurePrefs.visualStyle)
        .putString(KEY_WALLPAPER_PATH, featurePrefs.wallpaperImagePath)
        .putFloat(KEY_WALLPAPER_DIM, featurePrefs.wallpaperDimAlpha)
        .putFloat(KEY_FLOATING_X, featurePrefs.floatingXFraction)
        .putFloat(KEY_FLOATING_Y, featurePrefs.floatingYFraction)
        .putFloat(KEY_FLOATING_W, featurePrefs.floatingWidthFraction)
        .putFloat(KEY_FLOATING_H, featurePrefs.floatingHeightScale)
        .putString(KEY_PINNED_TOOLS, featurePrefs.pinnedToolbarTools.joinToString(","))
        .putString(KEY_ENABLED_LANGUAGES, featurePrefs.enabledLanguages.joinToString(","))
        .putString(KEY_ACTIVE_LANGUAGE, featurePrefs.activeLanguageCode)
        .putBoolean(KEY_KATAKANA_MODE, featurePrefs.katakanaMode)
        .putBoolean(KEY_AUTO_CHECK_UPDATES, featurePrefs.autoCheckUpdates)
        .putString(KEY_UPDATE_REPO_SLUG, featurePrefs.updateRepoSlug)
        .putBoolean(KEY_INCLUDE_PRERELEASES, featurePrefs.includePreReleases)
        .putBoolean(KEY_CUSTOM_DARK_SURFACE, featurePrefs.customThemeDarkSurface)
        .putFloat(KEY_FONT_SCALE, featurePrefs.keyFontScale)
        .putInt(KEY_BOTTOM_LIFT_DP, featurePrefs.bottomLiftDp)
        .putBoolean(KEY_FLICK_KEYS, featurePrefs.flickKeysEnabled)
        .putBoolean(KEY_HIDE_COMMA_PERIOD, featurePrefs.hideCommaPeriod)
        .putFloat(KEY_VIBRATION_STRENGTH, featurePrefs.vibrationStrength)
        .putFloat(KEY_KEYPRESS_VOLUME, featurePrefs.keypressVolume)
        .putString(KEY_SOUND_PROFILE, featurePrefs.keySoundProfile)
        .putBoolean(KEY_SHOW_GLOBE_KEY, featurePrefs.showGlobeKey)
        .putBoolean(KEY_SHOW_EMOJIS_IN_SYMBOLS, featurePrefs.showEmojisInSymbols)
        .putBoolean(KEY_DYNAMIC_PWD_NUMBER_ROW, featurePrefs.dynamicPasswordNumberRow)
        .putString(KEY_LATIN_LAYOUT, featurePrefs.latinLayout)
        .putString(KEY_SHAPE_STYLE, featurePrefs.keyShapeStyle)
        .putString(KEY_FONT_STYLE, featurePrefs.keyFontStyle)
        .putString(KEY_GLOBAL_SKIN_TONE, featurePrefs.globalEmojiSkinTone)
        .putBoolean(KEY_TELEX_ADVANCED, featurePrefs.telexAdvancedEnabled)
        .putBoolean(KEY_CONSONANT_SHORTHAND, featurePrefs.consonantShorthandEnabled)
        .putBoolean(KEY_LABAN_ACCENT_BAR, featurePrefs.labanAccentBarEnabled)
        .putBoolean(KEY_VI_SLANG_EXPAND, featurePrefs.vietnameseSlangExpandEnabled)
        .putString(KEY_AI_PROVIDER_MODE, featurePrefs.aiProviderMode)
        .putString(KEY_OPENROUTER_MODEL, featurePrefs.openRouterModel.trim().ifBlank { DEFAULT_OPENROUTER_MODEL })
    sensitiveEditor
        .putString(KEY_OPENROUTER_API_KEY, featurePrefs.openRouterApiKey.trim())
        .putString(KEY_OPENROUTER_SHARED_KEY, featurePrefs.sharedOpenRouterApiKey.trim())
    editor
        // Deep Liquid Glass Optics & Studio
        .putFloat(KEY_GLASS_BLUR_DP, featurePrefs.glassBlurDp)
        .putString(KEY_WALLPAPER_PRESET_ID, featurePrefs.wallpaperPresetId)
        .putFloat(KEY_WALLPAPER_BLUR_DP, featurePrefs.wallpaperBlurDp)
        .putFloat(KEY_WALLPAPER_ZOOM, featurePrefs.wallpaperZoom)
        .putFloat(KEY_WALLPAPER_OFFSET_Y, featurePrefs.wallpaperOffsetY)
        .putString(KEY_WALLPAPER_TINT_HEX, featurePrefs.wallpaperTintHex)
        .putString(KEY_KEY_MATERIAL_STYLE, featurePrefs.keyMaterialStyle)
        .putInt(KEY_FONT_WEIGHT_LEVEL, featurePrefs.keyFontWeightLevel)
        .putFloat(KEY_KEY_GAP_DP, featurePrefs.keyGapDp)
        .putString(KEY_CUSTOM_KEY_FILL_HEX, featurePrefs.customKeyFillHex)
        .putString(KEY_CUSTOM_KEY_TEXT_HEX, featurePrefs.customKeyTextHex)
        .putFloat(KEY_EMOJI_SIZE_SCALE, featurePrefs.emojiSizeScale)
        // Deep UX Settings & Production IME
        .putBoolean(KEY_RECOMPOSE_ON_CURSOR, featurePrefs.recomposeOnCursorReturn)
        .putInt(KEY_AUTOCORRECT_LEVEL, featurePrefs.autocorrectLevel)
        .putBoolean(KEY_POST_CORRECTION, featurePrefs.postCorrectionEnabled)
        .putBoolean(KEY_SPLIT_MISSING_SPACE, featurePrefs.splitMissingSpaceEnabled)
        .putBoolean(KEY_KEY_ROLLOVER, featurePrefs.keyRolloverEnabled)
        .putBoolean(KEY_CHORDING_ENABLED, featurePrefs.chordingEnabled)
        .putBoolean(KEY_PROGRESSIVE_BS, featurePrefs.progressiveBackspaceEnabled)
        .putFloat(KEY_SPACEBAR_SENSITIVITY, featurePrefs.spacebarSensitivity)
        .putInt(KEY_VIBRATION_DURATION_MS, featurePrefs.vibrationDurationMs)
        .putString(KEY_LANDSCAPE_LAYOUT, featurePrefs.landscapeLayout)
        .putBoolean(KEY_WRITING_ASSIST, featurePrefs.writingAssistEnabled)
        .putInt(KEY_SPLIT_GAP_DP, featurePrefs.splitGapDp)
        .putInt(KEY_SIDE_MARGIN_DP, featurePrefs.sideMarginDp)
        .putInt(KEY_CLIPBOARD_TTL_MINUTES, featurePrefs.clipboardTtlMinutes)
        .putBoolean(KEY_RECENT_SCREENSHOTS, featurePrefs.recentScreenshotsInClipboard)
        .putString(KEY_SCREENSHOTS_TREE_URI, featurePrefs.screenshotsTreeUri)
        .putBoolean(KEY_PER_APP_PROGRAMMER_ROW, featurePrefs.perAppProgrammerRowEnabled)
        .putBoolean(KEY_NEXT_WORD_PRED, featurePrefs.nextWordPredictionEnabled)
        .putBoolean(KEY_AUTO_INCOGNITO_PRIVATE, featurePrefs.autoIncognitoPrivateBrowser)
        // Pro Studio, Typography, Low-End Tier & Minimal-Delta Commit
        .putString(KEY_CUSTOM_FONT_PATH, featurePrefs.customFontPath)
        .putBoolean(KEY_USE_COMPOSING_UNDERLINE, featurePrefs.useComposingUnderline)
        .putFloat(KEY_VERTICAL_GAP_DP, featurePrefs.keyVerticalGapDp)
        .putFloat(KEY_SECONDARY_HINT_SCALE, featurePrefs.secondaryHintScale)
        .putFloat(KEY_LETTER_SPACING_SP, featurePrefs.keyLetterSpacingSp)
        .putFloat(KEY_WALLPAPER_OFFSET_X, featurePrefs.wallpaperOffsetX)
        .putFloat(KEY_WALLPAPER_SATURATION, featurePrefs.wallpaperSaturation)
        .putFloat(KEY_WALLPAPER_TINT_ALPHA, featurePrefs.wallpaperTintAlpha)
        .putFloat(KEY_GLIDE_THICKNESS_DP, featurePrefs.glideTrailThicknessDp)
        .putString(KEY_ACTIVE_COMMUNITY_THEME_ID, featurePrefs.activeCommunityThemeId)
        .putString(KEY_CUSTOM_FONT_DISPLAY_NAME, featurePrefs.customFontDisplayName)
        .putBoolean(KEY_SYNC_LEARNED_WORDS, featurePrefs.syncLearnedWordsEnabled)
        .putBoolean(KEY_EXAM_AUTO_DETECT, featurePrefs.examAutoDetectEnabled)
        .putBoolean(KEY_EXAM_BLOCK_VOICE, featurePrefs.examBlockVoiceEnabled)
        .putBoolean(KEY_EXAM_HIDE_SUGGESTIONS, featurePrefs.examHideSuggestionsEnabled)
        .putBoolean(KEY_EXAM_SHOW_TIMER, featurePrefs.examShowTimerEnabled)
        .putString(KEY_EXAM_CUSTOM_PACKAGES, featurePrefs.examCustomPackages.take(500))
    LookPrefs.SPECS.writeAll(editor, featurePrefs.look)
    KeysPrefs.SPECS.writeAll(editor, featurePrefs.keys)
}
