package com.example.data

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import android.util.LruCache
import androidx.compose.ui.text.font.FontFamily
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.util.UUID

data class CustomFontEntry(
    val id: String,
    val displayName: String,
    val filePath: String,
    val addedAtMillis: Long
)

/**
 * Zero-permission Custom Font manager (.ttf / .otf).
 * Copies SAF-selected font files into Direct-Boot-aware app-private storage,
 * validates magic bytes & Typeface loading before persisting, and keeps a tiny
 * LRU cache of loaded FontFamily instances for low-end device memory hygiene.
 */
object CustomFontStore {
    private const val PREFS_NAME = "luminakey_custom_fonts"
    private const val KEY_ENTRIES = "custom_font_entries_json"
    private const val FONTS_DIR = "custom_fonts"
    private const val MAX_FONT_BYTES = 12L * 1024L * 1024L // 12 MB safety cap

    private val fontCache = object : LruCache<String, FontFamily>(4) {}

    private fun storageContext(context: Context): Context {
        return context.applicationContext.createDeviceProtectedStorageContext()
    }

    private fun fontsDir(context: Context): File {
        val dir = File(storageContext(context).filesDir, FONTS_DIR)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun listFonts(context: Context): List<CustomFontEntry> {
        val prefs = storageContext(context).getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_ENTRIES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val path = obj.optString("filePath")
                    if (path.isNotBlank() && File(path).exists()) {
                        add(
                            CustomFontEntry(
                                id = obj.optString("id"),
                                displayName = obj.optString("displayName", "Font của bạn"),
                                filePath = path,
                                addedAtMillis = obj.optLong("addedAtMillis", 0L)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveFonts(context: Context, list: List<CustomFontEntry>) {
        val arr = JSONArray()
        list.forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("displayName", entry.displayName)
                    put("filePath", entry.filePath)
                    put("addedAtMillis", entry.addedAtMillis)
                }
            )
        }
        storageContext(context)
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putString(KEY_ENTRIES, arr.toString())
            }
    }

    fun isValidFontHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return false
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        val b2 = bytes[2].toInt() and 0xFF
        val b3 = bytes[3].toInt() and 0xFF
        val isTtf = (b0 == 0x00 && b1 == 0x01 && b2 == 0x00 && b3 == 0x00)
        val isTrue = (b0 == 't'.code && b1 == 'r'.code && b2 == 'u'.code && b3 == 'e'.code)
        val isOtf = (b0 == 'O'.code && b1 == 'T'.code && b2 == 'T'.code && b3 == 'O'.code)
        val isTtc = (b0 == 't'.code && b1 == 't'.code && b2 == 'c'.code && b3 == 'f'.code)
        return isTtf || isTrue || isOtf || isTtc
    }

    fun importFont(context: Context, uri: Uri): Result<CustomFontEntry> {
        return runCatching {
            val rawName = queryDisplayName(context, uri) ?: "CustomFont.ttf"
            val ext = rawName.substringAfterLast('.', "ttf").lowercase()
            val safeExt = if (ext == "otf" || ext == "ttc") ext else "ttf"
            val cleanDisplay = rawName
                .substringBeforeLast('.')
                .replace('_', ' ')
                .replace('-', ' ')
                .trim()
                .ifBlank { "Font tải lên" }
                .take(40)

            val id = "font_${UUID.randomUUID().toString().take(8)}"
            val destFile = File(fontsDir(context), "$id.$safeExt")

            val input = context.contentResolver.openInputStream(uri)
                ?: throw IllegalArgumentException("Không đọc được tệp font này. Bạn thử chọn tệp khác nhé.")

            try {
                input.use { stream ->
                    val header = ByteArray(4)
                    val readHeader = readFully(stream, header)
                    if (readHeader < 4 || !isValidFontHeader(header)) {
                        throw IllegalArgumentException("Tệp này không phải font .ttf hay .otf. Hãy chọn đúng định dạng nhé.")
                    }
                    var totalBytes = readHeader.toLong()
                    destFile.outputStream().use { out ->
                        out.write(header, 0, readHeader)
                        val buffer = ByteArray(8192)
                        while (true) {
                            val n = stream.read(buffer)
                            if (n < 0) break
                            if (n == 0) continue
                            totalBytes += n
                            if (totalBytes > MAX_FONT_BYTES) {
                                throw IllegalArgumentException("Tệp font nặng quá (tối đa 12 MB). Bạn chọn tệp nhẹ hơn nhé.")
                            }
                            out.write(buffer, 0, n)
                        }
                    }
                }
            } catch (e: Exception) {
                destFile.delete()
                throw e
            }

            // Validate Android Typeface creation before registering
            val loaded = runCatching { Typeface.createFromFile(destFile) }.getOrNull()
            if (loaded == null || loaded == Typeface.DEFAULT) {
                destFile.delete()
                throw IllegalArgumentException("Tệp font bị lỗi hoặc máy không hỗ trợ. Bạn thử font khác nhé.")
            }
            fontCache.put(destFile.absolutePath, FontFamily(loaded))

            val entry = CustomFontEntry(
                id = id,
                displayName = cleanDisplay,
                filePath = destFile.absolutePath,
                addedAtMillis = System.currentTimeMillis()
            )
            val updated = listOf(entry) + listFonts(context)
            saveFonts(context, updated)
            entry
        }
    }

    /** Reads up to [target.size] bytes even across partial SAF/pipe chunks. */
    private fun readFully(stream: InputStream, target: ByteArray): Int {
        var offset = 0
        while (offset < target.size) {
            val n = stream.read(target, offset, target.size - offset)
            if (n < 0) break
            offset += n
        }
        return offset
    }

    /** Compares two files in 8 KB streaming chunks without loading up to 24 MB into heap. */
    private fun filesEqualStreaming(a: File, b: File): Boolean {
        if (!a.isFile || !b.isFile || a.length() != b.length()) return false
        val bufA = ByteArray(8192)
        val bufB = ByteArray(8192)
        return runCatching {
            a.inputStream().use { inA ->
                b.inputStream().use { inB ->
                    while (true) {
                        val nA = readFully(inA, bufA)
                        val nB = readFully(inB, bufB)
                        if (nA != nB) return@runCatching false
                        if (nA == 0) return@runCatching true
                        for (i in 0 until nA) {
                            if (bufA[i] != bufB[i]) return@runCatching false
                        }
                    }
                }
            }
            true
        }.getOrDefault(false)
    }

    /** Đúng định dạng và máy dựng được chữ từ tệp này. */
    internal fun isUsableFont(file: File): Boolean {
        val header = ByteArray(4)
        val read = runCatching { file.inputStream().use { readFully(it, header) } }.getOrDefault(-1)
        if (read < 4 || !isValidFontHeader(header)) return false
        val loaded = runCatching { Typeface.createFromFile(file) }.getOrNull()
        return loaded != null && loaded != Typeface.DEFAULT
    }

    /** Nhận một font đi kèm tệp giao diện. Font y hệt đã có thì dùng lại. */
    internal fun adoptFont(context: Context, file: File, name: String): CustomFontEntry {
        val current = listFonts(context)
        current.firstOrNull { own -> filesEqualStreaming(File(own.filePath), file) }
            ?.let { return it }
        val id = "font_${UUID.randomUUID().toString().take(8)}"
        val target = File(fontsDir(context), "$id.ttf")
        file.copyTo(target, overwrite = true)
        val entry = CustomFontEntry(id, name.take(40), target.absolutePath, System.currentTimeMillis())
        saveFonts(context, listOf(entry) + current)
        return entry
    }

    fun renameFont(context: Context, id: String, newName: String): List<CustomFontEntry> {
        val clean = newName.trim().take(40)
        if (clean.isBlank()) return listFonts(context)
        val updated = listFonts(context).map {
            if (it.id == id) it.copy(displayName = clean) else it
        }
        saveFonts(context, updated)
        return updated
    }

    fun deleteFont(context: Context, id: String): List<CustomFontEntry> {
        val current = listFonts(context)
        current.firstOrNull { it.id == id }?.let { target ->
            fontCache.remove(target.filePath)
            runCatching { File(target.filePath).delete() }
        }
        val updated = current.filterNot { it.id == id }
        saveFonts(context, updated)
        return updated
    }

    fun loadFontFamily(filePath: String?): FontFamily? {
        if (filePath.isNullOrBlank()) return null
        fontCache.get(filePath)?.let { return it }
        val file = File(filePath)
        if (!file.exists() || !file.canRead()) return null
        val typeface = runCatching { Typeface.createFromFile(file) }.getOrNull() ?: return null
        val family = FontFamily(typeface)
        fontCache.put(filePath, family)
        return family
    }

    fun trimCache(keepPath: String? = null) {
        fontCache.snapshot().keys.forEach { if (it != keepPath) fontCache.remove(it) }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }
}
