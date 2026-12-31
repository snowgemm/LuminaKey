package com.example

import com.example.data.GboardFeaturePrefs
import com.example.data.bottomKeys
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.data.UpdateChecker
import com.example.engine.CursorSyncGuard
import com.example.engine.KeyBounceFilter
import com.example.ui.EDGE_KEY_WEIGHT
import com.example.ui.KeyBoundsMap
import com.example.ui.lowLayoutWantsNumberRow
import com.example.ui.spaceBarWeight
import com.example.ui.usesLowLayout
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TypingRulesTest {

    @Test
    fun `echo is stale for 240 ms and never when the box was cleared or text selected`() {
        fun ignored(start: Int, end: Int, now: Long): Boolean {
            val guard = CursorSyncGuard()
            guard.onBeforeImeEdit("tiếng", expectedCursorEnd = 9, nowMs = 1000L)
            guard.onAfterImeEdit(nowMs = 1000L)
            return guard.shouldIgnoreStaleSelectionUpdate("tiếng", -1, -1, start, end, now)
        }
        assertTrue(ignored(9, 9, 1200L))
        assertFalse(ignored(9, 9, 1240L))
        assertFalse(ignored(0, 0, 1010L))
        assertFalse(ignored(3, 9, 1010L))
        assertFalse(ignored(2, 2, 1010L))
    }

    @Test
    fun `bounce within 40 ms is dropped but a double press passes`() {
        val filter = KeyBounceFilter()
        assertTrue(filter.accept('a', 1000))
        assertFalse(filter.accept('a', 1039))
        assertTrue(filter.accept('a', 1099))
        assertTrue("phím khác không bị chặn", filter.accept('b', 1105))
        assertTrue(filter.accept('a', 1110))
    }

    @Test
    fun `bottom row always adds up to ten`() {
        for (commas in listOf(true, false)) for (globe in listOf(true, false)) {
            val keys = GboardFeaturePrefs(hideCommaPeriod = !commas, showGlobeKey = globe).bottomKeys()
            val others = EDGE_KEY_WEIGHT * 2 + (if (commas) 2f else 1f) + (if (globe) 1f else 0f)
            assertEquals(10f, others + spaceBarWeight(keys), 0.001f)
        }
    }

    @Test
    fun `old key places are dropped with the old layout`() {
        val map = KeyBoundsMap()
        map.put("dọc", 'q', Rect(0f, 0f, 10f, 10f))
        map.put("dọc", 'w', Rect(10f, 0f, 20f, 10f))
        assertEquals('q', map.keyAt(Offset(5f, 5f)))
        map.put("ngang", 'w', Rect(20f, 0f, 40f, 10f))
        assertNull(map.keyAt(Offset(5f, 5f)))
        assertEquals('w', map.keyAt(Offset(30f, 5f)))
    }

    @Test
    fun `number row follows the switch only when the window is tall enough`() {
        val phoneSideways = DpSize(780.dp, 360.dp)
        val tabletSideways = DpSize(1280.dp, 800.dp)
        assertTrue(usesLowLayout(phoneSideways))
        assertFalse(lowLayoutWantsNumberRow(phoneSideways, userSwitch = true))
        assertTrue(lowLayoutWantsNumberRow(tabletSideways, userSwitch = true))
        assertFalse(lowLayoutWantsNumberRow(tabletSideways, userSwitch = false))
        assertTrue("chia đôi màn hình", usesLowLayout(DpSize(360.dp, 380.dp)))
        assertFalse(usesLowLayout(DpSize(360.dp, 780.dp)))
    }

    @Test
    fun `this build is newer than every old release`() {
        assertTrue(BuildConfig.VERSION_NAME, BuildConfig.VERSION_NAME.isNotBlank())
        assertTrue(BuildConfig.VERSION_CODE >= 20000)
        assertTrue(
            "VERSION_NAME=${BuildConfig.VERSION_NAME} phải mới hơn v1.1.14",
            UpdateChecker.isNewerVersion(BuildConfig.VERSION_NAME, "1.1.14")
        )
        assertFalse(UpdateChecker.isNewerVersion("v1.1.14", BuildConfig.VERSION_NAME))
        assertFalse(UpdateChecker.isNewerVersion("v2.0.0", BuildConfig.VERSION_NAME))
        val workflow = File("../.github/workflows/build-release-apk.yml").readText()
        assertTrue(workflow.contains("20000"))
        assertFalse("bản phát hành không được quay về 1.1", Regex("""\b1\.1\.\$""").containsMatchIn(workflow))
    }
}
