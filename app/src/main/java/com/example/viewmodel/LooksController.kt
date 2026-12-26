package com.example.viewmodel

import android.content.Context
import android.net.Uri
import com.example.data.ClipboardImageStore
import com.example.data.CustomFontEntry
import com.example.data.CustomFontStore
import com.example.data.DayNightMode
import com.example.data.GboardFeaturePrefs
import com.example.data.KeySoundStore
import com.example.data.KeyboardRepository
import com.example.data.KeyboardSettings
import com.example.data.LookFile
import com.example.data.PlainFailure
import com.example.data.SavedLook
import com.example.data.withLookOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Giao diện đã lưu trên máy và các tệp người dùng đưa vào (ảnh, font, tiếng). */
class LooksController(
    private val repository: KeyboardRepository,
    private val scope: CoroutineScope,
    private val say: (String) -> Unit
) {
    private val _looks = MutableStateFlow(repository.loadSavedLooks())
    val looks: StateFlow<List<SavedLook>> = _looks.asStateFlow()

    internal fun reload() {
        _looks.value = repository.loadSavedLooks()
    }

    private fun store(next: List<SavedLook>) {
        _looks.value = next
        repository.saveLooks(next)
    }

    fun save(name: String, settings: KeyboardSettings, prefs: GboardFeaturePrefs): SavedLook {
        val look = SavedLook.of(name, settings, prefs)
        store(listOf(look) + _looks.value)
        say("Đã lưu \"${look.name}\" vào mục Của bạn.")
        return look
    }

    fun rename(id: String, name: String) {
        val clean = name.trim().take(SavedLook.MAX_NAME)
        if (clean.isNotEmpty()) store(_looks.value.map { if (it.id == id) it.copy(name = clean) else it })
    }

    fun duplicate(id: String) {
        val at = _looks.value.indexOfFirst { it.id == id }
        val source = _looks.value.getOrNull(at) ?: return
        val copy = source.copy(id = SavedLook.newId(), name = "${source.name} (bản sao)".take(SavedLook.MAX_NAME))
        store(_looks.value.toMutableList().apply { add(at + 1, copy) })
    }

    fun delete(id: String) = store(_looks.value.filterNot { it.id == id })

    fun export(context: Context, uri: Uri, looks: List<SavedLook>) = work("Chưa ghi được tệp. Thử chọn chỗ khác nhé.") {
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: throw PlainFailure("Chưa ghi được tệp. Thử chọn chỗ khác nhé.")
        out.use { LookFile.write(looks, it) }
        ({ say(if (looks.size == 1) "Đã xuất \"${looks[0].name}\" ra tệp." else "Đã xuất ${looks.size} giao diện ra tệp.") })
    }

    fun import(context: Context, uri: Uri, onFonts: () -> Unit) = work("Không mở được tệp này. Thử tệp khác nhé.") {
        val input = context.contentResolver.openInputStream(uri) ?: throw PlainFailure("Không mở được tệp này. Thử tệp khác nhé.")
        val added = input.use { LookFile.read(context, it) }
        ({
            store(added + _looks.value)
            onFonts()
            say(if (added.size == 1) "Đã thêm \"${added[0].name}\"." else "Đã thêm ${added.size} giao diện.")
        })
    }

    fun importPhoto(context: Context, uri: Uri, onReady: (String) -> Unit) = work("Không mở được ảnh này. Thử ảnh khác nhé.") {
        val path = ClipboardImageStore.saveWallpaperFromUri(context, uri) ?: throw PlainFailure("Không mở được ảnh này. Thử ảnh khác nhé.")
        ({ onReady(path) })
    }

    fun importFont(context: Context, uri: Uri, onReady: (CustomFontEntry) -> Unit) = work("Không dùng được tệp font này. Thử tệp khác nhé.") {
        val entry = CustomFontStore.importFont(context, uri).getOrElse { throw if (it is IllegalArgumentException) PlainFailure(it.message.orEmpty()) else it }
        ({ onReady(entry) })
    }

    fun importSound(context: Context, uri: Uri, onReady: (KeySoundStore.Entry) -> Unit) = work("Không mở được tệp này. Thử tệp khác nhé.") {
        val entry = KeySoundStore.import(context, uri)
        ({ onReady(entry) })
    }

    /** Dọn ảnh và tiếng không giao diện nào còn dùng. Gọi lúc mở app, khi chưa có gì để hoàn tác. */
    fun dropUnusedFiles(context: Context, prefs: GboardFeaturePrefs) {
        val photos = _looks.value.mapTo(HashSet()) { it.prefs.wallpaperImagePath } + prefs.wallpaperImagePath
        scope.launch(Dispatchers.IO) {
            runCatching { ClipboardImageStore.keepOnlyWallpapers(context, photos) }
            runCatching { KeySoundStore.keepOnly(context, prefs.keys.soundPath) }
        }
    }

    /** [action] chạy ngoài luồng chính và trả về bước cuối để chạy trên luồng chính. Lỗi thì chỉ báo, không đổi gì. */
    private fun work(failure: String, action: () -> (() -> Unit)) {
        scope.launch {
            try {
                withContext(Dispatchers.IO) { action() }()
            } catch (e: CancellationException) {
                throw e
            } catch (e: PlainFailure) {
                say(e.message ?: failure)
            } catch (_: Exception) {
                say(failure)
            } catch (_: OutOfMemoryError) {
                say(failure)
            }
        }
    }
}

/** Dùng một giao diện bằng tay thì ngừng tự đổi ngày đêm, nếu không nó sẽ bị thay ngay. */
fun GboardFeaturePrefs.wearing(look: GboardFeaturePrefs): GboardFeaturePrefs =
    withLookOf(look).let { it.copy(keys = it.keys.copy(dayNightMode = DayNightMode.OFF.name)) }
