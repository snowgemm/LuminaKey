package com.example.data

import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.channels.awaitClose
import android.content.Context
import android.content.SharedPreferences
import com.example.R
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?$")

const val SHORTCUTS_PAGE_SIZE = 20L
const val ACTIVE_SHORTCUTS_LIMIT = 50L
const val THEMES_PAGE_SIZE = 15L
private const val MAX_RULE_QUERY_LIMIT = 100L

data class FirestorePage<T>(
    val items: List<T>,
    val lastDocument: DocumentSnapshot?,
    val hasMore: Boolean
)

class KeyboardRepository(
    private val firestore: FirebaseFirestore?,
    private val localMirror: LocalKeyboardMirror
) {
    constructor(context: Context) : this(
        firestore = runCatching {
            FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
        }.getOrNull(),
        localMirror = LocalKeyboardMirror(context.applicationContext)
    )

    private val db: FirebaseFirestore
        get() = firestore ?: throw IllegalStateException("Bản cài này chưa bật đồng bộ.")

    private val auth get() = firebaseAuthOrNull()

    /** Null nghĩa là làm việc hoàn toàn trên máy. */
    private val cloudUid: String?
        get() = if (firestore == null) null else auth?.currentUser?.uid

    @Volatile
    private var settingsProfileExists: Boolean? = null

    private fun requireUserId(): String {
        return cloudUid
            ?: throw IllegalStateException("Hãy đăng nhập Google trước khi đồng bộ.")
    }

    fun loadLocalSettingsFallback(): KeyboardSettings = localMirror.loadSettings()

    fun loadRecentEmojis(): List<String> = localMirror.loadRecentEmojis()

    fun saveRecentEmojis(emojis: List<String>) = localMirror.saveRecentEmojis(emojis)

    fun loadClipboardItems(): List<ClipboardItem> = localMirror.loadClipboardItems()

    fun addClipboardItem(text: String, pinned: Boolean = false): List<ClipboardItem> =
        localMirror.addClipboardItem(text = text, pinned = pinned)

    fun togglePinClipboardItem(id: String): List<ClipboardItem> =
        localMirror.togglePinClipboardItem(id)

    fun deleteClipboardItem(id: String): List<ClipboardItem> =
        localMirror.deleteClipboardItem(id)

    fun pinClipboardItems(ids: Set<String>, pinned: Boolean = true): List<ClipboardItem> =
        localMirror.pinClipboardItems(ids, pinned)

    fun deleteClipboardItems(ids: Set<String>): List<ClipboardItem> =
        localMirror.deleteClipboardItems(ids)

    fun clearUnpinnedClipboardItems(): List<ClipboardItem> =
        localMirror.clearUnpinnedClipboardItems()

    fun registerLocalChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        localMirror.registerChangeListener(listener)

    fun unregisterLocalChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) =
        localMirror.unregisterChangeListener(listener)

    fun addClipboardImageItem(
        imagePath: String,
        mimeType: String = "image/png",
        label: String = "Hình ảnh",
        pinned: Boolean = true
    ): List<ClipboardItem> = localMirror.addClipboardImageItem(
        imagePath = imagePath,
        mimeType = mimeType,
        label = label,
        pinned = pinned
    )

    fun loadLearnedWords(): Map<String, Int> = localMirror.loadLearnedWords()

    fun loadKeepRawWords(): Set<String> = localMirror.loadKeepRawWords()

    fun removeKeepRawWord(word: String): Set<String> = localMirror.removeKeepRawWord(word)

    fun removeLearnedWord(word: String): Map<String, Int> = localMirror.removeLearnedWord(word)

    fun loadCustomStickers(): List<String> = localMirror.loadCustomStickers()

    fun addCustomSticker(path: String): List<String> = localMirror.addCustomSticker(path)

    fun removeCustomSticker(path: String): List<String> = localMirror.removeCustomSticker(path)

    fun loadCustomGifs(): List<String> = localMirror.loadCustomGifs()

    fun addCustomGif(path: String): List<String> = localMirror.addCustomGif(path)

    fun removeCustomGif(path: String): List<String> = localMirror.removeCustomGif(path)

    fun loadGboardFeaturePrefs(): GboardFeaturePrefs = localMirror.loadGboardFeaturePrefs()

    fun saveGboardFeaturePrefs(prefs: GboardFeaturePrefs) = localMirror.saveGboardFeaturePrefs(prefs)

    fun clearLocalCache() = localMirror.clearLocalCache()

    fun observeSettings(): Flow<KeyboardSettings> = flow {
        val uid = cloudUid ?: run {
            emit(localMirror.loadSettings())
            return@flow
        }
        uploadOfflineEdits(uid)
        val path = "users/$uid/settings/profile"
        emitAll(
            db.collection("users").document(uid)
                .collection("settings").document("profile")
                .snapshots()
                .map { snapshot ->
                    settingsProfileExists = snapshot.exists()
                    val settings = snapshot.toObject(
                        KeyboardSettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: KeyboardSettings(userId = uid)
                    localMirror.saveSettings(settings)
                    settings
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Bounded server-filtered listener for enabled shortcuts used by the typing engine
     * and Android IME local mirror. Uses composite index (enabled ASC, createdAt DESC).
     */
    fun observeActiveShortcuts(limit: Long = ACTIVE_SHORTCUTS_LIMIT): Flow<List<TextShortcut>> = flow {
        val uid = cloudUid ?: run {
            emitAll(localShortcuts().map { list -> list.filter { it.enabled }.take(limit.toInt()) })
            return@flow
        }
        uploadOfflineEdits(uid)
        val path = "users/$uid/shortcuts"
        val boundedLimit = limit.coerceIn(1L, MAX_RULE_QUERY_LIMIT)
        emitAll(
            db.collection("users").document(uid)
                .collection("shortcuts")
                .whereEqualTo("enabled", true)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(boundedLimit)
                .snapshots()
                .map { snapshot ->
                    val list = snapshot.toObjects(
                        TextShortcut::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    localMirror.saveShortcuts(list)
                    list
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Live first page for the Shortcuts management screen with optional server-side
     * category filter. Requests pageSize + 1 documents (capped at rule limit 100) to
     * determine hasMore without issuing a separate count query.
     */
    fun observeShortcutsFirstPage(
        category: ShortcutCategory? = null,
        pageSize: Long = SHORTCUTS_PAGE_SIZE
    ): Flow<FirestorePage<TextShortcut>> = flow {
        val uid = cloudUid ?: run {
            emitAll(localShortcuts().map { list ->
                FirestorePage(list.filter { category == null || it.category == category.name }, null, false)
            })
            return@flow
        }
        val path = "users/$uid/shortcuts"
        val safePageSize = pageSize.coerceIn(1L, MAX_RULE_QUERY_LIMIT - 1L)
        val fetchLimit = (safePageSize + 1L).coerceAtMost(MAX_RULE_QUERY_LIMIT)
        emitAll(
            buildShortcutsQuery(uid, category)
                .limit(fetchLimit)
                .snapshots()
                .map { snapshot ->
                    val docs = snapshot.documents
                    val hasMore = docs.size > safePageSize
                    val pageDocs = if (hasMore) docs.take(safePageSize.toInt()) else docs
                    val items = pageDocs.mapNotNull { doc ->
                        doc.toObject(
                            TextShortcut::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    FirestorePage(
                        items = items,
                        lastDocument = pageDocs.lastOrNull(),
                        hasMore = hasMore
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Cursor-based next page fetch for shortcuts using startAfter(lastDocument) so
     * previously loaded pages are never re-read.
     */
    suspend fun fetchNextShortcutsPage(
        category: ShortcutCategory?,
        startAfterDocument: DocumentSnapshot,
        pageSize: Long = SHORTCUTS_PAGE_SIZE
    ): Result<FirestorePage<TextShortcut>> {
        var colPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/shortcuts"
        return try {
            val uid = requireUserId()
            colPath = "users/$uid/shortcuts"
            val safePageSize = pageSize.coerceIn(1L, MAX_RULE_QUERY_LIMIT - 1L)
            val fetchLimit = (safePageSize + 1L).coerceAtMost(MAX_RULE_QUERY_LIMIT)

            val snapshot = buildShortcutsQuery(uid, category)
                .startAfter(startAfterDocument)
                .limit(fetchLimit)
                .get()
                .await()

            val docs = snapshot.documents
            val hasMore = docs.size > safePageSize
            val pageDocs = if (hasMore) docs.take(safePageSize.toInt()) else docs
            val items = pageDocs.mapNotNull { doc ->
                doc.toObject(
                    TextShortcut::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            Result.success(
                FirestorePage(
                    items = items,
                    lastDocument = pageDocs.lastOrNull(),
                    hasMore = hasMore
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, colPath)
            Result.failure(e)
        }
    }

    private fun buildShortcutsQuery(uid: String, category: ShortcutCategory?): Query {
        val base = db.collection("users").document(uid).collection("shortcuts")
        val filtered = if (category != null) {
            base.whereEqualTo("category", category.name)
        } else {
            base
        }
        return filtered.orderBy("createdAt", Query.Direction.DESCENDING)
    }

    /**
     * Live first page for custom Liquid Glass themes (bounded by pageSize + 1).
     */
    fun observeThemesFirstPage(
        pageSize: Long = THEMES_PAGE_SIZE
    ): Flow<FirestorePage<CustomThemePreset>> = flow {
        val uid = cloudUid ?: run {
            emit(FirestorePage(emptyList(), null, false))
            return@flow
        }
        val path = "users/$uid/themes"
        val safePageSize = pageSize.coerceIn(1L, MAX_RULE_QUERY_LIMIT - 1L)
        val fetchLimit = (safePageSize + 1L).coerceAtMost(MAX_RULE_QUERY_LIMIT)
        emitAll(
            db.collection("users").document(uid)
                .collection("themes")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(fetchLimit)
                .snapshots()
                .map { snapshot ->
                    val docs = snapshot.documents
                    val hasMore = docs.size > safePageSize
                    val pageDocs = if (hasMore) docs.take(safePageSize.toInt()) else docs
                    val items = pageDocs.mapNotNull { doc ->
                        doc.toObject(
                            CustomThemePreset::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    FirestorePage(
                        items = items,
                        lastDocument = pageDocs.lastOrNull(),
                        hasMore = hasMore
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Cursor-based next page fetch for custom themes using startAfter(lastDocument).
     */
    suspend fun fetchNextThemesPage(
        startAfterDocument: DocumentSnapshot,
        pageSize: Long = THEMES_PAGE_SIZE
    ): Result<FirestorePage<CustomThemePreset>> {
        var colPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/themes"
        return try {
            val uid = requireUserId()
            colPath = "users/$uid/themes"
            val safePageSize = pageSize.coerceIn(1L, MAX_RULE_QUERY_LIMIT - 1L)
            val fetchLimit = (safePageSize + 1L).coerceAtMost(MAX_RULE_QUERY_LIMIT)

            val snapshot = db.collection("users").document(uid)
                .collection("themes")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(startAfterDocument)
                .limit(fetchLimit)
                .get()
                .await()

            val docs = snapshot.documents
            val hasMore = docs.size > safePageSize
            val pageDocs = if (hasMore) docs.take(safePageSize.toInt()) else docs
            val items = pageDocs.mapNotNull { doc ->
                doc.toObject(
                    CustomThemePreset::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            Result.success(
                FirestorePage(
                    items = items,
                    lastDocument = pageDocs.lastOrNull(),
                    hasMore = hasMore
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, colPath)
            Result.failure(e)
        }
    }

    private fun normalizeSettings(uid: String, settings: KeyboardSettings): KeyboardSettings {
        val sanitizedAccent = if (HEX_COLOR_REGEX.matches(settings.customAccentHex)) {
            settings.customAccentHex
        } else {
            "#0E7490"
        }
        val sanitizedPreset = settings.selectedPresetId.trim().take(64).ifEmpty { "arctic_crystal" }
        return settings.copy(
            userId = uid,
            inputMethod = InputMethodMode.fromRaw(settings.inputMethod).name,
            languageMode = LanguageMode.fromRaw(settings.languageMode).name,
            themeMode = ThemeMode.fromRaw(settings.themeMode).name,
            selectedPresetId = sanitizedPreset,
            customAccentHex = sanitizedAccent,
            glassOpacity = settings.glassOpacity.coerceIn(0.15, 0.95),
            keyCornerRadiusDp = settings.keyCornerRadiusDp.coerceIn(4.0, 24.0),
            keyboardHeightScale = settings.keyboardHeightScale.coerceIn(0.8, 1.3),
            oneHandedMode = OneHandedMode.fromRaw(settings.oneHandedMode).name
        )
    }

    private fun buildSettingsUpdatePayload(normalized: KeyboardSettings): Map<String, Any> = mapOf(
        "inputMethod" to normalized.inputMethod,
        "languageMode" to normalized.languageMode,
        "themeMode" to normalized.themeMode,
        "selectedPresetId" to normalized.selectedPresetId,
        "customAccentHex" to normalized.customAccentHex,
        "glassOpacity" to normalized.glassOpacity,
        "keyCornerRadiusDp" to normalized.keyCornerRadiusDp,
        "keyboardHeightScale" to normalized.keyboardHeightScale,
        "oneHandedMode" to normalized.oneHandedMode,
        "showNumberRow" to normalized.showNumberRow,
        "autoSpellCheck" to normalized.autoSpellCheck,
        "hapticFeedback" to normalized.hapticFeedback,
        "ecoBatteryMode" to normalized.ecoBatteryMode,
        "incognitoMode" to normalized.incognitoMode,
        "offlinePrivacyMode" to normalized.offlinePrivacyMode,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun buildSettingsCreatePayload(uid: String, normalized: KeyboardSettings): Map<String, Any> =
        buildSettingsUpdatePayload(normalized) + mapOf(
            "userId" to uid,
            "createdAt" to FieldValue.serverTimestamp()
        )

    /**
     * Saves user settings without an extra pre-write .get() read.
     * Attempts a direct update() (preserving immutable createdAt) and falls back
     * to set() only on NOT_FOUND or when observeSettings() reported no profile yet.
     */
    suspend fun saveSettings(settings: KeyboardSettings): Result<Unit> {
        if (cloudUid == null) {
            localMirror.saveSettings(normalizeSettings("", settings))
            localMirror.hasOfflineEdits = true
            return Result.success(Unit)
        }
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/settings/profile"
        return try {
            val uid = requireUserId()
            val normalized = normalizeSettings(uid, settings)
            localMirror.saveSettings(normalized)

            val docRef = db.collection("users").document(uid)
                .collection("settings").document("profile")
            docPath = docRef.path

            if (settingsProfileExists == false) {
                docRef.set(buildSettingsCreatePayload(uid, normalized)).await()
                settingsProfileExists = true
            } else {
                try {
                    docRef.update(buildSettingsUpdatePayload(normalized)).await()
                    settingsProfileExists = true
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        docRef.set(buildSettingsCreatePayload(uid, normalized)).await()
                        settingsProfileExists = true
                    } else {
                        throw e
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedDefaultShortcutsIfEmpty(): Result<Unit> {
        if (cloudUid == null) return Result.success(Unit)
        var colPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/shortcuts"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("shortcuts")
            colPath = colRef.path
            val existing = colRef.limit(1).get().await()
            if (!existing.isEmpty) return Result.success(Unit)

            val batch = db.batch()
            DefaultVietnameseShortcuts.seeds.forEachIndexed { idx, (trigger, expansion, category) ->
                val docRef = colRef.document("seed_$idx")
                batch.set(
                    docRef,
                    mapOf(
                        "userId" to uid,
                        "trigger" to trigger,
                        "expansion" to expansion,
                        "category" to category.name,
                        "enabled" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colPath)
            Result.failure(e)
        }
    }

    suspend fun addShortcut(
        trigger: String,
        expansion: String,
        category: ShortcutCategory
    ): Result<Unit> {
        if (cloudUid == null) return editLocalShortcuts { list ->
            requireValidShortcut(trigger, expansion)
            listOf(TextShortcut(id = "local_${java.util.UUID.randomUUID()}", trigger = trigger.trim(),
                expansion = expansion.trim(), category = category.name, enabled = true)) + list
        }
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/shortcuts"
        return try {
            val uid = requireUserId()
            val cleanTrigger = trigger.trim()
            val cleanExpansion = expansion.trim()
            require(cleanTrigger.length in 1..24) { "Từ viết tắt cần dài từ 1 đến 24 ký tự." }
            require(cleanExpansion.length in 1..300) { "Nội dung đầy đủ cần dài từ 1 đến 300 ký tự." }

            val docRef = db.collection("users").document(uid).collection("shortcuts").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "trigger" to cleanTrigger,
                    "expansion" to cleanExpansion,
                    "category" to category.name,
                    "enabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateShortcut(
        shortcutId: String,
        trigger: String,
        expansion: String,
        category: ShortcutCategory,
        enabled: Boolean
    ): Result<Unit> {
        if (cloudUid == null) return editLocalShortcuts { list ->
            requireValidShortcut(trigger, expansion)
            list.map {
                if (it.id != shortcutId) it else it.copy(trigger = trigger.trim(), expansion = expansion.trim(),
                    category = category.name, enabled = enabled)
            }
        }
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/shortcuts/$shortcutId"
        return try {
            val uid = requireUserId()
            val cleanTrigger = trigger.trim()
            val cleanExpansion = expansion.trim()
            require(shortcutId.isNotBlank()) { "Không tìm thấy mẫu gõ tắt này. Bạn thử lại nhé." }
            require(cleanTrigger.length in 1..24) { "Từ viết tắt cần dài từ 1 đến 24 ký tự." }
            require(cleanExpansion.length in 1..300) { "Nội dung đầy đủ cần dài từ 1 đến 300 ký tự." }

            val docRef = db.collection("users").document(uid)
                .collection("shortcuts").document(shortcutId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "trigger" to cleanTrigger,
                    "expansion" to cleanExpansion,
                    "category" to category.name,
                    "enabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleShortcut(shortcutId: String, enabled: Boolean): Result<Unit> {
        if (cloudUid == null) return editLocalShortcuts { list ->
            list.map { if (it.id == shortcutId) it.copy(enabled = enabled) else it }
        }
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/shortcuts/$shortcutId"
        return try {
            val uid = requireUserId()
            require(shortcutId.isNotBlank()) { "Không tìm thấy mẫu gõ tắt này. Bạn thử lại nhé." }
            val docRef = db.collection("users").document(uid)
                .collection("shortcuts").document(shortcutId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "enabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteShortcut(shortcutId: String): Result<Unit> {
        if (cloudUid == null) return editLocalShortcuts { list -> list.filter { it.id != shortcutId } }
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/shortcuts/$shortcutId"
        return try {
            val uid = requireUserId()
            require(shortcutId.isNotBlank()) { "Không tìm thấy mẫu gõ tắt này. Bạn thử lại nhé." }
            val docRef = db.collection("users").document(uid)
                .collection("shortcuts").document(shortcutId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Atomically creates a custom Liquid Glass theme preset and activates it in
     * users/{uid}/settings/profile using a single Firestore WriteBatch (1 round-trip, 0 extra reads).
     */
    suspend fun saveCustomThemeAndActivate(
        name: String,
        accentHex: String,
        tintHex: String,
        glassOpacity: Double,
        darkSurface: Boolean,
        currentSettings: KeyboardSettings
    ): Result<KeyboardSettings> {
        if (cloudUid == null) {
            val local = normalizeSettings("", currentSettings.copy(themeMode = ThemeMode.CUSTOM.name,
                customAccentHex = accentHex, glassOpacity = glassOpacity))
            localMirror.saveSettings(local)
            localMirror.hasOfflineEdits = true
            return Result.success(local)
        }
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/themes"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            require(cleanName.length in 1..40) { "Tên chủ đề cần dài từ 1 đến 40 ký tự." }
            require(HEX_COLOR_REGEX.matches(accentHex)) { "Mã màu nhấn chưa đúng định dạng (#RRGGBB)." }
            require(HEX_COLOR_REGEX.matches(tintHex)) { "Mã màu nền chưa đúng định dạng (#RRGGBB)." }

            val clampedOpacity = glassOpacity.coerceIn(0.15, 0.95)
            val normalizedSettings = normalizeSettings(
                uid = uid,
                settings = currentSettings.copy(
                    themeMode = ThemeMode.CUSTOM.name,
                    customAccentHex = accentHex,
                    glassOpacity = clampedOpacity
                )
            )
            localMirror.saveSettings(normalizedSettings)

            val themeRef = db.collection("users").document(uid).collection("themes").document()
            val settingsRef = db.collection("users").document(uid)
                .collection("settings").document("profile")
            docPath = themeRef.path

            val themePayload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "accentHex" to accentHex,
                "tintHex" to tintHex,
                "glassOpacity" to clampedOpacity,
                "darkSurface" to darkSurface,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            suspend fun commitAtomicBatch(createSettingsDoc: Boolean) {
                val batch = db.batch()
                batch.set(themeRef, themePayload)
                if (createSettingsDoc) {
                    batch.set(settingsRef, buildSettingsCreatePayload(uid, normalizedSettings))
                } else {
                    batch.update(settingsRef, buildSettingsUpdatePayload(normalizedSettings))
                }
                batch.commit().await()
            }

            if (settingsProfileExists == false) {
                commitAtomicBatch(createSettingsDoc = true)
                settingsProfileExists = true
            } else {
                try {
                    commitAtomicBatch(createSettingsDoc = false)
                    settingsProfileExists = true
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                        commitAtomicBatch(createSettingsDoc = true)
                        settingsProfileExists = true
                    } else {
                        throw e
                    }
                }
            }
            Result.success(normalizedSettings)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomTheme(themeId: String): Result<Unit> {
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/themes/$themeId"
        return try {
            val uid = requireUserId()
            require(themeId.isNotBlank()) { "Không tìm thấy chủ đề này. Bạn thử lại nhé." }
            val docRef = db.collection("users").document(uid)
                .collection("themes").document(themeId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Owner-Only OpenRouter AI Config Sync (/users/{userId}/aiConfig/openrouter) ---

    fun observeUserAiConfig(): Flow<UserAiConfig?> = flow {
        val uid = cloudUid ?: run {
            emit(null)
            return@flow
        }
        val path = "users/$uid/aiConfig/openrouter"
        emitAll(
            db.collection("users").document(uid)
                .collection("aiConfig").document("openrouter")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) return@map null
                    val cfg = snapshot.toObject(
                        UserAiConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    if (cfg != null) {
                        val current = localMirror.loadGboardFeaturePrefs()
                        if (current.openRouterCloudSyncEnabled) {
                            val updated = current.copy(
                                openRouterApiKey = cfg.openRouterApiKey.trim().ifBlank { current.openRouterApiKey },
                                openRouterModel = cfg.openRouterModel.trim().ifBlank { current.openRouterModel },
                                aiProviderMode = cfg.aiProviderMode.ifBlank { current.aiProviderMode }
                            )
                            if (updated != current) {
                                localMirror.saveGboardFeaturePrefs(updated)
                            }
                        }
                    }
                    cfg
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    emit(null)
                }
        )
    }

    suspend fun saveUserAiConfig(
        openRouterApiKey: String,
        openRouterModel: String,
        aiProviderMode: String
    ): Result<Unit> {
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/aiConfig/openrouter"
        return try {
            val uid = requireUserId()
            val cleanKey = openRouterApiKey.trim().take(256)
            val cleanModel = openRouterModel.trim().ifBlank { LocalKeyboardMirror.DEFAULT_OPENROUTER_MODEL }.take(128)
            val cleanMode = runCatching { AiProviderMode.valueOf(aiProviderMode).name }
                .getOrDefault(AiProviderMode.AUTO_HYBRID.name)
            val docRef = db.collection("users").document(uid)
                .collection("aiConfig").document("openrouter")
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "openRouterApiKey" to cleanKey,
                    "openRouterModel" to cleanModel,
                    "aiProviderMode" to cleanMode,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- Shared App-Wide OpenRouter Free Config (/appConfig/openrouter) ---

    fun observeSharedOpenRouterConfig(): Flow<SharedOpenRouterConfig?> = flow {
        val uid = cloudUid ?: run {
            emit(null)
            return@flow
        }
        val path = "appConfig/openrouter"
        emitAll(
            db.collection("appConfig").document("openrouter")
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) return@map null
                    val cfg = snapshot.toObject(
                        SharedOpenRouterConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    if (cfg != null) {
                        val current = localMirror.loadGboardFeaturePrefs()
                        val effectiveKey = if (cfg.enabled) cfg.openRouterApiKey.trim() else ""
                        val effectiveModel = cfg.defaultModel.trim().ifBlank { current.openRouterModel }
                        val updated = current.copy(
                            openRouterApiKey = effectiveKey,
                            openRouterModel = current.openRouterModel.ifBlank { effectiveModel }
                        )
                        if (updated != current) {
                            localMirror.saveGboardFeaturePrefs(updated)
                        }
                    }
                    cfg
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth?.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    emit(null)
                }
        )
    }

    suspend fun saveSharedOpenRouterConfig(
        openRouterApiKey: String,
        defaultModel: String,
        enabled: Boolean = true
    ): Result<Unit> {
        val docPath = "appConfig/openrouter"
        return try {
            val uid = requireUserId()
            val cleanKey = openRouterApiKey.trim().take(256)
            val cleanModel = defaultModel.trim().ifBlank { LocalKeyboardMirror.DEFAULT_OPENROUTER_MODEL }.take(128)
            db.collection("appConfig").document("openrouter")
                .set(
                    mapOf(
                        "openRouterApiKey" to cleanKey,
                        "defaultModel" to cleanModel,
                        "enabled" to enabled,
                        "updatedByUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            val current = localMirror.loadGboardFeaturePrefs()
            val updated = current.copy(
                openRouterApiKey = if (enabled) cleanKey else "",
                openRouterModel = cleanModel
            )
            localMirror.saveGboardFeaturePrefs(updated)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- Community Theme Gallery (/communityThemes/{themeId}) ---

    fun observeCommunityThemes(limit: Long = 40L): Flow<List<CommunityTheme>> = flow {
        cloudUid ?: run {
            emit(emptyList())
            return@flow
        }
        val path = "communityThemes"
        emitAll(
            db.collection("communityThemes")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit.coerceIn(1L, 50L))
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CommunityTheme::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun publishCommunityTheme(
        name: String,
        description: String,
        category: CommunityThemeCategory,
        settings: KeyboardSettings,
        featurePrefs: GboardFeaturePrefs
    ): Result<CommunityTheme> {
        var docPath = "communityThemes"
        return try {
            val user = auth?.currentUser ?: throw IllegalStateException("Hãy đăng nhập Google để đăng chủ đề.")
            val uid = user.uid
            val authorName = (user.displayName?.trim()?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")
                ?: "Thành viên LuminaKey").take(48)
            val cleanName = name.trim().take(48)
            require(cleanName.isNotEmpty()) { "Bạn chưa nhập tên chủ đề." }
            val cleanDesc = description.trim().take(160)

            val accentHex = if (HEX_COLOR_REGEX.matches(settings.customAccentHex)) settings.customAccentHex else "#38BDF8"
            val tintHex = featurePrefs.wallpaperTintHex.takeIf { HEX_COLOR_REGEX.matches(it) }
                ?: if (featurePrefs.customThemeDarkSurface) "#0F172A" else "#F2F7FC"
            val keyFillHex = featurePrefs.customKeyFillHex.takeIf { HEX_COLOR_REGEX.matches(it) }
                ?: if (featurePrefs.customThemeDarkSurface) "#1E293B" else "#FFFFFF"
            val keyTextHex = featurePrefs.customKeyTextHex.takeIf { HEX_COLOR_REGEX.matches(it) }
                ?: if (featurePrefs.customThemeDarkSurface) "#F8FAFC" else "#0F172A"

            val docRef = db.collection("communityThemes").document()
            docPath = docRef.path
            val payload = mapOf(
                "authorUid" to uid,
                "authorName" to authorName,
                "name" to cleanName,
                "description" to cleanDesc,
                "category" to category.name,
                "accentHex" to accentHex,
                "tintHex" to tintHex,
                "keyFillHex" to keyFillHex,
                "keyTextHex" to keyTextHex,
                "glassOpacity" to settings.glassOpacity.coerceIn(0.15, 0.95),
                "glassBlurDp" to featurePrefs.glassBlurDp.toDouble().coerceIn(0.0, 24.0),
                "darkSurface" to featurePrefs.customThemeDarkSurface,
                "keyShapeStyle" to KeyShapeStyle.fromRaw(featurePrefs.keyShapeStyle).name,
                "keyMaterialStyle" to KeyMaterialStyle.fromRaw(featurePrefs.keyMaterialStyle).name,
                "keyFontStyle" to KeyFontStyle.fromRaw(featurePrefs.keyFontStyle).name,
                "wallpaperPresetId" to featurePrefs.wallpaperPresetId.take(64),
                "likesCount" to 0L,
                "downloadsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(
                CommunityTheme(
                    id = docRef.id,
                    authorUid = uid,
                    authorName = authorName,
                    name = cleanName,
                    description = cleanDesc,
                    category = category.name,
                    accentHex = accentHex,
                    tintHex = tintHex,
                    keyFillHex = keyFillHex,
                    keyTextHex = keyTextHex,
                    glassOpacity = settings.glassOpacity.coerceIn(0.15, 0.95),
                    glassBlurDp = featurePrefs.glassBlurDp.toDouble().coerceIn(0.0, 24.0),
                    darkSurface = featurePrefs.customThemeDarkSurface,
                    keyShapeStyle = KeyShapeStyle.fromRaw(featurePrefs.keyShapeStyle).name,
                    keyMaterialStyle = KeyMaterialStyle.fromRaw(featurePrefs.keyMaterialStyle).name,
                    keyFontStyle = KeyFontStyle.fromRaw(featurePrefs.keyFontStyle).name,
                    wallpaperPresetId = featurePrefs.wallpaperPresetId.take(64)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCommunityThemeCounter(
        themeId: String,
        nextLikesCount: Long,
        nextDownloadsCount: Long
    ): Result<Unit> {
        if (themeId.startsWith("featured_")) return Result.success(Unit)
        var docPath = "communityThemes/$themeId"
        return try {
            requireUserId()
            val docRef = db.collection("communityThemes").document(themeId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "likesCount" to nextLikesCount.coerceAtLeast(0L),
                    "downloadsCount" to nextDownloadsCount.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCommunityTheme(themeId: String): Result<Unit> {
        if (themeId.startsWith("featured_")) return Result.success(Unit)
        var docPath = "communityThemes/$themeId"
        return try {
            requireUserId()
            val docRef = db.collection("communityThemes").document(themeId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun localShortcuts(): Flow<List<TextShortcut>> = callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            trySend(localMirror.loadShortcuts())
        }
        localMirror.registerChangeListener(listener)
        trySend(localMirror.loadShortcuts())
        awaitClose { localMirror.unregisterChangeListener(listener) }
    }.distinctUntilChanged()

    private fun requireValidShortcut(trigger: String, expansion: String) {
        require(trigger.trim().length in 1..24) { "Từ viết tắt cần dài từ 1 đến 24 ký tự." }
        require(expansion.trim().length in 1..300) { "Nội dung đầy đủ cần dài từ 1 đến 300 ký tự." }
    }

    private fun editLocalShortcuts(edit: (List<TextShortcut>) -> List<TextShortcut>): Result<Unit> = runCatching {
        localMirror.saveShortcuts(edit(localMirror.loadShortcuts()))
        localMirror.hasOfflineEdits = true
    }

    /** Không await: Firestore tự giữ lệnh ghi khi mất mạng, và listener thấy ngay bản trong bộ đệm. */
    private fun uploadOfflineEdits(uid: String) {
        if (!localMirror.hasOfflineEdits) return
        val user = db.collection("users").document(uid)
        user.collection("settings").document("profile").set(
            buildSettingsCreatePayload(uid, normalizeSettings(uid, localMirror.loadSettings()))
        )
        localMirror.loadShortcuts().forEach { item ->
            if (!item.id.startsWith("local_")) return@forEach
            val key = item.id.removePrefix("local_")
            val docId = if (key.toIntOrNull() != null) "seed_$key" else item.id
            user.collection("shortcuts").document(docId).set(
                mapOf(
                    "userId" to uid,
                    "trigger" to item.trigger,
                    "expansion" to item.expansion,
                    "category" to item.category,
                    "enabled" to item.enabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        localMirror.hasOfflineEdits = false
    }

    fun exportBackupJson(): String = localMirror.exportBackupJson()

    fun importBackupJson(json: String): Boolean = localMirror.importBackupJson(json)

    fun clearAllLearnedData() = localMirror.clearAllLearnedData()

    fun loadEmojiKitchenFavorites(): List<String> = localMirror.loadEmojiKitchenFavorites()

    fun toggleEmojiKitchenFavorite(pairKey: String): List<String> = localMirror.toggleEmojiKitchenFavorite(pairKey)
}
