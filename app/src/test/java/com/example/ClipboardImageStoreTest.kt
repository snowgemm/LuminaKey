package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.ClipboardImageStore
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ClipboardImageStoreTest {

    @Test
    fun saveWallpaperFromUriWritesVersionedFileAndCleansOldOnes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sourceFile = File(context.cacheDir, "sample_wallpaper_src.png")
        val srcBitmap = Bitmap.createBitmap(320, 180, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.CYAN)
        }
        FileOutputStream(sourceFile).use { out ->
            srcBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        srcBitmap.recycle()

        val uri = Uri.fromFile(sourceFile)
        val firstPath = ClipboardImageStore.saveWallpaperFromUri(context, uri)
        assertNotNull("First wallpaper save must succeed", firstPath)
        assertTrue(ClipboardImageStore.hasValidImageFile(firstPath))

        val decoded = ClipboardImageStore.decodeThumbnail(firstPath!!, 256)
        assertNotNull("Saved wallpaper thumbnail must decode cleanly", decoded)

        Thread.sleep(5L)
        val secondPath = ClipboardImageStore.saveWallpaperFromUri(context, uri)
        assertNotNull("Second wallpaper save must succeed", secondPath)
        assertNotEquals("New wallpaper must use a fresh versioned path to invalidate UI cache", firstPath, secondPath)
        assertTrue(ClipboardImageStore.hasValidImageFile(secondPath))
        // Ảnh cũ còn có thể nằm trong một giao diện đã lưu hoặc một bước hoàn tác, nên chỉ dọn theo danh sách đang dùng.
        assertTrue(File(firstPath).exists())
        ClipboardImageStore.keepOnlyWallpapers(context, setOf(secondPath!!))
        assertTrue("Old wallpaper file should be cleaned up", !File(firstPath).exists())
        assertTrue(File(secondPath).exists())

        sourceFile.delete()
        File(secondPath).delete()
    }
}
