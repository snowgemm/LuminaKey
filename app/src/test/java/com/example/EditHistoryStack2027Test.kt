package com.example

import com.example.engine.EditCommand
import com.example.engine.EditHistoryStack
import com.example.engine.QuickUndoBanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditHistoryStack2027Test {

    @Test
    fun continuousHoldDeleteCoalescesIntoSingleUndoRedoToggleNeverSpewsChunks() {
        val stack = EditHistoryStack()
        // Record an older deletion 10 seconds earlier
        stack.recordAtomicDelete("đoạn cũ từ 5 phút trước", label = "Đã xóa", nowMs = 1_000L)
        stack.dismissQuickBanner()
        assertEquals(QuickUndoBanner.HIDDEN, stack.quickBanner)

        // Now user holds Backspace to delete a 35-char sentence backward (char-by-char then word-by-word)
        val sentence = "Hôm nay trời đẹp quá đi uống trà sữa"
        var now = 20_000L
        var pos = sentence.length
        // Stage 2: 12 chars char-by-char
        repeat(12) {
            pos--
            stack.recordDeletedPiece(
                piece = sentence.substring(pos, pos + 1),
                label = "Giữ xóa",
                nowMs = now,
                isContinuousGesture = true
            )
            now += 50L
        }
        // Stage 3: remaining words deleted in chunks
        val rest = sentence.substring(0, pos)
        stack.recordDeletedPiece(
            piece = rest,
            label = "Giữ xóa",
            nowMs = now,
            isContinuousGesture = true,
            forceShowBanner = true
        )

        // Must show ONLY Undo first
        assertEquals(QuickUndoBanner.UNDO, stack.quickBanner)

        // Tap Undo: restores ENTIRE sentence in ONE shot, flips banner to ONLY Redo
        val undone = stack.popUndo() as? EditCommand.Delete
        assertNotNull(undone)
        assertEquals(sentence, undone!!.deletedText)
        assertEquals(QuickUndoBanner.REDO, stack.quickBanner)

        // Tap Redo: deletes ENTIRE sentence back, flips banner to ONLY Undo
        val redone = stack.popRedo() as? EditCommand.Delete
        assertNotNull(redone)
        assertEquals(sentence, redone!!.deletedText)
        assertEquals(QuickUndoBanner.UNDO, stack.quickBanner)

        // Tap Undo again: still strictly toggles the SAME sentence (NEVER spews "đoạn cũ từ 5 phút trước")
        val undoneAgain = stack.popUndo() as? EditCommand.Delete
        assertEquals(sentence, undoneAgain?.deletedText)
        assertEquals(QuickUndoBanner.REDO, stack.quickBanner)
    }

    @Test
    fun rapidManualBackspaceTapsCoalesceAndUnlockUndo() {
        val stack = EditHistoryStack()
        val word = "chào"
        var now = 5_000L
        for (i in word.length - 1 downTo 0) {
            stack.recordDeletedPiece(
                piece = word[i].toString(),
                label = "Đã xóa",
                nowMs = now,
                isContinuousGesture = false
            )
            now += 180L
        }
        assertEquals(QuickUndoBanner.UNDO, stack.quickBanner)
        val undone = stack.popUndo() as? EditCommand.Delete
        assertEquals("chào", undone?.deletedText)
        assertEquals(QuickUndoBanner.REDO, stack.quickBanner)
    }

    @Test
    fun replaceCommandAndDismissBehavior() {
        val stack = EditHistoryStack()
        stack.recordReplace(oldText = "trà sữa", newText = "🧋 ", label = "Đổi thành 🧋")
        assertEquals(QuickUndoBanner.UNDO, stack.quickBanner)

        val undoCmd = stack.popUndo() as? EditCommand.Replace
        assertNotNull(undoCmd)
        assertEquals("trà sữa", undoCmd!!.oldText)
        assertEquals("🧋 ", undoCmd.newText)
        assertEquals(QuickUndoBanner.REDO, stack.quickBanner)

        val redoCmd = stack.popRedo() as? EditCommand.Replace
        assertEquals("🧋 ", redoCmd?.newText)
        assertEquals(QuickUndoBanner.UNDO, stack.quickBanner)

        // New typing dismisses quick pill, while long-press history stays intact
        stack.dismissQuickBanner()
        assertEquals(QuickUndoBanner.HIDDEN, stack.quickBanner)
        assertTrue(stack.historyEntries().isNotEmpty())
    }
}
