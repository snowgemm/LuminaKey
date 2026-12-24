package com.example.engine

import android.view.KeyEvent
import android.view.inputmethod.CompletionInfo
import android.view.inputmethod.CorrectionInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputConnectionWrapper
import android.view.inputmethod.InputContentInfo
import android.view.inputmethod.SurroundingText
import android.os.Bundle
import androidx.annotation.RequiresApi

/** Tin báo vị trí con trỏ đến từ đâu. */
enum class SelectionEcho {
    /** Đúng chỗ bàn phím vừa đặt con trỏ. */
    LATEST,
    /** Tin cũ, ứng dụng còn chưa xử lý xong các phím gõ sau đó. */
    STALE,
    /** Người dùng hoặc ứng dụng đã dời con trỏ. */
    FOREIGN,
    /** Bàn phím không biết con trỏ đang ở đâu nên không kết luận được. */
    UNKNOWN
}

/**
 * Bản nhớ của bàn phím về chữ ngay trước con trỏ. Khi gõ nhanh, ứng dụng trả lời trễ vài phím:
 * câu trả lời trùng với một trạng thái vừa qua là tin cũ, không phải chữ đã bị đổi.
 * Chỉ nằm trong bộ nhớ, không ghi hay gửi đi đâu.
 */
class EditorShadow(private val clock: () -> Long) {
    private class Past(val text: String, val complete: Boolean, val cursor: Int, val replacedAtMs: Long, var echoed: Boolean = false)

    private val past = ArrayDeque<Past>()
    private var text = ""
    /** [text] có chạm tới đầu ô nhập hay không. */
    private var complete = false
    private var composingLength = 0
    private var lastEditMs = -STALE_ECHO_MS

    /** Vị trí con trỏ dự kiến, -1 khi không biết. */
    var cursor = -1
        private set

    /** Đang bôi đen và bàn phím chưa gõ đè lên. */
    var hasSelection = false
        private set

    fun startAt(selStart: Int, selEnd: Int) {
        past.clear()
        text = ""
        composingLength = 0
        cursor = if (selStart < 0 || selEnd < 0) -1 else minOf(selStart, selEnd)
        complete = cursor == 0
        hasSelection = selStart != selEnd
    }

    fun forget() = startAt(-1, -1)

    private fun isRecent() = clock() - lastEditMs < STALE_ECHO_MS

    private fun dropOldPast() {
        val now = clock()
        while (past.isNotEmpty() && now - past.first().replacedAtMs >= STALE_ECHO_MS) past.removeFirst()
    }

    private fun beforeEdit() {
        val now = clock()
        lastEditMs = now
        hasSelection = false
        dropOldPast()
        past.addLast(Past(text, complete, cursor, now))
        if (past.size > MAX_PAST) past.removeFirst()
    }

    private fun setText(next: String) {
        if (next.length > MAX_TAIL) {
            text = next.takeLast(MAX_TAIL)
            complete = false
        } else {
            text = next
        }
    }

    fun insert(inserted: String, composing: Boolean = false) {
        beforeEdit()
        if (cursor >= 0) cursor = (cursor - composingLength).coerceAtLeast(0) + inserted.length
        setText(text.dropLast(composingLength) + inserted)
        composingLength = if (composing) inserted.length else 0
    }

    fun deleteBefore(length: Int) {
        beforeEdit()
        if (cursor >= 0) cursor = (cursor - length).coerceAtLeast(0)
        text = text.dropLast(length)
    }

    fun deleteCodePointsBefore(count: Int) {
        val available = text.codePointCount(0, text.length)
        if (count > available && !complete) {
            deleteBefore(text.length)
            // Không biết những ký tự còn lại dài bao nhiêu.
            cursor = -1
        } else {
            deleteBefore(text.length - text.offsetByCodePoints(text.length, -minOf(count, available)))
        }
    }

    fun finishComposing() {
        composingLength = 0
    }

    fun markComposing(start: Int, end: Int) {
        composingLength = if (end == cursor) end - start else 0
    }

    private fun matches(read: String, asked: Int, known: String, knownComplete: Boolean): Boolean {
        val tail = known.takeLast(asked)
        return read.endsWith(tail) && !(knownComplete && read.length != tail.length)
    }

    /** Chữ trước con trỏ nên tin, từ câu trả lời [read] của ứng dụng. null nghĩa là không ai biết. */
    fun resolve(read: String?, asked: Int): String? {
        val known = text.isNotEmpty() || complete
        if (read == null) return if (known) text.takeLast(asked) else null
        if (!matches(read, asked, text, complete)) {
            if (isRecent()) {
                dropOldPast()
                if (past.any { matches(read, asked, it.text, it.complete) }) return text.takeLast(asked)
            }
            past.clear()
            text = ""
            complete = false
        }
        if (read.length >= text.length) {
            text = read
            complete = read.length < asked
        }
        return read
    }

    fun onSelection(selStart: Int, selEnd: Int): SelectionEcho {
        if (cursor < 0 && isRecent() && selStart == selEnd && selStart != 0) return SelectionEcho.UNKNOWN
        if (selStart == selEnd && isRecent()) {
            dropOldPast()
            // Vị trí 0 là ứng dụng vừa xóa ô (bấm Gửi), không bao giờ coi là tin cũ.
            val index = if (selStart == 0) -1 else past.indexOfFirst { !it.echoed && it.cursor == selStart }
            // Thay một chữ bằng chữ có dấu thì con trỏ lùi rồi về chỗ cũ, nên chỉ đánh dấu tới lần trùng đầu tiên.
            for (i in 0..index) past[i].echoed = true
            if (selStart == cursor) return SelectionEcho.LATEST
            if (index >= 0) return SelectionEcho.STALE
        }
        val moved = cursor != selStart || selStart != selEnd
        if (moved) startAt(selStart, selEnd)
        return SelectionEcho.FOREIGN
    }

    private companion object {
        const val MAX_TAIL = 64
        const val MAX_PAST = 32
    }
}

/** Ghi mọi thay đổi của bàn phím vào [shadow] và lọc câu trả lời trễ của ứng dụng. */
class TrackedConnection(val raw: InputConnection, private val shadow: EditorShadow) : InputConnectionWrapper(raw, false) {

    override fun commitText(text: CharSequence?, newCursorPosition: Int): Boolean {
        if (newCursorPosition == 1) shadow.insert(text?.toString().orEmpty()) else shadow.forget()
        return super.commitText(text, newCursorPosition)
    }

    override fun setComposingText(text: CharSequence?, newCursorPosition: Int): Boolean {
        if (newCursorPosition == 1) shadow.insert(text?.toString().orEmpty(), composing = true) else shadow.forget()
        return super.setComposingText(text, newCursorPosition)
    }

    override fun finishComposingText(): Boolean {
        shadow.finishComposing()
        return super.finishComposingText()
    }

    override fun setComposingRegion(start: Int, end: Int): Boolean {
        shadow.markComposing(start, end)
        return super.setComposingRegion(start, end)
    }

    override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
        if (beforeLength > 0) shadow.deleteBefore(beforeLength)
        return super.deleteSurroundingText(beforeLength, afterLength)
    }

    override fun deleteSurroundingTextInCodePoints(beforeLength: Int, afterLength: Int): Boolean {
        if (beforeLength > 0) shadow.deleteCodePointsBefore(beforeLength)
        return super.deleteSurroundingTextInCodePoints(beforeLength, afterLength)
    }

    override fun getTextBeforeCursor(n: Int, flags: Int): CharSequence? =
        shadow.resolve(super.getTextBeforeCursor(n, flags)?.toString(), n)

    @RequiresApi(31)
    override fun getSurroundingText(beforeLength: Int, afterLength: Int, flags: Int): SurroundingText? {
        val answer = super.getSurroundingText(beforeLength, afterLength, flags) ?: return null
        val all = answer.text.toString()
        val start = answer.selectionStart
        val end = answer.selectionEnd
        if (beforeLength <= 0 || start < 0 || start != end || start > all.length) return answer
        val read = all.substring(0, start)
        val before = shadow.resolve(read, beforeLength) ?: return answer
        if (before == read) return answer
        return SurroundingText(before + all.substring(start), before.length, before.length, -1)
    }

    /** Phím Enter ở ô nhiều dòng: ứng dụng tự xuống dòng, con trỏ tiến một ký tự. */
    fun sendNewlineKey() {
        shadow.insert("\n")
        InputConnectionQuirks.sendRawKey(raw, KeyEvent.KEYCODE_ENTER)
    }

    private inline fun <T> untracked(action: () -> T): T {
        shadow.forget()
        return action()
    }

    override fun setSelection(start: Int, end: Int): Boolean {
        shadow.startAt(start, end)
        return super.setSelection(start, end)
    }

    override fun sendKeyEvent(event: KeyEvent?): Boolean = untracked { super.sendKeyEvent(event) }
    override fun performContextMenuAction(id: Int): Boolean = untracked { super.performContextMenuAction(id) }
    override fun performEditorAction(editorAction: Int): Boolean = untracked { super.performEditorAction(editorAction) }
    override fun commitCompletion(text: CompletionInfo?): Boolean = untracked { super.commitCompletion(text) }
    override fun commitCorrection(correctionInfo: CorrectionInfo?): Boolean = untracked { super.commitCorrection(correctionInfo) }

    @RequiresApi(25)
    override fun commitContent(inputContentInfo: InputContentInfo, flags: Int, opts: Bundle?): Boolean =
        untracked { super.commitContent(inputContentInfo, flags, opts) }
}
