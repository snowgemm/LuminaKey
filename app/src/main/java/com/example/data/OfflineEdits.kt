package com.example.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Dấu cho biết cài đặt chung đã đổi khi chưa đăng nhập; các dấu còn lại là id của gõ tắt. */
const val OFFLINE_SETTINGS = "settings"
private const val LOCAL_PREFIX = "local_"

/** Việc cần làm với một tài liệu trên mạng. [shortcut] null là cài đặt chung. */
data class OfflineWrite(val docId: String, val create: Boolean, val shortcut: TextShortcut? = null)

/** Tên tài liệu trên mạng của một gõ tắt lưu trên máy. */
fun remoteShortcutId(localId: String): String {
    val key = localId.removePrefix(LOCAL_PREFIX)
    return if (localId.startsWith(LOCAL_PREFIX) && key.toIntOrNull() != null) "seed_$key" else localId
}

/** Gõ tắt có thể cần đưa lên: chỉ có trên máy, hoặc đã sửa khi chưa đăng nhập. */
fun offlineShortcuts(edited: Set<String>, shortcuts: List<TextShortcut>): List<TextShortcut> =
    shortcuts.filter { it.id.startsWith(LOCAL_PREFIX) || it.id in edited }

/**
 * Tài liệu chưa có thì tạo, có rồi thì chỉ cập nhật thứ người dùng đã sửa.
 * Mẫu có sẵn chưa ai sửa không được ghi đè bản trên mạng.
 */
fun planOfflineWrites(
    edited: Set<String>,
    shortcuts: List<TextShortcut>,
    remoteIds: Set<String>,
    remoteHasSettings: Boolean,
    includeSettings: Boolean = true
): List<OfflineWrite> =
    buildList {
        // Bản cũ chỉ lưu một cờ, không lưu đã sửa gì: coi như cài đặt có đổi.
        if (includeSettings && (edited.isEmpty() || OFFLINE_SETTINGS in edited)) {
            add(OfflineWrite(OFFLINE_SETTINGS, create = !remoteHasSettings))
        }
        offlineShortcuts(edited, shortcuts).forEach { item ->
            val docId = remoteShortcutId(item.id)
            val exists = docId in remoteIds
            val onlyHere = item.id.startsWith(LOCAL_PREFIX)
            if (exists && (item.id in edited || !isUntouchedSeed(item))) add(OfflineWrite(docId, create = false, item))
            if (!exists && onlyHere) add(OfflineWrite(docId, create = true, item))
        }
    }

internal fun isUntouchedSeed(item: TextShortcut): Boolean {
    val seed = DefaultVietnameseShortcuts.seeds.getOrNull(item.id.removePrefix(LOCAL_PREFIX).toIntOrNull() ?: -1) ?: return false
    return item.enabled && Triple(item.trigger, item.expansion, item.category) == Triple(seed.first, seed.second, seed.third.name)
}

/** Còn mẫu gõ tắt tự tạo trên máy (không phải mẫu mặc định nguyên bản) chưa lên mạng. */
fun hasUnuploadedLocalShortcuts(shortcuts: List<TextShortcut>): Boolean =
    shortcuts.any { it.id.startsWith(LOCAL_PREFIX) && !isUntouchedSeed(it) }

/**
 * Hợp nhất danh sách gõ tắt từ máy chủ với bản lưu trên máy mà không làm mất:
 * - Gõ tắt tự tạo trên máy (`local_*`) chưa kịp đẩy lên mạng.
 * - Gõ tắt đang tắt (`enabled == false`) khi luồng nghe chỉ lọc mẫu đang bật.
 * - Gõ tắt trên máy khi máy chủ trả về rỗng tạm thời (sau cập nhật hoặc chưa có cache).
 */
fun mergeRemoteShortcutsWithLocal(
    remoteActive: List<TextShortcut>,
    localAll: List<TextShortcut>,
    remoteIncludesDisabled: Boolean = false
): List<TextShortcut> {
    if (remoteActive.isEmpty()) {
        if (!remoteIncludesDisabled) {
            // Luồng lọc enabled==true trả về rỗng: giữ nguyên các mẫu tắt và mẫu tự tạo cục bộ.
            val preserved = localAll.filter { !it.enabled || (it.id.startsWith(LOCAL_PREFIX) && !isUntouchedSeed(it)) }
            if (preserved.isNotEmpty()) return preserved
            // Nếu chỉ có mẫu cục bộ tùy chỉnh hoặc không có tín hiệu xóa chủ động, giữ mẫu cục bộ để không mất dữ liệu sau khi cập nhật.
            if (localAll.any { !isUntouchedSeed(it) }) return localAll
        } else {
            val unsyncedLocal = localAll.filter { it.id.startsWith(LOCAL_PREFIX) && !isUntouchedSeed(it) }
            if (unsyncedLocal.isNotEmpty()) return unsyncedLocal
        }
        return remoteActive
    }

    val remoteIds = remoteActive.map { it.id }.toSet()
    val remoteKeys = remoteActive.map { it.trigger.trim().lowercase() to it.expansion.trim() }.toSet()

    val preservedLocal = localAll.filter { local ->
        if (local.id in remoteIds) return@filter false
        val isUnsyncedCustom = local.id.startsWith(LOCAL_PREFIX) && !isUntouchedSeed(local) &&
            (local.trigger.trim().lowercase() to local.expansion.trim()) !in remoteKeys
        val isLocalDisabled = !remoteIncludesDisabled && !local.enabled
        isUnsyncedCustom || isLocalDisabled
    }

    return remoteActive + preservedLocal
}

/** Nơi giữ thay đổi chưa đưa lên. */
interface OfflineEditsStore {
    var hasOfflineEdits: Boolean
    var offlineEditIds: Set<String>
    fun loadShortcuts(): List<TextShortcut>
}

interface OfflineRemote {
    suspend fun hasSettings(): Boolean
    suspend fun hasShortcut(docId: String): Boolean
    suspend fun write(change: OfflineWrite)
}

/** Mỗi lúc chỉ một lượt đưa lên. Hỏng giữa chừng thì giữ nguyên dấu để lần sau làm lại. */
class OfflineEditsUploader(private val store: OfflineEditsStore) {
    private val oneAtATime = Mutex()
    private val uploadedOrphanSignatures = mutableSetOf<String>()

    private fun shortcutSignature(item: TextShortcut): String =
        "${item.id}|${item.trigger}|${item.expansion}|${item.enabled}|${item.category}"

    suspend fun upload(remote: OfflineRemote): Result<Unit> = oneAtATime.withLock {
        val shortcutsSnapshot = store.loadShortcuts()
        val pendingOrphans = shortcutsSnapshot.filter {
            it.id.startsWith(LOCAL_PREFIX) &&
                !isUntouchedSeed(it) &&
                shortcutSignature(it) !in uploadedOrphanSignatures
        }
        val includeSettings = store.hasOfflineEdits
        if (!includeSettings && pendingOrphans.isEmpty()) return Result.success(Unit)
        try {
            val edited = if (includeSettings) store.offlineEditIds else emptySet()
            val targetShortcuts = if (includeSettings) shortcutsSnapshot else pendingOrphans
            val remoteIds = offlineShortcuts(edited, targetShortcuts)
                .map { remoteShortcutId(it.id) }
                .filter { remote.hasShortcut(it) }
                .toSet()
            val remoteHasSettings = if (includeSettings) remote.hasSettings() else true
            val writes = planOfflineWrites(edited, targetShortcuts, remoteIds, remoteHasSettings, includeSettings)
            writes.forEach { remote.write(it) }
            writes.mapNotNull { it.shortcut }
                .filter { it.id.startsWith(LOCAL_PREFIX) }
                .forEach { uploadedOrphanSignatures += shortcutSignature(it) }
            // Có sửa thêm trong lúc đang đưa lên thì để dành cho lượt sau.
            if (store.hasOfflineEdits && store.offlineEditIds == edited && store.loadShortcuts() == shortcutsSnapshot) {
                store.offlineEditIds = emptySet()
                store.hasOfflineEdits = false
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
