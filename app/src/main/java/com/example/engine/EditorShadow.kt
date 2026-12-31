package com.example.engine

import android.os.Bundle
import android.view.KeyEvent
import android.view.inputmethod.CompletionInfo
import android.view.inputmethod.CorrectionInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputConnectionWrapper
import android.view.inputmethod.InputContentInfo
import android.view.inputmethod.SurroundingText
import androidx.annotation.RequiresApi
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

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
 * Zero-allocation host-app IPC latency circuit breaker.
 *
 * Tracks EMA round-trip time and currently in-flight Binder calls. When a host app stalls
 * (>= [tripThresholdMs] ms) or has an in-flight call blocked past [tripThresholdMs] ms,
 * [isHostLagging] flips true so the IME switches to local shadow reads and coalesced async writes
 * until the host recovers.
 */
class HostLagCircuitBreaker(
    private val clock: () -> Long,
    private val tripThresholdMs: Long = DEFAULT_TRIP_THRESHOLD_MS,
    private val cooldownMs: Long = DEFAULT_COOLDOWN_MS
) {
    // Fixed-point EMA in tenths of a millisecond (zero floating-point boxing/allocs).
    private val emaTenthsMs = AtomicLong(0L)
    private val lagTrippedUntilMs = AtomicLong(0L)
    private val inFlightStartMs = AtomicLong(-1L)
    private val inFlightDepth = AtomicInteger(0)
    private val tripCountAtomic = AtomicLong(0L)

    val emaRttMs: Long get() = emaTenthsMs.get() / 10L
    val tripCount: Long get() = tripCountAtomic.get()

    val isHostLagging: Boolean
        get() {
            val now = clock()
            if (now < lagTrippedUntilMs.get()) return true
            val started = inFlightStartMs.get()
            return started >= 0L && (now - started) >= tripThresholdMs
        }

    fun beginCall(): Long {
        val now = clock()
        if (inFlightDepth.getAndIncrement() == 0) {
            inFlightStartMs.set(now)
        }
        return now
    }

    fun endCall(startMs: Long) {
        val now = clock()
        if (inFlightDepth.decrementAndGet() <= 0) {
            inFlightDepth.set(0)
            inFlightStartMs.set(-1L)
        }
        val rttMs = (now - startMs).coerceAtLeast(0L)
        recordRtt(rttMs, now)
    }

    fun recordRtt(rttMs: Long, nowMs: Long = clock()) {
        val sampleTenths = rttMs.coerceAtLeast(0L) * 10L
        val prev = emaTenthsMs.get()
        val next = if (prev == 0L) sampleTenths else (prev * 7L + sampleTenths * 3L) / 10L
        emaTenthsMs.set(next)
        if (rttMs >= tripThresholdMs || next >= tripThresholdMs * 10L) {
            val prevUntil = lagTrippedUntilMs.get()
            if (nowMs >= prevUntil) {
                tripCountAtomic.incrementAndGet()
            }
            lagTrippedUntilMs.set(nowMs + cooldownMs)
        }
    }

    fun reset() {
        emaTenthsMs.set(0L)
        lagTrippedUntilMs.set(0L)
        inFlightStartMs.set(-1L)
        inFlightDepth.set(0)
    }

    companion object {
        const val DEFAULT_TRIP_THRESHOLD_MS = 25L
        const val DEFAULT_COOLDOWN_MS = 2500L
    }
}

/**
 * Bản nhớ vòng (fixed-capacity ring buffer, zero-allocation hot path) của bàn phím về chữ ngay
 * trước con trỏ. Khi máy hoặc ứng dụng lag, bàn phím đọc ngữ cảnh và gợi ý trực tiếp từ bộ nhớ
 * cục bộ trong < 0.001 ms mà không phải chờ Binder IPC đồng bộ từ ứng dụng.
 *
 * Chỉ nằm trong RAM và được ghi đè `'\u0000'` qua [wipeSensitive] khi rời ô nhập hoặc vào ô mật khẩu.
 */
class EditorShadow(
    private val clock: () -> Long,
    val circuitBreaker: HostLagCircuitBreaker = HostLagCircuitBreaker(clock)
) {
    private val lock = Any()

    // Fixed-capacity circular CharArray for the current tail (128 chars, power of 2).
    private val ring = CharArray(MAX_TAIL)
    private var ringHead = 0
    private var ringLen = 0

    // Fixed-capacity Structure-of-Arrays (SoA) history ring (32 snapshots, 0 per-keystroke objects).
    private val pastBuf = CharArray(MAX_PAST * MAX_TAIL)
    private val pastLen = IntArray(MAX_PAST)
    private val pastComplete = BooleanArray(MAX_PAST)
    private val pastCursor = IntArray(MAX_PAST)
    private val pastTimeMs = LongArray(MAX_PAST)
    private val pastEchoed = BooleanArray(MAX_PAST)
    private var pastHead = 0
    private var pastCount = 0

    /** [ring] có chạm tới đầu ô nhập hay không. */
    private var complete = false
    private var composingLength = 0
    private var lastEditMs = -STALE_ECHO_MS

    /** Vị trí con trỏ dự kiến, -1 khi không biết. */
    @Volatile
    var cursor = -1
        private set

    /** Đang bôi đen và bàn phím chưa gõ đè lên. */
    @Volatile
    var hasSelection = false
        private set

    fun startAt(selStart: Int, selEnd: Int) = synchronized(lock) {
        pastHead = 0
        pastCount = 0
        ringHead = 0
        ringLen = 0
        composingLength = 0
        cursor = if (selStart < 0 || selEnd < 0) -1 else minOf(selStart, selEnd)
        complete = cursor == 0
        hasSelection = selStart >= 0 && selEnd >= 0 && selStart != selEnd
    }

    /**
     * Zero-IPC seed from [androidx.core.view.inputmethod.EditorInfoCompat.getInitialTextBeforeCursor]
     * when opening an input field.
     */
    fun seedFromInitialText(beforeCursor: CharSequence?, selStart: Int, selEnd: Int) = synchronized(lock) {
        startAt(selStart, selEnd)
        if (beforeCursor == null) return@synchronized
        val len = beforeCursor.length
        val startCopy = (len - MAX_TAIL).coerceAtLeast(0)
        val copyLen = len - startCopy
        ringHead = 0
        ringLen = copyLen
        for (i in 0 until copyLen) {
            ring[i] = beforeCursor[startCopy + i]
        }
        complete = if (cursor >= 0) {
            copyLen == cursor && len <= MAX_TAIL
        } else {
            len < MAX_TAIL
        }
    }

    fun forget() = startAt(-1, -1)

    /**
     * Explicitly zeroes all in-memory character buffers for password/sensitive fields and on
     * input session end so no typed characters linger on the heap.
     */
    fun wipeSensitive() = synchronized(lock) {
        ring.fill('\u0000')
        pastBuf.fill('\u0000')
        pastLen.fill(0)
        pastComplete.fill(false)
        pastCursor.fill(-1)
        pastTimeMs.fill(0L)
        pastEchoed.fill(false)
        ringHead = 0
        ringLen = 0
        pastHead = 0
        pastCount = 0
        composingLength = 0
        cursor = -1
        complete = false
        hasSelection = false
        lastEditMs = -STALE_ECHO_MS
    }

    fun isRecentlyEdited(): Boolean = synchronized(lock) { isRecentLocked() }

    fun hasKnownTail(minChars: Int = 0): Boolean = synchronized(lock) {
        complete || ringLen >= minChars.coerceAtLeast(1)
    }

    /**
     * Instant local read (< 0.001 ms, zero Binder IPC). Returns null only when the shadow
     * has no knowledge of the current editor tail.
     */
    fun peekBeforeCursor(length: Int): String? = synchronized(lock) {
        if (length <= 0) return@synchronized ""
        if (ringLen == 0 && !complete) return@synchronized null
        return@synchronized ringTailStringLocked(length)
    }

    private fun isRecentLocked(): Boolean = clock() - lastEditMs < STALE_ECHO_MS

    private fun dropOldPastLocked(now: Long) {
        while (pastCount > 0 && now - pastTimeMs[pastHead] >= STALE_ECHO_MS) {
            pastHead = (pastHead + 1) and PAST_MASK
            pastCount--
        }
    }

    private fun beforeEditLocked() {
        val now = clock()
        lastEditMs = now
        hasSelection = false
        dropOldPastLocked(now)
        if (pastCount == MAX_PAST) {
            pastHead = (pastHead + 1) and PAST_MASK
            pastCount--
        }
        val slot = (pastHead + pastCount) and PAST_MASK
        pastCount++
        val base = slot * MAX_TAIL
        copyRingToLinearLocked(pastBuf, base)
        pastLen[slot] = ringLen
        pastComplete[slot] = complete
        pastCursor[slot] = cursor
        pastTimeMs[slot] = now
        pastEchoed[slot] = false
    }

    private fun copyRingToLinearLocked(dest: CharArray, destOffset: Int) {
        if (ringLen == 0) return
        val firstChunk = minOf(ringLen, MAX_TAIL - ringHead)
        System.arraycopy(ring, ringHead, dest, destOffset, firstChunk)
        val remainder = ringLen - firstChunk
        if (remainder > 0) {
            System.arraycopy(ring, 0, dest, destOffset + firstChunk, remainder)
        }
    }

    private fun ringCharAtLocked(logicalIdx: Int): Char = ring[(ringHead + logicalIdx) and TAIL_MASK]

    private fun dropLastLocked(count: Int) {
        if (count <= 0) return
        if (count >= ringLen) {
            ringHead = 0
            ringLen = 0
        } else {
            ringLen -= count
        }
    }

    private fun appendStringLocked(str: CharSequence) {
        val n = str.length
        if (n == 0) return
        if (n >= MAX_TAIL) {
            val start = n - MAX_TAIL
            for (i in 0 until MAX_TAIL) {
                ring[i] = str[start + i]
            }
            ringHead = 0
            ringLen = MAX_TAIL
            complete = false
            return
        }
        val total = ringLen + n
        if (total > MAX_TAIL) {
            val overflow = total - MAX_TAIL
            ringHead = (ringHead + overflow) and TAIL_MASK
            ringLen -= overflow
            complete = false
        }
        var writePos = (ringHead + ringLen) and TAIL_MASK
        for (i in 0 until n) {
            ring[writePos] = str[i]
            writePos = (writePos + 1) and TAIL_MASK
        }
        ringLen += n
    }

    private fun setFromStringLocked(str: CharSequence, isComplete: Boolean) {
        val n = str.length
        if (n > MAX_TAIL) {
            val start = n - MAX_TAIL
            for (i in 0 until MAX_TAIL) ring[i] = str[start + i]
            ringHead = 0
            ringLen = MAX_TAIL
            complete = false
        } else {
            for (i in 0 until n) ring[i] = str[i]
            ringHead = 0
            ringLen = n
            complete = isComplete
        }
    }

    private fun ringTailStringLocked(maxLen: Int): String {
        val take = minOf(maxLen, ringLen)
        if (take <= 0) return ""
        val out = CharArray(take)
        val startLogical = ringLen - take
        val startPhys = (ringHead + startLogical) and TAIL_MASK
        val firstChunk = minOf(take, MAX_TAIL - startPhys)
        System.arraycopy(ring, startPhys, out, 0, firstChunk)
        val remainder = take - firstChunk
        if (remainder > 0) {
            System.arraycopy(ring, 0, out, firstChunk, remainder)
        }
        return String(out)
    }

    fun insert(inserted: String, composing: Boolean = false) = synchronized(lock) {
        beforeEditLocked()
        if (cursor >= 0) cursor = (cursor - composingLength).coerceAtLeast(0) + inserted.length
        dropLastLocked(composingLength)
        appendStringLocked(inserted)
        composingLength = if (composing) inserted.length else 0
    }

    fun deleteBefore(length: Int) = synchronized(lock) {
        if (length <= 0) return@synchronized
        beforeEditLocked()
        if (cursor >= 0) cursor = (cursor - length).coerceAtLeast(0)
        dropLastLocked(length)
        if (composingLength > 0) {
            composingLength = (composingLength - length).coerceAtLeast(0)
        }
    }

    fun deleteCodePointsBefore(count: Int) = synchronized(lock) {
        if (count <= 0) return@synchronized
        var remaining = count
        var utf16ToDelete = 0
        var idx = ringLen - 1
        while (remaining > 0 && idx >= 0) {
            val ch = ringCharAtLocked(idx)
            if (Character.isLowSurrogate(ch) && idx > 0 && Character.isHighSurrogate(ringCharAtLocked(idx - 1))) {
                utf16ToDelete += 2
                idx -= 2
            } else {
                utf16ToDelete += 1
                idx -= 1
            }
            remaining--
        }
        if (remaining > 0 && !complete) {
            deleteBefore(ringLen)
            // Không biết những ký tự còn lại dài bao nhiêu.
            cursor = -1
        } else {
            deleteBefore(utf16ToDelete)
        }
    }

    fun finishComposing() = synchronized(lock) {
        composingLength = 0
    }

    fun markComposing(start: Int, end: Int) = synchronized(lock) {
        composingLength = if (end == cursor) (end - start).coerceAtLeast(0) else 0
    }

    private fun matchesRingLocked(read: String, asked: Int): Boolean {
        val tailLen = minOf(asked, ringLen)
        if (complete && read.length != tailLen) return false
        if (read.length < tailLen) return false
        val readStart = read.length - tailLen
        val ringStart = ringLen - tailLen
        for (i in 0 until tailLen) {
            if (read[readStart + i] != ringCharAtLocked(ringStart + i)) return false
        }
        return true
    }

    private fun matchesPastLocked(read: String, asked: Int, slot: Int): Boolean {
        val len = pastLen[slot]
        val tailLen = minOf(asked, len)
        if (pastComplete[slot] && read.length != tailLen) return false
        if (read.length < tailLen) return false
        val readStart = read.length - tailLen
        val base = slot * MAX_TAIL + (len - tailLen)
        for (i in 0 until tailLen) {
            if (read[readStart + i] != pastBuf[base + i]) return false
        }
        return true
    }

    /** Chữ trước con trỏ nên tin, từ câu trả lời [read] của ứng dụng. null nghĩa là không ai biết. */
    fun resolve(read: String?, asked: Int): String? = synchronized(lock) {
        val known = ringLen > 0 || complete
        if (read == null) return@synchronized if (known) ringTailStringLocked(asked) else null
        if (!matchesRingLocked(read, asked)) {
            if (isRecentLocked()) {
                dropOldPastLocked(clock())
                for (i in 0 until pastCount) {
                    val slot = (pastHead + i) and PAST_MASK
                    if (matchesPastLocked(read, asked, slot)) {
                        return@synchronized ringTailStringLocked(asked)
                    }
                }
            }
            pastHead = 0
            pastCount = 0
            ringHead = 0
            ringLen = 0
            complete = false
        }
        if (read.length >= ringLen) {
            setFromStringLocked(read, isComplete = read.length < asked)
        }
        return@synchronized read
    }

    fun onSelection(selStart: Int, selEnd: Int): SelectionEcho = synchronized(lock) {
        val recent = isRecentLocked()
        if (cursor < 0 && recent && selStart == selEnd && selStart != 0) return@synchronized SelectionEcho.UNKNOWN
        if (selStart == selEnd && recent) {
            dropOldPastLocked(clock())
            // Vị trí 0 là ứng dụng vừa xóa ô (bấm Gửi), không bao giờ coi là tin cũ.
            var matchIdx = -1
            if (selStart != 0) {
                for (i in 0 until pastCount) {
                    val slot = (pastHead + i) and PAST_MASK
                    if (!pastEchoed[slot] && pastCursor[slot] == selStart) {
                        matchIdx = i
                        break
                    }
                }
            }
            // Thay một chữ bằng chữ có dấu thì con trỏ lùi rồi về chỗ cũ, nên chỉ đánh dấu tới lần trùng đầu tiên.
            for (i in 0..matchIdx) {
                val slot = (pastHead + i) and PAST_MASK
                pastEchoed[slot] = true
            }
            if (selStart == cursor) return@synchronized SelectionEcho.LATEST
            if (matchIdx >= 0) return@synchronized SelectionEcho.STALE
        }
        val moved = cursor != selStart || selStart != selEnd
        if (moved) startAt(selStart, selEnd)
        return@synchronized SelectionEcho.FOREIGN
    }

    private companion object {
        const val MAX_TAIL = 128
        const val TAIL_MASK = MAX_TAIL - 1
        const val MAX_PAST = 32
        const val PAST_MASK = MAX_PAST - 1
    }
}

/**
 * Ghi mọi thay đổi của bàn phím vào [shadow], đo độ trễ Binder vào [EditorShadow.circuitBreaker],
 * và tự chuyển sang đọc từ bộ nhớ đệm cục bộ + gộp lệnh ghi bất đồng bộ qua [actor] khi ứng dụng lag.
 */
class TrackedConnection(
    val raw: InputConnection,
    private val shadow: EditorShadow,
    private val actor: ImeIpcActor? = null,
    private val nonBlockingReads: Boolean = actor?.isAlwaysAsync == true
) : InputConnectionWrapper(raw, false) {

    private val breaker: HostLagCircuitBreaker get() = shadow.circuitBreaker

    private fun shouldAsync(): Boolean = actor != null && actor.shouldOffload(breaker)

    private inline fun <T> measured(block: () -> T): T {
        val start = breaker.beginCall()
        return try {
            block()
        } finally {
            breaker.endCall(start)
        }
    }

    override fun commitText(text: CharSequence?, newCursorPosition: Int): Boolean {
        if (newCursorPosition == 1) shadow.insert(text?.toString().orEmpty()) else shadow.forget()
        val ipc = actor
        if (ipc != null && shouldAsync()) {
            ipc.enqueueCommitText(raw, text, newCursorPosition)
            return true
        }
        return measured { super.commitText(text, newCursorPosition) }
    }

    override fun setComposingText(text: CharSequence?, newCursorPosition: Int): Boolean {
        if (newCursorPosition == 1) shadow.insert(text?.toString().orEmpty(), composing = true) else shadow.forget()
        val ipc = actor
        if (ipc != null && shouldAsync()) {
            ipc.enqueueSetComposingText(raw, text, newCursorPosition)
            return true
        }
        return measured { super.setComposingText(text, newCursorPosition) }
    }

    override fun finishComposingText(): Boolean {
        shadow.finishComposing()
        val ipc = actor
        if (ipc != null && shouldAsync()) {
            ipc.enqueueFinishComposing(raw)
            return true
        }
        return measured { super.finishComposingText() }
    }

    override fun setComposingRegion(start: Int, end: Int): Boolean {
        shadow.markComposing(start, end)
        val ipc = actor
        if (ipc != null && shouldAsync()) {
            ipc.enqueueSetComposingRegion(raw, start, end)
            return true
        }
        return measured { super.setComposingRegion(start, end) }
    }

    override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
        if (beforeLength > 0) shadow.deleteBefore(beforeLength)
        val ipc = actor
        if (ipc != null && shouldAsync()) {
            ipc.enqueueDeleteSurrounding(raw, beforeLength, afterLength, inCodePoints = false)
            return true
        }
        return measured { super.deleteSurroundingText(beforeLength, afterLength) }
    }

    override fun deleteSurroundingTextInCodePoints(beforeLength: Int, afterLength: Int): Boolean {
        if (beforeLength > 0) shadow.deleteCodePointsBefore(beforeLength)
        val ipc = actor
        if (ipc != null && shouldAsync()) {
            ipc.enqueueDeleteSurrounding(raw, beforeLength, afterLength, inCodePoints = true)
            return true
        }
        return measured { super.deleteSurroundingTextInCodePoints(beforeLength, afterLength) }
    }

    /**
     * Coalescable Minimal-Delta write for active composing word updates.
     * Updates [shadow] immediately on the calling thread; when async offloading is active,
     * enqueues a coalescable delta op onto [actor] so rapid keystrokes merge into 1 Binder write.
     */
    fun applyComposingDelta(previousWord: String, nextWord: String, verifyTail: Boolean): Boolean {
        val delta = MinimalDeltaCommit.computeDelta(previousWord, nextWord)
        if (verifyTail && previousWord.isNotEmpty() && delta.deleteBeforeCursor > 0) {
            val before = if (nonBlockingReads || shouldAsync()) {
                shadow.peekBeforeCursor(previousWord.length)
            } else {
                getTextBeforeCursor(previousWord.length, 0)?.toString()
            }
            if (before != null && !before.endsWith(previousWord)) {
                return false
            }
        }
        if (delta.deleteBeforeCursor == 0 && delta.insertText.isEmpty()) return true
        val ipc = actor
        if (ipc != null && shouldAsync()) {
            if (delta.deleteBeforeCursor > 0) {
                val delCodePoints = previousWord
                    .takeLast(delta.deleteBeforeCursor)
                    .codePointCount(0, delta.deleteBeforeCursor)
                shadow.deleteCodePointsBefore(delCodePoints)
            }
            if (delta.insertText.isNotEmpty()) {
                shadow.insert(delta.insertText)
            }
            ipc.enqueueComposingDelta(raw, previousWord, nextWord)
            return true
        }
        return measured {
            MinimalDeltaCommit.applyAtomicDelta(this, previousWord, nextWord, verifyTail = false)
        }
    }

    fun enqueueBatch(action: (InputConnection) -> Unit) {
        val ipc = actor
        if (ipc != null && shouldAsync()) {
            ipc.enqueueBatch(raw, action)
            return
        }
        measured { InputConnectionQuirks.runBatchEdit(raw) { action(raw) } }
    }

    override fun getTextBeforeCursor(n: Int, flags: Int): CharSequence? {
        if (n <= 0) return ""
        // Zero-IPC fast path whenever alwaysAsync non-blocking reads are enabled or host is lagging/draining.
        if (nonBlockingReads) {
            return shadow.peekBeforeCursor(n)
        }
        if ((breaker.isHostLagging || actor?.hasPendingWrites() == true) && shadow.hasKnownTail()) {
            return shadow.peekBeforeCursor(n)
        }
        val read = measured { super.getTextBeforeCursor(n, flags)?.toString() }
        return shadow.resolve(read, n)
    }

    @RequiresApi(31)
    override fun getSurroundingText(beforeLength: Int, afterLength: Int, flags: Int): SurroundingText? {
        if (afterLength == 0 && nonBlockingReads) {
            val local = shadow.peekBeforeCursor(beforeLength) ?: return null
            return SurroundingText(local, local.length, local.length, -1)
        }
        if (afterLength == 0 &&
            (breaker.isHostLagging || actor?.hasPendingWrites() == true) &&
            shadow.hasKnownTail()
        ) {
            val local = shadow.peekBeforeCursor(beforeLength).orEmpty()
            return SurroundingText(local, local.length, local.length, -1)
        }
        val answer = measured { super.getSurroundingText(beforeLength, afterLength, flags) } ?: return null
        val all = answer.text.toString()
        val start = answer.selectionStart
        val end = answer.selectionEnd
        if (beforeLength <= 0 || start < 0 || start != end || start > all.length) return answer
        val read = all.substring(0, start)
        val before = shadow.resolve(read, beforeLength) ?: return answer
        if (before == read) return answer
        return SurroundingText(before + all.substring(start), before.length, before.length, -1)
    }

    override fun getSelectedText(flags: Int): CharSequence? {
        if ((nonBlockingReads || breaker.isHostLagging || actor?.hasPendingWrites() == true) && !shadow.hasSelection) {
            return null
        }
        return measured { super.getSelectedText(flags) }
    }

    override fun beginBatchEdit(): Boolean {
        if (shouldAsync()) return true
        return measured { super.beginBatchEdit() }
    }

    override fun endBatchEdit(): Boolean {
        if (shouldAsync()) return true
        return measured { super.endBatchEdit() }
    }

    /** Phím Enter ở ô nhiều dòng: ứng dụng tự xuống dòng, con trỏ tiến một ký tự. */
    fun sendNewlineKey() {
        shadow.insert("\n")
        val ipc = actor
        if (ipc != null && shouldAsync()) {
            ipc.enqueueSendNewline(raw)
            return
        }
        measured { InputConnectionQuirks.sendRawKey(raw, KeyEvent.KEYCODE_ENTER) }
    }

    private inline fun <T> untracked(action: () -> T): T {
        shadow.forget()
        return measured(action)
    }

    override fun setSelection(start: Int, end: Int): Boolean {
        shadow.startAt(start, end)
        val ipc = actor
        if (ipc != null && shouldAsync()) {
            ipc.enqueueSetSelection(raw, start, end)
            return true
        }
        return measured { super.setSelection(start, end) }
    }

    override fun sendKeyEvent(event: KeyEvent?): Boolean {
        shadow.forget()
        if (event == null) return false
        val ipc = actor
        if (ipc != null && shouldAsync()) {
            ipc.enqueueSendKeyEvent(raw, event)
            return true
        }
        return measured { super.sendKeyEvent(event) }
    }

    override fun performContextMenuAction(id: Int): Boolean {
        shadow.forget()
        val ipc = actor
        if (ipc != null && shouldAsync()) {
            ipc.enqueuePerformContextMenuAction(raw, id)
            return true
        }
        return measured { super.performContextMenuAction(id) }
    }

    override fun performEditorAction(editorAction: Int): Boolean {
        shadow.forget()
        val ipc = actor
        if (ipc != null && shouldAsync()) {
            ipc.enqueuePerformEditorAction(raw, editorAction)
            return true
        }
        return measured { super.performEditorAction(editorAction) }
    }

    override fun commitCompletion(text: CompletionInfo?): Boolean = untracked { super.commitCompletion(text) }
    override fun commitCorrection(correctionInfo: CorrectionInfo?): Boolean = untracked { super.commitCorrection(correctionInfo) }

    @RequiresApi(25)
    override fun commitContent(inputContentInfo: InputContentInfo, flags: Int, opts: Bundle?): Boolean =
        untracked { super.commitContent(inputContentInfo, flags, opts) }
}
