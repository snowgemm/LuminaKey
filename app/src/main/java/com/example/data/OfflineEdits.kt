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
fun planOfflineWrites(edited: Set<String>, shortcuts: List<TextShortcut>, remoteIds: Set<String>, remoteHasSettings: Boolean): List<OfflineWrite> =
    buildList {
        // Bản cũ chỉ lưu một cờ, không lưu đã sửa gì: coi như cài đặt có đổi.
        if (edited.isEmpty() || OFFLINE_SETTINGS in edited) add(OfflineWrite(OFFLINE_SETTINGS, create = !remoteHasSettings))
        offlineShortcuts(edited, shortcuts).forEach { item ->
            val docId = remoteShortcutId(item.id)
            val exists = docId in remoteIds
            val onlyHere = item.id.startsWith(LOCAL_PREFIX)
            if (exists && (item.id in edited || !isUntouchedSeed(item))) add(OfflineWrite(docId, create = false, item))
            if (!exists && onlyHere) add(OfflineWrite(docId, create = true, item))
        }
    }

private fun isUntouchedSeed(item: TextShortcut): Boolean {
    val seed = DefaultVietnameseShortcuts.seeds.getOrNull(item.id.removePrefix(LOCAL_PREFIX).toIntOrNull() ?: -1) ?: return false
    return item.enabled && Triple(item.trigger, item.expansion, item.category) == Triple(seed.first, seed.second, seed.third.name)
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

    suspend fun upload(remote: OfflineRemote): Result<Unit> = oneAtATime.withLock {
        if (!store.hasOfflineEdits) return Result.success(Unit)
        try {
            val edited = store.offlineEditIds
            val shortcuts = store.loadShortcuts()
            val remoteIds = offlineShortcuts(edited, shortcuts).map { remoteShortcutId(it.id) }.filter { remote.hasShortcut(it) }.toSet()
            planOfflineWrites(edited, shortcuts, remoteIds, remote.hasSettings()).forEach { remote.write(it) }
            // Có sửa thêm trong lúc đang đưa lên thì để dành cho lượt sau.
            if (store.offlineEditIds == edited && store.loadShortcuts() == shortcuts) {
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
