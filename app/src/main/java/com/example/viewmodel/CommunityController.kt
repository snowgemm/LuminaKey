package com.example.viewmodel

import com.example.data.CommunityTheme
import com.example.data.CommunityThemeCategory
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyFontStyle
import com.example.data.KeyMaterialStyle
import com.example.data.KeyShapeStyle
import com.example.data.KeyboardSettings
import com.example.data.PlainFailure
import com.example.data.community.CommunityStats
import com.example.data.community.CommunityStore
import com.example.data.community.DownloadProgress
import com.example.data.community.PhotoPack
import com.example.data.community.SharedLook
import com.example.data.community.SharedLookCodec
import com.example.data.community.cachedPhotoFile
import com.example.data.community.cachedPhotoPathIfPresent
import com.example.data.community.downloadPhoto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Dùng giao diện vừa tải theo cách nào. */
enum class UseAs { ALL, COLORS, EDIT }

data class CommunityState(
    val items: List<SharedLook> = emptyList(),
    val stats: CommunityStats = CommunityStats(),
    val loading: Boolean = false,
    val loadFailed: Boolean = false,
    val offline: Boolean = false,
    val liked: Set<String> = emptySet(),
    val downloading: String? = null,
    val progress: DownloadProgress? = null,
    val publishing: Boolean = false,
    val previewPhotos: Map<String, String> = emptyMap()
)

/**
 * Trạng thái mục Cộng đồng. [store] null nghĩa là bản cài không có Firebase.
 * [savePhoto] ghi ảnh đã tải thành ảnh nền trên máy và trả về đường dẫn.
 */
class CommunityController(
    val store: CommunityStore?,
    private val scope: CoroutineScope,
    private val online: () -> Boolean,
    private val savePhoto: (ByteArray) -> String,
    private val say: (String) -> Unit,
    private val cacheDir: File? = null
) {
    private val _state = MutableStateFlow(CommunityState())
    val state: StateFlow<CommunityState> = _state.asStateFlow()
    private var download: Job? = null
    private var previewPrefetchJob: Job? = null
    private val countedDownloads = HashSet<String>()

    val configured: Boolean get() = store != null
    val uid: String? get() = store?.uid

    /** Đọc lúc mở và lúc kéo để làm mới, không có trình nghe thường trực. */
    fun refresh() {
        val store = store ?: return
        if (store.uid == null || _state.value.loading) return
        if (!online()) {
            _state.update { it.copy(offline = true) }
            return
        }
        _state.update { it.copy(loading = true, loadFailed = false, offline = false) }
        scope.launch {
            quietly { store.markActive() }
            val items = quietly { store.list() }
            val existingCached = (items ?: _state.value.items).mapNotNull { item ->
                cachedPhotoPathIfPresent(cacheDir, item)?.let { item.id to it }
            }.toMap()
            _state.update {
                it.copy(
                    items = items ?: it.items,
                    loadFailed = items == null,
                    previewPhotos = it.previewPhotos + existingCached
                )
            }
            val stats = quietly { store.stats() } ?: CommunityStats()
            _state.update { it.copy(stats = stats, loading = false) }
            if (items != null) {
                prefetchPreviewPhotos(store, items)
            }
        }
    }

    fun open(item: SharedLook) {
        val store = store ?: return
        scope.launch {
            val liked = quietly { store.liked(item.id) }
            if (liked != null) {
                _state.update { it.copy(liked = if (liked) it.liked + item.id else it.liked - item.id) }
            }
        }
        ensurePreviewPhoto(item)
    }

    fun ensurePreviewPhoto(item: SharedLook) {
        val store = store ?: return
        val dir = cacheDir ?: return
        if (item.photoParts <= 0 || item.id.isBlank()) return
        if (_state.value.previewPhotos.containsKey(item.id)) return
        val already = cachedPhotoPathIfPresent(dir, item)
        if (already != null) {
            _state.update { it.copy(previewPhotos = it.previewPhotos + (item.id to already)) }
            return
        }
        if (!online()) return
        scope.launch(Dispatchers.IO) {
            quietly {
                downloadPhoto(store, item, online, cacheDir = dir) {}
                val target = cachedPhotoFile(dir, item)
                if (target.isFile && target.length() > 0L) {
                    _state.update { it.copy(previewPhotos = it.previewPhotos + (item.id to target.absolutePath)) }
                }
            }
        }
    }

    private fun prefetchPreviewPhotos(store: CommunityStore, items: List<SharedLook>) {
        val dir = cacheDir ?: return
        previewPrefetchJob?.cancel()
        previewPrefetchJob = scope.launch(Dispatchers.IO) {
            val pending = items.filter { it.photoParts > 0 && cachedPhotoPathIfPresent(dir, it) == null }.take(12)
            for (item in pending) {
                if (!online()) break
                quietly {
                    downloadPhoto(store, item, online, cacheDir = dir) {}
                    val target = cachedPhotoFile(dir, item)
                    if (target.isFile && target.length() > 0L) {
                        _state.update { it.copy(previewPhotos = it.previewPhotos + (item.id to target.absolutePath)) }
                    }
                }
            }
        }
    }

    fun toggleLike(item: SharedLook) {
        val like = item.id !in _state.value.liked
        act("Chưa ghi được lượt thích. Thử lại nhé.") { store ->
            store.setLike(item.id, like)
            _state.update { s ->
                s.copy(
                    liked = if (like) s.liked + item.id else s.liked - item.id,
                    items = s.items.map { if (it.id == item.id) it.copy(theme = it.theme.copy(likesCount = (it.theme.likesCount + if (like) 1 else -1).coerceAtLeast(0))) else it }
                )
            }
        }
    }

    fun report(item: SharedLook) = act("Chưa gửi được báo cáo. Thử lại nhé.") { store ->
        store.report(item.id)
        say("Đã gửi báo cáo. Cảm ơn bạn.")
    }

    fun delete(item: SharedLook) = act("Chưa gỡ được giao diện. Thử lại nhé.") { store ->
        store.delete(item)
        _state.update { s -> s.copy(items = s.items.filterNot { it.id == item.id }) }
        say("Đã gỡ khỏi cộng đồng.")
    }

    /** Tải xong mới gọi [apply] với đường dẫn ảnh (rỗng nếu giao diện không có ảnh riêng). */
    fun download(item: SharedLook, apply: (photoPath: String) -> Unit) {
        val store = store ?: return
        download?.cancel()
        _state.update { it.copy(downloading = item.id, progress = null) }
        download = scope.launch {
            try {
                val bytes = downloadPhoto(store, item, online, cacheDir = cacheDir) { p -> _state.update { it.copy(progress = p) } }
                val path = if (bytes == null) "" else withContext(Dispatchers.IO) { savePhoto(bytes) }
                apply(path)
                if (quietly { store.countDownload(item.id) } != null && countedDownloads.add(item.id)) {
                    _state.update { s ->
                        s.copy(
                            items = s.items.map {
                                if (it.id == item.id) it.copy(theme = it.theme.copy(downloadsCount = it.theme.downloadsCount + 1)) else it
                            },
                            stats = s.stats.copy(downloads = s.stats.downloads?.plus(1L))
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                say((e as? PlainFailure)?.message ?: "Chưa tải được giao diện. Thử lại nhé.")
            }
            _state.update { it.copy(downloading = null, progress = null) }
        }
    }

    fun cancelDownload() {
        download?.cancel()
        _state.update { it.copy(downloading = null, progress = null) }
    }

    fun publish(name: String, note: String, category: CommunityThemeCategory, author: String, settings: KeyboardSettings, prefs: GboardFeaturePrefs, done: () -> Unit) {
        val store = store ?: return
        if (_state.value.publishing) return
        if (!online()) {
            say("Đang mất mạng nên chưa đăng được. Thử lại nhé.")
            return
        }
        _state.update { it.copy(publishing = true) }
        scope.launch {
            try {
                val look = SharedLookCodec.encode(name, settings, prefs)
                val photo = withContext(Dispatchers.IO) { SharedLookCodec.ownPhoto(prefs)?.let { PhotoPack.encode(it) } }
                store.publish(legacyFields(name, note, category, author, settings, prefs), look, photo)
                say("Đã đăng \"$name\" lên cộng đồng.")
                done()
                _state.update { it.copy(publishing = false, loading = false) }
                refresh()
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                say("Mạng chậm quá nên chưa đăng được. Thử lại nhé.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                say((e as? PlainFailure)?.message ?: "Chưa đăng được giao diện. Thử lại nhé.")
            }
            _state.update { it.copy(publishing = false) }
        }
    }

    private fun act(failure: String, block: suspend (CommunityStore) -> Unit) {
        val store = store ?: return
        if (!online()) {
            say("Đang mất mạng. Thử lại khi có mạng nhé.")
            return
        }
        scope.launch {
            if (quietly { block(store) } == null) say(failure)
        }
    }

    private suspend fun <T> quietly(block: suspend () -> T): T? = try {
        block()
    } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
        null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    companion object {
        private val HEX = Regex("^#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?$")

        /** Các trường cũ vẫn được điền để bản app cũ mở được giao diện mới. */
        fun legacyFields(name: String, note: String, category: CommunityThemeCategory, author: String, settings: KeyboardSettings, prefs: GboardFeaturePrefs): CommunityTheme {
            val dark = prefs.customThemeDarkSurface
            fun hex(value: String, fallback: String) = value.takeIf { HEX.matches(it) } ?: fallback
            return CommunityTheme(
                authorName = author.trim().take(48).ifBlank { "Thành viên LuminaKey" },
                name = name.trim().take(48),
                description = note.trim().take(160),
                category = category.name,
                accentHex = hex(settings.customAccentHex, "#38BDF8"),
                tintHex = hex(prefs.wallpaperTintHex, if (dark) "#0F172A" else "#F2F7FC"),
                keyFillHex = hex(prefs.customKeyFillHex, if (dark) "#1E293B" else "#FFFFFF"),
                keyTextHex = hex(prefs.customKeyTextHex, if (dark) "#F8FAFC" else "#0F172A"),
                glassOpacity = settings.glassOpacity.coerceIn(0.15, 0.95),
                glassBlurDp = prefs.glassBlurDp.toDouble().coerceIn(0.0, 24.0),
                darkSurface = dark,
                keyShapeStyle = KeyShapeStyle.fromRaw(prefs.keyShapeStyle).name,
                keyMaterialStyle = KeyMaterialStyle.fromRaw(prefs.keyMaterialStyle).name,
                keyFontStyle = KeyFontStyle.fromRaw(prefs.keyFontStyle).sharedName,
                wallpaperPresetId = prefs.wallpaperPresetId.take(64)
            )
        }
    }
}

internal fun isOnline(context: android.content.Context): Boolean {
    val net = context.getSystemService(android.net.ConnectivityManager::class.java) ?: return true
    val caps = net.getNetworkCapabilities(net.activeNetwork) ?: return false
    return caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

internal fun writeDownloadedPhoto(cache: File, adopt: (File) -> String, bytes: ByteArray): String {
    val temp = File.createTempFile("community", ".webp", cache)
    return try {
        temp.writeBytes(bytes)
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeFile(temp.path, bounds)
        if (bounds.outWidth <= 0) throw PlainFailure("Ảnh này không đúng định dạng nên đã bỏ.")
        adopt(temp)
    } finally {
        temp.delete()
    }
}
