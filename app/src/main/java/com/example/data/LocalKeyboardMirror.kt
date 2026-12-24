package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Direct-Boot-aware local mirror of keyboard settings, deep Theme Studio optics,
 * UX-first settings, smart clipboard + TTL + recent screenshots, personal dictionary
 * with time-decay + negative feedback, 2D spatial offsets, Emoji Kitchen favorites,
 * and JSON backup/restore.
 */
class LocalKeyboardMirror(context: Context) {

    private val appContext = context.applicationContext
    private val storageContext: Context = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        appContext.createDeviceProtectedStorageContext().also { dpCtx ->
            // One-time migration from credential-encrypted storage so Direct Boot preserves settings
            runCatching {
                val dpPrefs = dpCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                if (!dpPrefs.getBoolean(KEY_DIRECT_BOOT_MIGRATED, false)) {
                    dpCtx.moveSharedPreferencesFrom(appContext, PREFS_NAME)
                    dpPrefs.edit().putBoolean(KEY_DIRECT_BOOT_MIGRATED, true).apply()
                }
            }
        }
    } else {
        appContext
    }

    private val prefs: SharedPreferences = storageContext.getSharedPreferences(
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
            keyCornerRadiusDp = prefs.getFloat(KEY_CORNER_RADIUS, 12.0f).toDouble(),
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

    // --- Emoji Kitchen Favorites ---

    fun loadEmojiKitchenFavorites(): List<String> {
        val raw = prefs.getString(KEY_EMOJI_KITCHEN_FAVS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun toggleEmojiKitchenFavorite(pairKey: String): List<String> {
        val current = loadEmojiKitchenFavorites().toMutableList()
        if (pairKey in current) {
            current.remove(pairKey)
        } else {
            current.add(0, pairKey)
        }
        val capped = current.take(24)
        val arr = JSONArray().apply { capped.forEach { put(it) } }
        prefs.edit().putString(KEY_EMOJI_KITCHEN_FAVS, arr.toString()).apply()
        return capped
    }

    // --- Local-Only Clipboard History with Configurable TTL ---

    private fun resolveClipboardTtlMs(): Long {
        val mins = prefs.getInt(KEY_CLIPBOARD_TTL_MINUTES, 60)
        return if (mins <= 0) Long.MAX_VALUE else mins.toLong() * 60L * 1000L
    }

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
        val ttlMs = resolveClipboardTtlMs()
        val expired = parsed.filterNot { it.isPinned || ttlMs == Long.MAX_VALUE || (nowMillis - it.createdAtMillis) < ttlMs }
        if (expired.isNotEmpty()) {
            expired.forEach { cleanupImageFile(it.imagePath) }
        }
        val pruned = parsed.filter { it.isPinned || ttlMs == Long.MAX_VALUE || (nowMillis - it.createdAtMillis) < ttlMs }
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

    // --- Dynamic User History LM (Time Decay + Negative Feedback) ---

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

    fun loadLearnedWordTimestamps(): Map<String, Long> {
        val raw = prefs.getString(KEY_LEARNED_TIMESTAMPS, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, obj.optLong(k, 0L))
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun recordLearnedWord(word: String, nowMillis: Long = System.currentTimeMillis()): Map<String, Int> {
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
        val ts = loadLearnedWordTimestamps().toMutableMap()
        ts[clean] = nowMillis
        val tsObj = JSONObject().apply {
            capped.keys.forEach { k -> put(k, ts[k] ?: nowMillis) }
        }
        prefs.edit().putString(KEY_LEARNED_TIMESTAMPS, tsObj.toString()).apply()
        return capped
    }

    /**
     * Idle maintenance: decays old personal history words (half-life ~14 days) so stale words fade naturally.
     */
    fun applyHistoryTimeDecay(nowMillis: Long = System.currentTimeMillis()): Map<String, Int> {
        val lastDecay = prefs.getLong(KEY_LAST_DECAY_MS, 0L)
        if (nowMillis - lastDecay < 24L * 60L * 60L * 1000L) return loadLearnedWords()
        val words = loadLearnedWords()
        if (words.isEmpty()) return words
        val timestamps = loadLearnedWordTimestamps()
        val fourteenDaysMs = 14L * 24L * 60L * 60L * 1000L
        val decayed = buildMap {
            words.forEach { (w, count) ->
                val ageMs = (nowMillis - (timestamps[w] ?: nowMillis)).coerceAtLeast(0L)
                val factor = Math.pow(0.5, ageMs.toDouble() / fourteenDaysMs.toDouble())
                val nextScore = (count * factor).toInt()
                if (nextScore >= 1) put(w, nextScore)
            }
        }
        saveLearnedWords(decayed)
        prefs.edit().putLong(KEY_LAST_DECAY_MS, nowMillis).apply()
        return decayed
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

    fun recordNegativeFeedback(word: String): Boolean {
        val clean = word.trim().lowercase()
        if (clean.isEmpty()) return false
        val raw = prefs.getString(KEY_NEGATIVE_FEEDBACK, null)
        val obj = runCatching { if (raw != null) JSONObject(raw) else JSONObject() }.getOrDefault(JSONObject())
        val count = obj.optInt(clean, 0) + 1
        obj.put(clean, count)
        prefs.edit().putString(KEY_NEGATIVE_FEEDBACK, obj.toString()).apply()
        if (count >= 3) {
            blockSuggestion(clean)
            return true
        }
        return false
    }

    // --- Personalized 2D Gaussian Spatial Key Offsets (Local-Only) ---

    fun loadSpatialOffsets(): Map<Char, Pair<Float, Float>> {
        val raw = prefs.getString(KEY_SPATIAL_OFFSETS, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val pair = obj.optJSONArray(k) ?: continue
                    if (k.length == 1 && pair.length() >= 2) {
                        put(k[0], pair.optDouble(0, 0.0).toFloat() to pair.optDouble(1, 0.0).toFloat())
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun saveSpatialOffsets(offsets: Map<Char, Pair<Float, Float>>) {
        val obj = JSONObject()
        offsets.forEach { (ch, pair) ->
            obj.put(ch.toString(), JSONArray().apply {
                put(pair.first.toDouble())
                put(pair.second.toDouble())
            })
        }
        prefs.edit().putString(KEY_SPATIAL_OFFSETS, obj.toString()).apply()
    }

    fun clearAllLearnedData() {
        prefs.edit()
            .remove(KEY_LEARNED_WORDS)
            .remove(KEY_LEARNED_TIMESTAMPS)
            .remove(KEY_PERSONAL_BIGRAMS)
            .remove(KEY_BLOCKED_SUGGESTIONS)
            .remove(KEY_NEGATIVE_FEEDBACK)
            .remove(KEY_SPATIAL_OFFSETS)
            .apply()
    }

    // --- Local-First JSON Backup & Restore (Settings + Theme Studio + Shortcuts + Learned Words) ---

    fun exportBackupJson(): String {
        val s = loadSettings()
        val f = loadGboardFeaturePrefs()
        return JSONObject().apply {
            put("version", 2)
            put("exportedAtMillis", System.currentTimeMillis())
            put("settings", JSONObject().apply {
                put("inputMethod", s.inputMethod)
                put("languageMode", s.languageMode)
                put("themeMode", s.themeMode)
                put("selectedPresetId", s.selectedPresetId)
                put("customAccentHex", s.customAccentHex)
                put("glassOpacity", s.glassOpacity)
                put("keyCornerRadiusDp", s.keyCornerRadiusDp)
                put("keyboardHeightScale", s.keyboardHeightScale)
                put("oneHandedMode", s.oneHandedMode)
                put("showNumberRow", s.showNumberRow)
                put("autoSpellCheck", s.autoSpellCheck)
                put("hapticFeedback", s.hapticFeedback)
            })
            put("themeStudio", JSONObject().apply {
                put("visualStyle", f.visualStyle)
                put("glassBlurDp", f.glassBlurDp.toDouble())
                put("specularRimIntensity", f.specularRimIntensity.toDouble())
                put("wallpaperPresetId", f.wallpaperPresetId)
                put("wallpaperBlurDp", f.wallpaperBlurDp.toDouble())
                put("wallpaperDimAlpha", f.wallpaperDimAlpha.toDouble())
                put("wallpaperZoom", f.wallpaperZoom.toDouble())
                put("wallpaperOffsetY", f.wallpaperOffsetY.toDouble())
                put("wallpaperTintHex", f.wallpaperTintHex)
                put("keyShapeStyle", f.keyShapeStyle)
                put("keyMaterialStyle", f.keyMaterialStyle)
                put("keyFontStyle", f.keyFontStyle)
                put("keyFontWeightLevel", f.keyFontWeightLevel)
                put("keyFontScale", f.keyFontScale.toDouble())
                put("keyGapDp", f.keyGapDp.toDouble())
                put("keyboardCornerRadiusDp", f.keyboardCornerRadiusDp.toDouble())
                put("customKeyFillHex", f.customKeyFillHex)
                put("customActionKeyHex", f.customActionKeyHex)
                put("customKeyTextHex", f.customKeyTextHex)
                put("customGlideTrailHex", f.customGlideTrailHex)
                put("customThemeDarkSurface", f.customThemeDarkSurface)
            })
            put("typing", JSONObject().apply {
                put("modernTonePlacement", f.modernTonePlacement)
                put("recomposeOnCursorReturn", f.recomposeOnCursorReturn)
                put("autocorrectLevel", f.autocorrectLevel)
                put("longPressDelayMs", f.longPressDelayMs)
                put("vibrationStrength", f.vibrationStrength.toDouble())
                put("vibrationDurationMs", f.vibrationDurationMs)
                put("keySoundProfile", f.keySoundProfile)
                put("keypressSoundEnabled", f.keypressSoundEnabled)
                put("glideTypingEnabled", f.glideTypingEnabled)
                put("autoFloatOnLandscape", f.autoFloatOnLandscape)
                put("clipboardTtlMinutes", f.clipboardTtlMinutes)
                put("recentScreenshotsInClipboard", f.recentScreenshotsInClipboard)
                put("latinLayout", f.latinLayout)
            })
            put("learnedWords", JSONObject().apply {
                loadLearnedWords().forEach { (k, v) -> put(k, v) }
            })
            put("shortcuts", JSONArray().apply {
                loadShortcuts().forEach { sc ->
                    put(JSONObject().apply {
                        put("id", sc.id)
                        put("trigger", sc.trigger)
                        put("expansion", sc.expansion)
                        put("category", sc.category)
                        put("enabled", sc.enabled)
                    })
                }
            })
        }.toString(2)
    }

    fun importBackupJson(json: String): Boolean {
        return runCatching {
            val root = JSONObject(json)
            root.optJSONObject("settings")?.let { s ->
                val cur = loadSettings()
                saveSettings(
                    cur.copy(
                        inputMethod = s.optString("inputMethod", cur.inputMethod),
                        languageMode = s.optString("languageMode", cur.languageMode),
                        themeMode = s.optString("themeMode", cur.themeMode),
                        selectedPresetId = s.optString("selectedPresetId", cur.selectedPresetId),
                        customAccentHex = s.optString("customAccentHex", cur.customAccentHex),
                        glassOpacity = s.optDouble("glassOpacity", cur.glassOpacity).coerceIn(0.15, 0.95),
                        keyCornerRadiusDp = s.optDouble("keyCornerRadiusDp", cur.keyCornerRadiusDp).coerceIn(4.0, 24.0),
                        keyboardHeightScale = s.optDouble("keyboardHeightScale", cur.keyboardHeightScale).coerceIn(0.8, 1.3),
                        oneHandedMode = s.optString("oneHandedMode", cur.oneHandedMode),
                        showNumberRow = s.optBoolean("showNumberRow", cur.showNumberRow),
                        autoSpellCheck = s.optBoolean("autoSpellCheck", cur.autoSpellCheck),
                        hapticFeedback = s.optBoolean("hapticFeedback", cur.hapticFeedback)
                    )
                )
            }
            var curF = loadGboardFeaturePrefs()
            root.optJSONObject("themeStudio")?.let { t ->
                curF = curF.copy(
                    visualStyle = t.optString("visualStyle", curF.visualStyle),
                    glassBlurDp = t.optDouble("glassBlurDp", curF.glassBlurDp.toDouble()).toFloat().coerceIn(0f, 24f),
                    specularRimIntensity = t.optDouble("specularRimIntensity", curF.specularRimIntensity.toDouble()).toFloat().coerceIn(0f, 1f),
                    wallpaperPresetId = t.optString("wallpaperPresetId", curF.wallpaperPresetId),
                    wallpaperBlurDp = t.optDouble("wallpaperBlurDp", curF.wallpaperBlurDp.toDouble()).toFloat().coerceIn(0f, 24f),
                    wallpaperDimAlpha = t.optDouble("wallpaperDimAlpha", curF.wallpaperDimAlpha.toDouble()).toFloat().coerceIn(0.05f, 0.85f),
                    wallpaperZoom = t.optDouble("wallpaperZoom", curF.wallpaperZoom.toDouble()).toFloat().coerceIn(1f, 2.2f),
                    wallpaperOffsetY = t.optDouble("wallpaperOffsetY", curF.wallpaperOffsetY.toDouble()).toFloat().coerceIn(-0.45f, 0.45f),
                    wallpaperTintHex = t.optString("wallpaperTintHex", curF.wallpaperTintHex),
                    keyShapeStyle = t.optString("keyShapeStyle", curF.keyShapeStyle),
                    keyMaterialStyle = t.optString("keyMaterialStyle", curF.keyMaterialStyle),
                    keyFontStyle = t.optString("keyFontStyle", curF.keyFontStyle),
                    keyFontWeightLevel = t.optInt("keyFontWeightLevel", curF.keyFontWeightLevel).coerceIn(0, 3),
                    keyFontScale = t.optDouble("keyFontScale", curF.keyFontScale.toDouble()).toFloat().coerceIn(0.85f, 1.6f),
                    keyGapDp = t.optDouble("keyGapDp", curF.keyGapDp.toDouble()).toFloat().coerceIn(2f, 9f),
                    keyboardCornerRadiusDp = t.optDouble("keyboardCornerRadiusDp", curF.keyboardCornerRadiusDp.toDouble()).toFloat().coerceIn(0f, 28f),
                    customKeyFillHex = t.optString("customKeyFillHex", curF.customKeyFillHex),
                    customActionKeyHex = t.optString("customActionKeyHex", curF.customActionKeyHex),
                    customKeyTextHex = t.optString("customKeyTextHex", curF.customKeyTextHex),
                    customGlideTrailHex = t.optString("customGlideTrailHex", curF.customGlideTrailHex),
                    customThemeDarkSurface = t.optBoolean("customThemeDarkSurface", curF.customThemeDarkSurface)
                )
            }
            root.optJSONObject("typing")?.let { ty ->
                curF = curF.copy(
                    modernTonePlacement = ty.optBoolean("modernTonePlacement", curF.modernTonePlacement),
                    recomposeOnCursorReturn = ty.optBoolean("recomposeOnCursorReturn", curF.recomposeOnCursorReturn),
                    autocorrectLevel = ty.optInt("autocorrectLevel", curF.autocorrectLevel).coerceIn(0, 3),
                    longPressDelayMs = ty.optInt("longPressDelayMs", curF.longPressDelayMs).coerceIn(150, 600),
                    vibrationStrength = ty.optDouble("vibrationStrength", curF.vibrationStrength.toDouble()).toFloat().coerceIn(0f, 1f),
                    vibrationDurationMs = ty.optInt("vibrationDurationMs", curF.vibrationDurationMs).coerceIn(8, 60),
                    keySoundProfile = ty.optString("keySoundProfile", curF.keySoundProfile),
                    keypressSoundEnabled = ty.optBoolean("keypressSoundEnabled", curF.keypressSoundEnabled),
                    glideTypingEnabled = ty.optBoolean("glideTypingEnabled", curF.glideTypingEnabled),
                    autoFloatOnLandscape = ty.optBoolean("autoFloatOnLandscape", curF.autoFloatOnLandscape),
                    clipboardTtlMinutes = ty.optInt("clipboardTtlMinutes", curF.clipboardTtlMinutes),
                    recentScreenshotsInClipboard = ty.optBoolean("recentScreenshotsInClipboard", curF.recentScreenshotsInClipboard),
                    latinLayout = ty.optString("latinLayout", curF.latinLayout)
                )
            }
            saveGboardFeaturePrefs(curF)
            root.optJSONObject("learnedWords")?.let { lw ->
                val map = buildMap {
                    val keys = lw.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        put(k, lw.optInt(k, 1).coerceAtLeast(1))
                    }
                }
                if (map.isNotEmpty()) saveLearnedWords(map)
            }
            root.optJSONArray("shortcuts")?.let { arr ->
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val trig = obj.optString("trigger").trim()
                        val exp = obj.optString("expansion").trim()
                        if (trig.isNotEmpty() && exp.isNotEmpty()) {
                            add(
                                TextShortcut(
                                    id = obj.optString("id", "imp_$i"),
                                    trigger = trig,
                                    expansion = exp,
                                    category = obj.optString("category", ShortcutCategory.GENERAL.name),
                                    enabled = obj.optBoolean("enabled", true)
                                )
                            )
                        }
                    }
                }
                if (list.isNotEmpty()) saveShortcuts(list)
            }
            true
        }.getOrDefault(false)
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

    // --- Local Gboard, Laban, Liquid Glass Studio & Deep Settings Preferences ---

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
            showSecondaryHints = prefs.getBoolean(KEY_SECONDARY_HINTS, true),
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
            openRouterApiKey = prefs.getString(KEY_OPENROUTER_API_KEY, "") ?: "",
            openRouterModel = prefs.getString(KEY_OPENROUTER_MODEL, DEFAULT_OPENROUTER_MODEL)
                ?.ifBlank { DEFAULT_OPENROUTER_MODEL } ?: DEFAULT_OPENROUTER_MODEL,
            // Deep Liquid Glass Optics & Studio
            glassBlurDp = prefs.getFloat(KEY_GLASS_BLUR_DP, 14f).coerceIn(0f, 24f),
            specularRimIntensity = prefs.getFloat(KEY_SPECULAR_RIM, 0.85f).coerceIn(0f, 1f),
            wallpaperPresetId = prefs.getString(KEY_WALLPAPER_PRESET_ID, "") ?: "",
            wallpaperBlurDp = prefs.getFloat(KEY_WALLPAPER_BLUR_DP, 8f).coerceIn(0f, 24f),
            wallpaperZoom = prefs.getFloat(KEY_WALLPAPER_ZOOM, 1.0f).coerceIn(1f, 2.2f),
            wallpaperOffsetY = prefs.getFloat(KEY_WALLPAPER_OFFSET_Y, 0f).coerceIn(-0.45f, 0.45f),
            wallpaperTintHex = prefs.getString(KEY_WALLPAPER_TINT_HEX, "") ?: "",
            keyMaterialStyle = prefs.getString(KEY_KEY_MATERIAL_STYLE, KeyMaterialStyle.LIQUID_GLASS.name)
                ?: KeyMaterialStyle.LIQUID_GLASS.name,
            keyFontWeightLevel = prefs.getInt(KEY_FONT_WEIGHT_LEVEL, 1).coerceIn(0, 3),
            keyGapDp = prefs.getFloat(KEY_KEY_GAP_DP, 4.5f).coerceIn(2f, 9f),
            keyboardCornerRadiusDp = prefs.getFloat(KEY_KEYBOARD_CORNER_RADIUS_DP, 20f).coerceIn(0f, 28f),
            customKeyFillHex = prefs.getString(KEY_CUSTOM_KEY_FILL_HEX, "") ?: "",
            customActionKeyHex = prefs.getString(KEY_CUSTOM_ACTION_KEY_HEX, "") ?: "",
            customKeyTextHex = prefs.getString(KEY_CUSTOM_KEY_TEXT_HEX, "") ?: "",
            customGlideTrailHex = prefs.getString(KEY_CUSTOM_GLIDE_TRAIL_HEX, "") ?: "",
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
            edgePalmRejectionDp = prefs.getInt(KEY_EDGE_PALM_REJECTION_DP, 10).coerceIn(0, 24),
            chordingEnabled = prefs.getBoolean(KEY_CHORDING_ENABLED, true),
            progressiveBackspaceEnabled = prefs.getBoolean(KEY_PROGRESSIVE_BS, true),
            spacebarSensitivity = prefs.getFloat(KEY_SPACEBAR_SENSITIVITY, 1.0f).coerceIn(0.5f, 2.0f),
            vibrationDurationMs = prefs.getInt(KEY_VIBRATION_DURATION_MS, 20).coerceIn(8, 60),
            autoFloatOnLandscape = prefs.getBoolean(KEY_AUTO_FLOAT_LANDSCAPE, true),
            splitGapDp = prefs.getInt(KEY_SPLIT_GAP_DP, 44).coerceIn(24, 96),
            sideMarginDp = prefs.getInt(KEY_SIDE_MARGIN_DP, 2).coerceIn(0, 20),
            clipboardTtlMinutes = prefs.getInt(KEY_CLIPBOARD_TTL_MINUTES, 60),
            recentScreenshotsInClipboard = prefs.getBoolean(KEY_RECENT_SCREENSHOTS, false),
            screenshotsTreeUri = prefs.getString(KEY_SCREENSHOTS_TREE_URI, "") ?: "",
            perAppProgrammerRowEnabled = prefs.getBoolean(KEY_PER_APP_PROGRAMMER_ROW, true),
            morseCharTimeoutMs = prefs.getInt(KEY_MORSE_CHAR_TIMEOUT, 650).coerceIn(250, 1500),
            morseWordTimeoutMs = prefs.getInt(KEY_MORSE_WORD_TIMEOUT, 1400).coerceIn(600, 3000),
            morseRepeatRateMs = prefs.getInt(KEY_MORSE_REPEAT_RATE, 180).coerceIn(80, 500),
            stylusGestureEnabled = prefs.getBoolean(KEY_STYLUS_GESTURE, true),
            smartVoiceRamblerEnabled = prefs.getBoolean(KEY_SMART_VOICE_RAMBLER, true),
            openRouterCloudSyncEnabled = prefs.getBoolean(KEY_OPENROUTER_CLOUD_SYNC, true),
            nextWordPredictionEnabled = prefs.getBoolean(KEY_NEXT_WORD_PRED, true),
            autoIncognitoPrivateBrowser = prefs.getBoolean(KEY_AUTO_INCOGNITO_PRIVATE, true),
            // Pro Studio, Typography, Low-End Tier & Minimal-Delta Commit
            customFontPath = prefs.getString(KEY_CUSTOM_FONT_PATH, "") ?: "",
            syncFontToCompanionApp = prefs.getBoolean(KEY_SYNC_FONT_APP, true),
            useComposingUnderline = prefs.getBoolean(KEY_USE_COMPOSING_UNDERLINE, false),
            performanceTier = prefs.getString(KEY_PERFORMANCE_TIER, PerformanceTier.AUTO.name)
                ?: PerformanceTier.AUTO.name,
            keyShadowElevationDp = prefs.getFloat(KEY_SHADOW_ELEVATION_DP, 1.5f).coerceIn(0f, 6f),
            keyVerticalGapDp = prefs.getFloat(KEY_VERTICAL_GAP_DP, 5.5f).coerceIn(2f, 10f),
            actionKeyCornerRadiusDp = prefs.getFloat(KEY_ACTION_CORNER_RADIUS_DP, 24f).coerceIn(4f, 28f),
            secondaryHintScale = prefs.getFloat(KEY_SECONDARY_HINT_SCALE, 1.0f).coerceIn(0.75f, 1.35f),
            secondaryHintAlpha = prefs.getFloat(KEY_SECONDARY_HINT_ALPHA, 0.48f).coerceIn(0.20f, 0.85f),
            keyLetterSpacingSp = prefs.getFloat(KEY_LETTER_SPACING_SP, 0f).coerceIn(-0.5f, 1.5f),
            gradientEnabled = prefs.getBoolean(KEY_GRADIENT_ENABLED, false),
            gradientStartHex = prefs.getString(KEY_GRADIENT_START_HEX, "") ?: "",
            gradientEndHex = prefs.getString(KEY_GRADIENT_END_HEX, "") ?: "",
            gradientAngleDeg = prefs.getFloat(KEY_GRADIENT_ANGLE_DEG, 135f).coerceIn(0f, 360f),
            wallpaperOffsetX = prefs.getFloat(KEY_WALLPAPER_OFFSET_X, 0f).coerceIn(-0.45f, 0.45f),
            wallpaperSaturation = prefs.getFloat(KEY_WALLPAPER_SATURATION, 1.0f).coerceIn(0f, 1.8f),
            wallpaperTintAlpha = prefs.getFloat(KEY_WALLPAPER_TINT_ALPHA, 0.25f).coerceIn(0f, 0.85f),
            wallpaperTopFade = prefs.getBoolean(KEY_WALLPAPER_TOP_FADE, true),
            customKeyBorderHex = prefs.getString(KEY_CUSTOM_KEY_BORDER_HEX, "") ?: "",
            customKeyBorderWidthDp = prefs.getFloat(KEY_CUSTOM_KEY_BORDER_WIDTH_DP, 0.8f).coerceIn(0f, 2.5f),
            customToolbarHex = prefs.getString(KEY_CUSTOM_TOOLBAR_HEX, "") ?: "",
            customSecondaryTextHex = prefs.getString(KEY_CUSTOM_SECONDARY_TEXT_HEX, "") ?: "",
            keyPressFxStyle = prefs.getString(KEY_PRESS_FX_STYLE, KeyPressFxStyle.GLASS_GLOW.name)
                ?: KeyPressFxStyle.GLASS_GLOW.name,
            topStripStyle = prefs.getString(KEY_TOP_STRIP_STYLE, TopStripStyle.CLEAN.name)
                ?: TopStripStyle.CLEAN.name,
            glideTrailThicknessDp = prefs.getFloat(KEY_GLIDE_THICKNESS_DP, 4.5f).coerceIn(2f, 10f),
            glideTrailRainbow = prefs.getBoolean(KEY_GLIDE_RAINBOW, false),
            activeCommunityThemeId = prefs.getString(KEY_ACTIVE_COMMUNITY_THEME_ID, "") ?: "",
            customFontDisplayName = prefs.getString(KEY_CUSTOM_FONT_DISPLAY_NAME, "") ?: ""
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
            // Deep Liquid Glass Optics & Studio
            .putFloat(KEY_GLASS_BLUR_DP, featurePrefs.glassBlurDp)
            .putFloat(KEY_SPECULAR_RIM, featurePrefs.specularRimIntensity)
            .putString(KEY_WALLPAPER_PRESET_ID, featurePrefs.wallpaperPresetId)
            .putFloat(KEY_WALLPAPER_BLUR_DP, featurePrefs.wallpaperBlurDp)
            .putFloat(KEY_WALLPAPER_ZOOM, featurePrefs.wallpaperZoom)
            .putFloat(KEY_WALLPAPER_OFFSET_Y, featurePrefs.wallpaperOffsetY)
            .putString(KEY_WALLPAPER_TINT_HEX, featurePrefs.wallpaperTintHex)
            .putString(KEY_KEY_MATERIAL_STYLE, featurePrefs.keyMaterialStyle)
            .putInt(KEY_FONT_WEIGHT_LEVEL, featurePrefs.keyFontWeightLevel)
            .putFloat(KEY_KEY_GAP_DP, featurePrefs.keyGapDp)
            .putFloat(KEY_KEYBOARD_CORNER_RADIUS_DP, featurePrefs.keyboardCornerRadiusDp)
            .putString(KEY_CUSTOM_KEY_FILL_HEX, featurePrefs.customKeyFillHex)
            .putString(KEY_CUSTOM_ACTION_KEY_HEX, featurePrefs.customActionKeyHex)
            .putString(KEY_CUSTOM_KEY_TEXT_HEX, featurePrefs.customKeyTextHex)
            .putString(KEY_CUSTOM_GLIDE_TRAIL_HEX, featurePrefs.customGlideTrailHex)
            .putFloat(KEY_EMOJI_SIZE_SCALE, featurePrefs.emojiSizeScale)
            // Deep UX Settings & Production IME
            .putBoolean(KEY_RECOMPOSE_ON_CURSOR, featurePrefs.recomposeOnCursorReturn)
            .putInt(KEY_AUTOCORRECT_LEVEL, featurePrefs.autocorrectLevel)
            .putBoolean(KEY_POST_CORRECTION, featurePrefs.postCorrectionEnabled)
            .putBoolean(KEY_SPLIT_MISSING_SPACE, featurePrefs.splitMissingSpaceEnabled)
            .putBoolean(KEY_KEY_ROLLOVER, featurePrefs.keyRolloverEnabled)
            .putInt(KEY_EDGE_PALM_REJECTION_DP, featurePrefs.edgePalmRejectionDp)
            .putBoolean(KEY_CHORDING_ENABLED, featurePrefs.chordingEnabled)
            .putBoolean(KEY_PROGRESSIVE_BS, featurePrefs.progressiveBackspaceEnabled)
            .putFloat(KEY_SPACEBAR_SENSITIVITY, featurePrefs.spacebarSensitivity)
            .putInt(KEY_VIBRATION_DURATION_MS, featurePrefs.vibrationDurationMs)
            .putBoolean(KEY_AUTO_FLOAT_LANDSCAPE, featurePrefs.autoFloatOnLandscape)
            .putInt(KEY_SPLIT_GAP_DP, featurePrefs.splitGapDp)
            .putInt(KEY_SIDE_MARGIN_DP, featurePrefs.sideMarginDp)
            .putInt(KEY_CLIPBOARD_TTL_MINUTES, featurePrefs.clipboardTtlMinutes)
            .putBoolean(KEY_RECENT_SCREENSHOTS, featurePrefs.recentScreenshotsInClipboard)
            .putString(KEY_SCREENSHOTS_TREE_URI, featurePrefs.screenshotsTreeUri)
            .putBoolean(KEY_PER_APP_PROGRAMMER_ROW, featurePrefs.perAppProgrammerRowEnabled)
            .putInt(KEY_MORSE_CHAR_TIMEOUT, featurePrefs.morseCharTimeoutMs)
            .putInt(KEY_MORSE_WORD_TIMEOUT, featurePrefs.morseWordTimeoutMs)
            .putInt(KEY_MORSE_REPEAT_RATE, featurePrefs.morseRepeatRateMs)
            .putBoolean(KEY_STYLUS_GESTURE, featurePrefs.stylusGestureEnabled)
            .putBoolean(KEY_SMART_VOICE_RAMBLER, featurePrefs.smartVoiceRamblerEnabled)
            .putBoolean(KEY_OPENROUTER_CLOUD_SYNC, featurePrefs.openRouterCloudSyncEnabled)
            .putBoolean(KEY_NEXT_WORD_PRED, featurePrefs.nextWordPredictionEnabled)
            .putBoolean(KEY_AUTO_INCOGNITO_PRIVATE, featurePrefs.autoIncognitoPrivateBrowser)
            // Pro Studio, Typography, Low-End Tier & Minimal-Delta Commit
            .putString(KEY_CUSTOM_FONT_PATH, featurePrefs.customFontPath)
            .putBoolean(KEY_SYNC_FONT_APP, featurePrefs.syncFontToCompanionApp)
            .putBoolean(KEY_USE_COMPOSING_UNDERLINE, featurePrefs.useComposingUnderline)
            .putString(KEY_PERFORMANCE_TIER, featurePrefs.performanceTier)
            .putFloat(KEY_SHADOW_ELEVATION_DP, featurePrefs.keyShadowElevationDp)
            .putFloat(KEY_VERTICAL_GAP_DP, featurePrefs.keyVerticalGapDp)
            .putFloat(KEY_ACTION_CORNER_RADIUS_DP, featurePrefs.actionKeyCornerRadiusDp)
            .putFloat(KEY_SECONDARY_HINT_SCALE, featurePrefs.secondaryHintScale)
            .putFloat(KEY_SECONDARY_HINT_ALPHA, featurePrefs.secondaryHintAlpha)
            .putFloat(KEY_LETTER_SPACING_SP, featurePrefs.keyLetterSpacingSp)
            .putBoolean(KEY_GRADIENT_ENABLED, featurePrefs.gradientEnabled)
            .putString(KEY_GRADIENT_START_HEX, featurePrefs.gradientStartHex)
            .putString(KEY_GRADIENT_END_HEX, featurePrefs.gradientEndHex)
            .putFloat(KEY_GRADIENT_ANGLE_DEG, featurePrefs.gradientAngleDeg)
            .putFloat(KEY_WALLPAPER_OFFSET_X, featurePrefs.wallpaperOffsetX)
            .putFloat(KEY_WALLPAPER_SATURATION, featurePrefs.wallpaperSaturation)
            .putFloat(KEY_WALLPAPER_TINT_ALPHA, featurePrefs.wallpaperTintAlpha)
            .putBoolean(KEY_WALLPAPER_TOP_FADE, featurePrefs.wallpaperTopFade)
            .putString(KEY_CUSTOM_KEY_BORDER_HEX, featurePrefs.customKeyBorderHex)
            .putFloat(KEY_CUSTOM_KEY_BORDER_WIDTH_DP, featurePrefs.customKeyBorderWidthDp)
            .putString(KEY_CUSTOM_TOOLBAR_HEX, featurePrefs.customToolbarHex)
            .putString(KEY_CUSTOM_SECONDARY_TEXT_HEX, featurePrefs.customSecondaryTextHex)
            .putString(KEY_PRESS_FX_STYLE, featurePrefs.keyPressFxStyle)
            .putString(KEY_TOP_STRIP_STYLE, featurePrefs.topStripStyle)
            .putFloat(KEY_GLIDE_THICKNESS_DP, featurePrefs.glideTrailThicknessDp)
            .putBoolean(KEY_GLIDE_RAINBOW, featurePrefs.glideTrailRainbow)
            .putString(KEY_ACTIVE_COMMUNITY_THEME_ID, featurePrefs.activeCommunityThemeId)
            .putString(KEY_CUSTOM_FONT_DISPLAY_NAME, featurePrefs.customFontDisplayName)
            .apply()
    }

    fun clearLocalCache() {
        loadClipboardItems().forEach { cleanupImageFile(it.imagePath) }
        prefs.edit()
            .remove(KEY_RECENT_EMOJIS)
            .remove(KEY_SHORTCUTS_JSON)
            .remove(KEY_CLIPBOARD_JSON)
            .remove(KEY_LEARNED_WORDS)
            .remove(KEY_LEARNED_TIMESTAMPS)
            .remove(KEY_PERSONAL_BIGRAMS)
            .remove(KEY_BLOCKED_SUGGESTIONS)
            .remove(KEY_NEGATIVE_FEEDBACK)
            .remove(KEY_SPATIAL_OFFSETS)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "luminakey_local_mirror"
        private const val KEY_DIRECT_BOOT_MIGRATED = "direct_boot_migrated_v1"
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
        private const val KEY_EMOJI_KITCHEN_FAVS = "emoji_kitchen_favs_json"
        private const val KEY_CLIPBOARD_JSON = "clipboard_json"
        private const val KEY_LEARNED_WORDS = "learned_words_json"
        private const val KEY_LEARNED_TIMESTAMPS = "learned_word_ts_json"
        private const val KEY_LAST_DECAY_MS = "last_history_decay_ms"
        private const val KEY_PERSONAL_BIGRAMS = "personal_bigrams_json"
        private const val KEY_BLOCKED_SUGGESTIONS = "blocked_suggestions_json"
        private const val KEY_NEGATIVE_FEEDBACK = "negative_feedback_json"
        private const val KEY_SPATIAL_OFFSETS = "spatial_offsets_json"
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

        // Deep Liquid Glass & Theme Studio keys
        private const val KEY_GLASS_BLUR_DP = "studio_glass_blur_dp"
        private const val KEY_SPECULAR_RIM = "studio_specular_rim"
        private const val KEY_WALLPAPER_PRESET_ID = "studio_wallpaper_preset_id"
        private const val KEY_WALLPAPER_BLUR_DP = "studio_wallpaper_blur_dp"
        private const val KEY_WALLPAPER_ZOOM = "studio_wallpaper_zoom"
        private const val KEY_WALLPAPER_OFFSET_Y = "studio_wallpaper_offset_y"
        private const val KEY_WALLPAPER_TINT_HEX = "studio_wallpaper_tint_hex"
        private const val KEY_KEY_MATERIAL_STYLE = "studio_key_material_style"
        private const val KEY_FONT_WEIGHT_LEVEL = "studio_font_weight_level"
        private const val KEY_KEY_GAP_DP = "studio_key_gap_dp"
        private const val KEY_KEYBOARD_CORNER_RADIUS_DP = "studio_kb_corner_radius_dp"
        private const val KEY_CUSTOM_KEY_FILL_HEX = "studio_custom_key_fill"
        private const val KEY_CUSTOM_ACTION_KEY_HEX = "studio_custom_action_key"
        private const val KEY_CUSTOM_KEY_TEXT_HEX = "studio_custom_key_text"
        private const val KEY_CUSTOM_GLIDE_TRAIL_HEX = "studio_custom_glide_trail"
        private const val KEY_EMOJI_SIZE_SCALE = "studio_emoji_size_scale"

        // Deep UX Settings & Production IME keys
        private const val KEY_RECOMPOSE_ON_CURSOR = "ime_recompose_on_cursor"
        private const val KEY_AUTOCORRECT_LEVEL = "ime_autocorrect_level"
        private const val KEY_AUTOCORRECT_MIGRATED_V2 = "ime_autocorrect_migrated_v2"
        private const val KEY_POST_CORRECTION = "ime_post_correction"
        private const val KEY_SPLIT_MISSING_SPACE = "ime_split_missing_space"
        private const val KEY_KEY_ROLLOVER = "ime_key_rollover"
        private const val KEY_EDGE_PALM_REJECTION_DP = "ime_edge_palm_rejection_dp"
        private const val KEY_CHORDING_ENABLED = "ime_chording_enabled"
        private const val KEY_PROGRESSIVE_BS = "ime_progressive_backspace"
        private const val KEY_SPACEBAR_SENSITIVITY = "ime_spacebar_sensitivity"
        private const val KEY_VIBRATION_DURATION_MS = "ime_vibration_duration_ms"
        private const val KEY_AUTO_FLOAT_LANDSCAPE = "ime_auto_float_landscape"
        private const val KEY_SPLIT_GAP_DP = "ime_split_gap_dp"
        private const val KEY_SIDE_MARGIN_DP = "ime_side_margin_dp"
        private const val KEY_CLIPBOARD_TTL_MINUTES = "ime_clipboard_ttl_minutes"
        private const val KEY_RECENT_SCREENSHOTS = "ime_recent_screenshots"
        private const val KEY_SCREENSHOTS_TREE_URI = "ime_screenshots_tree_uri"
        private const val KEY_PER_APP_PROGRAMMER_ROW = "ime_per_app_programmer_row"
        private const val KEY_MORSE_CHAR_TIMEOUT = "ime_morse_char_timeout"
        private const val KEY_MORSE_WORD_TIMEOUT = "ime_morse_word_timeout"
        private const val KEY_MORSE_REPEAT_RATE = "ime_morse_repeat_rate"
        private const val KEY_STYLUS_GESTURE = "ime_stylus_gesture"
        private const val KEY_SMART_VOICE_RAMBLER = "ime_smart_voice_rambler"
        private const val KEY_OPENROUTER_CLOUD_SYNC = "ime_openrouter_cloud_sync"
        private const val KEY_NEXT_WORD_PRED = "ime_next_word_prediction"
        private const val KEY_AUTO_INCOGNITO_PRIVATE = "ime_auto_incognito_private"

        // Pro Studio, Typography, Low-End Tier & Minimal-Delta keys
        private const val KEY_CUSTOM_FONT_PATH = "studio_custom_font_path"
        private const val KEY_SYNC_FONT_APP = "studio_sync_font_app"
        private const val KEY_USE_COMPOSING_UNDERLINE = "ime_use_composing_underline"
        private const val KEY_PERFORMANCE_TIER = "perf_hardware_tier"
        private const val KEY_SHADOW_ELEVATION_DP = "studio_key_shadow_dp"
        private const val KEY_VERTICAL_GAP_DP = "studio_key_vgap_dp"
        private const val KEY_ACTION_CORNER_RADIUS_DP = "studio_action_radius_dp"
        private const val KEY_SECONDARY_HINT_SCALE = "studio_hint_scale"
        private const val KEY_SECONDARY_HINT_ALPHA = "studio_hint_alpha"
        private const val KEY_LETTER_SPACING_SP = "studio_letter_spacing_sp"
        private const val KEY_GRADIENT_ENABLED = "studio_gradient_enabled"
        private const val KEY_GRADIENT_START_HEX = "studio_gradient_start_hex"
        private const val KEY_GRADIENT_END_HEX = "studio_gradient_end_hex"
        private const val KEY_GRADIENT_ANGLE_DEG = "studio_gradient_angle_deg"
        private const val KEY_WALLPAPER_OFFSET_X = "studio_wallpaper_offset_x"
        private const val KEY_WALLPAPER_SATURATION = "studio_wallpaper_saturation"
        private const val KEY_WALLPAPER_TINT_ALPHA = "studio_wallpaper_tint_alpha"
        private const val KEY_WALLPAPER_TOP_FADE = "studio_wallpaper_top_fade"
        private const val KEY_CUSTOM_KEY_BORDER_HEX = "studio_custom_key_border"
        private const val KEY_CUSTOM_KEY_BORDER_WIDTH_DP = "studio_custom_key_border_width_dp"
        private const val KEY_CUSTOM_TOOLBAR_HEX = "studio_custom_toolbar_hex"
        private const val KEY_CUSTOM_SECONDARY_TEXT_HEX = "studio_custom_secondary_text"
        private const val KEY_PRESS_FX_STYLE = "studio_key_press_fx"
        private const val KEY_TOP_STRIP_STYLE = "studio_top_strip_style"
        private const val KEY_GLIDE_THICKNESS_DP = "studio_glide_thickness_dp"
        private const val KEY_GLIDE_RAINBOW = "studio_glide_rainbow"
        private const val KEY_ACTIVE_COMMUNITY_THEME_ID = "community_active_theme_id"
        private const val KEY_CUSTOM_FONT_DISPLAY_NAME = "studio_custom_font_display_name"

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
    CLIPBOARD("Clipboard"),
    TRANSLATE("Dịch nhanh"),
    AI_ASSIST("Trợ lý AI"),
    TEXT_EDIT("Con trỏ"),
    OCR_SCAN("Quét OCR"),
    ASL_SIGN("Ký hiệu tay"),
    UNDO("Hoàn tác"),
    REDO("Làm lại"),
    ONE_HANDED("Một tay"),
    FLOATING("Nổi (Floating)"),
    SPLIT("Tách đôi"),
    RESIZE("Cỡ phím"),
    NUMPAD("Bàn phím số"),
    HANDWRITING("Viết tay"),
    QUICK_SHORTCUTS("Gõ tắt"),
    INCOGNITO("Ẩn danh"),
    SETTINGS("Cài đặt")
}

enum class KeyboardVisualStyle(val label: String, val subtitle: String) {
    LIQUID_GLASS("Liquid Glass", "Hiệu ứng kính mờ nhiều lớp & viền phản quang sắc nét"),
    GBOARD_MATERIAL("Material You", "Tối giản chuẩn Gboard, mượt nhẹ tối đa"),
    OLED_DARK("AMOLED Đen Tuyền", "Nền đen tuyệt đối tiết kiệm pin màn hình AMOLED"),
    HIGH_CONTRAST("Tương phản cao", "Chữ sắc nét cực rõ chuẩn trợ năng"),
    CUSTOM_WALLPAPER("Ảnh nền cá nhân", "Dùng ảnh từ thư viện hoặc bộ ảnh mẫu kèm lớp phủ kính")
}

enum class LatinKeyboardLayout(val label: String, val subtitle: String) {
    QWERTY("QWERTY", "Chuẩn quốc tế phổ biến nhất"),
    QWERTZ("QWERTZ", "Chuẩn Trung Âu"),
    AZERTY("AZERTY", "Chuẩn Pháp"),
    PC("PC (Hàng số trên)", "Kiểu bàn phím máy tính đầy đủ"),
    DVORAK("Dvorak", "Tối ưu giảm mỏi ngón tay khi gõ dài"),
    COLEMAK("Colemak", "Hiện đại, giữ phím tắt Z/X/C/V"),
    MORSE("Mã Morse", "Trợ năng 2 nút Chấm (•) và Gạch (—)")
}

enum class KeyShapeStyle(val label: String) {
    SQUIRCLE("Squircle chuẩn"),
    ROUNDED("Bo tròn M3"),
    PILL("Viên thuốc"),
    FLAT("Phẳng tối giản"),
    CIRCLE("Tròn nổi");

    companion object {
        fun fromRaw(raw: String?): KeyShapeStyle =
            entries.firstOrNull { it.name == raw } ?: SQUIRCLE
    }
}

enum class KeyMaterialStyle(val label: String) {
    LIQUID_GLASS("Liquid Glass"),
    FROSTED_CRYSTAL("Pha lê mờ"),
    SOFT_3D("Phím nổi 3D"),
    BORDERLESS("Không viền"),
    LUMINOUS_OUTLINE("Viền phát sáng");

    companion object {
        fun fromRaw(raw: String?): KeyMaterialStyle =
            entries.firstOrNull { it.name == raw } ?: LIQUID_GLASS
    }
}

enum class FontCategory(val label: String) {
    SANS("Chuẩn Gboard"),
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
    // Chuẩn Gboard & Hiện đại (Sans)
    BE_VIETNAM("Be Vietnam Pro", "Tiếng Việt sắc nét, cân đối", FontCategory.SANS),
    ROBOTO("Roboto", "Chuẩn Gboard quen thuộc", FontCategory.SANS),
    INTER("Inter", "Tối giản, rõ từng dấu thanh", FontCategory.SANS),
    PLUS_JAKARTA("Plus Jakarta Sans", "Hiện đại, thanh lịch", FontCategory.SANS),
    NOTO_SANS("Noto Sans", "Chuẩn đa ngôn ngữ Google", FontCategory.SANS),
    OPEN_SANS("Open Sans", "Mở nét thoáng, dễ đọc", FontCategory.SANS),
    SOURCE_SANS_3("Source Sans 3", "Sạch gọn, chuyên nghiệp", FontCategory.SANS),
    IBM_PLEX_SANS("IBM Plex Sans", "Sắc sảo, hiện đại", FontCategory.SANS),

    // Bo tròn & Thân thiện (Rounded)
    NUNITO("Nunito", "Bo tròn mềm mại, dịu mắt", FontCategory.ROUNDED),
    QUICKSAND("Quicksand", "Thanh thoát, trẻ trung", FontCategory.ROUNDED),
    OUTFIT("Outfit", "Tròn hiện đại, tinh tế", FontCategory.ROUNDED),
    LEXEND("Lexend", "Dễ đọc, giảm mỏi mắt", FontCategory.ROUNDED),
    BALOO_2("Baloo 2", "Vui tươi, bầu bĩnh đáng yêu", FontCategory.ROUNDED),
    FREDOKA("Fredoka", "Bo tròn nổi bật, năng động", FontCategory.ROUNDED),

    // Cá tính & Hình học (Geometric)
    MANROPE("Manrope", "Hình học gọn gàng, sang trọng", FontCategory.GEOMETRIC),
    MONTSERRAT("Montserrat", "Cân đối, nổi bật ấn tượng", FontCategory.GEOMETRIC),
    SPACE_GROTESK("Space Grotesk", "Phong cách công nghệ sắc nét", FontCategory.GEOMETRIC),
    JOSEFIN_SANS("Josefin Sans", "Thanh mảnh, nghệ thuật", FontCategory.GEOMETRIC),
    COMFORTAA("Comfortaa", "Đường cong hiện đại độc đáo", FontCategory.GEOMETRIC),

    // Cổ điển & Trang nhã (Serif)
    PLAYFAIR("Playfair Display", "Có chân cổ điển, sang trọng", FontCategory.SERIF),
    MERRIWEATHER("Merriweather", "Báo chí dễ đọc, trang nhã", FontCategory.SERIF),
    LORA("Lora", "Văn chương mềm mại, tinh tế", FontCategory.SERIF),

    // Lập trình (Mono)
    JETBRAINS_MONO("JetBrains Mono", "Lập trình chuẩn xác, đều nét", FontCategory.MONO),
    FIRA_CODE("Fira Code", "Đơn cách hiện đại cho dev", FontCategory.MONO),

    // Font tải lên từ máy (.ttf / .otf)
    CUSTOM_UPLOADED("Font tùy chỉnh", "Tệp .ttf / .otf tải lên từ máy", FontCategory.CUSTOM);

    companion object {
        fun fromRaw(raw: String?): KeyFontStyle = when (raw) {
            "SANS", "BE_VIETNAM" -> BE_VIETNAM
            "ROUNDED", "OUTFIT" -> OUTFIT
            "SERIF", "PLAYFAIR" -> PLAYFAIR
            "MONO", "JETBRAINS_MONO" -> JETBRAINS_MONO
            else -> entries.firstOrNull { it.name == raw } ?: BE_VIETNAM
        }
    }
}

enum class PerformanceTier(val label: String, val subtitle: String) {
    AUTO("Tự động", "Tự nhận diện theo RAM, CPU & phiên bản Android"),
    LITE("Siêu nhẹ (Máy yếu)", "Tắt blur GPU, nén ảnh RGB_565, mượt 60 FPS"),
    BALANCED("Cân bằng", "Hiệu ứng gọn nhẹ, tiết kiệm RAM & pin"),
    ULTRA("Đầy đủ", "Hiển thị trọn vẹn Liquid Glass & bóng phím");

    companion object {
        fun fromRaw(raw: String?): PerformanceTier =
            entries.firstOrNull { it.name == raw } ?: AUTO
    }
}

enum class KeyPressFxStyle(val label: String) {
    GLASS_GLOW("Tỏa sáng kính"),
    SCALE("Lún nhẹ"),
    RIPPLE("Sóng gợn"),
    NEON_RIM("Viền sáng Neon"),
    MINIMAL("Tối giản");

    companion object {
        fun fromRaw(raw: String?): KeyPressFxStyle =
            entries.firstOrNull { it.name == raw } ?: GLASS_GLOW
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
    MECHANICAL("Cơ học mềm"),
    WOOD("Gõ mộc"),
    BUBBLE("Giọt nước")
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
    val openRouterApiKey: String = "",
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
    val splitGapDp: Int = 44,
    val sideMarginDp: Int = 2,
    val clipboardTtlMinutes: Int = 60,
    val recentScreenshotsInClipboard: Boolean = false,
    val screenshotsTreeUri: String = "",
    val perAppProgrammerRowEnabled: Boolean = true,
    val morseCharTimeoutMs: Int = 650,
    val morseWordTimeoutMs: Int = 1400,
    val morseRepeatRateMs: Int = 180,
    val stylusGestureEnabled: Boolean = true,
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
    val keyPressFxStyle: String = KeyPressFxStyle.GLASS_GLOW.name,
    val topStripStyle: String = TopStripStyle.CLEAN.name,
    val glideTrailThicknessDp: Float = 4.5f,
    val glideTrailRainbow: Boolean = false,
    val activeCommunityThemeId: String = "",
    val customFontDisplayName: String = ""
)
