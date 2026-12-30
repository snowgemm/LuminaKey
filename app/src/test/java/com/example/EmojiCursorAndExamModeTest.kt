package com.example

import com.example.data.GboardToolId
import com.example.engine.EmojiCatalog
import com.example.engine.TextTransformTools
import com.example.ime.ExamSafeGuard
import com.example.ime.TextEditCapabilities
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmojiCursorAndExamModeTest {

    @Test
    fun recentEmojisCappedToFourRowsAndFilterNonEmojiText() {
        assertEquals(32, EmojiCatalog.MAX_RECENT_EMOJIS)

        // Valid standard emojis (including skin tone, flags, keycaps, ZWJ)
        assertTrue(EmojiCatalog.isStrictEmoji("😂"))
        assertTrue(EmojiCatalog.isStrictEmoji("❤️"))
        assertTrue(EmojiCatalog.isStrictEmoji("👍🏽"))
        assertTrue(EmojiCatalog.isStrictEmoji("🇻🇳"))
        assertTrue(EmojiCatalog.isStrictEmoji("1️⃣"))
        assertTrue(EmojiCatalog.isStrictEmoji("🔥"))

        // Rejected: plain words, Unicode styled text, kaomoji, plain symbols
        assertFalse(EmojiCatalog.isStrictEmoji("Hell"))
        assertFalse(EmojiCatalog.isStrictEmoji("Okel"))
        assertFalse(EmojiCatalog.isStrictEmoji("Cam"))
        assertFalse(EmojiCatalog.isStrictEmoji("Cha"))
        assertFalse(EmojiCatalog.isStrictEmoji(TextTransformTools.styleUnicode("Hello", TextTransformTools.UnicodeStyle.SANS_BOLD)))
        assertFalse(EmojiCatalog.isStrictEmoji(TextTransformTools.styleUnicode("Okel", TextTransformTools.UnicodeStyle.CIRCLED)))
        assertFalse(EmojiCatalog.isStrictEmoji("(╯°□°）╯︵ ┻━┻"))
        assertFalse(EmojiCatalog.isStrictEmoji("→"))
        assertFalse(EmojiCatalog.isStrictEmoji("★"))
        assertFalse(EmojiCatalog.isStrictEmoji("₫"))

        val polluted = listOf(
            "Hell", "Okel", "Cam", "Cha", "→", "(•_•)",
            TextTransformTools.styleUnicode("Chào", TextTransformTools.UnicodeStyle.SANS_BOLD)
        ) + EmojiCatalog.categories.first().items.map { it.symbol }

        val sanitized = EmojiCatalog.sanitizeRecentEmojis(polluted)
        assertEquals(32, sanitized.size)
        assertTrue(sanitized.all { EmojiCatalog.isStrictEmoji(it) })
        assertFalse(sanitized.contains("Hell"))
        assertFalse(sanitized.contains("→"))
    }

    @Test
    fun cursorCapabilitiesDimUnavailableButtonsAndRespectBoundaries() {
        val emptyNoClip = TextEditCapabilities.compute(
            beforeCursor = "",
            afterCursor = "",
            selectedText = "",
            hasEditorSelection = false,
            manualSelectMode = false,
            hasClipboardText = false
        )
        assertFalse(emptyNoClip.hasText)
        assertFalse(emptyNoClip.canSelectAll)
        assertFalse(emptyNoClip.canCopy)
        assertFalse(emptyNoClip.canCut)
        assertFalse(emptyNoClip.canPaste)
        assertFalse(emptyNoClip.canMoveLeft)
        assertFalse(emptyNoClip.canMoveRight)
        assertFalse(emptyNoClip.canMoveUp)
        assertFalse(emptyNoClip.canMoveDown)
        assertFalse(emptyNoClip.canHome)
        assertFalse(emptyNoClip.canEnd)
        assertFalse(emptyNoClip.canCycleCase)
        assertFalse(emptyNoClip.canWrap)
        assertFalse(emptyNoClip.canBackspace)
        assertFalse(emptyNoClip.canToggleSelect)

        val atStartSingleLine = TextEditCapabilities.compute(
            beforeCursor = "",
            afterCursor = "xin chào",
            selectedText = "",
            hasEditorSelection = false,
            manualSelectMode = false,
            hasClipboardText = true
        )
        assertFalse(atStartSingleLine.canMoveLeft)
        assertFalse(atStartSingleLine.canHome)
        assertFalse(atStartSingleLine.canBackspace)
        assertFalse(atStartSingleLine.canMoveUp)
        assertFalse(atStartSingleLine.canMoveDown)
        assertTrue(atStartSingleLine.canMoveRight)
        assertTrue(atStartSingleLine.canEnd)
        assertTrue(atStartSingleLine.canSelectAll)
        assertTrue(atStartSingleLine.canPaste)
        assertFalse(atStartSingleLine.canCopy)
        assertFalse(atStartSingleLine.canCut)

        val atEndSingleLine = TextEditCapabilities.compute(
            beforeCursor = "xin chào",
            afterCursor = "",
            selectedText = "",
            hasEditorSelection = false,
            manualSelectMode = false,
            hasClipboardText = false
        )
        assertTrue(atEndSingleLine.canMoveLeft)
        assertTrue(atEndSingleLine.canHome)
        assertTrue(atEndSingleLine.canBackspace)
        assertTrue(atEndSingleLine.canCycleCase)
        assertFalse(atEndSingleLine.canMoveRight)
        assertFalse(atEndSingleLine.canEnd)
        assertFalse(atEndSingleLine.canMoveUp)
        assertFalse(atEndSingleLine.canMoveDown)
        assertFalse(atEndSingleLine.canWrap)

        val multiLineMiddle = TextEditCapabilities.compute(
            beforeCursor = "dòng một\ndòng hai",
            afterCursor = "\ndòng ba",
            selectedText = "",
            hasEditorSelection = false,
            manualSelectMode = false,
            hasClipboardText = false
        )
        assertTrue(multiLineMiddle.canMoveUp)
        assertTrue(multiLineMiddle.canMoveDown)
        assertTrue(multiLineMiddle.canMoveLeft)
        assertTrue(multiLineMiddle.canMoveRight)

        val allSelected = TextEditCapabilities.compute(
            beforeCursor = "",
            afterCursor = "",
            selectedText = "toàn bộ văn bản",
            hasEditorSelection = true,
            manualSelectMode = false,
            hasClipboardText = true
        )
        assertTrue(allSelected.isAllSelected)
        assertFalse(allSelected.canSelectAll)
        assertTrue(allSelected.canCopy)
        assertTrue(allSelected.canCut)
        assertTrue(allSelected.canWrap)
        assertTrue(allSelected.canCycleCase)
        assertTrue(allSelected.canBackspace)

        val examModeClipboardBlocked = TextEditCapabilities.compute(
            beforeCursor = "câu trả lời",
            afterCursor = "",
            selectedText = "",
            hasEditorSelection = false,
            manualSelectMode = false,
            hasClipboardText = true,
            examSafeMode = true
        )
        assertFalse(examModeClipboardBlocked.canPaste)
    }

    @Test
    fun examSafeGuardDetectsOlmAndBlocksFocusStealTools() {
        assertTrue(ExamSafeGuard.isExamHostPackage("vn.olm.app"))
        assertTrue(ExamSafeGuard.isExamHostPackage("vn.olm.mobile"))
        assertTrue(ExamSafeGuard.isExamHostPackage("com.olm.vn"))
        assertTrue(ExamSafeGuard.isExamHostPackage("vn.azota.app"))

        assertFalse(ExamSafeGuard.isExamHostPackage("com.android.chrome"))
        assertFalse(ExamSafeGuard.isExamHostPackage("com.brave.browser"))
        assertFalse(ExamSafeGuard.isExamHostPackage("com.solmusic.player"))
        assertFalse(ExamSafeGuard.isExamHostPackage("com.zing.zalo"))
        assertFalse(ExamSafeGuard.isExamHostPackage(null))
        assertFalse(ExamSafeGuard.isExamHostPackage(""))

        // Focus-stealing or exam-risky tools must be blocked
        assertTrue(ExamSafeGuard.isToolBlockedInExam(GboardToolId.SETTINGS))
        assertTrue(ExamSafeGuard.isToolBlockedInExam(GboardToolId.AI_ASSIST))
        assertTrue(ExamSafeGuard.isToolBlockedInExam(GboardToolId.TRANSLATE))
        assertTrue(ExamSafeGuard.isToolBlockedInExam(GboardToolId.OCR_SCAN))
        assertTrue(ExamSafeGuard.isToolBlockedInExam(GboardToolId.CLIPBOARD))
        assertTrue(ExamSafeGuard.isToolBlockedInExam(GboardToolId.FLOATING))
        assertTrue(ExamSafeGuard.isToolBlockedInExam(GboardToolId.QUICK_SHORTCUTS))

        // Core safe tools stay available
        assertFalse(ExamSafeGuard.isToolBlockedInExam(GboardToolId.TEXT_EDIT))
        assertFalse(ExamSafeGuard.isToolBlockedInExam(GboardToolId.NUMPAD))
        assertFalse(ExamSafeGuard.isToolBlockedInExam(GboardToolId.UNDO))
        assertFalse(ExamSafeGuard.isToolBlockedInExam(GboardToolId.REDO))
        assertFalse(ExamSafeGuard.isToolBlockedInExam(GboardToolId.EXAM_MODE))
    }
}
