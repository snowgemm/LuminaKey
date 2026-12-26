package com.example

import androidx.compose.ui.geometry.Offset
import com.example.ai.OpenRouterClient
import com.example.data.AppAnnouncement
import com.example.data.ClipboardSmartExtractor
import com.example.data.LocalKeyboardMirror
import com.example.data.TextShortcut
import com.example.data.UpdateChecker
import com.example.ui.computeStrokeBounds
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AuditAndUpgradeTest {

    @Test
    fun computeStrokeBoundsHandlesZeroAndNegativeCoordinates() {
        val strokes = listOf(
            listOf(Offset(-12f, -4f), Offset(-2f, -1f)),
            listOf(Offset(-20f, -10f), Offset(0f, 0f))
        )
        val bounds = computeStrokeBounds(strokes)
        assertNotNull(bounds)
        assertEquals(-20f, bounds!!.minX, 0.001f)
        assertEquals(0f, bounds.maxX, 0.001f)
        assertEquals(-10f, bounds.minY, 0.001f)
        assertEquals(0f, bounds.maxY, 0.001f)
    }

    @Test
    fun computeStrokeBoundsReturnsNullForEmptyStrokes() {
        assertNull(computeStrokeBounds(emptyList()))
        assertNull(computeStrokeBounds(listOf(emptyList())))
    }

    @Test
    fun updateCheckerValidatesRepoSlugStrictly() {
        assertTrue(UpdateChecker.isValidRepoSlug("snowgemm/LuminaKey"))
        assertTrue(UpdateChecker.isValidRepoSlug("org_1/repo.name-2"))
        assertFalse(UpdateChecker.isValidRepoSlug("../evil/repo"))
        assertFalse(UpdateChecker.isValidRepoSlug("owner/repo?foo=bar"))
        assertFalse(UpdateChecker.isValidRepoSlug("owner/repo/extra"))
        assertFalse(UpdateChecker.isValidRepoSlug("onlyowner"))
        assertFalse(UpdateChecker.isValidRepoSlug("owner/repo#frag"))
    }

    @Test
    fun updateCheckerParsesFourCategoryReleaseNotes() {
        val raw = """
            ## LuminaKey v2.1.0

            ### Added
            - Hộp thoại cập nhật kiểu Zalith
            - Sao lưu cài đặt ra tệp

            ### Updated
            - Sửa lỗi giải phóng CameraX

            ### Removed
            - Xóa email quản trị viết cứng

            ### Other Changes
            - Bổ sung kiểm thử tự động
        """.trimIndent()

        val sections = UpdateChecker.parseReleaseNotes(raw)
        assertEquals(4, sections.size)
        assertEquals(UpdateChecker.ReleaseNoteCategory.ADDED, sections[0].category)
        assertEquals(2, sections[0].items.size)
        assertEquals(UpdateChecker.ReleaseNoteCategory.UPDATED, sections[1].category)
        assertEquals(UpdateChecker.ReleaseNoteCategory.REMOVED, sections[2].category)
        assertEquals(UpdateChecker.ReleaseNoteCategory.OTHER, sections[3].category)
    }

    @Test
    fun announcementTargetingAndSafeUrlValidationWork() {
        val notice = AppAnnouncement(
            enabled = true,
            id = "notice-2026-12",
            type = "celebration",
            title = "Chào bản mới",
            message = "Đã có bản cập nhật mới.",
            actionLabel = "Xem thêm",
            actionUrl = "https://github.com/snowgemm/LuminaKey/releases",
            dismissible = true,
            minVersionCode = 20000,
            maxVersionCode = 20999
        )
        assertTrue(notice.shouldShowFor(20024, dismissedId = ""))
        assertFalse(notice.shouldShowFor(20024, dismissedId = "notice-2026-12"))
        assertFalse(notice.shouldShowFor(19999, dismissedId = ""))
        assertFalse(notice.shouldShowFor(21000, dismissedId = ""))
        assertEquals("https://github.com/snowgemm/LuminaKey/releases", notice.safeActionUrl())

        val unsafe = notice.copy(actionUrl = "javascript:alert(1)")
        assertNull(unsafe.safeActionUrl())
    }

    @Test
    fun clipboardSmartExtractorHandlesOversizedInputSafely() {
        val hugeText = "a".repeat(20_000) + " 123456"
        val chips = ClipboardSmartExtractor.extractSmartChips(hugeText)
        // OTP at index 20001 is past the 2048-char regex safety cap, and call completes instantly.
        assertTrue(chips.isEmpty())

        val shortOtp = ClipboardSmartExtractor.extractSmartChips("Mã OTP xác thực của bạn là 482913")
        assertTrue(shortOtp.any { it.pastePayload == "482913" })
    }

    @Test
    fun openRouterBoundedReaderCapsStreamLength() {
        val payload = "x".repeat(500)
        val result = OpenRouterClient.readBoundedText(
            ByteArrayInputStream(payload.toByteArray(StandardCharsets.UTF_8)),
            maxBytes = 128
        )
        assertEquals(128, result.length)
    }

    @Test
    fun localBackupRoundTripPreservesKeepRawBlockedSuggestionsAndSummary() {
        val ctx = RuntimeEnvironment.getApplication()
        val mirror = LocalKeyboardMirror(ctx)
        mirror.clearLocalCache()
        mirror.clearAllLearnedData()

        mirror.saveShortcuts(listOf(TextShortcut(id = "s1", trigger = "dc", expansion = "Hà Nội", enabled = true)))
        mirror.recordLearnedWord("lumina")
        mirror.addKeepRawWord("cursor")
        mirror.blockSuggestion("spamword")

        val summaryBefore = mirror.backupSummary()
        assertEquals(1, summaryBefore.shortcutsCount)
        assertTrue(summaryBefore.learnedWordsCount >= 1)
        assertEquals(1, summaryBefore.keepRawWordsCount)

        val exported = mirror.exportBackupJson()

        mirror.clearLocalCache()
        mirror.clearAllLearnedData()
        assertTrue(mirror.loadKeepRawWords().isEmpty())
        assertTrue(mirror.loadBlockedSuggestions().isEmpty())

        assertTrue(mirror.importBackupJson(exported))
        assertEquals(1, mirror.loadShortcuts().size)
        assertTrue("cursor" in mirror.loadKeepRawWords())
        assertTrue("spamword" in mirror.loadBlockedSuggestions())
        assertTrue("lumina" in mirror.loadLearnedWords())

        mirror.saveIgnoredUpdateVersion("2.5.0")
        assertEquals("2.5.0", mirror.loadIgnoredUpdateVersion())
        mirror.saveDismissedAnnouncementId("notice-1")
        assertEquals("notice-1", mirror.loadDismissedAnnouncementId())
    }
}
