package com.example.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Lightweight local mirror of keyboard settings, shortcuts, image/text clipboard,
 * personal dictionary + bigrams, multi-language state, OpenRouter local config,
 * and Gboard/Laban preferences with real-time cross-component SharedPreferences sync.
 */
class LocalKeyboardMirror(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences = appContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun registerChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    fun saveSettings(settings: KeyboardSettings) {
        prefs.edit()
            .putString(KEY_INPUT_METHOD, settings.inputMethod)
            .putString(KEY_LANGUAGE_MODE, settings.languageMode)
            .putString(KEY_THEME_MODE, settings.themeMode)
            .putString(KEY_PRESET_ID, settings.selectedPresetId)
            .putString(KEY_ACCENT_HEX, settings.customAccentHex)
            .putFloat(KEY_GLASS_OPACITY, settings.glassOpacity.toFloat())
            .putFloat(KEY_CORNER_RADIUS, settings.keyCornerRadiusDp.toFloat())
            .putFloat(KEY_HEIGHT_SCALE, settings.keyboardHeightScale.toFloat())
            .putString(KEY_ONE_HANDED, settings.oneHandedMode)
            .putBoolean(KEY_NUMBER_ROW, settings.showNumberRow)
            .putBoolean(KEY_AUTO_SPELL, settings.autoSpellCheck)
            .putBoolean(KEY_HAPTIC, settings.hapticFeedback)
            .putBoolean(KEY_ECO_BATTERY, settings.ecoBatteryMode)
            .putBoolean(KEY_INCOGNITO, settings.incognitoMode)
            .putBoolean(KEY_OFFLINE_PRIVACY, settings.offlinePrivacyMode)
            .apply()
    }

    fun loadSettings(): KeyboardSettings {
        return KeyboardSettings(
            inputMethod = prefs.getString(KEY_INPUT_METHOD, InputMethodMode.TELEX.name)
                ?: InputMethodMode.TELEX.name,
            languageMode = prefs.getString(KEY_LANGUAGE_MODE, LanguageMode.VI_EN.name)
                ?: LanguageMode.VI_EN.name,
            themeMode = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM_DYNAMIC.name)
                ?: ThemeMode.SYSTEM_DYNAMIC.name,
            selectedPresetId = prefs.getString(KEY_PRESET_ID, "arctic_crystal")
                ?: "arctic_crystal",
            customAccentHex = prefs.getString(KEY_ACCENT_HEX, "#0E7490") ?: "#0E7490",
            glassOpacity = prefs.getFloat(KEY_GLASS_OPACITY, 0.72f).toDouble(),
            keyCornerRadiusDp = prefs.getFloat(KEY_CORNER_RADIUS, 10.0f).toDouble(),
            keyboardHeightScale = prefs.getFloat(KEY_HEIGHT_SCALE, 1.0f).toDouble(),
            oneHandedMode = prefs.getString(KEY_ONE_HANDED, OneHandedMode.NONE.name)
                ?: OneHandedMode.NONE.name,
            showNumberRow = prefs.getBoolean(KEY_NUMBER_ROW, true),
            autoSpellCheck = prefs.getBoolean(KEY_AUTO_SPELL, true),
            hapticFeedback = prefs.getBoolean(KEY_HAPTIC, true),
            ecoBatteryMode = prefs.getBoolean(KEY_ECO_BATTERY, false),
            incognitoMode = prefs.getBoolean(KEY_INCOGNITO, false),
            offlinePrivacyMode = prefs.getBoolean(KEY_OFFLINE_PRIVACY, false)
        )
    }

    fun saveShortcuts(shortcuts: List<TextShortcut>) {
        val arr = JSONArray()
        shortcuts.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("trigger", item.trigger)
                    put("expansion", item.expansion)
                    put("category", item.category)
                    put("enabled", item.enabled)
                }
            )
        }
        prefs.edit().putString(KEY_SHORTCUTS_JSON, arr.toString()).apply()
    }

    fun loadShortcuts(): List<TextShortcut> {
        val raw = prefs.getString(KEY_SHORTCUTS_JSON, null)
        if (raw.isNullOrBlank()) {
            return DefaultVietnameseShortcuts.seeds.mapIndexed { idx, (trigger, expansion, cat) ->
                TextShortcut(
                    id = "local_$idx",
                    trigger = trigger,
                    expansion = expansion,
                    category = cat.name,
                    enabled = true
                )
            }
        }
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        TextShortcut(
                            id = obj.optString("id"),
                            trigger = obj.optString("trigger"),
                            expansion = obj.optString("expansion"),
                            category = obj.optString("category", ShortcutCategory.GENERAL.name),
                            enabled = obj.optBoolean("enabled", true)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveRecentEmojis(emojis: List<String>) {
        val arr = JSONArray()
        emojis.take(36).forEach { arr.put(it) }
        prefs.edit().putString(KEY_RECENT_EMOJIS, arr.toString()).apply()
    }

    fun loadRecentEmojis(): List<String> {
        val raw = prefs.getString(KEY_RECENT_EMOJIS, null) ?: return DEFAULT_RECENT_EMOJIS
        return try {
            val arr = JSONArray(raw)
            val list = (0 until arr.length()).map { arr.getString(it) }
            if (list.isEmpty()) DEFAULT_RECENT_EMOJIS else list
        } catch (_: Exception) {
            DEFAULT_RECENT_EMOJIS
        }
    }

    // --- Local-Only Clipboard History (Text up to 2000 chars + Images; pinned kept, unpinned auto-expire after 1 hour) ---

    fun loadClipboardItems(nowMillis: Long = System.currentTimeMillis()): List<ClipboardItem> {
        val raw = prefs.getString(KEY_CLIPBOARD_JSON, null) ?: return emptyList()
        val parsed = try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val text = obj.optString("text", "")
                    val imagePath = obj.optString("imagePath", "").takeIf { it.isNotBlank() }
                    val mimeType = obj.optString("mimeType", "").takeIf { it.isNotBlank() }
                    val validImage = imagePath != null && File(imagePath).exists()
                    if (text.isNotBlank() || validImage) {
                        add(
                            ClipboardItem(
                                id = obj.optString("id"),
                                text = text,
                                createdAtMillis = obj.optLong("createdAtMillis", nowMillis),
                                isPinned = obj.optBoolean("isPinned", false),
                                imagePath = if (validImage) imagePath else null,
                                mimeType = if (validImage) mimeType else null
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
        val expired = parsed.filterNot { it.isPinned || (nowMillis - it.createdAtMillis) < CLIPBOARD_TTL_MS }
        if (expired.isNotEmpty()) {
            expired.forEach { cleanupImageFile(it.imagePath) }
        }
        val pruned = parsed.filter { it.isPinned || (nowMillis - it.createdAtMillis) < CLIPBOARD_TTL_MS }
        if (pruned.size != parsed.size) {
            saveClipboardItems(pruned)
        }
        return pruned.sortedWith(
            compareByDescending<ClipboardItem> { it.isPinned }
                .thenByDescending { it.createdAtMillis }
        )
    }

    fun saveClipboardItems(items: List<ClipboardItem>) {
        val arr = JSONArray()
        items.take(60).forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("text", item.text)
                    put("createdAtMillis", item.createdAtMillis)
                    put("isPinned", item.isPinned)
                    if (!item.imagePath.isNullOrBlank()) {
                        put("imagePath", item.imagePath)
                        put("mimeType", item.mimeType ?: "image/png")
                    }
                }
            )
        }
        prefs.edit().putString(KEY_CLIPBOARD_JSON, arr.toString()).apply()
    }

    fun addClipboardItem(
        text: String,
        pinned: Boolean = false,
        nowMillis: Long = System.currentTimeMillis()
    ): List<ClipboardItem> {
        val clean = text.trim()
        if (clean.isEmpty()) return loadClipboardItems(nowMillis)
        if (ClipboardSmartExtractor.isRawContentUriPollution(clean)) return loadClipboardItems(nowMillis)
        val trimmedText = clean.take(MAX_CLIPBOARD_TEXT_LENGTH)
        val existing = loadClipboardItems(nowMillis)
        val existingMatch = existing.firstOrNull { !it.isImage && it.text == trimmedText }
        val updated = if (existingMatch != null) {
            listOf(
                existingMatch.copy(
                    createdAtMillis = nowMillis,
                    isPinned = existingMatch.isPinned || pinned
                )
            ) + existing.filterNot { it.id == existingMatch.id }
        } else {
            listOf(
                ClipboardItem(
                    id = "clip_${nowMillis}_${trimmedText.hashCode()}",
                    text = trimmedText,
                    createdAtMillis = nowMillis,
                    isPinned = pinned
                )
            ) + existing
        }
        val sorted = updated.sortedWith(
            compareByDescending<ClipboardItem> { it.isPinned }
                .thenByDescending { it.createdAtMillis }
        ).take(60)
        saveClipboardItems(sorted)
        return sorted
    }

    fun addClipboardImageItem(
        imagePath: String,
        mimeType: String = "image/png",
        label: String = "Hình ảnh",
        pinned: Boolean = false,
        nowMillis: Long = System.currentTimeMillis()
    ): List<ClipboardItem> {
        if (imagePath.isBlank() || !File(imagePath).exists()) return loadClipboardItems(nowMillis)
        val existing = loadClipboardItems(nowMillis)
        val match = existing.firstOrNull { it.imagePath == imagePath }
        val updated = if (match != null) {
            listOf(
                match.copy(
                    createdAtMillis = nowMillis,
                    isPinned = match.isPinned || pinned
                )
            ) + existing.filterNot { it.id == match.id }
        } else {
            listOf(
                ClipboardItem(
                    id = "img_${nowMillis}_${imagePath.hashCode()}",
                    text = label.take(60),
                    createdAtMillis = nowMillis,
                    isPinned = pinned,
                    imagePath = imagePath,
                    mimeType = mimeType
                )
            ) + existing
        }
        val sorted = updated.sortedWith(
            compareByDescending<ClipboardItem> { it.isPinned }
                .thenByDescending { it.createdAtMillis }
        ).take(60)
        saveClipboardItems(sorted)
        return sorted
    }

    fun togglePinClipboardItem(id: String): List<ClipboardItem> {
        val updated = loadClipboardItems().map { item ->
            if (item.id == id) item.copy(isPinned = !item.isPinned) else item
        }.sortedWith(
            compareByDescending<ClipboardItem> { it.isPinned }
                .thenByDescending { it.createdAtMillis }
        )
        saveClipboardItems(updated)
        return updated
    }

    fun pinClipboardItems(ids: Set<String>, pinned: Boolean): List<ClipboardItem> {
        if (ids.isEmpty()) return loadClipboardItems()
        val updated = loadClipboardItems().map { item ->
            if (item.id in ids) item.copy(isPinned = pinned) else item
        }.sortedWith(
            compareByDescending<ClipboardItem> { it.isPinned }
                .thenByDescending { it.createdAtMillis }
        )
        saveClipboardItems(updated)
        return updated
    }

    fun deleteClipboardItem(id: String): List<ClipboardItem> {
        val all = loadClipboardItems()
        all.firstOrNull { it.id == id }?.let { cleanupImageFile(it.imagePath) }
        val updated = all.filterNot { it.id == id }
        saveClipboardItems(updated)
        return updated
    }

    fun deleteClipboardItems(ids: Set<String>): List<ClipboardItem> {
        if (ids.isEmpty()) return loadClipboardItems()
        val all = loadClipboardItems()
        all.filter { it.id in ids }.forEach { cleanupImageFile(it.imagePath) }
        val updated = all.filterNot { it.id in ids }
        saveClipboardItems(updated)
        return updated
    }

    fun clearUnpinnedClipboardItems(): List<ClipboardItem> {
        val all = loadClipboardItems()
        all.filterNot { it.isPinned }.forEach { cleanupImageFile(it.imagePath) }
        val kept = all.filter { it.isPinned }
        saveClipboardItems(kept)
        return kept
    }

    private fun cleanupImageFile(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val file = File(path)
            if (file.exists() && path.contains("clipboard_images")) {
                file.delete()
            }
        } catch (_: Exception) {
        }
    }

    // --- Personal Dictionary, Personal Bigrams & Blocked Suggestions ---

    fun loadLearnedWords(): Map<String, Int> {
        val raw = prefs.getString(KEY_LEARNED_WORDS, null) ?: return emptyMap()
        return try {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, obj.optInt(k, 1))
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun recordLearnedWord(word: String): Map<String, Int> {
        val clean = word.trim()
        if (clean.length < 2 || clean.length > 36) return loadLearnedWords()
        val current = loadLearnedWords().toMutableMap()
        current[clean] = (current[clean] ?: 0) + 1
        val capped = if (current.size > 400) {
            current.entries.sortedByDescending { it.value }.take(350).associate { it.toPair() }
        } else {
            current
        }
        saveLearnedWords(capped)
        return capped
    }

    fun removeLearnedWord(word: String): Map<String, Int> {
        val current = loadLearnedWords().toMutableMap()
        current.remove(word)
        saveLearnedWords(current)
        return current
    }

    fun saveLearnedWords(words: Map<String, Int>) {
        val obj = JSONObject()
        words.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString(KEY_LEARNED_WORDS, obj.toString()).apply()
    }

    fun loadPersonalBigrams(): Map<String, List<String>> {
        val raw = prefs.getString(KEY_PERSONAL_BIGRAMS, null) ?: return emptyMap()
        return try {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val arr = obj.optJSONArray(k) ?: continue
                    val list = buildList {
                        for (i in 0 until arr.length()) {
                            val v = arr.optString(i).trim()
                            if (v.isNotEmpty()) add(v)
                        }
                    }
                    if (list.isNotEmpty()) put(k, list)
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun recordPersonalBigram(prevWord: String, nextWord: String): Map<String, List<String>> {
        val prev = prevWord.trim().lowercase()
        val next = nextWord.trim()
        if (prev.length < 2 || next.length < 2 || prev.length > 24 || next.length > 28) {
            return loadPersonalBigrams()
        }
        val map = loadPersonalBigrams().toMutableMap()
        val existing = map[prev].orEmpty().filterNot { it.equals(next, ignoreCase = true) }
        map[prev] = (listOf(next) + existing).take(4)
        val capped = if (map.size > 180) {
            map.entries.toList().takeLast(150).associate { it.toPair() }
        } else {
            map
        }
        val obj = JSONObject()
        capped.forEach { (k, list) ->
            val arr = JSONArray()
            list.forEach { arr.put(it) }
            obj.put(k, arr)
        }
        prefs.edit().putString(KEY_PERSONAL_BIGRAMS, obj.toString()).apply()
        return capped
    }

    fun loadBlockedSuggestions(): Set<String> {
        val raw = prefs.getString(KEY_BLOCKED_SUGGESTIONS, null) ?: return emptySet()
        return try {
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) add(arr.getString(i))
            }
        } catch (_: Exception) {
            emptySet()
        }
    }

    fun blockSuggestion(word: String): Set<String> {
        val clean = word.trim()
        if (clean.isEmpty()) return loadBlockedSuggestions()
        val updated = loadBlockedSuggestions() + clean
        val arr = JSONArray()
        updated.forEach { arr.put(it) }
        prefs.edit().putString(KEY_BLOCKED_SUGGESTIONS, arr.toString()).apply()
        removeLearnedWord(clean)
        return updated
    }

    // --- Custom User Stickers & GIFs ---

    fun loadCustomStickers(): List<String> = loadPathList(KEY_CUSTOM_STICKERS)

    fun addCustomSticker(path: String): List<String> {
        val updated = (listOf(path) + loadCustomStickers().filterNot { it == path }).take(40)
        savePathList(KEY_CUSTOM_STICKERS, updated)
        return updated
    }

    fun removeCustomSticker(path: String): List<String> {
        val updated = loadCustomStickers().filterNot { it == path }
        savePathList(KEY_CUSTOM_STICKERS, updated)
        try { File(path).delete() } catch (_: Exception) {}
        return updated
    }

    fun loadCustomGifs(): List<String> = loadPathList(KEY_CUSTOM_GIFS)

    fun addCustomGif(path: String): List<String> {
        val updated = (listOf(path) + loadCustomGifs().filterNot { it == path }).take(30)
        savePathList(KEY_CUSTOM_GIFS, updated)
        return updated
    }

    fun removeCustomGif(path: String): List<String> {
        val updated = loadCustomGifs().filterNot { it == path }
        savePathList(KEY_CUSTOM_GIFS, updated)
        try { File(path).delete() } catch (_: Exception) {}
        return updated
    }

    private fun loadPathList(key: String): List<String> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val p = arr.getString(i)
                    if (p.isNotBlank() && File(p).exists()) add(p)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun savePathList(key: String, paths: List<String>) {
        val arr = JSONArray()
        paths.forEach { arr.put(it) }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    // --- Local Gboard & Laban Feature Preferences ---

    fun ensureLiteModeAutoDetected(isLowRamDevice: Boolean) {
        if (!prefs.contains(KEY_LITE_PERFORMANCE)) {
            prefs.edit().putBoolean(KEY_LITE_PERFORMANCE, isLowRamDevice).apply()
        }
    }

    fun loadGboardFeaturePrefs(): GboardFeaturePrefs {
        val pinnedRaw = prefs.getString(KEY_PINNED_TOOLS, null)
        val pinnedTools = if (pinnedRaw.isNullOrBlank()) {
            DEFAULT_PINNED_TOOLS
        } else {
            pinnedRaw.split(",").filter { it.isNotBlank() }.take(4).ifEmpty { DEFAULT_PINNED_TOOLS }
        }
        val langsRaw = prefs.getString(KEY_ENABLED_LANGUAGES, null)
        val enabledLanguages = if (langsRaw.isNullOrBlank()) {
            DEFAULT_ENABLED_LANGUAGES
        } else {
            langsRaw.split(",").filter { it.isNotBlank() }.distinct().ifEmpty { DEFAULT_ENABLED_LANGUAGES }
        }

        // Auto-migrate legacy placeholder repo slug to official snowgemm/LuminaKey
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
            showSecondaryHints = prefs.getBoolean(KEY_SECONDARY_HINTS, true),
            keypressSoundEnabled = prefs.getBoolean(KEY_KEYPRESS_SOUND, false),
            longPressDelayMs = prefs.getInt(KEY_LONG_PRESS_MS, 280).coerceIn(180, 600),
            showGlideTrail = prefs.getBoolean(KEY_GLIDE_TRAIL, true),
            spacebarCursorEnabled = prefs.getBoolean(KEY_SPACEBAR_CURSOR, true),
            gestureDeleteEnabled = prefs.getBoolean(KEY_GESTURE_DELETE, true),
            splitKeyboardMode = prefs.getBoolean(KEY_SPLIT_KEYBOARD, false),
            litePerformanceMode = prefs.getBoolean(KEY_LITE_PERFORMANCE, false),
            visualStyle = prefs.getString(KEY_VISUAL_STYLE, KeyboardVisualStyle.GBOARD_MATERIAL.name)
                ?: KeyboardVisualStyle.GBOARD_MATERIAL.name,
            wallpaperImagePath = prefs.getString(KEY_WALLPAPER_PATH, "") ?: "",
            wallpaperDimAlpha = prefs.getFloat(KEY_WALLPAPER_DIM, 0.45f).coerceIn(0.1f, 0.85f),
            floatingXFraction = prefs.getFloat(KEY_FLOATING_X, 0.08f).coerceIn(0f, 0.5f),
            floatingYFraction = prefs.getFloat(KEY_FLOATING_Y, 0.52f).coerceIn(0.05f, 0.85f),
            floatingWidthFraction = prefs.getFloat(KEY_FLOATING_W, 0.84f).coerceIn(0.68f, 0.96f),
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
            keyShapeStyle = prefs.getString(KEY_SHAPE_STYLE, KeyShapeStyle.ROUNDED.name)
                ?: KeyShapeStyle.ROUNDED.name,
            keyFontStyle = prefs.getString(KEY_FONT_STYLE, KeyFontStyle.SANS.name)
                ?: KeyFontStyle.SANS.name,
            globalEmojiSkinTone = prefs.getString(KEY_GLOBAL_SKIN_TONE, "") ?: "",
            telexAdvancedEnabled = prefs.getBoolean(KEY_TELEX_ADVANCED, false),
            consonantShorthandEnabled = prefs.getBoolean(KEY_CONSONANT_SHORTHAND, false),
            labanAccentBarEnabled = prefs.getBoolean(KEY_LABAN_ACCENT_BAR, false),
            vietnameseSlangExpandEnabled = prefs.getBoolean(KEY_VI_SLANG_EXPAND, true),
            aiProviderMode = prefs.getString(KEY_AI_PROVIDER_MODE, AiProviderMode.AUTO_HYBRID.name)
                ?: AiProviderMode.AUTO_HYBRID.name,
            openRouterApiKey = prefs.getString(KEY_OPENROUTER_API_KEY, "") ?: "",
            openRouterModel = prefs.getString(KEY_OPENROUTER_MODEL, DEFAULT_OPENROUTER_MODEL)
                ?.ifBlank { DEFAULT_OPENROUTER_MODEL } ?: DEFAULT_OPENROUTER_MODEL
        )
    }

    fun saveGboardFeaturePrefs(featurePrefs: GboardFeaturePrefs) {
        prefs.edit()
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
            .putString(KEY_OPENROUTER_API_KEY, featurePrefs.openRouterApiKey.trim())
            .putString(KEY_OPENROUTER_MODEL, featurePrefs.openRouterModel.trim().ifBlank { DEFAULT_OPENROUTER_MODEL })
            .apply()
    }

    fun clearLocalCache() {
        loadClipboardItems().forEach { cleanupImageFile(it.imagePath) }
        prefs.edit()
            .remove(KEY_RECENT_EMOJIS)
            .remove(KEY_SHORTCUTS_JSON)
            .remove(KEY_CLIPBOARD_JSON)
            .remove(KEY_LEARNED_WORDS)
            .remove(KEY_PERSONAL_BIGRAMS)
            .remove(KEY_BLOCKED_SUGGESTIONS)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "luminakey_local_mirror"
        private const val CLIPBOARD_TTL_MS = 60L * 60L * 1000L
        const val MAX_CLIPBOARD_TEXT_LENGTH = 2000

        private const val KEY_INPUT_METHOD = "input_method"
        private const val KEY_LANGUAGE_MODE = "language_mode"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_PRESET_ID = "preset_id"
        private const val KEY_ACCENT_HEX = "accent_hex"
        private const val KEY_GLASS_OPACITY = "glass_opacity"
        private const val KEY_CORNER_RADIUS = "corner_radius"
        private const val KEY_HEIGHT_SCALE = "height_scale"
        private const val KEY_ONE_HANDED = "one_handed"
        private const val KEY_NUMBER_ROW = "number_row"
        private const val KEY_AUTO_SPELL = "auto_spell"
        private const val KEY_HAPTIC = "haptic"
        private const val KEY_ECO_BATTERY = "eco_battery"
        private const val KEY_INCOGNITO = "incognito"
        private const val KEY_OFFLINE_PRIVACY = "offline_privacy"
        private const val KEY_SHORTCUTS_JSON = "shortcuts_json"
        private const val KEY_RECENT_EMOJIS = "recent_emojis"
        private const val KEY_CLIPBOARD_JSON = "clipboard_json"
        private const val KEY_LEARNED_WORDS = "learned_words_json"
        private const val KEY_PERSONAL_BIGRAMS = "personal_bigrams_json"
        private const val KEY_BLOCKED_SUGGESTIONS = "blocked_suggestions_json"
        private const val KEY_CUSTOM_STICKERS = "custom_stickers_json"
        private const val KEY_CUSTOM_GIFS = "custom_gifs_json"

        private const val KEY_GLIDE_TYPING = "gboard_glide_typing"
        private const val KEY_VOICE_BUTTON = "gboard_voice_button"
        private const val KEY_CLIPBOARD_ENABLED = "gboard_clipboard_enabled"
        private const val KEY_FLOATING_MODE = "gboard_floating_mode"
        private const val KEY_MODERN_TONE = "gboard_modern_tone"
        private const val KEY_AUTO_RESTORE_EN = "gboard_auto_restore_en"
        private const val KEY_DOUBLE_SPACE_PERIOD = "gboard_double_space_period"
        private const val KEY_SMART_PUNCTUATION = "gboard_smart_punctuation"
        private const val KEY_UNDO_AUTOCORRECT_BS = "gboard_undo_autocorrect_bs"
        private const val KEY_AUTO_CAP = "gboard_auto_cap"
        private const val KEY_AUTO_RETURN_SYM = "gboard_auto_return_sym"
        private const val KEY_BLOCK_OFFENSIVE = "gboard_block_offensive"
        private const val KEY_EMOJI_SUGGESTIONS = "gboard_emoji_suggestions"
        private const val KEY_EMOJI_FAST_BAR = "gboard_emoji_fast_bar"
        private const val KEY_KEY_BORDERS = "gboard_key_borders"
        private const val KEY_KEY_POPUP_PREVIEW = "gboard_key_popup_preview"
        private const val KEY_SECONDARY_HINTS = "gboard_secondary_hints"
        private const val KEY_KEYPRESS_SOUND = "gboard_keypress_sound"
        private const val KEY_LONG_PRESS_MS = "gboard_long_press_ms"
        private const val KEY_GLIDE_TRAIL = "gboard_glide_trail"
        private const val KEY_SPACEBAR_CURSOR = "gboard_spacebar_cursor"
        private const val KEY_GESTURE_DELETE = "gboard_gesture_delete"
        private const val KEY_SPLIT_KEYBOARD = "gboard_split_keyboard"
        private const val KEY_LITE_PERFORMANCE = "gboard_lite_performance"
        private const val KEY_VISUAL_STYLE = "gboard_visual_style"
        private const val KEY_WALLPAPER_PATH = "gboard_wallpaper_path"
        private const val KEY_WALLPAPER_DIM = "gboard_wallpaper_dim"
        private const val KEY_FLOATING_X = "gboard_floating_x"
        private const val KEY_FLOATING_Y = "gboard_floating_y"
        private const val KEY_FLOATING_W = "gboard_floating_w"
        private const val KEY_PINNED_TOOLS = "gboard_pinned_tools"
        private const val KEY_ENABLED_LANGUAGES = "gboard_enabled_languages"
        private const val KEY_ACTIVE_LANGUAGE = "gboard_active_language"
        private const val KEY_KATAKANA_MODE = "gboard_katakana_mode"
        private const val KEY_AUTO_CHECK_UPDATES = "gboard_auto_check_updates"
        private const val KEY_UPDATE_REPO_SLUG = "gboard_update_repo_slug"
        private const val KEY_INCLUDE_PRERELEASES = "gboard_include_prereleases"
        private const val KEY_CUSTOM_DARK_SURFACE = "gboard_custom_dark_surface"
        private const val KEY_FONT_SCALE = "gboard_font_scale"
        private const val KEY_BOTTOM_LIFT_DP = "gboard_bottom_lift_dp"
        private const val KEY_FLICK_KEYS = "gboard_flick_keys"
        private const val KEY_HIDE_COMMA_PERIOD = "gboard_hide_comma_period"
        private const val KEY_VIBRATION_STRENGTH = "gboard_vibration_strength"
        private const val KEY_KEYPRESS_VOLUME = "gboard_keypress_volume"
        private const val KEY_SOUND_PROFILE = "gboard_sound_profile"
        private const val KEY_SHOW_GLOBE_KEY = "gboard_show_globe_key"
        private const val KEY_SHOW_EMOJIS_IN_SYMBOLS = "gboard_show_emojis_in_symbols"
        private const val KEY_DYNAMIC_PWD_NUMBER_ROW = "gboard_dynamic_pwd_number_row"
        private const val KEY_LATIN_LAYOUT = "gboard_latin_layout"
        private const val KEY_SHAPE_STYLE = "gboard_shape_style"
        private const val KEY_FONT_STYLE = "gboard_font_style"
        private const val KEY_GLOBAL_SKIN_TONE = "gboard_global_skin_tone"
        private const val KEY_TELEX_ADVANCED = "laban_telex_advanced"
        private const val KEY_CONSONANT_SHORTHAND = "laban_consonant_shorthand"
        private const val KEY_LABAN_ACCENT_BAR = "laban_accent_bar"
        private const val KEY_VI_SLANG_EXPAND = "laban_vi_slang_expand"
        private const val KEY_AI_PROVIDER_MODE = "ai_provider_mode"
        private const val KEY_OPENROUTER_API_KEY = "openrouter_local_api_key"
        private const val KEY_OPENROUTER_MODEL = "openrouter_model"

        val DEFAULT_PINNED_TOOLS = listOf(
            GboardToolId.CLIPBOARD.name,
            GboardToolId.TRANSLATE.name,
            GboardToolId.AI_ASSIST.name,
            GboardToolId.TEXT_EDIT.name
        )

        val DEFAULT_ENABLED_LANGUAGES = listOf("vi", "en")
        const val LEGACY_UPDATE_REPO = "LuminaKey/LuminaKey"
        const val DEFAULT_UPDATE_REPO = "snowgemm/LuminaKey"
        const val DEFAULT_OPENROUTER_MODEL = "openrouter/free"

        val DEFAULT_RECENT_EMOJIS = listOf(
            "😊", "❤️", "👍", "😂", "🙏", "✨", "🎉", "🔥", "😍", "🥰", "👏", "💯",
            "🥺", "😭", "😎", "👌", "🙌", "💪", "🇻🇳", "☕", "🍜", "🌸", "⚡", "✅"
        )
    }
}

enum class GboardToolId(val label: String) {
    CLIPBOARD("Bảng nhớ"),
    TRANSLATE("Dịch nhanh"),
    AI_ASSIST("Trợ lý AI"),
    TEXT_EDIT("Sửa chữ"),
    UNDO("Hoàn tác"),
    REDO("Làm lại"),
    ONE_HANDED("Một tay"),
    FLOATING("Nổi tự do"),
    SPLIT("Tách đôi"),
    RESIZE("Cỡ phím"),
    NUMPAD("Bàn số"),
    HANDWRITING("Viết tay"),
    QUICK_SHORTCUTS("Gõ tắt"),
    INCOGNITO("Ẩn danh"),
    SETTINGS("Cài đặt")
}

enum class KeyboardVisualStyle(val label: String, val subtitle: String) {
    GBOARD_MATERIAL("Gboard Material You", "Gọn gàng, chuẩn Gboard gốc, mượt tối đa"),
    LIQUID_GLASS("Liquid Glass", "Kính mờ pha lê, nổi khối ánh sáng"),
    OLED_DARK("OLED Đen Tuyệt Đối", "Tiết kiệm pin màn hình AMOLED"),
    HIGH_CONTRAST("Tương phản cao", "Chữ sắc nét cực rõ chuẩn trợ năng WCAG"),
    CUSTOM_WALLPAPER("Ảnh nền tùy chọn", "Dùng ảnh từ thư viện làm nền bàn phím")
}

enum class LatinKeyboardLayout(val label: String, val subtitle: String) {
    QWERTY("QWERTY", "Chuẩn quốc tế phổ biến nhất"),
    PC("PC (Hàng số trên)", "Kiểu bàn phím máy tính đầy đủ"),
    DVORAK("Dvorak", "Tối ưu giảm mỏi ngón tay khi gõ dài"),
    COLEMAK("Colemak", "Hiện đại, giữ phím tắt Z/X/C/V"),
    MORSE("Mã Morse", "Trợ năng 2 nút Chấm (•) và Gạch (—)")
}

enum class KeyShapeStyle(val label: String) {
    ROUNDED("Bo tròn"),
    PILL("Viên thuốc M3"),
    FLAT("Phẳng tối giản")
}

enum class KeyFontStyle(val label: String) {
    SANS("Hiện đại"),
    ROUNDED("Tròn mềm"),
    MONO("Kỹ thuật"),
    SERIF("Thanh lịch")
}

enum class KeySoundProfile(val label: String) {
    SYSTEM("Hệ thống"),
    MECHANICAL("Cơ học"),
    WOOD("Gõ mộc"),
    BUBBLE("Bong bóng")
}

enum class AiProviderMode(val label: String, val subtitle: String) {
    AUTO_HYBRID("Tự động (Gemini → OpenRouter Free)", "Dùng Firebase AI trước, tự chuyển OpenRouter Free nếu gặp lỗi"),
    OPENROUTER_FIRST("Ưu tiên OpenRouter Free", "Gọi thẳng openrouter/free (phù hợp APK tải từ GitHub)"),
    FIREBASE_ONLY("Chỉ Firebase AI Logic", "Chỉ dùng Gemini qua Firebase App Check")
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
    val showSecondaryHints: Boolean = true,
    val keypressSoundEnabled: Boolean = false,
    val longPressDelayMs: Int = 280,
    val showGlideTrail: Boolean = true,
    val spacebarCursorEnabled: Boolean = true,
    val gestureDeleteEnabled: Boolean = true,
    val splitKeyboardMode: Boolean = false,
    val litePerformanceMode: Boolean = false,
    val visualStyle: String = KeyboardVisualStyle.GBOARD_MATERIAL.name,
    val wallpaperImagePath: String = "",
    val wallpaperDimAlpha: Float = 0.45f,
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
    val keyShapeStyle: String = KeyShapeStyle.ROUNDED.name,
    val keyFontStyle: String = KeyFontStyle.SANS.name,
    val globalEmojiSkinTone: String = "",
    val telexAdvancedEnabled: Boolean = false,
    val consonantShorthandEnabled: Boolean = false,
    val labanAccentBarEnabled: Boolean = false,
    val vietnameseSlangExpandEnabled: Boolean = true,
    val aiProviderMode: String = AiProviderMode.AUTO_HYBRID.name,
    val openRouterApiKey: String = "",
    val openRouterModel: String = LocalKeyboardMirror.DEFAULT_OPENROUTER_MODEL
)
