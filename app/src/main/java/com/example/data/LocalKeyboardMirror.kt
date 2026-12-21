package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight local mirror of non-sensitive keyboard settings & shortcuts so the Android
 * InputMethodService boots instantaneously and works completely offline without waiting for network.
 * Strictly NEVER stores typed keystrokes or sensitive field inputs.
 */
class LocalKeyboardMirror(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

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
            keyCornerRadiusDp = prefs.getFloat(KEY_CORNER_RADIUS, 14.0f).toDouble(),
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
        emojis.take(24).forEach { arr.put(it) }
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

    // --- Local-Only Clipboard History (Pinned kept, unpinned auto-expire after 1 hour) ---

    fun loadClipboardItems(nowMillis: Long = System.currentTimeMillis()): List<ClipboardItem> {
        val raw = prefs.getString(KEY_CLIPBOARD_JSON, null) ?: return emptyList()
        val parsed = try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val text = obj.optString("text")
                    if (text.isNotBlank()) {
                        add(
                            ClipboardItem(
                                id = obj.optString("id"),
                                text = text,
                                createdAtMillis = obj.optLong("createdAtMillis", nowMillis),
                                isPinned = obj.optBoolean("isPinned", false)
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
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
        items.take(40).forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("text", item.text)
                    put("createdAtMillis", item.createdAtMillis)
                    put("isPinned", item.isPinned)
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
        val existing = loadClipboardItems(nowMillis)
        val existingMatch = existing.firstOrNull { it.text == clean }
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
                    id = "clip_${nowMillis}_${clean.hashCode()}",
                    text = clean.take(500),
                    createdAtMillis = nowMillis,
                    isPinned = pinned
                )
            ) + existing
        }
        val sorted = updated.sortedWith(
            compareByDescending<ClipboardItem> { it.isPinned }
                .thenByDescending { it.createdAtMillis }
        ).take(40)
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

    fun deleteClipboardItem(id: String): List<ClipboardItem> {
        val updated = loadClipboardItems().filterNot { it.id == id }
        saveClipboardItems(updated)
        return updated
    }

    fun clearUnpinnedClipboardItems(): List<ClipboardItem> {
        val kept = loadClipboardItems().filter { it.isPinned }
        saveClipboardItems(kept)
        return kept
    }

    // --- Local Gboard Feature Preferences ---

    fun loadGboardFeaturePrefs(): GboardFeaturePrefs {
        return GboardFeaturePrefs(
            glideTypingEnabled = prefs.getBoolean(KEY_GLIDE_TYPING, true),
            voiceButtonEnabled = prefs.getBoolean(KEY_VOICE_BUTTON, true),
            clipboardHistoryEnabled = prefs.getBoolean(KEY_CLIPBOARD_ENABLED, true),
            floatingKeyboardMode = prefs.getBoolean(KEY_FLOATING_MODE, false)
        )
    }

    fun saveGboardFeaturePrefs(featurePrefs: GboardFeaturePrefs) {
        prefs.edit()
            .putBoolean(KEY_GLIDE_TYPING, featurePrefs.glideTypingEnabled)
            .putBoolean(KEY_VOICE_BUTTON, featurePrefs.voiceButtonEnabled)
            .putBoolean(KEY_CLIPBOARD_ENABLED, featurePrefs.clipboardHistoryEnabled)
            .putBoolean(KEY_FLOATING_MODE, featurePrefs.floatingKeyboardMode)
            .apply()
    }

    fun clearLocalCache() {
        prefs.edit()
            .remove(KEY_RECENT_EMOJIS)
            .remove(KEY_SHORTCUTS_JSON)
            .remove(KEY_CLIPBOARD_JSON)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "luminakey_local_mirror"
        private const val CLIPBOARD_TTL_MS = 60L * 60L * 1000L // 1 hour auto-clear for unpinned items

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
        private const val KEY_GLIDE_TYPING = "gboard_glide_typing"
        private const val KEY_VOICE_BUTTON = "gboard_voice_button"
        private const val KEY_CLIPBOARD_ENABLED = "gboard_clipboard_enabled"
        private const val KEY_FLOATING_MODE = "gboard_floating_mode"

        val DEFAULT_RECENT_EMOJIS = listOf(
            "😊", "❤️", "👍", "😂", "🙏", "✨", "🎉", "🔥", "😍", "🥰", "👏", "💯"
        )
    }
}

data class ClipboardItem(
    val id: String,
    val text: String,
    val createdAtMillis: Long,
    val isPinned: Boolean = false
)

data class GboardFeaturePrefs(
    val glideTypingEnabled: Boolean = true,
    val voiceButtonEnabled: Boolean = true,
    val clipboardHistoryEnabled: Boolean = true,
    val floatingKeyboardMode: Boolean = false
)
