package com.example

import android.graphics.Bitmap
import android.graphics.Color
import android.os.Looper
import com.example.data.CommunityThemeCategory
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.data.KeyboardVisualStyle
import com.example.data.community.FirestoreCommunityStore
import com.example.data.community.PhotoPack
import com.example.data.community.SharedLookCodec
import com.example.data.community.downloadPhoto
import com.example.viewmodel.CommunityController
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode

/**
 * Đăng, xem, thích, tải, hủy, báo cáo, gỡ trên trình giả lập. Chỉ chạy khi có trình giả lập:
 * firebase emulators:exec --only firestore,auth --project demo-luminakey "./gradlew :app:testDebugUnitTest --tests com.example.CommunityEmulatorTest"
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CommunityEmulatorTest {
    private fun <T> await(block: suspend () -> T): T = runBlocking {
        val job = async(Dispatchers.IO) { block() }
        while (!job.isCompleted) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(10)
        }
        job.await()
    }

    @Test
    fun wholeFlow() {
        val host = System.getenv("FIRESTORE_EMULATOR_HOST")
        assumeTrue("không có trình giả lập", host != null)
        val context = RuntimeEnvironment.getApplication()
        fun client(name: String): Pair<FirestoreCommunityStore, String> {
            val app = FirebaseApp.initializeApp(
                context, FirebaseOptions.Builder().setProjectId("demo-luminakey").setApplicationId("1:1:android:1").setApiKey("fake").build(), name
            )
            val auth = FirebaseAuth.getInstance(app)
            auth.useEmulator("127.0.0.1", 9099)
            val db = FirebaseFirestore.getInstance(app)
            db.useEmulator(host!!.substringBefore(':'), host.substringAfter(':').toInt())
            val uid = await { auth.signInAnonymously().await().user!!.uid }
            return FirestoreCommunityStore(db) { uid } to uid
        }
        val (alice, aliceId) = client("alice")
        val (bob, _) = client("bob")

        // Ảnh nhiễu nên nặng, chắc chắn chia nhiều phần.
        val random = java.util.Random(1)
        val noise = Bitmap.createBitmap(IntArray(1600 * 900) { Color.rgb(random.nextInt(256), random.nextInt(256), random.nextInt(256)) }, 1600, 900, Bitmap.Config.ARGB_8888)
        val file = File(context.cacheDir, "bg.png").apply { outputStream().use { noise.compress(Bitmap.CompressFormat.PNG, 100, it) } }
        val prefs = GboardFeaturePrefs(
            visualStyle = KeyboardVisualStyle.CUSTOM_WALLPAPER.name, wallpaperImagePath = file.path,
            customFontPath = "/data/rieng.ttf", customFontDisplayName = "Font riêng của tôi"
        )
        val look = SharedLookCodec.encode("Biển", KeyboardSettings(), prefs)
        assertFalse(look.contains("rieng") || look.contains("Font riêng") || look.contains(file.path))
        val photo = PhotoPack.encode(file)
        assertTrue(photo.size <= 614400)
        val theme = CommunityController.legacyFields("Biển", "", CommunityThemeCategory.PASTEL, "Lan", KeyboardSettings(), prefs)

        val id = await { alice.publish(theme, look, photo) }
        await { alice.markActive(); alice.markActive(); bob.markActive() }
        var item = await { bob.list() }.first { it.id == id }
        assertEquals(aliceId, item.theme.authorUid)
        assertNotNull(item.saved("x"))

        await { bob.setLike(id, true); bob.setLike(id, true) }
        assertTrue(await { bob.liked(id) })

        // Hủy giữa chừng: không có gì trả về và không tính lượt tải.
        var finished = false
        await {
            kotlinx.coroutines.coroutineScope {
                val job = launch { downloadPhoto(bob, item, online = { false }, retryMs = 20) {}; finished = true }
                kotlinx.coroutines.delay(100)
                job.cancelAndJoin()
            }
        }
        assertFalse(finished)

        val seen = mutableListOf<Int>()
        val bytes = await { downloadPhoto(bob, item, online = { true }) { seen += it.percent } }!!
        assertTrue(bytes.contentEquals(photo))
        assertEquals(100, seen.last())
        assertTrue(seen.size > 2)
        await { bob.countDownload(id); bob.countDownload(id) }

        item = await { bob.list() }.first { it.id == id }
        assertEquals(1L, item.theme.likesCount)
        assertEquals(1L, item.theme.downloadsCount)
        val stats = await { bob.stats() }
        assertEquals(2L, stats.users)
        assertEquals(2L, stats.activeToday)
        assertEquals(1L, stats.downloads)
        assertEquals(item.sizeBytes.toLong(), stats.sharedBytes)

        await { bob.setLike(id, false) }
        await { bob.report(id); bob.report(id) }
        assertEquals(1L, await { bob.list() }.first { it.id == id }.reports)

        await { alice.delete(item) }
        assertTrue(await { bob.list() }.none { it.id == id })
    }
}
