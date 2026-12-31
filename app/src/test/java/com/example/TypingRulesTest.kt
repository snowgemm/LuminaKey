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
import com.example.ui.FloatingKeyboardGeometry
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

    @Test
    fun `floating keyboard opens lifted above bottom nav bar without drag dead zone`() {
        val density = 3f
        val windowH = 800f * density
        val kbH = FloatingKeyboardGeometry.estimateHeightPx(density = density, showNumberRow = true, heightScale = 1.0f)
        val navInset = 24f * density

        // Old saved bottom-stuck positions (0.52f or 0.80f) must lift to clear the nav bar by 44dp on open
        for (staleY in listOf(0.52f, 0.78f, 0.85f)) {
            val liftedFrac = FloatingKeyboardGeometry.ensureOpenClearanceFraction(
                currentYFraction = staleY,
                windowHeightPx = windowH,
                keyboardHeightPx = kbH,
                safeBottomInsetPx = navInset,
                density = density
            )
            val topPx = FloatingKeyboardGeometry.resolveOffsetYPx(
                yFraction = liftedFrac,
                windowHeightPx = windowH,
                keyboardHeightPx = kbH,
                safeBottomInsetPx = navInset,
                density = density,
                isDragging = false
            )
            val bottomGapDp = (windowH - (topPx + kbH) - navInset) / density
            assertTrue("khoảng hở dưới khi mở phải >= 43dp nhưng là $bottomGapDp", bottomGapDp >= 43.5f)
            assertFalse(
                "khi mới mở không được nằm sẵn trong vùng gắn đáy",
                FloatingKeyboardGeometry.isNearBottomDock(liftedFrac, windowH, kbH, navInset, density)
            )
        }

        // User-chosen higher position is preserved on open
        val highFrac = FloatingKeyboardGeometry.ensureOpenClearanceFraction(
            currentYFraction = 0.18f,
            windowHeightPx = windowH,
            keyboardHeightPx = kbH,
            safeBottomInsetPx = navInset,
            density = density
        )
        assertEquals(0.18f, highFrac, 0.001f)

        // Dragging down to bottom has zero dead-zone overscroll and triggers dock accurately
        val clampedDragFrac = FloatingKeyboardGeometry.clampDragYFraction(
            candidateYFraction = 0.99f,
            windowHeightPx = windowH,
            keyboardHeightPx = kbH,
            safeBottomInsetPx = navInset,
            density = density
        )
        val renderedDragTop = FloatingKeyboardGeometry.resolveOffsetYPx(
            yFraction = clampedDragFrac,
            windowHeightPx = windowH,
            keyboardHeightPx = kbH,
            safeBottomInsetPx = navInset,
            density = density,
            isDragging = true
        )
        assertEquals(renderedDragTop, clampedDragFrac * windowH, 0.5f)
        assertTrue(FloatingKeyboardGeometry.isNearBottomDock(clampedDragFrac, windowH, kbH, navInset, density))
    }
}
