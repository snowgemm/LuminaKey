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
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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
    private val localMirror: LocalKeyboardMirror,
    private val metaPrefs: SharedPreferences? = null
) {
    constructor(context: Context) : this(
        firestore = runCatching {
            FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id)).apply {
                runCatching {
                    firestoreSettings = FirebaseFirestoreSettings.Builder(firestoreSettings)
                        .setLocalCacheSettings(
                            PersistentCacheSettings.newBuilder()
                                .setSizeBytes(FIRESTORE_CACHE_BYTES)
                                .build()
                        )
                        .build()
                }
            }
        }.getOrNull(),
        localMirror = LocalKeyboardMirror(context.applicationContext),
        metaPrefs = context.applicationContext.getSharedPreferences(META_PREFS_NAME, Context.MODE_PRIVATE)
    )

    private val db: FirebaseFirestore
        get() = firestore ?: throw IllegalStateException("Bản cài này chưa bật đồng bộ.")

    private val auth get() = firebaseAuthOrNull()

    /** Null nghĩa là làm việc hoàn toàn trên máy. */
    private val cloudUid: String?
        get() = if (firestore == null) null else auth?.currentUser?.uid

    @Volatile
    private var settingsProfileExists: Boolean? = null

    @Volatile
    private var lastUploadedSettingsKey: String? = null

    @Volatile
    private var cachedAdminUid: String? = null

    @Volatile
    private var cachedAdminResult: Boolean = false

    @Volatile
    private var cachedAnnouncement: AppAnnouncement? = null

    @Volatile
    private var cachedControls: AppRemoteControls? = null

    private val uploadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val offlineUploader = OfflineEditsUploader(localMirror)

    /** Tăng sau mỗi lượt đưa lên, để màn hình thôi dùng bản trên máy. */
    private val uploadRounds = MutableStateFlow(0)

    private fun isOfflinePrivacyEnabled(): Boolean = localMirror.loadSettings().offlinePrivacyMode

    private fun settingsFingerprint(normalized: KeyboardSettings): String = listOf(
        normalized.userId,
        normalized.inputMethod,
        normalized.languageMode,
        normalized.themeMode,
        normalized.selectedPresetId,
        normalized.customAccentHex,
        normalized.glassOpacity,
        normalized.keyCornerRadiusDp,
        normalized.keyboardHeightScale,
        normalized.oneHandedMode,
        normalized.showNumberRow,
        normalized.autoSpellCheck,
        normalized.hapticFeedback,
        normalized.ecoBatteryMode,
        normalized.incognitoMode,
        normalized.offlinePrivacyMode
    ).joinToString("|")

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

    fun saveSettingsLocal(settings: KeyboardSettings) {
        val normalized = normalizeSettings(cloudUid.orEmpty(), settings)
        localMirror.saveSettings(normalized)
        if (cloudUid == null) {
            localMirror.markOfflineEdits(setOf(OFFLINE_SETTINGS))
        }
    }

    fun loadSavedLooks(): List<SavedLook> = localMirror.loadSavedLooks()

    fun saveLooks(looks: List<SavedLook>) = localMirror.saveLooks(looks)

    fun addLearnedWord(word: String): Map<String, Int> = localMirror.recordLearnedWord(word)

    fun clearLocalCache() {
        cachedAdminUid = null
        cachedAdminResult = false
        cachedAnnouncement = null
        cachedControls = null
        metaPrefs?.edit()?.clear()?.apply()
        localMirror.clearLocalCache()
    }

    fun observeSettings(): Flow<KeyboardSettings> = flow {
        val uid = cloudUid ?: run {
            emit(localMirror.loadSettings())
            return@flow
        }
        startOfflineUpload(uid)
        val path = "users/$uid/settings/profile"
        emitAll(
            db.collection("users").document(uid)
                .collection("settings").document("profile")
                .snapshots()
                .combine(uploadRounds) { snapshot, _ ->
                    settingsProfileExists = snapshot.exists()
                    // Thay đổi trên máy chưa lên mạng thì không để bản cũ trên mạng đè mất.
                    if (localMirror.hasOfflineEdits) return@combine localMirror.loadSettings()
                    val settings = snapshot.toObject(
                        KeyboardSettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: KeyboardSettings(userId = uid)
                    if (snapshot.exists()) {
                        lastUploadedSettingsKey = settingsFingerprint(normalizeSettings(uid, settings))
                    }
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
        startOfflineUpload(uid)
        val path = "users/$uid/shortcuts"
        val boundedLimit = limit.coerceIn(1L, MAX_RULE_QUERY_LIMIT)
        emitAll(
            db.collection("users").document(uid)
                .collection("shortcuts")
                .whereEqualTo("enabled", true)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(boundedLimit)
                .snapshots()
                .combine(uploadRounds) { snapshot, _ ->
                    if (localMirror.hasOfflineEdits || localMirror.hasUnuploadedCustomShortcuts()) {
                        startOfflineUpload(uid)
                        return@combine localMirror.loadShortcuts().filter { it.enabled }.take(boundedLimit.toInt())
                    }
                    val remoteActive = snapshot.toObjects(
                        TextShortcut::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    val merged = mergeRemoteShortcutsWithLocal(
                        remoteActive = remoteActive,
                        localAll = localMirror.loadShortcuts(),
                        remoteIncludesDisabled = false
                    )
                    localMirror.saveShortcuts(merged)
                    merged.filter { it.enabled }.take(boundedLimit.toInt())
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
        startOfflineUpload(uid)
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
                    if (category == null && !hasMore && !localMirror.hasOfflineEdits) {
                        val merged = mergeRemoteShortcutsWithLocal(
                            remoteActive = items,
                            localAll = localMirror.loadShortcuts(),
                            remoteIncludesDisabled = true
                        )
                        localMirror.saveShortcuts(merged)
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
        val sanitizedPreset = settings.selectedPresetId.trim().take(64).ifEmpty { DEFAULT_THEME_ID }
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
            localMirror.markOfflineEdits(setOf(OFFLINE_SETTINGS))
            return Result.success(Unit)
        }
        var docPath = "users/${auth?.currentUser?.uid ?: "unauthenticated"}/settings/profile"
        return try {
            val uid = requireUserId()
            val normalized = normalizeSettings(uid, settings)
            localMirror.saveSettings(normalized)

            val fingerprint = settingsFingerprint(normalized)
            if (settingsProfileExists == true && lastUploadedSettingsKey == fingerprint) {
                return Result.success(Unit)
            }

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
            lastUploadedSettingsKey = fingerprint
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
            // Đẩy hết thay đổi / gõ tắt tự tạo trên máy lên trước để không bị ghi đè bởi bộ mẫu mặc định.
            if (localMirror.hasOfflineEdits || localMirror.hasUnuploadedCustomShortcuts()) {
                offlineUploader.upload(firestoreRemote(uid))
                uploadRounds.update { it + 1 }
            }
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
            val created = TextShortcut(
                id = docRef.id,
                userId = uid,
                trigger = cleanTrigger,
                expansion = cleanExpansion,
                category = category.name,
                enabled = true
            )
            localMirror.saveShortcuts(listOf(created) + localMirror.loadShortcuts().filterNot { it.id == created.id })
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
            localMirror.saveShortcuts(
                localMirror.loadShortcuts().map { item ->
                    if (item.id == shortcutId) {
                        item.copy(
                            trigger = cleanTrigger,
                            expansion = cleanExpansion,
                            category = category.name,
                            enabled = enabled
                        )
                    } else item
                }
            )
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
            localMirror.saveShortcuts(
                localMirror.loadShortcuts().map { if (it.id == shortcutId) it.copy(enabled = enabled) else it }
            )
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
            localMirror.saveShortcuts(localMirror.loadShortcuts().filterNot { it.id == shortcutId })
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
            localMirror.markOfflineEdits(setOf(OFFLINE_SETTINGS))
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

    // --- Shared App-Wide OpenRouter Free Config (/appConfig/openrouter) ---

    /**
     * Emits the active Firebase Auth UID whenever sign-in or sign-out occurs (safe when auth == null).
     * Drives immediate sync of `/appConfig/openrouter` right after a new user signs in.
     */
    fun observeAuthUserId(): Flow<String?> = callbackFlow {
        val firebaseAuth = auth
        if (firebaseAuth == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val listener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { a ->
            trySend(a.currentUser?.uid)
        }
        firebaseAuth.addAuthStateListener(listener)
        trySend(firebaseAuth.currentUser?.uid)
        awaitClose { firebaseAuth.removeAuthStateListener(listener) }
    }

    fun observeSharedOpenRouterConfig(forceRefresh: Boolean = false): Flow<SharedOpenRouterConfig?> = flow {
        val uid = cloudUid ?: run {
            emit(null)
            return@flow
        }
        if (isOfflinePrivacyEnabled()) {
            emit(null)
            return@flow
        }
        val path = "appConfig/openrouter"
        val docRef = db.collection("appConfig").document("openrouter")

        fun applySnapshot(snapshot: DocumentSnapshot): SharedOpenRouterConfig? {
            if (!snapshot.exists()) return null
            val cfg = snapshot.toObject(
                SharedOpenRouterConfig::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            if (cfg != null) {
                val current = localMirror.loadGboardFeaturePrefs()
                val effectiveKey = if (cfg.enabled) cfg.openRouterApiKey.trim() else ""
                val effectiveModel = cfg.defaultModel.trim().ifBlank { current.openRouterModel }
                val updated = current.withSharedOpenRouterKey(effectiveKey).copy(
                    openRouterModel = current.openRouterModel.ifBlank { effectiveModel }
                )
                if (updated != current) {
                    localMirror.saveGboardFeaturePrefs(updated)
                }
            }
            return cfg
        }

        val cached = runCatching { docRef.get(Source.CACHE).await() }.getOrNull()
        val cachedCfg = cached?.let { applySnapshot(it) }
        if (cachedCfg != null) {
            emit(cachedCfg)
        }

        val nowMs = System.currentTimeMillis()
        val lastFetchMs = metaPrefs?.getLong(KEY_OPENROUTER_FETCH_MS, 0L) ?: 0L
        if (!forceRefresh && cachedCfg != null && nowMs - lastFetchMs < OPENROUTER_TTL_MS) {
            return@flow
        }

        try {
            val serverSnap = docRef.get(Source.SERVER).await()
            metaPrefs?.edit()?.putLong(KEY_OPENROUTER_FETCH_MS, nowMs)?.apply()
            emit(applySnapshot(serverSnap))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val firestoreError = generateSequence(e as Throwable) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            val exceptionToLog = firestoreError ?: e
            if (auth?.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, OperationType.GET, path)
            }
            if (cachedCfg == null) emit(null)
        }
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
            val updated = current.withSharedOpenRouterKey(if (enabled) cleanKey else "").copy(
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

    fun isCurrentUserAdminEmail(): Boolean {
        val user = auth?.currentUser ?: return false
        return isAppAdminEmail(user.email, user.isEmailVerified)
    }

    suspend fun checkCurrentUserIsAdmin(): Boolean {
        val user = auth?.currentUser ?: return false
        val uid = user.uid
        if (isAppAdminEmail(user.email, user.isEmailVerified)) {
            cachedAdminUid = uid
            cachedAdminResult = true
            return true
        }
        if (cachedAdminUid == uid) return cachedAdminResult
        val fs = firestore ?: return false
        val result = try {
            fs.collection("admins").document(uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
        cachedAdminUid = uid
        cachedAdminResult = result
        return result
    }

    suspend fun fetchAppAnnouncement(forceRefresh: Boolean = false): AppAnnouncement? {
        val fs = firestore ?: return null
        if (isOfflinePrivacyEnabled()) return null
        val docRef = fs.collection("appConfig").document("announcement")

        fun parseSnap(snap: DocumentSnapshot?): AppAnnouncement? =
            if (snap == null || !snap.exists()) null else AppAnnouncement(
                enabled = snap.getBoolean("enabled") ?: false,
                id = snap.getString("id").orEmpty().trim(),
                type = snap.getString("type").orEmpty().ifBlank { "info" },
                title = snap.getString("title").orEmpty().trim(),
                message = snap.getString("message").orEmpty().trim(),
                actionLabel = snap.getString("actionLabel").orEmpty().trim(),
                actionUrl = snap.getString("actionUrl").orEmpty().trim(),
                dismissible = snap.getBoolean("dismissible") ?: true,
                minVersionCode = (snap.getLong("minVersionCode") ?: 0L).toInt().coerceAtLeast(0),
                maxVersionCode = (snap.getLong("maxVersionCode") ?: 0L).toInt().coerceAtLeast(0)
            )

        val nowMs = System.currentTimeMillis()
        val lastFetchMs = metaPrefs?.getLong(KEY_ANNOUNCEMENT_FETCH_MS, 0L) ?: 0L
        if (!forceRefresh && nowMs - lastFetchMs < ANNOUNCEMENT_TTL_MS) {
            cachedAnnouncement?.let { return it }
            val fromCache = runCatching { docRef.get(Source.CACHE).await() }.getOrNull()
            if (fromCache != null) {
                return parseSnap(fromCache).also { cachedAnnouncement = it }
            }
        }
        return try {
            val snap = docRef.get(Source.SERVER).await()
            metaPrefs?.edit()?.putLong(KEY_ANNOUNCEMENT_FETCH_MS, nowMs)?.apply()
            parseSnap(snap).also { cachedAnnouncement = it }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            cachedAnnouncement ?: parseSnap(runCatching { docRef.get(Source.CACHE).await() }.getOrNull())
        }
    }

    suspend fun fetchAppRemoteControls(forceRefresh: Boolean = false): AppRemoteControls? {
        val fs = firestore ?: return null
        if (isOfflinePrivacyEnabled()) return null
        val docRef = fs.collection("appConfig").document("controls")

        fun parseSnap(snap: DocumentSnapshot?): AppRemoteControls? =
            if (snap == null || !snap.exists()) null else AppRemoteControls(
                aiEnabled = snap.getBoolean("aiEnabled") ?: true,
                communityEnabled = snap.getBoolean("communityEnabled") ?: true,
                minSupportedVersionCode = (snap.getLong("minSupportedVersionCode") ?: 0L).toInt().coerceAtLeast(0),
                defaultUpdateRepo = snap.getString("defaultUpdateRepo").orEmpty().trim(),
                maintenanceMessage = snap.getString("maintenanceMessage").orEmpty().trim()
            )

        val nowMs = System.currentTimeMillis()
        val lastFetchMs = metaPrefs?.getLong(KEY_CONTROLS_FETCH_MS, 0L) ?: 0L
        if (!forceRefresh && nowMs - lastFetchMs < CONTROLS_TTL_MS) {
            cachedControls?.let { return it }
            val fromCache = runCatching { docRef.get(Source.CACHE).await() }.getOrNull()
            if (fromCache != null) {
                return parseSnap(fromCache).also { cachedControls = it }
            }
        }
        return try {
            val snap = docRef.get(Source.SERVER).await()
            metaPrefs?.edit()?.putLong(KEY_CONTROLS_FETCH_MS, nowMs)?.apply()
            parseSnap(snap).also { cachedControls = it }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            cachedControls ?: parseSnap(runCatching { docRef.get(Source.CACHE).await() }.getOrNull())
        }
    }

    // --- Cross-Device Personal Dictionary Sync (/users/{userId}/dictionary/personal) ---

    fun lastPersonalDictionarySyncMs(): Long =
        metaPrefs?.getLong(KEY_PERSONAL_DICT_SYNC_MS, 0L) ?: 0L

    fun loadLocalPersonalDictionarySnapshot(): PersonalDictionarySnapshot =
        PersonalDictionarySnapshot(
            words = localMirror.loadLearnedWords(),
            keepRaw = localMirror.loadKeepRawWords(),
            blocked = localMirror.loadBlockedSuggestions(),
            deletedWords = localMirror.loadDeletedLearnedWords(),
            bigrams = localMirror.loadPersonalBigrams()
        ).bounded()

    /**
     * Đồng bộ từ đã học, từ giữ nguyên, từ chặn gợi ý và cặp từ hay gõ giữa các máy.
     * Tôn trọng chế độ Ẩn danh, Không dùng mạng và công tắc Đồng bộ từ đã học.
     * Chạy tối đa 1 lần mỗi 12 giờ nếu không có thay đổi cục bộ để tiết kiệm lượt đọc/ghi Firestore.
     */
    suspend fun syncPersonalDictionary(force: Boolean = false): PersonalDictionarySyncStatus {
        val uid = cloudUid ?: return PersonalDictionarySyncStatus.LocalOnly
        val settings = localMirror.loadSettings()
        if (settings.offlinePrivacyMode) {
            return PersonalDictionarySyncStatus.Paused("Đang bật Không dùng mạng")
        }
        if (settings.incognitoMode) {
            return PersonalDictionarySyncStatus.Paused("Đang bật Ẩn danh")
        }
        if (!localMirror.loadGboardFeaturePrefs().syncLearnedWordsEnabled) {
            return PersonalDictionarySyncStatus.LocalOnly
        }
        val nowMs = System.currentTimeMillis()
        val lastSyncMs = lastPersonalDictionarySyncMs()
        if (!force && !localMirror.isLearnedSyncDirty && lastSyncMs > 0L && nowMs - lastSyncMs < PERSONAL_DICT_TTL_MS) {
            return PersonalDictionarySyncStatus.Synced(lastSyncMs, localMirror.loadLearnedWords().size)
        }

        val docRef = db.collection("users").document(uid)
            .collection("dictionary").document("personal")
        return try {
            val remoteSnap = docRef.get(Source.SERVER).await()
            val remote = PersonalDictionarySnapshot.fromDocument(remoteSnap) ?: PersonalDictionarySnapshot()
            val local = loadLocalPersonalDictionarySnapshot()
            val merged = PersonalDictionarySnapshot.merge(local, remote)

            if (merged.words != local.words) {
                localMirror.saveLearnedWords(merged.words)
            }
            if (merged.keepRaw != local.keepRaw) {
                localMirror.saveKeepRawWords(merged.keepRaw)
            }
            if (merged.blocked != local.blocked) {
                localMirror.saveBlockedSuggestions(merged.blocked)
            }
            if (merged.bigrams != local.bigrams) {
                localMirror.savePersonalBigrams(merged.bigrams)
            }
            if (merged.deletedWords != local.deletedWords) {
                localMirror.saveDeletedLearnedWords(merged.deletedWords)
            }

            val needRemoteWrite = (!remoteSnap.exists() && !merged.isEmpty) ||
                (remoteSnap.exists() && merged != remote)
            if (needRemoteWrite) {
                if (!remoteSnap.exists()) {
                    docRef.set(merged.toFirestorePayload(uid, includeCreatedAt = true)).await()
                } else {
                    val updateMap = merged.toFirestorePayload(uid, includeCreatedAt = false) - "userId"
                    docRef.update(updateMap).await()
                }
            }
            localMirror.isLearnedSyncDirty = false
            metaPrefs?.edit()?.putLong(KEY_PERSONAL_DICT_SYNC_MS, nowMs)?.apply()
            PersonalDictionarySyncStatus.Synced(nowMs, merged.words.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                PersonalDictionarySyncStatus.Paused("Từ đã học đang lưu trên máy")
            } else {
                handleFirestoreError(e, OperationType.WRITE, docRef.path)
                PersonalDictionarySyncStatus.Paused("Chưa đồng bộ được, thử lại khi có mạng")
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            PersonalDictionarySyncStatus.Paused("Chưa đồng bộ được, thử lại khi có mạng")
        }
    }

    /** Null khi bản cài không có Firebase. */
    val communityStore: com.example.data.community.CommunityStore? by lazy {
        firestore?.let { fs ->
            com.example.data.community.FirestoreCommunityStore(
                db = fs,
                isAdmin = {
                    val uid = auth?.currentUser?.uid
                    isCurrentUserAdminEmail() || (uid != null && cachedAdminUid == uid && cachedAdminResult)
                },
                getLastActiveMs = { uid ->
                    metaPrefs?.getLong("${KEY_COMMUNITY_ACTIVE_PREFIX}$uid", 0L) ?: 0L
                },
                setLastActiveMs = { uid, ts ->
                    metaPrefs?.edit()?.putLong("${KEY_COMMUNITY_ACTIVE_PREFIX}$uid", ts)?.apply()
                },
                currentUid = { auth?.currentUser?.uid }
            )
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
        val before = localMirror.loadShortcuts()
        val after = edit(before)
        localMirror.saveShortcuts(after)
        localMirror.markOfflineEdits((after - before.toSet()).map { it.id }.toSet())
    }

    /** Chạy nền để màn hình có dữ liệu ngay; xong thì các luồng đang nghe tự lấy bản trên mạng. */
    private fun startOfflineUpload(uid: String) {
        if (!localMirror.hasOfflineEdits && !localMirror.hasUnuploadedCustomShortcuts()) return
        uploadScope.launch {
            offlineUploader.upload(firestoreRemote(uid)).onFailure { e ->
                if (e is Exception) handleFirestoreError(e, OperationType.WRITE, "users/$uid (thay đổi khi chưa đăng nhập)")
            }
            uploadRounds.update { it + 1 }
        }
    }

    private fun firestoreRemote(uid: String) = object : OfflineRemote {
        private val user = db.collection("users").document(uid)
        private val profile = user.collection("settings").document("profile")

        override suspend fun hasSettings() = profile.get(Source.SERVER).await().exists()

        override suspend fun hasShortcut(docId: String) =
            user.collection("shortcuts").document(docId).get(Source.SERVER).await().exists()

        override suspend fun write(change: OfflineWrite) {
            val item = change.shortcut
            val doc = if (item == null) profile else user.collection("shortcuts").document(change.docId)
            val fields: Map<String, Any> = if (item == null) {
                buildSettingsUpdatePayload(normalizeSettings(uid, localMirror.loadSettings()))
            } else {
                mapOf(
                    "trigger" to item.trigger,
                    "expansion" to item.expansion,
                    "category" to item.category,
                    "enabled" to item.enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            if (change.create) {
                doc.set(fields + mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                doc.update(fields).await()
            }
        }
    }

    fun exportBackupJson(): String = localMirror.exportBackupJson()

    fun importBackupJson(json: String): Boolean = localMirror.importBackupJson(json)

    fun backupSummary(): LocalKeyboardMirror.BackupSummary = localMirror.backupSummary()

    fun loadIgnoredUpdateVersion(): String = localMirror.loadIgnoredUpdateVersion()

    fun saveIgnoredUpdateVersion(version: String) = localMirror.saveIgnoredUpdateVersion(version)

    fun loadDismissedAnnouncementId(): String = localMirror.loadDismissedAnnouncementId()

    fun saveDismissedAnnouncementId(id: String) = localMirror.saveDismissedAnnouncementId(id)

    fun clearAllLearnedData() = localMirror.clearAllLearnedData()

    fun loadEmojiKitchenFavorites(): List<String> = localMirror.loadEmojiKitchenFavorites()

    fun toggleEmojiKitchenFavorite(pairKey: String): List<String> = localMirror.toggleEmojiKitchenFavorite(pairKey)

    companion object {
        private const val META_PREFS_NAME = "lumina_firebase_meta"
        private const val KEY_OPENROUTER_FETCH_MS = "openrouter_fetch_ms"
        private const val KEY_ANNOUNCEMENT_FETCH_MS = "announcement_fetch_ms"
        private const val KEY_CONTROLS_FETCH_MS = "controls_fetch_ms"
        private const val KEY_PERSONAL_DICT_SYNC_MS = "personal_dict_sync_ms"
        private const val KEY_COMMUNITY_ACTIVE_PREFIX = "community_active_ms_"
        private const val OPENROUTER_TTL_MS = 30L * 60L * 1000L
        private const val ANNOUNCEMENT_TTL_MS = 30L * 60L * 1000L
        private const val CONTROLS_TTL_MS = 60L * 60L * 1000L
        private const val PERSONAL_DICT_TTL_MS = 12L * 60L * 60L * 1000L
        private const val FIRESTORE_CACHE_BYTES = 40L * 1024L * 1024L

        val APP_ADMIN_EMAILS: Set<String> = setOf(
            "drakevnmc1@gmail.com",
            "sn2429490@gmail.com"
        )

        fun isAppAdminEmail(email: String?, emailVerified: Boolean): Boolean {
            if (!emailVerified || email.isNullOrBlank()) return false
            return email.trim().lowercase() in APP_ADMIN_EMAILS
        }
    }
}
