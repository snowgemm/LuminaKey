package com.example.engine

import android.view.KeyEvent
import android.view.inputmethod.InputConnection
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * Single-writer coalescing IPC actor for outgoing [InputConnection] mutations.
 *
 * Rust-inspired ownership & lifecycle guarantees:
 * - Single dedicated daemon worker thread owns all offloaded Binder writes in strict FIFO order.
 * - Explicit [epoch] generation: calling [advanceEpoch] on field switch, Send, or reset
 *   immediately drops stale queued writes from the previous session so they can never leak
 *   into a freshly cleared chat box.
 * - Selective coalescing: while the host app is stalled, consecutive same-word composing
 *   updates (`ComposingDelta` or `SetComposing`) collapse into a single net delta write.
 *   Barrier operations (Space, Enter, Punctuation, Delete, FinishComposing, CustomBatch)
 *   are NEVER reordered or coalesced across.
 * - Adaptive offloading: when the host is responsive and the queue is empty, callers can stay
 *   on the zero-latency direct path; the instant [HostLagCircuitBreaker.isHostLagging] trips
 *   (or while any op is still draining), all writes serialize through the actor.
 */
class ImeIpcActor(
    private val circuitBreaker: HostLagCircuitBreaker,
    private val alwaysAsync: Boolean = false
) {
    val isAlwaysAsync: Boolean get() = alwaysAsync

    private sealed class IpcOp(val epoch: Long, val ic: InputConnection) {
        class ComposingDelta(
            epoch: Long,
            ic: InputConnection,
            val baseWord: String,
            val latestWord: String,
            val coalescingKey: String?
        ) : IpcOp(epoch, ic)

        class SetComposing(
            epoch: Long,
            ic: InputConnection,
            val text: CharSequence?,
            val newCursorPosition: Int
        ) : IpcOp(epoch, ic)

        class CommitText(
            epoch: Long,
            ic: InputConnection,
            val text: CharSequence?,
            val newCursorPosition: Int
        ) : IpcOp(epoch, ic)

        class DeleteSurrounding(
            epoch: Long,
            ic: InputConnection,
            val beforeLength: Int,
            val afterLength: Int,
            val inCodePoints: Boolean
        ) : IpcOp(epoch, ic)

        class FinishComposing(epoch: Long, ic: InputConnection) : IpcOp(epoch, ic)

        class SetComposingRegion(
            epoch: Long,
            ic: InputConnection,
            val start: Int,
            val end: Int
        ) : IpcOp(epoch, ic)

        class SetSelection(
            epoch: Long,
            ic: InputConnection,
            val start: Int,
            val end: Int
        ) : IpcOp(epoch, ic)

        class SendNewline(epoch: Long, ic: InputConnection) : IpcOp(epoch, ic)

        class SendKeyEvent(
            epoch: Long,
            ic: InputConnection,
            val event: KeyEvent
        ) : IpcOp(epoch, ic)

        class PerformEditorAction(
            epoch: Long,
            ic: InputConnection,
            val editorAction: Int
        ) : IpcOp(epoch, ic)

        class PerformContextMenuAction(
            epoch: Long,
            ic: InputConnection,
            val id: Int
        ) : IpcOp(epoch, ic)

        class CustomBatch(
            epoch: Long,
            ic: InputConnection,
            val action: (InputConnection) -> Unit
        ) : IpcOp(epoch, ic)
    }

    private val lock = ReentrantLock()
    private val notEmpty = lock.newCondition()
    private val drained = lock.newCondition()
    private val queue = ArrayDeque<IpcOp>(32)
    private val epoch = AtomicLong(1L)
    private val inFlightAndQueued = AtomicInteger(0)
    private val shutdownRequested = AtomicBoolean(false)
    private val workerStarted = AtomicBoolean(false)
    private val coalescedCounter = AtomicLong(0L)
    private val droppedStaleCounter = AtomicLong(0L)
    private val executedCounter = AtomicLong(0L)

    @Volatile
    private var workerThread: Thread? = null

    val currentEpoch: Long get() = epoch.get()
    val pendingCount: Int get() = inFlightAndQueued.get()
    val coalescedCount: Long get() = coalescedCounter.get()
    val droppedStaleCount: Long get() = droppedStaleCounter.get()
    val executedCount: Long get() = executedCounter.get()

    fun hasPendingWrites(): Boolean = inFlightAndQueued.get() > 0

    /**
     * Returns true when a write should be enqueued onto the background actor rather than
     * executed inline. Once any op is queued/in-flight, stays on the actor until completely
     * drained to guarantee strict FIFO causal ordering.
     */
    fun shouldOffload(breaker: HostLagCircuitBreaker = circuitBreaker): Boolean =
        !shutdownRequested.get() && (alwaysAsync || breaker.isHostLagging || inFlightAndQueued.get() > 0)

    /**
     * Advances the input session epoch and purges any queued writes from older epochs.
     * Call on `onStartInput`, `onFinishInput`, or chat-app Send reset (`onUpdateSelection(0, 0)`).
     */
    fun advanceEpoch(): Long {
        val next = epoch.incrementAndGet()
        lock.withLock {
            if (queue.isNotEmpty()) {
                var removed = 0
                val kept = ArrayDeque<IpcOp>(queue.size)
                while (queue.isNotEmpty()) {
                    val op = queue.removeFirst()
                    if (op.epoch == next) {
                        kept.addLast(op)
                    } else {
                        removed++
                    }
                }
                while (kept.isNotEmpty()) queue.addLast(kept.removeFirst())
                if (removed > 0) {
                    droppedStaleCounter.addAndGet(removed.toLong())
                    val remaining = inFlightAndQueued.addAndGet(-removed)
                    if (remaining <= 0) {
                        inFlightAndQueued.set(0)
                        drained.signalAll()
                    }
                }
            }
        }
        return next
    }

    fun enqueueComposingDelta(
        ic: InputConnection,
        previousWord: String,
        nextWord: String,
        coalescingKey: String? = "active_word"
    ) {
        enqueue(IpcOp.ComposingDelta(epoch.get(), ic, previousWord, nextWord, coalescingKey))
    }

    fun enqueueSetComposingText(ic: InputConnection, text: CharSequence?, newCursorPosition: Int) {
        enqueue(IpcOp.SetComposing(epoch.get(), ic, text, newCursorPosition))
    }

    fun enqueueCommitText(ic: InputConnection, text: CharSequence?, newCursorPosition: Int) {
        enqueue(IpcOp.CommitText(epoch.get(), ic, text, newCursorPosition))
    }

    fun enqueueDeleteSurrounding(
        ic: InputConnection,
        beforeLength: Int,
        afterLength: Int,
        inCodePoints: Boolean
    ) {
        enqueue(IpcOp.DeleteSurrounding(epoch.get(), ic, beforeLength, afterLength, inCodePoints))
    }

    fun enqueueFinishComposing(ic: InputConnection) {
        enqueue(IpcOp.FinishComposing(epoch.get(), ic))
    }

    fun enqueueSetComposingRegion(ic: InputConnection, start: Int, end: Int) {
        enqueue(IpcOp.SetComposingRegion(epoch.get(), ic, start, end))
    }

    fun enqueueSetSelection(ic: InputConnection, start: Int, end: Int) {
        enqueue(IpcOp.SetSelection(epoch.get(), ic, start, end))
    }

    fun enqueueSendNewline(ic: InputConnection) {
        enqueue(IpcOp.SendNewline(epoch.get(), ic))
    }

    fun enqueueSendKeyEvent(ic: InputConnection, event: KeyEvent) {
        enqueue(IpcOp.SendKeyEvent(epoch.get(), ic, event))
    }

    fun enqueuePerformEditorAction(ic: InputConnection, editorAction: Int) {
        enqueue(IpcOp.PerformEditorAction(epoch.get(), ic, editorAction))
    }

    fun enqueuePerformContextMenuAction(ic: InputConnection, id: Int) {
        enqueue(IpcOp.PerformContextMenuAction(epoch.get(), ic, id))
    }

    fun enqueueBatch(ic: InputConnection, action: (InputConnection) -> Unit) {
        enqueue(IpcOp.CustomBatch(epoch.get(), ic, action))
    }

    private fun enqueue(op: IpcOp) {
        if (shutdownRequested.get()) return
        ensureWorkerStarted()
        lock.withLock {
            if (shutdownRequested.get()) return
            if (tryCoalesceTailLocked(op)) {
                coalescedCounter.incrementAndGet()
                return
            }
            // Hard safety cap: never grow unbounded if host app is permanently ANR'd.
            if (queue.size >= MAX_QUEUE_DEPTH) {
                queue.removeFirst()
                droppedStaleCounter.incrementAndGet()
                inFlightAndQueued.decrementAndGet()
            }
            queue.addLast(op)
            inFlightAndQueued.incrementAndGet()
            notEmpty.signal()
        }
    }

    /**
     * Coalesces consecutive same-word composing updates or repeated cursor selection moves
     * when they sit directly adjacent at the tail of the queue.
     * Barrier ops (CommitText, Delete, FinishComposing, SendNewline, CustomBatch) never coalesce.
     */
    private fun tryCoalesceTailLocked(incoming: IpcOp): Boolean {
        val tail = queue.lastOrNull() ?: return false
        if (tail.epoch != incoming.epoch || tail.ic !== incoming.ic) return false
        return when {
            tail is IpcOp.ComposingDelta &&
                incoming is IpcOp.ComposingDelta &&
                tail.coalescingKey != null &&
                tail.coalescingKey == incoming.coalescingKey -> {
                queue.removeLast()
                queue.addLast(
                    IpcOp.ComposingDelta(
                        epoch = incoming.epoch,
                        ic = incoming.ic,
                        baseWord = tail.baseWord,
                        latestWord = incoming.latestWord,
                        coalescingKey = incoming.coalescingKey
                    )
                )
                true
            }
            tail is IpcOp.SetComposing &&
                incoming is IpcOp.SetComposing &&
                tail.newCursorPosition == 1 &&
                incoming.newCursorPosition == 1 -> {
                queue.removeLast()
                queue.addLast(incoming)
                true
            }
            tail is IpcOp.SetSelection && incoming is IpcOp.SetSelection -> {
                queue.removeLast()
                queue.addLast(incoming)
                true
            }
            tail is IpcOp.DeleteSurrounding &&
                incoming is IpcOp.DeleteSurrounding &&
                tail.inCodePoints == incoming.inCodePoints &&
                tail.afterLength == 0 &&
                incoming.afterLength == 0 &&
                tail.beforeLength > 0 &&
                incoming.beforeLength > 0 -> {
                queue.removeLast()
                queue.addLast(
                    IpcOp.DeleteSurrounding(
                        epoch = incoming.epoch,
                        ic = incoming.ic,
                        beforeLength = tail.beforeLength + incoming.beforeLength,
                        afterLength = 0,
                        inCodePoints = incoming.inCodePoints
                    )
                )
                true
            }
            else -> false
        }
    }

    private fun ensureWorkerStarted() {
        if (workerStarted.compareAndSet(false, true)) {
            val thread = Thread(::runLoop, "lumina-ime-ipc").apply {
                isDaemon = true
                priority = Thread.NORM_PRIORITY + 1
            }
            workerThread = thread
            thread.start()
        }
    }

    private fun runLoop() {
        while (true) {
            val nextOp: IpcOp = lock.withLock {
                while (queue.isEmpty() && !shutdownRequested.get()) {
                    try {
                        notEmpty.await()
                    } catch (_: InterruptedException) {
                        if (shutdownRequested.get()) return
                    }
                }
                if (queue.isEmpty() && shutdownRequested.get()) return
                queue.removeFirst()
            }

            try {
                if (nextOp.epoch == epoch.get()) {
                    executeOp(nextOp)
                    executedCounter.incrementAndGet()
                } else {
                    droppedStaleCounter.incrementAndGet()
                }
            } finally {
                lock.withLock {
                    val remaining = inFlightAndQueued.decrementAndGet()
                    if (remaining <= 0) {
                        inFlightAndQueued.set(0)
                        drained.signalAll()
                    }
                }
            }
        }
    }

    private fun executeOp(op: IpcOp) {
        val startMs = circuitBreaker.beginCall()
        try {
            runCatching {
                when (op) {
                    is IpcOp.ComposingDelta -> {
                        MinimalDeltaCommit.applyAtomicDelta(
                            ic = op.ic,
                            previousWord = op.baseWord,
                            nextWord = op.latestWord,
                            verifyTail = false
                        )
                    }
                    is IpcOp.SetComposing -> op.ic.setComposingText(op.text, op.newCursorPosition)
                    is IpcOp.CommitText -> op.ic.commitText(op.text, op.newCursorPosition)
                    is IpcOp.DeleteSurrounding -> {
                        if (op.inCodePoints) {
                            op.ic.deleteSurroundingTextInCodePoints(op.beforeLength, op.afterLength)
                        } else {
                            op.ic.deleteSurroundingText(op.beforeLength, op.afterLength)
                        }
                    }
                    is IpcOp.FinishComposing -> op.ic.finishComposingText()
                    is IpcOp.SetComposingRegion -> op.ic.setComposingRegion(op.start, op.end)
                    is IpcOp.SetSelection -> op.ic.setSelection(op.start, op.end)
                    is IpcOp.SendNewline -> InputConnectionQuirks.sendRawKey(op.ic, KeyEvent.KEYCODE_ENTER)
                    is IpcOp.SendKeyEvent -> op.ic.sendKeyEvent(op.event)
                    is IpcOp.PerformEditorAction -> op.ic.performEditorAction(op.editorAction)
                    is IpcOp.PerformContextMenuAction -> op.ic.performContextMenuAction(op.id)
                    is IpcOp.CustomBatch -> InputConnectionQuirks.runBatchEdit(op.ic) { op.action(op.ic) }
                }
            }
        } finally {
            circuitBreaker.endCall(startMs)
        }
    }

    /** Waits up to [timeoutMs] for all currently queued/in-flight ops to complete. */
    fun awaitDrain(timeoutMs: Long = 2_000L): Boolean {
        val deadlineNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMs.coerceAtLeast(1L))
        lock.withLock {
            while (inFlightAndQueued.get() > 0) {
                val remaining = deadlineNanos - System.nanoTime()
                if (remaining <= 0L) return false
                try {
                    drained.awaitNanos(remaining)
                } catch (_: InterruptedException) {
                    return false
                }
            }
            return true
        }
    }

    fun shutdown() {
        shutdownRequested.set(true)
        lock.withLock {
            val dropped = queue.size
            queue.clear()
            if (dropped > 0) {
                inFlightAndQueued.addAndGet(-dropped)
            }
            notEmpty.signalAll()
            drained.signalAll()
        }
        workerThread?.interrupt()
    }

    private companion object {
        const val MAX_QUEUE_DEPTH = 96
    }
}
