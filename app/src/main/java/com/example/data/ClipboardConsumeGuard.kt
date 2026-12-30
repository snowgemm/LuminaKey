package com.example.data

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest

/**
 * Persistent, privacy-safe consumption guard for System Clipboard & Recent Screenshots chips.
 *
 * Stores ONLY SHA-256 hashes (never raw clipboard text, OTPs, or file paths) plus the
 * Screenshots folder's last-seen `COLUMN_LAST_MODIFIED` timestamp in device-protected storage
 * so switching keyboards (e.g., LuminaKey -> Gboard -> LuminaKey) or IME process recreation
 * never re-pops an already handled chip or re-scans an unchanged folder.
 */
class ClipboardConsumeGuard(context: Context) {

    private val prefs: SharedPreferences = runCatching {
        context.applicationContext
            .createDeviceProtectedStorageContext()
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }.getOrElse {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun isClipHandled(rawKey: String): Boolean {
        if (rawKey.isBlank()) return true
        val hash = sha256(rawKey)
        return hash == prefs.getString(KEY_LAST_CLIP_HASH, null) ||
            hash == prefs.getString(KEY_DISMISSED_CLIP_HASH, null)
    }

    fun markClipSynced(rawKey: String) {
        if (rawKey.isBlank()) return
        prefs.edit().putString(KEY_LAST_CLIP_HASH, sha256(rawKey)).apply()
    }

    fun markClipConsumed(rawKey: String) {
        if (rawKey.isBlank()) return
        val hash = sha256(rawKey)
        prefs.edit()
            .putString(KEY_LAST_CLIP_HASH, hash)
            .putString(KEY_DISMISSED_CLIP_HASH, hash)
            .apply()
    }

    fun isScreenshotHandled(fingerprint: String): Boolean {
        if (fingerprint.isBlank()) return true
        val hash = sha256(fingerprint)
        return hash == prefs.getString(KEY_LAST_SCREENSHOT_HASH, null) ||
            hash == prefs.getString(KEY_DISMISSED_SCREENSHOT_HASH, null)
    }

    fun markScreenshotSynced(fingerprint: String, folderLastModified: Long = 0L) {
        if (fingerprint.isBlank()) return
        prefs.edit().apply {
            putString(KEY_LAST_SCREENSHOT_HASH, sha256(fingerprint))
            if (folderLastModified > 0L) putLong(KEY_LAST_FOLDER_MOD_MS, folderLastModified)
        }.apply()
    }

    fun markScreenshotConsumed(fingerprint: String) {
        if (fingerprint.isBlank()) return
        val hash = sha256(fingerprint)
        prefs.edit()
            .putString(KEY_LAST_SCREENSHOT_HASH, hash)
            .putString(KEY_DISMISSED_SCREENSHOT_HASH, hash)
            .apply()
    }

    fun getLastFolderModifiedMillis(): Long = prefs.getLong(KEY_LAST_FOLDER_MOD_MS, 0L)

    fun saveLastFolderModifiedMillis(lastModified: Long) {
        if (lastModified > 0L) {
            prefs.edit().putLong(KEY_LAST_FOLDER_MOD_MS, lastModified).apply()
        }
    }

    fun resetFolderTimestamp() {
        prefs.edit().remove(KEY_LAST_FOLDER_MOD_MS).apply()
    }

    companion object {
        private const val PREFS_NAME = "lumina_clipboard_consume_guard"
        private const val KEY_LAST_CLIP_HASH = "last_clip_hash"
        private const val KEY_DISMISSED_CLIP_HASH = "dismissed_clip_hash"
        private const val KEY_LAST_SCREENSHOT_HASH = "last_ss_hash"
        private const val KEY_DISMISSED_SCREENSHOT_HASH = "dismissed_ss_hash"
        private const val KEY_LAST_FOLDER_MOD_MS = "last_ss_folder_mod_ms"

        internal fun sha256(input: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
            val sb = StringBuilder(bytes.size * 2)
            for (b in bytes) {
                val v = b.toInt() and 0xFF
                sb.append(HEX[v ushr 4]).append(HEX[v and 0x0F])
            }
            return sb.toString()
        }

        private val HEX = charArrayOf(
            '0', '1', '2', '3', '4', '5', '6', '7',
            '8', '9', 'a', 'b', 'c', 'd', 'e', 'f'
        )
    }
}
