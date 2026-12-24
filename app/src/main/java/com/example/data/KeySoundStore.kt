package com.example.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import java.io.File

/** Tệp tiếng phím của người dùng: một tệp ngắn, thay tệp cũ khi chọn tệp mới. */
object KeySoundStore {
    private const val MAX_BYTES = 1024 * 1024
    private const val MAX_MS = 2000L

    class Entry(val path: String, val name: String)

    private fun dir(context: Context): File {
        val app = context.applicationContext
        val base = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) app.createDeviceProtectedStorageContext() else app
        return File(base.filesDir, "key_sounds").apply { mkdirs() }
    }

    fun import(context: Context, uri: Uri, durationOf: (File) -> Long? = ::duration): Entry {
        val file = File(dir(context), "sound_${System.currentTimeMillis()}")
        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    out.write(buffer, 0, n)
                    if (out.size() > MAX_BYTES) throw PlainFailure("Tệp tiếng nặng quá. Chọn tệp ngắn dưới 2 giây nhé.")
                }
                out.toByteArray()
            } ?: throw PlainFailure("Không mở được tệp này. Thử tệp khác nhé.")
            if (!looksLikeSound(bytes)) throw PlainFailure("Tệp này không phải tệp tiếng. Chọn tệp .wav, .ogg, .mp3 hoặc .m4a nhé.")
            file.writeBytes(bytes)
            val length = durationOf(file) ?: throw PlainFailure("Máy không đọc được tệp tiếng này. Thử tệp khác nhé.")
            if (length > MAX_MS) throw PlainFailure("Tiếng này dài quá. Chọn tệp ngắn dưới 2 giây nhé.")
        } catch (e: Exception) {
            file.delete()
            throw e as? PlainFailure ?: PlainFailure("Không mở được tệp này. Thử tệp khác nhé.")
        }
        return Entry(file.absolutePath, displayName(context, uri))
    }

    /** Bỏ các tệp không còn dùng. */
    fun keepOnly(context: Context, path: String) {
        dir(context).listFiles()?.forEach { if (it.absolutePath != path) it.delete() }
    }

    internal fun looksLikeSound(b: ByteArray): Boolean {
        fun at(i: Int, text: String) = b.size >= i + text.length && text.indices.all { b[i + it] == text[it].code.toByte() }
        val mpeg = b.size > 2 && b[0] == 0xFF.toByte() && (b[1].toInt() and 0xE0) == 0xE0
        return (at(0, "RIFF") && at(8, "WAVE")) || at(0, "OggS") || at(0, "ID3") || at(4, "ftyp") || at(0, "fLaC") || mpeg
    }

    private fun duration(file: File): Long? {
        val reader = MediaMetadataRetriever()
        return try {
            reader.setDataSource(file.path)
            reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        } catch (_: Exception) {
            null
        } finally {
            runCatching { reader.release() }
        }
    }

    private fun displayName(context: Context, uri: Uri): String = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    }.getOrNull()?.substringBeforeLast('.')?.take(40)?.ifBlank { null } ?: "Tiếng của bạn"
}
