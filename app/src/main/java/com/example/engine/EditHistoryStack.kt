package com.example.engine

/**
 * Gboard-style centered single-pill Undo/Redo state machine:
 * - [HIDDEN]: No active reversible edit (normal suggestions or pinned tools show).
 * - [UNDO]: Shows ONLY the centered `↩ Hoàn tác` pill.
 * - [REDO]: Shows ONLY the centered `↪ Làm lại` pill (strictly after tapping Undo).
 */
enum class QuickUndoBanner {
    HIDDEN,
    UNDO,
    REDO
}

sealed class EditCommand {
    abstract val label: String
    abstract val previewText: String

    data class Delete(
        val deletedText: String,
        override val label: String = "Đã xóa"
    ) : EditCommand() {
        override val previewText: String get() = deletedText
    }

    data class Replace(
        val oldText: String,
        val newText: String,
        override val label: String = "Thay thế"
    ) : EditCommand() {
        override val previewText: String get() = oldText
    }
}

/**
 * Atomic, coalescing edit-history engine for IME deletion & reversible replacements.
 *
 * Solves two chronic IME bugs:
 * 1. Continuous hold-delete or rapid manual Backspace taps coalesce into ONE single
 *    [EditCommand.Delete] instead of slicing into 10-char chunks that spew out on repeat Undo.
 * 2. The centered Gboard-style quick pill strictly toggles 1-to-1 (`Hoàn tác` <-> `Làm lại`)
 *    for the current edit session; older edits stay safely in [historyEntries] for long-press.
 */
class EditHistoryStack(
    private val maxHistory: Int = 15,
    private val coalesceWindowMs: Long = 2_400L,
    private val minCharsToUnlockBanner: Int = 2
) {
    private val undoStack = ArrayDeque<EditCommand>()
    private val redoStack = ArrayDeque<EditCommand>()

    private var activeDeleteOpen: Boolean = false
    private var activeDeleteLabel: String = "Đã xóa"
    private var lastDeleteEventMs: Long = 0L

    /** The single session command controlled by the centered Gboard-style Undo <-> Redo pill. */
    private var activeQuickUndo: EditCommand? = null
    private var activeQuickRedo: EditCommand? = null

    var quickBanner: QuickUndoBanner = QuickUndoBanner.HIDDEN
        private set

    val canUndo: Boolean get() = undoStack.isNotEmpty() || activeQuickUndo != null
    val canRedo: Boolean get() = redoStack.isNotEmpty() || activeQuickRedo != null

    fun historyEntries(limit: Int = 8): List<Pair<String, String>> {
        val out = ArrayList<Pair<String, String>>(limit)
        val seen = HashSet<String>(limit * 2)
        for (i in undoStack.size - 1 downTo 0) {
            val cmd = undoStack[i]
            val raw = cmd.previewText
            val preview = raw.trim().replace('\n', ' ').take(32)
            if (preview.isNotEmpty() && seen.add(raw)) {
                out.add("${cmd.label}: $preview" to raw)
                if (out.size >= limit) break
            }
        }
        return out
    }

    /**
     * Records a deleted chunk from Backspace (single tap, hold-char, or hold-word).
     * Contiguous deletions within [coalesceWindowMs] (or while holding) prepend into ONE command.
     */
    fun recordDeletedPiece(
        piece: String,
        label: String = "Đã xóa",
        nowMs: Long = 0L,
        isContinuousGesture: Boolean = false,
        forceShowBanner: Boolean = false
    ) {
        if (piece.isEmpty()) return
        val canCoalesce = activeDeleteOpen &&
            undoStack.isNotEmpty() &&
            undoStack.last() is EditCommand.Delete &&
            (isContinuousGesture || nowMs == 0L || (nowMs - lastDeleteEventMs) in 0L..coalesceWindowMs)

        val updated: EditCommand.Delete = if (canCoalesce) {
            val prev = undoStack.removeLast() as EditCommand.Delete
            EditCommand.Delete(
                deletedText = piece + prev.deletedText,
                label = if (isContinuousGesture) label else activeDeleteLabel
            )
        } else {
            activeDeleteLabel = label
            EditCommand.Delete(deletedText = piece, label = label)
        }

        undoStack.addLast(updated)
        trimUndoStack()
        redoStack.clear()
        activeDeleteOpen = true
        lastDeleteEventMs = nowMs
        activeQuickUndo = updated
        activeQuickRedo = null

        if (forceShowBanner || updated.deletedText.length >= minCharsToUnlockBanner) {
            quickBanner = QuickUndoBanner.UNDO
        }
    }

    /**
     * Records an atomic block deletion (swipe-delete, selection delete, cut, or glide word delete).
     * Always closes any prior delete group and shows the centered `↩ Hoàn tác` pill immediately.
     */
    fun recordAtomicDelete(deletedText: String, label: String = "Đã xóa", nowMs: Long = 0L) {
        if (deletedText.isEmpty()) return
        // If user just did repeat-delete right before a word-delete, merge cleanly if within window
        if (activeDeleteOpen &&
            undoStack.isNotEmpty() &&
            undoStack.last() is EditCommand.Delete &&
            (nowMs == 0L || (nowMs - lastDeleteEventMs) in 0L..coalesceWindowMs)
        ) {
            val prev = undoStack.removeLast() as EditCommand.Delete
            val merged = EditCommand.Delete(deletedText = deletedText + prev.deletedText, label = label)
            undoStack.addLast(merged)
            trimUndoStack()
            redoStack.clear()
            activeDeleteOpen = false
            activeQuickUndo = merged
            activeQuickRedo = null
            quickBanner = QuickUndoBanner.UNDO
            return
        }

        val cmd = EditCommand.Delete(deletedText = deletedText, label = label)
        undoStack.addLast(cmd)
        trimUndoStack()
        redoStack.clear()
        activeDeleteOpen = false
        lastDeleteEventMs = nowMs
        activeQuickUndo = cmd
        activeQuickRedo = null
        quickBanner = QuickUndoBanner.UNDO
    }

    /**
     * Records a reversible replacement (e.g. 1-tap emoji phrase replace or AI rewrite).
     */
    fun recordReplace(oldText: String, newText: String, label: String = "Thay thế") {
        if (oldText.isEmpty() || oldText == newText) return
        val cmd = EditCommand.Replace(oldText = oldText, newText = newText, label = label)
        undoStack.addLast(cmd)
        trimUndoStack()
        redoStack.clear()
        activeDeleteOpen = false
        activeQuickUndo = cmd
        activeQuickRedo = null
        quickBanner = QuickUndoBanner.UNDO
    }

    /**
     * Invoked when user taps the centered `↩ Hoàn tác` pill (or Tools Undo).
     * Strictly undoes the active session command and switches the centered pill to `↪ Làm lại`.
     */
    fun popUndo(): EditCommand? {
        activeDeleteOpen = false
        val quick = activeQuickUndo
        if (quick != null) {
            if (undoStack.lastOrNull() == quick) {
                undoStack.removeLast()
            }
            redoStack.addLast(quick)
            activeQuickUndo = null
            activeQuickRedo = quick
            quickBanner = QuickUndoBanner.REDO
            return quick
        }
        if (undoStack.isEmpty()) return null
        val cmd = undoStack.removeLast()
        redoStack.addLast(cmd)
        activeQuickUndo = null
        activeQuickRedo = cmd
        quickBanner = QuickUndoBanner.REDO
        return cmd
    }

    /**
     * Invoked when user taps the centered `↪ Làm lại` pill (or Tools Redo).
     * Strictly re-applies the undone command and flips the centered pill back to `↩ Hoàn tác`.
     */
    fun popRedo(): EditCommand? {
        activeDeleteOpen = false
        val quick = activeQuickRedo
        if (quick != null) {
            if (redoStack.lastOrNull() == quick) {
                redoStack.removeLast()
            }
            undoStack.addLast(quick)
            trimUndoStack()
            activeQuickRedo = null
            activeQuickUndo = quick
            quickBanner = QuickUndoBanner.UNDO
            return quick
        }
        if (redoStack.isEmpty()) return null
        val cmd = redoStack.removeLast()
        undoStack.addLast(cmd)
        trimUndoStack()
        activeQuickRedo = null
        activeQuickUndo = cmd
        quickBanner = QuickUndoBanner.UNDO
        return cmd
    }

    /**
     * Dismisses the centered Quick Undo/Redo pill (called on new typing, Space, paste, or external cursor jump).
     * Keeps older undo history available via long-press / Tools.
     */
    fun dismissQuickBanner() {
        activeDeleteOpen = false
        activeQuickUndo = null
        activeQuickRedo = null
        quickBanner = QuickUndoBanner.HIDDEN
    }

    /** Marks the end of a continuous hold-delete gesture without hiding the pill. */
    fun sealActiveDeleteGroup() {
        activeDeleteOpen = false
    }

    fun clearAll() {
        undoStack.clear()
        redoStack.clear()
        activeDeleteOpen = false
        activeQuickUndo = null
        activeQuickRedo = null
        lastDeleteEventMs = 0L
        quickBanner = QuickUndoBanner.HIDDEN
    }

    private fun trimUndoStack() {
        while (undoStack.size > maxHistory) undoStack.removeFirst()
    }
}
