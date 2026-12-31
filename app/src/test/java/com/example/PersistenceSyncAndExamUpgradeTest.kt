package com.example

import com.example.data.DictionaryPackManager
import com.example.data.LocalKeyboardMirror
import com.example.data.OFFLINE_SETTINGS
import com.example.data.OfflineEditsStore
import com.example.data.OfflineEditsUploader
import com.example.data.OfflineRemote
import com.example.data.OfflineWrite
import com.example.data.PersonalDictionarySnapshot
import com.example.data.TextShortcut
import com.example.data.mergeRemoteShortcutsWithLocal
import com.example.engine.KeyboardLanguage
import com.example.ime.ExamSafeGuard
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PersistenceSyncAndExamUpgradeTest {

    private class FakeStore(
        override var hasOfflineEdits: Boolean,
        override var offlineEditIds: Set<String>,
        private val shortcuts: List<TextShortcut>
    ) : OfflineEditsStore {
        override fun loadShortcuts(): List<TextShortcut> = shortcuts
    }

    private class FakeRemote(
        private val existing: Set<String> = emptySet()
    ) : OfflineRemote {
        val writes = mutableListOf<OfflineWrite>()
        override suspend fun hasSettings(): Boolean = OFFLINE_SETTINGS in existing
        override suspend fun hasShortcut(docId: String): Boolean = docId in existing
        override suspend fun write(change: OfflineWrite) {
            writes += change
        }
    }

    @Test
    fun shortcutsRecoverFromAtomicMirrorFileWhenPrefsAreWiped() {
        val app = RuntimeEnvironment.getApplication()
        val mirror = LocalKeyboardMirror(app)
        val custom = TextShortcut(
            id = "local_777",
            trigger = "diachinha",
            expansion = "Số 18 ngõ 42 đường Láng",
            enabled = true
        )
        mirror.saveShortcuts(listOf(custom))

        // Simulate SharedPreferences losing the shortcuts JSON across an OS/app update.
        val dpContext = app.createDeviceProtectedStorageContext()
        val dpPrefs = dpContext.getSharedPreferences("lumina_keyboard_mirror_prefs", android.content.Context.MODE_PRIVATE)
        dpPrefs.edit().remove("shortcuts_json").commit()

        val recovered = mirror.loadShortcuts()
        assertTrue(recovered.any { it.trigger == "diachinha" && it.expansion == "Số 18 ngõ 42 đường Láng" })
        assertTrue(File(dpContext.filesDir, "shortcuts_mirror_v1.json").exists())
    }

    @Test
    fun mergeRemoteShortcutsWithLocalPreservesCustomAndDisabledShortcuts() {
        val localCustom = TextShortcut(id = "local_901", trigger = "stk", expansion = "0123456789", enabled = true)
        val localDisabled = TextShortcut(id = "cloud_2", trigger = "mailcty", expansion = "a@b.vn", enabled = false)
        val remoteActive = TextShortcut(id = "cloud_1", trigger = "sdt", expansion = "0909123456", enabled = true)

        // Full remote snapshot empty: preserves unuploaded local_* shortcuts without resurrecting deleted cloud docs.
        val mergedEmptyFull = mergeRemoteShortcutsWithLocal(
            remoteActive = emptyList(),
            localAll = listOf(localCustom, localDisabled),
            remoteIncludesDisabled = true
        )
        assertTrue(mergedEmptyFull.any { it.trigger == "stk" })
        assertFalse(mergedEmptyFull.any { it.trigger == "mailcty" })

        // Active-only query empty: preserves BOTH unuploaded local_* shortcuts and disabled shortcuts.
        val mergedEmptyActiveOnly = mergeRemoteShortcutsWithLocal(
            remoteActive = emptyList(),
            localAll = listOf(localCustom, localDisabled),
            remoteIncludesDisabled = false
        )
        assertTrue(mergedEmptyActiveOnly.any { it.trigger == "stk" })
        assertTrue(mergedEmptyActiveOnly.any { it.trigger == "mailcty" && !it.enabled })

        // Active-only query (from IME observer) must retain disabled cloud shortcuts and orphan local_* shortcuts.
        val mergedActiveOnly = mergeRemoteShortcutsWithLocal(
            remoteActive = listOf(remoteActive),
            localAll = listOf(localCustom, localDisabled),
            remoteIncludesDisabled = false
        )
        assertTrue(mergedActiveOnly.any { it.trigger == "sdt" })
        assertTrue(mergedActiveOnly.any { it.trigger == "stk" })
        assertTrue(mergedActiveOnly.any { it.trigger == "mailcty" && !it.enabled })
    }

    @Test
    fun offlineUploaderAutoUploadsOrphanLocalShortcutsWithoutOverwritingSettings() = runBlocking {
        val orphan = TextShortcut(id = "local_555", trigger = "cty", expansion = "Công ty ABC")
        val store = FakeStore(
            hasOfflineEdits = false,
            offlineEditIds = emptySet(),
            shortcuts = listOf(orphan)
        )
        val remote = FakeRemote(existing = setOf(OFFLINE_SETTINGS))
        val result = OfflineEditsUploader(store).upload(remote)
        assertTrue(result.isSuccess)
        assertEquals(1, remote.writes.size)
        assertEquals("seed_555", remote.writes.single().docId)
        assertTrue(remote.writes.single().create)
        assertTrue(remote.writes.none { it.docId == OFFLINE_SETTINGS })
    }

    @Test
    fun clearLocalCachePreservesShortcutsAndLearnedWords() {
        val app = RuntimeEnvironment.getApplication()
        val mirror = LocalKeyboardMirror(app)
        mirror.saveShortcuts(listOf(TextShortcut(id = "local_888", trigger = "nha", expansion = "Hà Nội")))
        mirror.recordLearnedWord("luminakey")

        mirror.clearLocalCache()

        assertTrue(mirror.loadShortcuts().any { it.trigger == "nha" })
        assertTrue(mirror.loadLearnedWords().containsKey("luminakey"))
    }

    @Test
    fun clearAllLearnedDataRemovesFileMirrorAndPreventsResurrection() {
        val app = RuntimeEnvironment.getApplication()
        val mirror = LocalKeyboardMirror(app)
        mirror.recordLearnedWord("toilanguoiviet")
        assertTrue(mirror.loadLearnedWords().containsKey("toilanguoiviet"))

        mirror.clearAllLearnedData()

        assertTrue(mirror.loadLearnedWords().isEmpty())
        assertTrue(mirror.loadDeletedLearnedWords().contains("toilanguoiviet"))
        assertFalse(File(app.filesDir, "personal_dictionary_v1.json").exists())
    }

    @Test
    fun personalDictionaryMergeResolvesFrequenciesAndRespectsTombstones() {
        val local = PersonalDictionarySnapshot(
            words = mapOf("xin" to 5, "chào" to 2, "xoa_di" to 4),
            keepRaw = setOf("docker"),
            blocked = setOf("spamword"),
            deletedWords = setOf("cu_roi"),
            bigrams = mapOf("xin" to listOf("chào"))
        )
        val remote = PersonalDictionarySnapshot(
            words = mapOf("xin" to 9, "cu_roi" to 6, "moi_tu_may_khac" to 3),
            keepRaw = setOf("kubectl"),
            blocked = setOf("badword"),
            deletedWords = setOf("xoa_di"),
            bigrams = mapOf("xin" to listOf("lỗi", "chào"))
        )

        val merged = PersonalDictionarySnapshot.merge(local, remote)
        assertEquals(9, merged.words["xin"])
        assertEquals(2, merged.words["chào"])
        assertEquals(3, merged.words["moi_tu_may_khac"])
        assertFalse(merged.words.containsKey("cu_roi"))
        assertFalse(merged.words.containsKey("xoa_di"))
        assertTrue(merged.keepRaw.containsAll(listOf("docker", "kubectl")))
        assertTrue(merged.blocked.containsAll(listOf("spamword", "badword")))
        assertTrue(merged.bigrams["xin"].orEmpty().containsAll(listOf("chào", "lỗi")))
    }

    @Test
    fun backupJsonRoundTripsPersonalBigramsAndLearnedWords() {
        val app = RuntimeEnvironment.getApplication()
        val mirror = LocalKeyboardMirror(app)
        mirror.recordLearnedWord("homnay")
        mirror.savePersonalBigrams(mapOf("xin" to listOf("chào", "lỗi")))
        mirror.saveKeepRawWords(setOf("github"))

        val json = mirror.exportBackupJson()
        mirror.clearAllLearnedData()
        assertTrue(mirror.loadLearnedWords().isEmpty())

        val imported = mirror.importBackupJson(json)
        assertTrue(imported)
        assertTrue(mirror.loadLearnedWords().containsKey("homnay"))
        assertTrue(mirror.loadPersonalBigrams()["xin"].orEmpty().contains("chào"))
        assertTrue(mirror.loadKeepRawWords().contains("github"))
    }

    @Test
    fun builtinDictionaryPacksLoadOfflineFromAssets() {
        val app = RuntimeEnvironment.getApplication()
        DictionaryPackManager.refreshInstalledAndLoad(app)
        assertTrue(DictionaryPackManager.installedPackIds.value.size >= 12)
        assertTrue(DictionaryPackManager.isInstalled("vi_extended"))
        assertTrue(
            "Expected built-in offline Vietnamese pack predictions",
            DictionaryPackManager.predictFromInstalledPack(KeyboardLanguage.VI, "tr", limit = 4).isNotEmpty()
        )
        assertTrue(
            "Expected built-in offline Vietnamese bigrams",
            DictionaryPackManager.getExtraBigrams(KeyboardLanguage.VI).isNotEmpty()
        )
    }

    @Test
    fun examSafeGuardDetectsVietnameseInternationalAndCustomExamAppsAndFormatsTimer() {
        assertTrue(ExamSafeGuard.isExamHostPackage("vn.olm.app"))
        assertTrue(ExamSafeGuard.isExamHostPackage("vn.azota.app"))
        assertTrue(ExamSafeGuard.isExamHostPackage("vn.shub.classroom"))
        assertTrue(ExamSafeGuard.isExamHostPackage("vn.vioedu.student"))
        assertTrue(ExamSafeGuard.isExamHostPackage("vn.k12online.app"))
        assertTrue(ExamSafeGuard.isExamHostPackage("com.google.android.apps.classroom"))
        assertTrue(ExamSafeGuard.isExamHostPackage("com.microsoft.teams"))
        assertTrue(ExamSafeGuard.isExamHostPackage("com.moodle.moodlemobile"))
        assertFalse(ExamSafeGuard.isExamHostPackage("com.example.chat"))

        assertTrue(ExamSafeGuard.isExamHostPackage("com.school.myexam", "com.school.myexam, org.uni.test"))
        assertEquals(
            listOf("com.school.myexam", "org.uni.test"),
            ExamSafeGuard.parseCustomExamPackages("com.school.myexam\norg.uni.test, invalid")
        )

        assertEquals("00:00", ExamSafeGuard.formatElapsedExamTimer(0L))
        assertEquals("05:09", ExamSafeGuard.formatElapsedExamTimer(309_000L))
        assertEquals("1:02:03", ExamSafeGuard.formatElapsedExamTimer(3_723_000L))
    }
}
