package com.example

import com.example.data.GboardFeaturePrefs
import com.example.data.LocalKeyboardMirror
import com.example.data.OFFLINE_SETTINGS
import com.example.data.OfflineEditsStore
import com.example.data.OfflineEditsUploader
import com.example.data.OfflineRemote
import com.example.data.OfflineWrite
import com.example.data.TextShortcut
import com.example.data.activeOpenRouterKey
import com.example.data.planOfflineWrites
import com.example.data.withSharedOpenRouterKey
import java.io.IOException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class OfflineEditsTest {
    private val mine = TextShortcut(id = "local_900", trigger = "dcnha", expansion = "12 ngõ 45")
    private val cloud = TextShortcut(id = "abc", trigger = "sdt", expansion = "số mới")

    private class Store(override var offlineEditIds: Set<String>, val shortcuts: List<TextShortcut>) : OfflineEditsStore {
        override var hasOfflineEdits = true
        override fun loadShortcuts() = shortcuts
    }

    private class Remote(val existing: Set<String>, var broken: Boolean = false) : OfflineRemote {
        val writes = mutableListOf<OfflineWrite>()
        override suspend fun hasSettings() = OFFLINE_SETTINGS in existing
        override suspend fun hasShortcut(docId: String) = docId in existing
        override suspend fun write(change: OfflineWrite) {
            delay(5)
            if (broken) throw IOException("mất mạng")
            writes += change
        }
    }

    @Test
    fun `missing documents are created and existing ones updated`() {
        val edited = setOf(OFFLINE_SETTINGS, mine.id, cloud.id)
        val plan = planOfflineWrites(edited, listOf(mine, cloud), remoteIds = setOf("abc"), remoteHasSettings = true)
        assertEquals(mapOf(OFFLINE_SETTINGS to false, "seed_900" to true, "abc" to false), plan.associate { it.docId to it.create })
        assertTrue(planOfflineWrites(setOf(OFFLINE_SETTINGS), emptyList(), emptySet(), remoteHasSettings = false).single().create)
    }

    @Test
    fun `document deleted in the cloud is not created again`() =
        assertEquals(emptyList<OfflineWrite>(), planOfflineWrites(setOf(cloud.id), listOf(cloud), emptySet(), remoteHasSettings = true))

    @Test
    fun `two uploads at once write only once`() = runBlocking {
        val store = Store(setOf(OFFLINE_SETTINGS, mine.id), listOf(mine))
        val remote = Remote(emptySet())
        val uploader = OfflineEditsUploader(store)
        List(3) { async { uploader.upload(remote) } }.awaitAll()
        assertEquals(2, remote.writes.size)
        assertFalse(store.hasOfflineEdits)
    }

    @Test
    fun `failed upload keeps the edits for next time`() = runBlocking {
        val store = Store(setOf(OFFLINE_SETTINGS), emptyList())
        val remote = Remote(emptySet(), broken = true)
        val uploader = OfflineEditsUploader(store)
        assertTrue(uploader.upload(remote).isFailure)
        assertTrue(store.hasOfflineEdits)
        assertEquals(setOf(OFFLINE_SETTINGS), store.offlineEditIds)
        remote.broken = false
        assertTrue(uploader.upload(remote).isSuccess)
        assertFalse(store.hasOfflineEdits)
    }

    @Test
    fun `own key wins over the shared key and both survive a restart`() {
        val own = GboardFeaturePrefs(openRouterApiKey = "sk-or-own").withSharedOpenRouterKey("sk-or-shared")
        assertEquals("sk-or-own", own.activeOpenRouterKey)
        assertEquals("sk-or-shared", own.copy(openRouterApiKey = "").activeOpenRouterKey)
        val app = RuntimeEnvironment.getApplication()
        LocalKeyboardMirror(app).saveGboardFeaturePrefs(own)
        val read = LocalKeyboardMirror(app).loadGboardFeaturePrefs()
        assertEquals("sk-or-own" to "sk-or-shared", read.openRouterApiKey to read.sharedOpenRouterApiKey)
    }

    @Test
    fun `stored key equal to the shared key is not treated as own`() {
        val prefs = GboardFeaturePrefs(openRouterApiKey = "sk-or-shared").withSharedOpenRouterKey("sk-or-shared")
        assertEquals("", prefs.openRouterApiKey)
        assertEquals("sk-or-shared", prefs.activeOpenRouterKey)
    }
}
