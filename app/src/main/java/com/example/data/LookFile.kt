package com.example.data

import android.content.Context
import android.graphics.BitmapFactory
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Lỗi có câu giải thích để hiện thẳng cho người dùng. */
class PlainFailure(message: String) : Exception(message)

/** Tệp giao diện: một tệp zip gồm danh sách giao diện cùng ảnh nền và font đi kèm. */
object LookFile {
    const val MIME = "application/zip"
    const val FILE_NAME = "LuminaKey-giao-dien.zip"
    private const val LIST = "giao-dien.json"
    private const val MAX_LIST = 2L * 1024 * 1024
    private const val MAX_PHOTO = 8L * 1024 * 1024
    private const val MAX_FONT = 12L * 1024 * 1024
    private const val MAX_TOTAL = 80L * 1024 * 1024
    private const val MAX_ENTRIES = 600
    private const val BROKEN = "Tệp này hỏng hoặc không phải tệp giao diện của LuminaKey."
    private const val TOO_BIG = "Tệp này nặng quá nên không mở được."

    fun write(looks: List<SavedLook>, out: OutputStream) {
        ZipOutputStream(out).use { zip ->
            val names = HashMap<String, String>()
            fun attach(path: String, prefix: String): String {
                val file = File(path)
                if (path.isBlank() || !file.isFile) return ""
                return names.getOrPut(path) { "$prefix${names.size}.${file.extension.ifBlank { "bin" }}" }
            }
            val list = JSONArray()
            looks.forEach { look ->
                list.put(SavedLooks.toJson(look, withPaths = false).apply {
                    put("photo", attach(look.prefs.wallpaperImagePath, "photo"))
                    put("font", attach(look.prefs.customFontPath, "font"))
                })
            }
            zip.putNextEntry(ZipEntry(LIST))
            zip.write(JSONObject().put("format", 1).put("looks", list).toString().toByteArray())
            zip.closeEntry()
            names.forEach { (path, name) ->
                zip.putNextEntry(ZipEntry(name))
                File(path).inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
    }

    /** Đọc và kiểm tra hết trong thư mục tạm rồi mới chép vào chỗ thật, nên tệp hỏng không để lại gì. */
    fun read(context: Context, input: InputStream): List<SavedLook> {
        val temp = File(context.cacheDir, "look_import_" + UUID.randomUUID()).apply { mkdirs() }
        try {
            val files = unpack(input, temp)
            val list = files[LIST] ?: throw PlainFailure(BROKEN)
            val array = runCatching { JSONObject(list.readText()).getJSONArray("looks") }.getOrElse { throw PlainFailure(BROKEN) }
            val parsed = (0 until array.length()).map { i ->
                runCatching { array.getJSONObject(i).let { it to SavedLooks.fromJson(it, keepPaths = false) } }.getOrElse { throw PlainFailure(BROKEN) }
            }
            if (parsed.isEmpty()) throw PlainFailure("Tệp này không có giao diện nào.")
            val used = parsed.flatMap { (json, _) -> listOf(json.optString("photo") to true, json.optString("font") to false) }
                .filter { it.first.isNotBlank() }.distinct()
            used.forEach { (name, isPhoto) ->
                val file = files[name] ?: throw PlainFailure(BROKEN)
                if (!if (isPhoto) isPhoto(file) else CustomFontStore.isUsableFont(file)) throw PlainFailure(BROKEN)
            }
            val fontNames = parsed.associate { (json, look) -> json.optString("font") to look.prefs.customFontDisplayName }
            val placed = used.associate { (name, isPhoto) ->
                val file = files.getValue(name)
                name to if (isPhoto) ClipboardImageStore.adoptWallpaper(context, file)
                else CustomFontStore.adoptFont(context, file, fontNames[name].orEmpty().ifBlank { "Font tải lên" }).filePath
            }
            return parsed.map { (json, look) ->
                look.copy(
                    id = SavedLook.newId(),
                    prefs = look.prefs.copy(
                        wallpaperImagePath = placed[json.optString("photo")].orEmpty(), customFontPath = placed[json.optString("font")].orEmpty()
                    )
                )
            }
        } finally {
            temp.deleteRecursively()
        }
    }

    private fun unpack(input: InputStream, temp: File): Map<String, File> {
        val files = HashMap<String, File>()
        var total = 0L
        val buffer = ByteArray(16 * 1024)
        try {
            ZipInputStream(input).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    try {
                        val entryName = entry.name
                        // Tên trong tệp chỉ dùng để tra, không bao giờ thành đường dẫn trên máy.
                        if (entry.isDirectory || entryName.isBlank() || entryName in files || files.size >= MAX_ENTRIES) {
                            throw PlainFailure(BROKEN)
                        }
                        val limit = if (entryName == LIST) MAX_LIST else if (entryName.startsWith("photo")) MAX_PHOTO else MAX_FONT
                        val file = File(temp, "f${files.size}")
                        var size = 0L
                        file.outputStream().use { out ->
                            while (true) {
                                val n = zip.read(buffer)
                                if (n < 0) break
                                size += n
                                total += n
                                if (size > limit || total > MAX_TOTAL) throw PlainFailure(TOO_BIG)
                                out.write(buffer, 0, n)
                            }
                        }
                        files[entryName] = file
                    } finally {
                        runCatching { zip.closeEntry() }
                    }
                }
            }
        } catch (e: java.io.IOException) {
            throw PlainFailure(BROKEN)
        } catch (e: IllegalArgumentException) {
            throw PlainFailure(BROKEN)
        }
        return files
    }

    private fun isPhoto(file: File): Boolean {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { BitmapFactory.decodeFile(file.path, bounds) }
        return bounds.outWidth in 1..8000 && bounds.outHeight in 1..8000
    }
}
