package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.os.UserManager
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Direct-Boot-aware local mirror of keyboard settings, deep Theme Studio optics,
 * UX-first settings, smart clipboard + TTL + recent screenshots, personal dictionary
 * with time-decay + negative feedback, 2D spatial offsets, Emoji Kitchen favorites,
 * and JSON backup/restore.
 */
class LocalKeyboardMirror(context: Context) : OfflineEditsStore {

    private val appContext = context.applicationContext
    private val storageContext: Context = appContext.createDeviceProtectedStorageContext().also { dpCtx ->
        // One-time migration from credential-encrypted storage ONLY when user is unlocked (prevents Direct Boot crash!)
        runCatching {
            val unlocked = (appContext.getSystemService(UserManager::class.java))?.isUserUnlocked ?: true
            if (unlocked) {
                val dpPrefs = dpCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                if (!dpPrefs.getBoolean(KEY_DIRECT_BOOT_MIGRATED, false)) {
                    dpCtx.moveSharedPreferencesFrom(appContext, PREFS_NAME)
                    dpCtx.moveSharedPreferencesFrom(appContext, SENSITIVE_PREFS_NAME)
                    dpPrefs.edit { putBoolean(KEY_DIRECT_BOOT_MIGRATED, true) }
                }
            }
        }
    }

    private val prefs = OwnWritesPreferences(storageContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE))
    private val sensitivePrefs = OwnWritesPreferences(
        storageContext.getSharedPreferences(SENSITIVE_PREFS_NAME, Context.MODE_PRIVATE)
    )

    init {
        migrateSensitiveKeysIfNeeded()
    }

    /** Moves legacy sensitive keys out of the backed-up prefs file into the backup-excluded file. */
    private fun migrateSensitiveKeysIfNeeded() {
        val hasLegacySensitive = SENSITIVE_KEYS.any { prefs.contains(it) }
        if (!hasLegacySensitive) return
        val allLegacy = prefs.all
        val dst = sensitivePrefs.edit()
        val src = prefs.edit()
        var copiedAny = false
        for (key in SENSITIVE_KEYS) {
            if (!prefs.contains(key)) continue
            if (!sensitivePrefs.contains(key)) {
                when (val value = allLegacy[key]) {
                    is String -> {
                        dst.putString(key, value)
                        copiedAny = true
                    }
                    is Long -> {
                        dst.putLong(key, value)
                        copiedAny = true
                    }
                    is Set<*> -> {
                        val strSet = value.filterIsInstance<String>().toSet()
                        dst.putStringSet(key, strSet)
                        copiedAny = true
                    }
                }
            }
            src.remove(key)
        }
        if (copiedAny) {
            dst.apply()
        }
        src.apply()
    }

    /** Tăng sau mỗi lần chính đối tượng này ghi. */
    val writeCount: Int get() = prefs.writeCount + sensitivePrefs.writeCount

    /** Kho phải đọc lại khi [key] đổi; rỗng nếu do chính đối tượng này ghi hoặc bàn phím không dùng. */
    fun storesToReload(key: String?): Set<KeyboardStore> = when (key) {
        null -> KeyboardStore.entries.toSet()
        in SETTINGS_KEYS -> setOf(KeyboardStore.SETTINGS)
        KEY_SHORTCUTS_JSON -> setOf(KeyboardStore.SHORTCUTS)
        KEY_RECENT_EMOJIS -> setOf(KeyboardStore.RECENT_EMOJIS)
        KEY_EMOJI_KITCHEN_FAVS -> setOf(KeyboardStore.KITCHEN_FAVORITES)
        KEY_CLIPBOARD_JSON -> setOf(KeyboardStore.CLIPBOARD)
        KEY_CLIPBOARD_TTL_MINUTES -> setOf(KeyboardStore.CLIPBOARD, KeyboardStore.FEATURES)
        KEY_LEARNED_WORDS -> setOf(KeyboardStore.LEARNED_WORDS)
        KEY_KEEP_RAW_WORDS -> setOf(KeyboardStore.KEEP_RAW_WORDS)
        KEY_PERSONAL_BIGRAMS -> setOf(KeyboardStore.BIGRAMS)
        KEY_BLOCKED_SUGGESTIONS -> setOf(KeyboardStore.BLOCKED)
        KEY_CUSTOM_STICKERS -> setOf(KeyboardStore.STICKERS)
        KEY_CUSTOM_GIFS -> setOf(KeyboardStore.GIFS)
        KEY_SAVED_LOOKS -> setOf(KeyboardStore.LOOKS)
        in UNUSED_BY_KEYBOARD -> emptySet()
        else -> setOf(KeyboardStore.FEATURES)
    }.let { if (key != null && (prefs.isOwnValue(key) || sensitivePrefs.isOwnValue(key))) emptySet() else it }

    fun registerChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
        sensitivePrefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
        sensitivePrefs.unregisterOnSharedPreferenceChangeListener(listener)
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
            themeMode = prefs.getString(KEY_THEME_MODE, ThemeMode.PRESET.name)
                ?: ThemeMode.PRESET.name,
            selectedPresetId = prefs.getString(KEY_PRESET_ID, DEFAULT_THEME_ID)
                ?: DEFAULT_THEME_ID,
            customAccentHex = prefs.getString(KEY_ACCENT_HEX, "#0E7490") ?: "#0E7490",
            glassOpacity = prefs.getFloat(KEY_GLASS_OPACITY, 0.72f).toDouble(),
            keyCornerRadiusDp = prefs.getFloat(KEY_CORNER_RADIUS, 12.0f).toDouble(),
            keyboardHeightScale = prefs.getFloat(KEY_HEIGHT_SCALE, 1.0f).toDouble(),
            oneHandedMode = prefs.getString(KEY_ONE_HANDED, OneHandedMode.NONE.name)
                ?: OneHandedMode.NONE.name,
            showNumberRow = prefs.getBoolean(KEY_NUMBER_ROW, true),
            autoSpellCheck = prefs.getBoolean(KEY_AUTO_SPELL, true),
            hapticFeedback = prefs.getBoolean(KEY_HAPTIC, true),
            ecoBatteryMode = false,
            incognitoMode = prefs.getBoolean(KEY_INCOGNITO, false),
            offlinePrivacyMode = prefs.getBoolean(KEY_OFFLINE_PRIVACY, false)
        )
    }

    /** Phiên bản Điều khoản và Chính sách người dùng đã đồng ý trên thiết bị này (không phụ thuộc tài khoản Google). */
    fun getAcceptedLegalPolicyVersion(): String =
        prefs.getString(KEY_ACCEPTED_LEGAL_VERSION, "").orEmpty()

    fun hasAcceptedLegalPolicy(requiredVersion: String = LegalPolicyRepository.CURRENT_LEGAL_POLICY_VERSION): Boolean =
        getAcceptedLegalPolicyVersion() == requiredVersion

    fun acceptLegalPolicy(version: String = LegalPolicyRepository.CURRENT_LEGAL_POLICY_VERSION) {
        prefs.edit().putString(KEY_ACCEPTED_LEGAL_VERSION, version).apply()
    }

    /** Đã sửa khi chưa đăng nhập: lần đăng nhập sau phải đẩy lên trước khi nghe máy chủ. */
    override var hasOfflineEdits: Boolean
        get() = prefs.getBoolean(KEY_OFFLINE_EDITS, false)
        set(value) = prefs.edit().putBoolean(KEY_OFFLINE_EDITS, value).apply()

    override var offlineEditIds: Set<String>
        get() = prefs.getStringSet(KEY_OFFLINE_EDIT_IDS, null)?.toSet().orEmpty()
        set(value) = prefs.edit().putStringSet(KEY_OFFLINE_EDIT_IDS, value).apply()

    fun markOfflineEdits(ids: Set<String>) {
        if (ids.isEmpty()) return
        // Đang có cờ cũ không kèm danh sách nghĩa là cài đặt cũng chưa đưa lên.
        val before = if (hasOfflineEdits && offlineEditIds.isEmpty()) setOf(OFFLINE_SETTINGS) else offlineEditIds
        offlineEditIds = before + ids
        hasOfflineEdits = true
    }

    private fun shortcutsMirrorFile(): File = File(storageContext.filesDir, SHORTCUTS_MIRROR_FILE)

    private fun parseShortcutsJson(raw: String): List<TextShortcut>? = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val trigger = obj.optString("trigger").trim()
                val expansion = obj.optString("expansion").trim()
                if (trigger.isNotEmpty() && expansion.isNotEmpty()) {
                    add(
                        TextShortcut(
                            id = obj.optString("id"),
                            trigger = trigger,
                            expansion = expansion,
                            category = obj.optString("category", ShortcutCategory.GENERAL.name),
                            enabled = obj.optBoolean("enabled", true)
                        )
                    )
                }
            }
        }
    }.getOrNull()

    private fun serializeShortcutsJson(shortcuts: List<TextShortcut>): String {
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
        return arr.toString()
    }

    private fun readShortcutsMirrorFile(): List<TextShortcut>? {
        val file = shortcutsMirrorFile()
        if (!file.exists()) return null
        return runCatching { parseShortcutsJson(file.readText()) }.getOrNull()
    }

    private fun writeShortcutsMirrorFileAtomic(json: String) {
        runCatching {
            val dst = shortcutsMirrorFile()
            dst.parentFile?.mkdirs()
            val tmp = File(dst.parentFile, "${dst.name}.${UUID.randomUUID()}.tmp")
            try {
                tmp.writeText(json)
                if (!tmp.renameTo(dst)) {
                    dst.writeText(json)
                }
            } finally {
                if (tmp.exists()) runCatching { tmp.delete() }
            }
        }
    }

    fun hasUnuploadedCustomShortcuts(): Boolean = hasUnuploadedLocalShortcuts(loadShortcuts())

    fun saveShortcuts(shortcuts: List<TextShortcut>) = synchronized(SHORTCUTS_LOCK) {
        saveShortcutsLocked(shortcuts)
    }

    private fun saveShortcutsLocked(shortcuts: List<TextShortcut>) {
        val json = serializeShortcutsJson(shortcuts)
        prefs.edit().putString(KEY_SHORTCUTS_JSON, json).commit()
        writeShortcutsMirrorFileAtomic(json)
    }

    override fun loadShortcuts(): List<TextShortcut> = synchronized(SHORTCUTS_LOCK) {
        val raw = prefs.getString(KEY_SHORTCUTS_JSON, null)
        val fromPrefs = if (raw.isNullOrBlank()) null else parseShortcutsJson(raw)
        if (fromPrefs != null) {
            if (fromPrefs.isEmpty()) {
                val mirrored = readShortcutsMirrorFile()
                if (!mirrored.isNullOrEmpty() && raw == null) {
                    saveShortcutsLocked(mirrored)
                    return@synchronized mirrored
                }
            }
            return@synchronized fromPrefs
        }
        val mirrored = readShortcutsMirrorFile()
        if (mirrored != null) {
            if (mirrored.isNotEmpty() || raw != null) {
                saveShortcutsLocked(mirrored)
                return@synchronized mirrored
            }
        }
        DefaultVietnameseShortcuts.seeds.mapIndexed { idx, (trigger, expansion, cat) ->
            TextShortcut(
                id = "local_$idx",
                trigger = trigger,
                expansion = expansion,
                category = cat.name,
                enabled = true
            )
        }
    }

    fun saveRecentEmojis(emojis: List<String>) {
        val cleaned = com.example.engine.EmojiCatalog.sanitizeRecentEmojis(
            emojis,
            com.example.engine.EmojiCatalog.MAX_RECENT_EMOJIS
        )
        val arr = JSONArray()
        cleaned.forEach { arr.put(it) }
        prefs.edit().putString(KEY_RECENT_EMOJIS, arr.toString()).apply()
    }

    fun loadRecentEmojis(): List<String> {
        val raw = prefs.getString(KEY_RECENT_EMOJIS, null)
            ?: return DEFAULT_RECENT_EMOJIS.take(com.example.engine.EmojiCatalog.MAX_RECENT_EMOJIS)
        return try {
            val arr = JSONArray(raw)
            val list = (0 until arr.length()).map { arr.getString(it) }
            val cleaned = com.example.engine.EmojiCatalog.sanitizeRecentEmojis(
                list,
                com.example.engine.EmojiCatalog.MAX_RECENT_EMOJIS
            )
            if (cleaned != list) {
                saveRecentEmojis(cleaned)
            }
            if (cleaned.isEmpty()) {
                DEFAULT_RECENT_EMOJIS.take(com.example.engine.EmojiCatalog.MAX_RECENT_EMOJIS)
            } else {
                cleaned
            }
        } catch (_: Exception) {
            DEFAULT_RECENT_EMOJIS.take(com.example.engine.EmojiCatalog.MAX_RECENT_EMOJIS)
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

    private fun clipboardMax(): Int = prefs.getInt(KeysPrefs.CLIPBOARD_MAX_KEY, KeysPrefs().clipboardMaxItems).coerceIn(20, 200)

    private fun resolveClipboardTtlMs(): Long {
        val mins = prefs.getInt(KEY_CLIPBOARD_TTL_MINUTES, 60)
        return if (mins <= 0) Long.MAX_VALUE else mins.toLong() * 60L * 1000L
    }

    /**
     * Enforces separate limits so pinned items (up to [MAX_PINNED_CLIPBOARD_ITEMS]) are NEVER
     * evicted by incoming copies, while recent unpinned items keep the full [clipboardMax] cap.
     * Any evicted unpinned image file that is not referenced by a remaining item is safely deleted.
     */
    private fun enforceClipboardLimits(items: List<ClipboardItem>): List<ClipboardItem> {
        val pinned = items.filter { it.isPinned }
            .sortedByDescending { it.createdAtMillis }
            .take(MAX_PINNED_CLIPBOARD_ITEMS)
        val recent = items.filterNot { it.isPinned }
            .sortedByDescending { it.createdAtMillis }
            .take(clipboardMax())
        val kept = pinned + recent
        val keptIds = kept.mapTo(HashSet(kept.size * 2)) { it.id }
        val keptImagePaths = kept.mapNotNullTo(HashSet()) { it.imagePath }
        items.forEach { item ->
            if (item.id !in keptIds && item.imagePath != null && item.imagePath !in keptImagePaths) {
                cleanupImageFile(item.imagePath)
            }
        }
        return kept
    }

    fun loadClipboardItems(nowMillis: Long = System.currentTimeMillis()): List<ClipboardItem> {
        val raw = sensitivePrefs.getString(KEY_CLIPBOARD_JSON, null) ?: return emptyList()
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
        val keptByTtl = parsed.filter { it.isPinned || ttlMs == Long.MAX_VALUE || (nowMillis - it.createdAtMillis) < ttlMs }
        val keptPaths = keptByTtl.mapNotNullTo(HashSet()) { it.imagePath }
        parsed.forEach { item ->
            if (!item.isPinned && ttlMs != Long.MAX_VALUE && (nowMillis - item.createdAtMillis) >= ttlMs) {
                if (item.imagePath != null && item.imagePath !in keptPaths) {
                    cleanupImageFile(item.imagePath)
                }
            }
        }
        val bounded = enforceClipboardLimits(keptByTtl)
        if (bounded.size != parsed.size) {
            saveClipboardItems(bounded)
        }
        return bounded
    }

    fun saveClipboardItems(items: List<ClipboardItem>) {
        val bounded = enforceClipboardLimits(items)
        val arr = JSONArray()
        bounded.forEach { item ->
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
        sensitivePrefs.edit().putString(KEY_CLIPBOARD_JSON, arr.toString()).apply()
    }

    fun addClipboardItem(
        text: String,
        pinned: Boolean = false,
        nowMillis: Long = System.currentTimeMillis()
    ): List<ClipboardItem> {
        val clean = text.trim()
        if (clean.isEmpty()) return loadClipboardItems(nowMillis)
        if (ClipboardSmartExtractor.isRawContentUriPollution(clean)) return loadClipboardItems(nowMillis)
        val trimmedText = safeTruncateUtf16(clean, MAX_CLIPBOARD_TEXT_LENGTH)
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
        val bounded = enforceClipboardLimits(updated)
        saveClipboardItems(bounded)
        return bounded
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
        val bounded = enforceClipboardLimits(updated)
        saveClipboardItems(bounded)
        return bounded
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

    fun updateClipboardItem(id: String, newText: String, nowMillis: Long = System.currentTimeMillis()): List<ClipboardItem> {
        val clean = safeTruncateUtf16(newText.trim(), MAX_CLIPBOARD_TEXT_LENGTH)
        if (clean.isEmpty()) return loadClipboardItems(nowMillis)
        val updated = loadClipboardItems(nowMillis).map { item ->
            if (item.id == id && !item.isImage) item.copy(text = clean) else item
        }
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
            if (path.contains("clipboard_images")) {
                ClipboardImageStore.deleteImageFile(path)
            }
        } catch (_: Exception) {
        }
    }

    // --- Dynamic User History LM (Time Decay + Negative Feedback) ---

    private fun learnedMirrorFile(): File = File(storageContext.filesDir, LEARNED_MIRROR_FILE)

    private fun readLearnedMirrorFile(): Map<String, Int> {
        val file = learnedMirrorFile()
        if (!file.exists()) return emptyMap()
        return runCatching {
            val obj = JSONObject(file.readText())
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, obj.optInt(k, 1).coerceAtLeast(1))
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun writeLearnedMirrorFileAtomic(words: Map<String, Int>) {
        runCatching {
            val obj = JSONObject()
            words.forEach { (k, v) -> obj.put(k, v.coerceAtLeast(1)) }
            val dst = learnedMirrorFile()
            dst.parentFile?.mkdirs()
            val tmp = File(dst.parentFile, "${dst.name}.${UUID.randomUUID()}.tmp")
            try {
                tmp.writeText(obj.toString())
                if (!tmp.renameTo(dst)) {
                    dst.writeText(obj.toString())
                }
            } finally {
                if (tmp.exists()) runCatching { tmp.delete() }
            }
        }
    }

    fun loadLearnedWords(): Map<String, Int> = synchronized(LEARNED_LOCK) {
        loadLearnedWordsLocked()
    }

    private fun loadLearnedWordsLocked(): Map<String, Int> {
        val raw = sensitivePrefs.getString(KEY_LEARNED_WORDS, null)
        val hasPrefsKey = raw != null
        val fromPrefs = if (raw.isNullOrBlank()) {
            emptyMap()
        } else {
            runCatching {
                val obj = JSONObject(raw)
                buildMap {
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        put(k, obj.optInt(k, 1).coerceAtLeast(1))
                    }
                }
            }.getOrDefault(emptyMap())
        }
        val fromMirror = readLearnedMirrorFile()
        if (fromMirror.isEmpty()) return fromPrefs
        if (!hasPrefsKey && fromPrefs.isEmpty()) {
            // Auto-recover from atomic JSON mirror if prefs were cleared during an app update
            saveLearnedWordsLocked(fromMirror)
            return fromMirror
        }
        if (fromPrefs.isEmpty() && raw.isNullOrBlank()) {
            saveLearnedWordsLocked(fromMirror)
            return fromMirror
        }
        return fromPrefs
    }

    fun loadLearnedWordTimestamps(): Map<String, Long> {
        val raw = sensitivePrefs.getString(KEY_LEARNED_TIMESTAMPS, null) ?: return emptyMap()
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

    fun recordLearnedWord(word: String, nowMillis: Long = System.currentTimeMillis()): Map<String, Int> = synchronized(LEARNED_LOCK) {
        val clean = word.trim()
        if (clean.length < 2 || clean.length > 36) return@synchronized loadLearnedWordsLocked()
        val current = loadLearnedWordsLocked().toMutableMap()
        current[clean] = (current[clean] ?: 0) + 1
        val capped = if (current.size > 2000) {
            current.entries.sortedByDescending { it.value }.take(1800).associate { it.toPair() }
        } else {
            current
        }
        removeDeletedLearnedWord(clean)
        markLearnedSyncDirty()
        saveLearnedWordsLocked(capped)
        val ts = loadLearnedWordTimestamps().toMutableMap()
        ts[clean] = nowMillis
        val tsObj = JSONObject().apply {
            capped.keys.forEach { k -> put(k, ts[k] ?: nowMillis) }
        }
        sensitivePrefs.edit().putString(KEY_LEARNED_TIMESTAMPS, tsObj.toString()).apply()
        capped
    }

    /**
     * Coalesced batch persistence for words and bigrams accumulated during active typing.
     * Serializes and writes to flash storage ONCE per batch instead of on every single word.
     */
    fun recordLearnedBatch(
        words: List<String>,
        bigrams: List<Pair<String, String>>,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<Map<String, Int>, Map<String, List<String>>?> {
        val updatedWords = synchronized(LEARNED_LOCK) {
            val validWords = words.asSequence()
                .map { it.trim() }
                .filter { it.length in 2..36 }
                .toList()
            if (validWords.isEmpty()) {
                loadLearnedWordsLocked()
            } else {
                val current = loadLearnedWordsLocked().toMutableMap()
                val deleted = loadDeletedLearnedWords().toMutableSet()
                var deletedChanged = false
                validWords.forEach { w ->
                    current[w] = (current[w] ?: 0) + 1
                    if (deleted.remove(w.lowercase())) deletedChanged = true
                }
                val capped = if (current.size > 2000) {
                    current.entries.sortedByDescending { it.value }.take(1800).associate { it.toPair() }
                } else {
                    current
                }
                if (deletedChanged) {
                    sensitivePrefs.edit().putStringSet(KEY_DELETED_LEARNED_WORDS, deleted).apply()
                }
                markLearnedSyncDirty()
                saveLearnedWordsLocked(capped)
                val ts = loadLearnedWordTimestamps().toMutableMap()
                validWords.forEach { ts[it] = nowMillis }
                val tsObj = JSONObject().apply {
                    capped.keys.forEach { k -> put(k, ts[k] ?: nowMillis) }
                }
                sensitivePrefs.edit().putString(KEY_LEARNED_TIMESTAMPS, tsObj.toString()).apply()
                capped
            }
        }
        val updatedBigrams = if (bigrams.isEmpty()) {
            null
        } else {
            val map = loadPersonalBigrams().toMutableMap()
            var changed = false
            bigrams.forEach { (prevRaw, nextRaw) ->
                val prev = prevRaw.trim().lowercase()
                val next = nextRaw.trim()
                if (prev.length in 2..24 && next.length in 2..28) {
                    val existing = map[prev].orEmpty().filterNot { it.equals(next, ignoreCase = true) }
                    map[prev] = (listOf(next) + existing).take(4)
                    changed = true
                }
            }
            if (changed) {
                val capped = if (map.size > 180) {
                    map.entries.toList().takeLast(150).associate { it.toPair() }
                } else {
                    map
                }
                savePersonalBigrams(capped)
                markLearnedSyncDirty()
                capped
            } else {
                null
            }
        }
        return updatedWords to updatedBigrams
    }

    /**
     * Idle maintenance: gently decays high-frequency weights (half-life ~14 days) while preserving
     * a floor of >= 1 so newly learned words (count = 1) are NEVER wiped out after updates or restarts!
     */
    fun applyHistoryTimeDecay(nowMillis: Long = System.currentTimeMillis()): Map<String, Int> = synchronized(LEARNED_LOCK) {
        val lastDecay = sensitivePrefs.getLong(KEY_LAST_DECAY_MS, 0L)
        if (nowMillis - lastDecay < 24L * 60L * 60L * 1000L) return@synchronized loadLearnedWordsLocked()
        val words = loadLearnedWordsLocked()
        if (words.isEmpty()) return@synchronized words
        val timestamps = loadLearnedWordTimestamps()
        val fourteenDaysMs = 14L * 24L * 60L * 60L * 1000L
        val decayed = buildMap {
            words.forEach { (w, count) ->
                val ageMs = (nowMillis - (timestamps[w] ?: nowMillis)).coerceAtLeast(0L)
                val factor = Math.pow(0.5, ageMs.toDouble() / fourteenDaysMs.toDouble())
                val nextScore = (count * factor).toInt().coerceAtLeast(1)
                put(w, nextScore)
            }
        }
        saveLearnedWordsLocked(decayed)
        sensitivePrefs.edit().putLong(KEY_LAST_DECAY_MS, nowMillis).apply()
        decayed
    }

    /** Từ người dùng chọn giữ nguyên, không bỏ dấu (chỉ lưu trên máy hoặc đồng bộ nếu bật). */
    fun loadKeepRawWords(): Set<String> = sensitivePrefs.getStringSet(KEY_KEEP_RAW_WORDS, emptySet()).orEmpty().toSet()

    fun addKeepRawWord(word: String): Set<String> {
        val clean = word.trim().lowercase()
        if (clean.isEmpty()) return loadKeepRawWords()
        removeDeletedLearnedWord(clean)
        markLearnedSyncDirty()
        return saveKeepRawWords(loadKeepRawWords() + clean)
    }

    fun removeKeepRawWord(word: String): Set<String> {
        val clean = word.trim().lowercase()
        if (clean.isNotEmpty()) addDeletedLearnedWord(clean)
        markLearnedSyncDirty()
        return saveKeepRawWords(loadKeepRawWords() - clean)
    }

    fun saveKeepRawWords(words: Set<String>): Set<String> {
        val cleaned = words.asSequence().map { it.trim().lowercase() }.filter { it.isNotEmpty() }.take(500).toSet()
        sensitivePrefs.edit().putStringSet(KEY_KEEP_RAW_WORDS, cleaned).apply()
        return cleaned
    }

    fun loadDeletedLearnedWords(): Set<String> =
        sensitivePrefs.getStringSet(KEY_DELETED_LEARNED_WORDS, emptySet()).orEmpty().toSet()

    fun saveDeletedLearnedWords(words: Set<String>) {
        val cleaned = words.asSequence().map { it.trim().lowercase() }.filter { it.isNotEmpty() }.take(200).toSet()
        sensitivePrefs.edit().putStringSet(KEY_DELETED_LEARNED_WORDS, cleaned).apply()
    }

    private fun addDeletedLearnedWord(word: String) {
        val clean = word.trim().lowercase()
        if (clean.isEmpty()) return
        val next = (loadDeletedLearnedWords() + clean).toList().takeLast(200).toSet()
        sensitivePrefs.edit().putStringSet(KEY_DELETED_LEARNED_WORDS, next).apply()
    }

    private fun removeDeletedLearnedWord(word: String) {
        val clean = word.trim().lowercase()
        if (clean.isEmpty()) return
        val cur = loadDeletedLearnedWords()
        if (clean in cur) {
            sensitivePrefs.edit().putStringSet(KEY_DELETED_LEARNED_WORDS, cur - clean).apply()
        }
    }

    var isLearnedSyncDirty: Boolean
        get() = sensitivePrefs.getBoolean(KEY_LEARNED_SYNC_DIRTY, false)
        set(value) = sensitivePrefs.edit().putBoolean(KEY_LEARNED_SYNC_DIRTY, value).apply()

    fun markLearnedSyncDirty() {
        isLearnedSyncDirty = true
    }

    fun removeLearnedWord(word: String): Map<String, Int> = synchronized(LEARNED_LOCK) {
        val current = loadLearnedWordsLocked().toMutableMap()
        current.remove(word)
        addDeletedLearnedWord(word)
        markLearnedSyncDirty()
        saveLearnedWordsLocked(current)
        current
    }

    fun saveLearnedWords(words: Map<String, Int>) {
        synchronized(LEARNED_LOCK) {
            saveLearnedWordsLocked(words)
        }
    }

    private fun saveLearnedWordsLocked(words: Map<String, Int>) {
        val obj = JSONObject()
        words.forEach { (k, v) -> obj.put(k, v.coerceAtLeast(1)) }
        sensitivePrefs.edit().putString(KEY_LEARNED_WORDS, obj.toString()).commit()
        writeLearnedMirrorFileAtomic(words)
    }

    fun loadPersonalBigrams(): Map<String, List<String>> {
        val raw = sensitivePrefs.getString(KEY_PERSONAL_BIGRAMS, null) ?: return emptyMap()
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
        savePersonalBigrams(capped)
        markLearnedSyncDirty()
        return capped
    }

    fun savePersonalBigrams(bigrams: Map<String, List<String>>) {
        val capped = if (bigrams.size > 180) {
            bigrams.entries.toList().takeLast(180).associate { it.toPair() }
        } else {
            bigrams
        }
        val obj = JSONObject()
        capped.forEach { (k, list) ->
            val arr = JSONArray()
            list.take(4).forEach { arr.put(it) }
            obj.put(k, arr)
        }
        sensitivePrefs.edit().putString(KEY_PERSONAL_BIGRAMS, obj.toString()).apply()
    }

    fun loadBlockedSuggestions(): Set<String> {
        val raw = sensitivePrefs.getString(KEY_BLOCKED_SUGGESTIONS, null) ?: return emptySet()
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
        saveBlockedSuggestions(updated)
        removeLearnedWord(clean)
        return updated
    }

    fun saveBlockedSuggestions(words: Set<String>) {
        val arr = JSONArray()
        words.asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(500)
            .forEach { arr.put(it) }
        sensitivePrefs.edit().putString(KEY_BLOCKED_SUGGESTIONS, arr.toString()).apply()
    }

    fun recordNegativeFeedback(word: String): Boolean {
        val clean = word.trim().lowercase()
        if (clean.isEmpty()) return false
        val raw = sensitivePrefs.getString(KEY_NEGATIVE_FEEDBACK, null)
        val obj = runCatching { if (raw != null) JSONObject(raw) else JSONObject() }.getOrDefault(JSONObject())
        val count = obj.optInt(clean, 0) + 1
        obj.put(clean, count)
        sensitivePrefs.edit().putString(KEY_NEGATIVE_FEEDBACK, obj.toString()).apply()
        if (count >= 3) {
            blockSuggestion(clean)
            return true
        }
        return false
    }

    // --- Personalized 2D Gaussian Spatial Key Offsets (Local-Only) ---

    fun loadSpatialOffsets(): Map<Char, Pair<Float, Float>> {
        val raw = sensitivePrefs.getString(KEY_SPATIAL_OFFSETS, null) ?: return emptyMap()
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
        sensitivePrefs.edit().putString(KEY_SPATIAL_OFFSETS, obj.toString()).apply()
    }

    fun clearAllLearnedData() = synchronized(LEARNED_LOCK) {
        val previousWords = loadLearnedWordsLocked().keys.map { it.lowercase() }
        val previousKeepRaw = loadKeepRawWords().map { it.lowercase() }
        val tombstones = (loadDeletedLearnedWords() + previousWords + previousKeepRaw).toList().takeLast(200).toSet()
        sensitivePrefs.edit()
            .remove(KEY_LEARNED_WORDS)
            .remove(KEY_KEEP_RAW_WORDS)
            .remove(KEY_LEARNED_TIMESTAMPS)
            .remove(KEY_LAST_DECAY_MS)
            .remove(KEY_PERSONAL_BIGRAMS)
            .remove(KEY_BLOCKED_SUGGESTIONS)
            .remove(KEY_NEGATIVE_FEEDBACK)
            .remove(KEY_SPATIAL_OFFSETS)
            .putStringSet(KEY_DELETED_LEARNED_WORDS, tombstones)
            .putBoolean(KEY_LEARNED_SYNC_DIRTY, true)
            .commit()
        runCatching { learnedMirrorFile().delete() }
    }

    // --- Local-First JSON Backup & Restore (Settings + Theme Studio + Shortcuts + Learned Words) ---

    data class BackupSummary(
        val looksCount: Int,
        val shortcutsCount: Int,
        val learnedWordsCount: Int,
        val keepRawWordsCount: Int,
        val blockedCount: Int
    )

    fun backupSummary(): BackupSummary = BackupSummary(
        looksCount = loadSavedLooks().size,
        shortcutsCount = loadShortcuts().size,
        learnedWordsCount = loadLearnedWords().size,
        keepRawWordsCount = loadKeepRawWords().size,
        blockedCount = loadBlockedSuggestions().size
    )

    fun loadIgnoredUpdateVersion(): String = prefs.getString(KEY_IGNORED_UPDATE_VERSION, "").orEmpty()

    fun saveIgnoredUpdateVersion(version: String) {
        prefs.edit().putString(KEY_IGNORED_UPDATE_VERSION, version.trim().take(48)).apply()
    }

    fun loadDismissedAnnouncementId(): String = prefs.getString(KEY_DISMISSED_ANNOUNCEMENT_ID, "").orEmpty()

    fun saveDismissedAnnouncementId(id: String) {
        prefs.edit().putString(KEY_DISMISSED_ANNOUNCEMENT_ID, id.trim().take(64)).apply()
    }

    fun exportBackupJson(): String {
        val s = loadSettings()
        val f = loadGboardFeaturePrefs()
        return JSONObject().apply {
            put("version", 4)
            put("prefs", PrefsJson.toJson(f))
            put("looks", SavedLooks.toJson(loadSavedLooks(), withPaths = false))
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
                put("incognitoMode", s.incognitoMode)
                put("offlinePrivacyMode", s.offlinePrivacyMode)
            })
            put("learnedWords", JSONObject().apply {
                loadLearnedWords().forEach { (k, v) -> put(k, v) }
            })
            put("keepRawWords", JSONArray().apply {
                loadKeepRawWords().sorted().forEach { put(it) }
            })
            put("blockedSuggestions", JSONArray().apply {
                loadBlockedSuggestions().sorted().forEach { put(it) }
            })
            put("personalBigrams", JSONObject().apply {
                loadPersonalBigrams().forEach { (prev, nextList) ->
                    put(prev, JSONArray().apply { nextList.forEach { put(it) } })
                }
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
            require(json.length <= MAX_BACKUP_CHARS)
            val root = JSONObject(json)
            require(root.has("settings") || root.has("prefs"))
            // Đọc hết rồi mới ghi: tệp hỏng ở giữa thì không cài đặt nào bị đổi.
            val newSettings = root.optJSONObject("settings")?.let { s ->
                loadSettings().let { cur ->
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
                        hapticFeedback = s.optBoolean("hapticFeedback", cur.hapticFeedback),
                        incognitoMode = s.optBoolean("incognitoMode", cur.incognitoMode),
                        offlinePrivacyMode = s.optBoolean("offlinePrivacyMode", cur.offlinePrivacyMode)
                    )
                }
            }
            var curF = loadGboardFeaturePrefs()
            root.optJSONObject("themeStudio")?.let { t ->
                curF = curF.copy(
                    visualStyle = t.optString("visualStyle", curF.visualStyle),
                    glassBlurDp = t.optDouble("glassBlurDp", curF.glassBlurDp.toDouble()).toFloat().coerceIn(0f, 24f),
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
                    customKeyFillHex = t.optString("customKeyFillHex", curF.customKeyFillHex),
                    customKeyTextHex = t.optString("customKeyTextHex", curF.customKeyTextHex),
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
                    landscapeLayout = ty.optString("landscapeLayout", curF.landscapeLayout),
                    writingAssistEnabled = ty.optBoolean("writingAssistEnabled", curF.writingAssistEnabled),
                    clipboardTtlMinutes = ty.optInt("clipboardTtlMinutes", curF.clipboardTtlMinutes),
                    recentScreenshotsInClipboard = ty.optBoolean("recentScreenshotsInClipboard", curF.recentScreenshotsInClipboard),
                    latinLayout = ty.optString("latinLayout", curF.latinLayout)
                )
            }
            root.optJSONObject("prefs")?.let { curF = PrefsJson.fromJson(it, curF) }
            val ownLooks = loadSavedLooks()
            val newLooks = root.optJSONArray("looks")?.let { SavedLooks.fromJson(it, keepPaths = false) }.orEmpty()
                .filter { look -> ownLooks.none { it.id == look.id } }
            val newWords = root.optJSONObject("learnedWords")?.let { lw ->
                buildMap {
                    val keys = lw.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        put(k, lw.optInt(k, 1).coerceAtLeast(1))
                    }
                }
            }
            val newShortcuts = root.optJSONArray("shortcuts")?.let { arr ->
                buildList {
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
            }
            val newKeepRaw = root.optJSONArray("keepRawWords")?.let { arr ->
                buildSet {
                    for (i in 0 until arr.length()) {
                        val w = arr.optString(i).trim().lowercase()
                        if (w.isNotEmpty()) add(w)
                    }
                }
            }
            val newBlocked = root.optJSONArray("blockedSuggestions")?.let { arr ->
                buildSet {
                    for (i in 0 until arr.length()) {
                        val w = arr.optString(i).trim().lowercase()
                        if (w.isNotEmpty()) add(w)
                    }
                }
            }
            val newBigrams = root.optJSONObject("personalBigrams")?.let { pb ->
                buildMap {
                    val keys = pb.keys()
                    while (keys.hasNext()) {
                        val k = keys.next().trim().lowercase()
                        val arr = pb.optJSONArray(k) ?: continue
                        val list = buildList {
                            for (i in 0 until arr.length()) {
                                val v = arr.optString(i).trim()
                                if (v.isNotEmpty()) add(v)
                            }
                        }
                        if (k.isNotEmpty() && list.isNotEmpty()) put(k, list.take(4))
                    }
                }
            }
            newSettings?.let(::saveSettings)
            saveGboardFeaturePrefs(curF)
            if (newLooks.isNotEmpty()) saveLooks(ownLooks + newLooks)
            if (!newWords.isNullOrEmpty()) {
                val mergedWords = loadLearnedWords().toMutableMap()
                newWords.forEach { (w, c) -> mergedWords[w] = maxOf(mergedWords[w] ?: 0, c) }
                saveLearnedWords(mergedWords)
                markLearnedSyncDirty()
            }
            if (!newKeepRaw.isNullOrEmpty()) {
                saveKeepRawWords(loadKeepRawWords() + newKeepRaw)
                markLearnedSyncDirty()
            }
            if (!newBlocked.isNullOrEmpty()) {
                saveBlockedSuggestions(loadBlockedSuggestions() + newBlocked)
                markLearnedSyncDirty()
            }
            if (!newBigrams.isNullOrEmpty()) {
                val mergedBigrams = loadPersonalBigrams().toMutableMap()
                newBigrams.forEach { (k, list) ->
                    val combined = (list + mergedBigrams[k].orEmpty()).distinctBy { it.lowercase() }.take(4)
                    mergedBigrams[k] = combined
                }
                savePersonalBigrams(mergedBigrams)
                markLearnedSyncDirty()
            }
            if (!newShortcuts.isNullOrEmpty()) {
                val normalizedImported = newShortcuts.mapIndexed { idx, sc ->
                    if (sc.id.isBlank() || sc.id.startsWith("imp_")) {
                        sc.copy(id = "local_imp_${System.currentTimeMillis()}_$idx")
                    } else {
                        sc
                    }
                }
                saveShortcuts(normalizedImported)
                markOfflineEdits(normalizedImported.map { it.id }.toSet())
            }
            true
        }.getOrDefault(false)
    }

    // --- Giao diện đã lưu trên máy ---

    fun loadSavedLooks(): List<SavedLook> {
        val raw = prefs.getString(KEY_SAVED_LOOKS, null) ?: return emptyList()
        return runCatching { SavedLooks.fromJson(JSONArray(raw)) }.getOrDefault(emptyList())
    }

    fun saveLooks(looks: List<SavedLook>) = prefs.edit().putString(KEY_SAVED_LOOKS, SavedLooks.toJson(looks).toString()).apply()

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

    fun loadGboardFeaturePrefs(): GboardFeaturePrefs = readFeaturePrefs(prefs, sensitivePrefs)

    fun saveGboardFeaturePrefs(featurePrefs: GboardFeaturePrefs) {
        val mainEditor = prefs.edit()
        val sensitiveEditor = sensitivePrefs.edit()
        writeFeaturePrefs(mainEditor, featurePrefs, sensitiveEditor)
        mainEditor.apply()
        sensitiveEditor.apply()
    }

    fun clearLocalCache() {
        loadClipboardItems().forEach { cleanupImageFile(it.imagePath) }
        prefs.edit()
            .remove(KEY_RECENT_EMOJIS)
            .apply()
        sensitivePrefs.edit()
            .remove(KEY_CLIPBOARD_JSON)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "luminakey_local_mirror"
        internal const val SENSITIVE_PREFS_NAME = "luminakey_sensitive_local"
        internal const val KEY_DIRECT_BOOT_MIGRATED = "direct_boot_migrated_v1"
        const val MAX_CLIPBOARD_TEXT_LENGTH = 4000
        const val MAX_PINNED_CLIPBOARD_ITEMS = 100
        internal const val MAX_BACKUP_CHARS = 4_000_000

        /** Cuts [text] at [maxChars] without splitting a UTF-16 surrogate pair (e.g. emoji/flags). */
        fun safeTruncateUtf16(text: String, maxChars: Int): String {
            if (text.length <= maxChars) return text
            var end = maxChars
            if (end > 0 && Character.isHighSurrogate(text[end - 1])) {
                end--
            }
            return text.substring(0, end)
        }
        internal const val KEY_IGNORED_UPDATE_VERSION = "ignored_update_version"
        internal const val KEY_DISMISSED_ANNOUNCEMENT_ID = "dismissed_announcement_id"

        internal const val KEY_INPUT_METHOD = "input_method"
        internal const val KEY_LANGUAGE_MODE = "language_mode"
        internal const val KEY_THEME_MODE = "theme_mode"
        internal const val KEY_PRESET_ID = "preset_id"
        internal const val KEY_ACCENT_HEX = "accent_hex"
        internal const val KEY_GLASS_OPACITY = "glass_opacity"
        internal const val KEY_CORNER_RADIUS = "corner_radius"
        internal const val KEY_HEIGHT_SCALE = "height_scale"
        internal const val KEY_ONE_HANDED = "one_handed"
        internal const val KEY_NUMBER_ROW = "number_row"
        internal const val KEY_AUTO_SPELL = "auto_spell"
        internal const val KEY_HAPTIC = "haptic"
        internal const val KEY_ECO_BATTERY = "eco_battery"
        internal const val KEY_INCOGNITO = "incognito"
        internal const val KEY_OFFLINE_PRIVACY = "offline_privacy"
        internal const val KEY_KEEP_RAW_WORDS = "keep_raw_words"
        internal const val KEY_OFFLINE_EDITS = "offline_edits_pending"
        internal const val KEY_OFFLINE_EDIT_IDS = "offline_edit_ids"
        internal const val KEY_SHORTCUTS_JSON = "shortcuts_json"
        internal const val KEY_RECENT_EMOJIS = "recent_emojis"
        internal const val KEY_EMOJI_KITCHEN_FAVS = "emoji_kitchen_favs_json"
        internal const val KEY_CLIPBOARD_JSON = "clipboard_json"
        internal const val KEY_LEARNED_WORDS = "learned_words_json"
        internal const val KEY_LEARNED_TIMESTAMPS = "learned_word_ts_json"
        internal const val KEY_LAST_DECAY_MS = "last_history_decay_ms"
        internal const val KEY_PERSONAL_BIGRAMS = "personal_bigrams_json"
        internal const val KEY_BLOCKED_SUGGESTIONS = "blocked_suggestions_json"
        internal const val KEY_NEGATIVE_FEEDBACK = "negative_feedback_json"
        internal const val KEY_SPATIAL_OFFSETS = "spatial_offsets_json"
        internal const val KEY_CUSTOM_STICKERS = "custom_stickers_json"
        internal const val KEY_SAVED_LOOKS = "saved_looks_json"
        internal const val KEY_CUSTOM_GIFS = "custom_gifs_json"

        internal const val KEY_GLIDE_TYPING = "gboard_glide_typing"
        internal const val KEY_VOICE_BUTTON = "gboard_voice_button"
        internal const val KEY_CLIPBOARD_ENABLED = "gboard_clipboard_enabled"
        internal const val KEY_FLOATING_MODE = "gboard_floating_mode"
        internal const val KEY_MODERN_TONE = "gboard_modern_tone"
        internal const val KEY_AUTO_RESTORE_EN = "gboard_auto_restore_en"
        internal const val KEY_DOUBLE_SPACE_PERIOD = "gboard_double_space_period"
        internal const val KEY_SMART_PUNCTUATION = "gboard_smart_punctuation"
        internal const val KEY_UNDO_AUTOCORRECT_BS = "gboard_undo_autocorrect_bs"
        internal const val KEY_AUTO_CAP = "gboard_auto_cap"
        internal const val KEY_AUTO_RETURN_SYM = "gboard_auto_return_sym"
        internal const val KEY_BLOCK_OFFENSIVE = "gboard_block_offensive"
        internal const val KEY_EMOJI_SUGGESTIONS = "gboard_emoji_suggestions"
        internal const val KEY_EMOJI_FAST_BAR = "gboard_emoji_fast_bar"
        internal const val KEY_KEY_BORDERS = "gboard_key_borders"
        internal const val KEY_KEY_POPUP_PREVIEW = "gboard_key_popup_preview"
        internal const val KEY_SECONDARY_HINTS = "gboard_secondary_hints"
        internal const val KEY_KEYPRESS_SOUND = "gboard_keypress_sound"
        internal const val KEY_LONG_PRESS_MS = "gboard_long_press_ms"
        internal const val KEY_GLIDE_TRAIL = "gboard_glide_trail"
        internal const val KEY_SPACEBAR_CURSOR = "gboard_spacebar_cursor"
        internal const val KEY_GESTURE_DELETE = "gboard_gesture_delete"
        internal const val KEY_SPLIT_KEYBOARD = "gboard_split_keyboard"
        internal const val KEY_LITE_PERFORMANCE = "gboard_lite_performance"
        internal const val KEY_VISUAL_STYLE = "gboard_visual_style"
        internal const val KEY_WALLPAPER_PATH = "gboard_wallpaper_path"
        internal const val KEY_WALLPAPER_DIM = "gboard_wallpaper_dim"
        internal const val KEY_FLOATING_X = "gboard_floating_x"
        internal const val KEY_FLOATING_Y = "gboard_floating_y"
        internal const val KEY_FLOATING_W = "gboard_floating_w"
        internal const val KEY_FLOATING_H = "gboard_floating_h"
        internal const val KEY_PINNED_TOOLS = "gboard_pinned_tools"
        internal const val KEY_ENABLED_LANGUAGES = "gboard_enabled_languages"
        internal const val KEY_ACTIVE_LANGUAGE = "gboard_active_language"
        internal const val KEY_KATAKANA_MODE = "gboard_katakana_mode"
        internal const val KEY_AUTO_CHECK_UPDATES = "gboard_auto_check_updates"
        internal const val KEY_UPDATE_REPO_SLUG = "gboard_update_repo_slug"
        internal const val KEY_INCLUDE_PRERELEASES = "gboard_include_prereleases"
        internal const val KEY_CUSTOM_DARK_SURFACE = "gboard_custom_dark_surface"
        internal const val KEY_FONT_SCALE = "gboard_font_scale"
        internal const val KEY_BOTTOM_LIFT_DP = "gboard_bottom_lift_dp"
        internal const val KEY_FLICK_KEYS = "gboard_flick_keys"
        internal const val KEY_HIDE_COMMA_PERIOD = "gboard_hide_comma_period"
        internal const val KEY_VIBRATION_STRENGTH = "gboard_vibration_strength"
        internal const val KEY_KEYPRESS_VOLUME = "gboard_keypress_volume"
        internal const val KEY_SOUND_PROFILE = "gboard_sound_profile"
        internal const val KEY_SHOW_GLOBE_KEY = "gboard_show_globe_key"
        internal const val KEY_SHOW_EMOJIS_IN_SYMBOLS = "gboard_show_emojis_in_symbols"
        internal const val KEY_DYNAMIC_PWD_NUMBER_ROW = "gboard_dynamic_pwd_number_row"
        internal const val KEY_LATIN_LAYOUT = "gboard_latin_layout"
        internal const val KEY_SHAPE_STYLE = "gboard_shape_style"
        internal const val KEY_FONT_STYLE = "gboard_font_style"
        internal const val KEY_GLOBAL_SKIN_TONE = "gboard_global_skin_tone"
        internal const val KEY_TELEX_ADVANCED = "laban_telex_advanced"
        internal const val KEY_CONSONANT_SHORTHAND = "laban_consonant_shorthand"
        internal const val KEY_LABAN_ACCENT_BAR = "laban_accent_bar"
        internal const val KEY_VI_SLANG_EXPAND = "laban_vi_slang_expand"
        internal const val KEY_AI_PROVIDER_MODE = "ai_provider_mode"
        internal const val KEY_OPENROUTER_API_KEY = "openrouter_local_api_key"
        internal const val KEY_OPENROUTER_SHARED_KEY = "openrouter_shared_api_key"
        internal const val KEY_OPENROUTER_MODEL = "openrouter_model"

        // Deep Liquid Glass & Theme Studio keys
        internal const val KEY_GLASS_BLUR_DP = "studio_glass_blur_dp"
        internal const val KEY_WALLPAPER_PRESET_ID = "studio_wallpaper_preset_id"
        internal const val KEY_WALLPAPER_BLUR_DP = "studio_wallpaper_blur_dp"
        internal const val KEY_WALLPAPER_ZOOM = "studio_wallpaper_zoom"
        internal const val KEY_WALLPAPER_OFFSET_Y = "studio_wallpaper_offset_y"
        internal const val KEY_WALLPAPER_TINT_HEX = "studio_wallpaper_tint_hex"
        internal const val KEY_KEY_MATERIAL_STYLE = "studio_key_material_style"
        internal const val KEY_FONT_WEIGHT_LEVEL = "studio_font_weight_level"
        internal const val KEY_KEY_GAP_DP = "studio_key_gap_dp"
        internal const val KEY_CUSTOM_KEY_FILL_HEX = "studio_custom_key_fill"
        internal const val KEY_CUSTOM_KEY_TEXT_HEX = "studio_custom_key_text"
        internal const val KEY_EMOJI_SIZE_SCALE = "studio_emoji_size_scale"

        // Deep UX Settings & Production IME keys
        internal const val KEY_RECOMPOSE_ON_CURSOR = "ime_recompose_on_cursor"
        internal const val KEY_AUTOCORRECT_LEVEL = "ime_autocorrect_level"
        internal const val KEY_AUTOCORRECT_MIGRATED_V2 = "ime_autocorrect_migrated_v2"
        internal const val KEY_POST_CORRECTION = "ime_post_correction"
        internal const val KEY_SPLIT_MISSING_SPACE = "ime_split_missing_space"
        internal const val KEY_KEY_ROLLOVER = "ime_key_rollover"
        internal const val KEY_CHORDING_ENABLED = "ime_chording_enabled"
        internal const val KEY_PROGRESSIVE_BS = "ime_progressive_backspace"
        internal const val KEY_SPACEBAR_SENSITIVITY = "ime_spacebar_sensitivity"
        internal const val KEY_VIBRATION_DURATION_MS = "ime_vibration_duration_ms"
        internal const val KEY_LANDSCAPE_LAYOUT = "ime_landscape_layout"
        internal const val KEY_WRITING_ASSIST = "ime_writing_assist"
        internal const val KEY_SPLIT_GAP_DP = "ime_split_gap_dp"
        internal const val KEY_SIDE_MARGIN_DP = "ime_side_margin_dp"
        internal const val KEY_CLIPBOARD_TTL_MINUTES = "ime_clipboard_ttl_minutes"
        internal const val KEY_RECENT_SCREENSHOTS = "ime_recent_screenshots"
        internal const val KEY_SCREENSHOTS_TREE_URI = "ime_screenshots_tree_uri"
        internal const val KEY_PER_APP_PROGRAMMER_ROW = "ime_per_app_programmer_row"
        internal const val KEY_NEXT_WORD_PRED = "ime_next_word_prediction"
        internal const val KEY_AUTO_INCOGNITO_PRIVATE = "ime_auto_incognito_private"

        // Pro Studio, Typography, Low-End Tier & Minimal-Delta keys
        internal const val KEY_CUSTOM_FONT_PATH = "studio_custom_font_path"
        internal const val KEY_USE_COMPOSING_UNDERLINE = "ime_use_composing_underline"
        internal const val KEY_VERTICAL_GAP_DP = "studio_key_vgap_dp"
        internal const val KEY_SECONDARY_HINT_SCALE = "studio_hint_scale"
        internal const val KEY_LETTER_SPACING_SP = "studio_letter_spacing_sp"
        internal const val KEY_WALLPAPER_OFFSET_X = "studio_wallpaper_offset_x"
        internal const val KEY_WALLPAPER_SATURATION = "studio_wallpaper_saturation"
        internal const val KEY_WALLPAPER_TINT_ALPHA = "studio_wallpaper_tint_alpha"
        internal const val KEY_GLIDE_THICKNESS_DP = "studio_glide_thickness_dp"
        internal const val KEY_ACTIVE_COMMUNITY_THEME_ID = "community_active_theme_id"
        internal const val KEY_CUSTOM_FONT_DISPLAY_NAME = "studio_custom_font_display_name"

        internal const val KEY_DELETED_LEARNED_WORDS = "learned_deleted_words_set"
        internal const val KEY_LEARNED_SYNC_DIRTY = "learned_sync_dirty"
        internal const val KEY_SYNC_LEARNED_WORDS = "sync_learned_words_enabled"
        internal const val KEY_EXAM_AUTO_DETECT = "exam_auto_detect_enabled"
        internal const val KEY_EXAM_BLOCK_VOICE = "exam_block_voice_enabled"
        internal const val KEY_EXAM_HIDE_SUGGESTIONS = "exam_hide_suggestions_enabled"
        internal const val KEY_EXAM_SHOW_TIMER = "exam_show_timer_enabled"
        internal const val KEY_EXAM_CUSTOM_PACKAGES = "exam_custom_packages"
        internal const val KEY_ACCEPTED_LEGAL_VERSION = "legal_accepted_version"

        val DEFAULT_PINNED_TOOLS = listOf(
            GboardToolId.CLIPBOARD.name,
            GboardToolId.TRANSLATE.name,
            GboardToolId.AI_ASSIST.name,
            GboardToolId.TEXT_EDIT.name
        )

        private val SETTINGS_KEYS = setOf(
            KEY_INPUT_METHOD, KEY_LANGUAGE_MODE, KEY_THEME_MODE, KEY_PRESET_ID, KEY_ACCENT_HEX, KEY_GLASS_OPACITY,
            KEY_CORNER_RADIUS, KEY_HEIGHT_SCALE, KEY_ONE_HANDED, KEY_NUMBER_ROW, KEY_AUTO_SPELL, KEY_HAPTIC,
            KEY_ECO_BATTERY, KEY_INCOGNITO, KEY_OFFLINE_PRIVACY
        )
        private val SENSITIVE_KEYS = setOf(
            KEY_OPENROUTER_API_KEY,
            KEY_OPENROUTER_SHARED_KEY,
            KEY_CLIPBOARD_JSON,
            KEY_LEARNED_WORDS,
            KEY_KEEP_RAW_WORDS,
            KEY_LEARNED_TIMESTAMPS,
            KEY_LAST_DECAY_MS,
            KEY_PERSONAL_BIGRAMS,
            KEY_BLOCKED_SUGGESTIONS,
            KEY_NEGATIVE_FEEDBACK,
            KEY_SPATIAL_OFFSETS,
            KEY_DELETED_LEARNED_WORDS,
            KEY_LEARNED_SYNC_DIRTY
        )

        private val UNUSED_BY_KEYBOARD = setOf(
            KEY_LEARNED_TIMESTAMPS, KEY_LAST_DECAY_MS, KEY_NEGATIVE_FEEDBACK, KEY_SPATIAL_OFFSETS,
            KEY_OFFLINE_EDITS, KEY_OFFLINE_EDIT_IDS, KEY_DIRECT_BOOT_MIGRATED,
            KEY_DELETED_LEARNED_WORDS, KEY_LEARNED_SYNC_DIRTY, KEY_ACCEPTED_LEGAL_VERSION
        )
        val DEFAULT_ENABLED_LANGUAGES = listOf("vi", "en")
        const val LEGACY_UPDATE_REPO = "LuminaKey/LuminaKey"
        const val DEFAULT_UPDATE_REPO = "snowgemm/LuminaKey"
        const val DEFAULT_OPENROUTER_MODEL = "openrouter/free"
        private const val LEARNED_MIRROR_FILE = "personal_dictionary_v1.json"
        private const val SHORTCUTS_MIRROR_FILE = "shortcuts_mirror_v1.json"
        private val LEARNED_LOCK = Any()
        private val SHORTCUTS_LOCK = Any()

        val DEFAULT_RECENT_EMOJIS = listOf(
            "😊", "❤️", "👍", "😂", "🙏", "✨", "🎉", "🔥", "😍", "🥰", "👏", "💯",
            "🥺", "😭", "😎", "👌", "🙌", "💪", "🇻🇳", "☕", "🍜", "🌸", "⚡", "✅"
        )
    }
}
