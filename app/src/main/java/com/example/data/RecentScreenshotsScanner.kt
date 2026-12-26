package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract

/**
 * Play-Policy-Compliant Recent Screenshots Scanner.
 * Uses ONLY user-granted scoped Storage Access Framework (ACTION_OPEN_DOCUMENT_TREE)
 * for the Screenshots folder — ZERO READ_MEDIA_IMAGES / READ_EXTERNAL_STORAGE permissions!
 */
object RecentScreenshotsScanner {

    data class ScreenshotEntry(
        val uri: Uri,
        val displayName: String,
        val mimeType: String,
        val lastModifiedMillis: Long
    )

    /**
     * Scans the user-selected Screenshots folder tree URI for the newest image captured
     * within [maxAgeMillis] (default 15 minutes). Returns null if none or if access was revoked.
     */
    fun findNewestRecentScreenshot(
        context: Context,
        treeUriString: String,
        maxAgeMillis: Long = 15L * 60L * 1000L,
        nowMillis: Long = System.currentTimeMillis()
    ): ScreenshotEntry? {
        if (treeUriString.isBlank()) return null
        return runCatching {
            val treeUri = Uri.parse(treeUriString)
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            )
            var newest: ScreenshotEntry? = null
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                while (cursor.moveToNext()) {
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty() else ""
                    if (!mime.startsWith("image/")) continue
                    val mod = if (modIdx >= 0) cursor.getLong(modIdx) else 0L
                    if (mod <= 0L || (nowMillis - mod) > maxAgeMillis) continue
                    val childId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else "Ảnh chụp màn hình"
                    val childUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                    val currentNewest = newest
                    if (currentNewest == null || mod > currentNewest.lastModifiedMillis) {
                        newest = ScreenshotEntry(
                            uri = childUri,
                            displayName = name,
                            mimeType = mime,
                            lastModifiedMillis = mod
                        )
                    }
                }
            }
            newest
        }.getOrNull()
    }
}
