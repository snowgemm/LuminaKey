package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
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

class KeyboardRepository(
    private val db: FirebaseFirestore,
    private val localMirror: LocalKeyboardMirror
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        localMirror = LocalKeyboardMirror(context.applicationContext)
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Vui lòng đăng nhập bằng Google trước khi đồng bộ đám mây.")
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

    fun clearUnpinnedClipboardItems(): List<ClipboardItem> =
        localMirror.clearUnpinnedClipboardItems()

    fun loadGboardFeaturePrefs(): GboardFeaturePrefs = localMirror.loadGboardFeaturePrefs()

    fun saveGboardFeaturePrefs(prefs: GboardFeaturePrefs) = localMirror.saveGboardFeaturePrefs(prefs)

    fun clearLocalCache() = localMirror.clearLocalCache()

    fun observeSettings(): Flow<KeyboardSettings> = flow {
        val uid = requireUserId()
        val path = "users/$uid/settings/profile"
        emitAll(
            db.collection("users").document(uid)
                .collection("settings").document("profile")
                .snapshots()
                .map { snapshot ->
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
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeShortcuts(): Flow<List<TextShortcut>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/shortcuts"
        emitAll(
            db.collection("users").document(uid)
                .collection("shortcuts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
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
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeThemes(): Flow<List<CustomThemePreset>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/themes"
        emitAll(
            db.collection("users").document(uid)
                .collection("themes")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomThemePreset::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveSettings(settings: KeyboardSettings): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/settings/profile"
        return try {
            val uid = requireUserId()
            val sanitizedAccent = if (HEX_COLOR_REGEX.matches(settings.customAccentHex)) {
                settings.customAccentHex
            } else {
                "#0E7490"
            }
            val sanitizedPreset = settings.selectedPresetId.trim().take(64).ifEmpty { "arctic_crystal" }
            val normalized = settings.copy(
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
            localMirror.saveSettings(normalized)

            val docRef = db.collection("users").document(uid)
                .collection("settings").document("profile")
            docPath = docRef.path
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val updatePayload = mapOf(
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
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf(
                    "userId" to uid,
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
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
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
        var colPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/shortcuts"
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
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/shortcuts"
        return try {
            val uid = requireUserId()
            val cleanTrigger = trigger.trim()
            val cleanExpansion = expansion.trim()
            require(cleanTrigger.length in 1..24) { "Từ gõ tắt phải dài từ 1 đến 24 ký tự." }
            require(cleanExpansion.length in 1..300) { "Nội dung thay thế phải dài từ 1 đến 300 ký tự." }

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
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/shortcuts/$shortcutId"
        return try {
            val uid = requireUserId()
            val cleanTrigger = trigger.trim()
            val cleanExpansion = expansion.trim()
            require(shortcutId.isNotBlank()) { "Thiếu mã phím tắt." }
            require(cleanTrigger.length in 1..24) { "Từ gõ tắt phải dài từ 1 đến 24 ký tự." }
            require(cleanExpansion.length in 1..300) { "Nội dung thay thế phải dài từ 1 đến 300 ký tự." }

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
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/shortcuts/$shortcutId"
        return try {
            val uid = requireUserId()
            require(shortcutId.isNotBlank()) { "Thiếu mã phím tắt." }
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
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/shortcuts/$shortcutId"
        return try {
            val uid = requireUserId()
            require(shortcutId.isNotBlank()) { "Thiếu mã phím tắt." }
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

    suspend fun addCustomTheme(
        name: String,
        accentHex: String,
        tintHex: String,
        glassOpacity: Double,
        darkSurface: Boolean
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/themes"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            require(cleanName.length in 1..40) { "Tên chủ đề phải dài từ 1 đến 40 ký tự." }
            require(HEX_COLOR_REGEX.matches(accentHex)) { "Mã màu nhấn không hợp lệ (#RRGGBB)." }
            require(HEX_COLOR_REGEX.matches(tintHex)) { "Mã màu kính không hợp lệ (#RRGGBB)." }

            val docRef = db.collection("users").document(uid).collection("themes").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "accentHex" to accentHex,
                    "tintHex" to tintHex,
                    "glassOpacity" to glassOpacity.coerceIn(0.15, 0.95),
                    "darkSurface" to darkSurface,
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

    suspend fun deleteCustomTheme(themeId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/themes/$themeId"
        return try {
            val uid = requireUserId()
            require(themeId.isNotBlank()) { "Thiếu mã chủ đề." }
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
}
