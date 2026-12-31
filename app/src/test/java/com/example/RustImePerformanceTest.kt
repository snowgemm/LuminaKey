package com.example

import android.view.View
import android.view.inputmethod.BaseInputConnection
import com.example.data.LanguageMode
import com.example.data.LocalKeyboardMirror
import com.example.engine.DecodedCandidate
import com.example.engine.EditorShadow
import com.example.engine.HostLagCircuitBreaker
import com.example.engine.ImeIpcActor
import com.example.engine.SelectionEcho
import com.example.engine.SpeculativeDecodeCache
import com.example.engine.TrackedConnection
import com.example.ime.ConflatedFeedbackMailbox
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class RustImePerformanceTest {

    @Test
    fun `EditorShadow ring buffer wraps past 128 chars and serves zero-IPC peek`() {
        var now = 100L
        val shadow = EditorShadow(clock = { now })
        shadow.startAt(0, 0)

        val expected = StringBuilder()
        for (i in 0 until 220) {
            val ch = ('a' + (i % 26)).toString()
            shadow.insert(ch)
            expected.append(ch)
            now += 10L
        }

        val full = expected.toString()
        assertEquals(220, shadow.cursor)
        assertEquals(full.takeLast(128), shadow.peekBeforeCursor(128))
        assertEquals(full.takeLast(32), shadow.peekBeforeCursor(32))
    }

    @Test
    fun `EditorShadow seeds from initial text, deletes emoji surrogate cleanly, and wipes sensitive memory`() {
        var now = 100L
        val shadow = EditorShadow(clock = { now })
        shadow.seedFromInitialText("Xin chào 😀", selStart = 11, selEnd = 11)
        assertEquals("Xin chào 😀", shadow.peekBeforeCursor(32))
        assertEquals(11, shadow.cursor)

        // Delete the 2-char UTF-16 emoji surrogate pair in 1 code point
        shadow.deleteCodePointsBefore(1)
        assertEquals("Xin chào ", shadow.peekBeforeCursor(32))
        assertEquals(9, shadow.cursor)

        // Composing update replaces active composing length cleanly
        shadow.insert("vie", composing = true)
        now += 15L
        shadow.insert("việt", composing = true)
        assertEquals("Xin chào việt", shadow.peekBeforeCursor(32))

        // Sensitive wipe clears everything and makes shadow unknown
        shadow.wipeSensitive()
        assertNull(shadow.peekBeforeCursor(32))
        assertEquals(-1, shadow.cursor)
        assertFalse(shadow.hasKnownTail())
    }

    @Test
    fun `EditorShadow filters stale echoes and never swallows Send reset to zero`() {
        var now = 500L
        val shadow = EditorShadow(clock = { now })
        shadow.startAt(0, 0)
        shadow.insert("t")
        now += 20L
        shadow.insert("i")
        now += 20L
        shadow.insert("ế")
        now += 20L
        shadow.insert("n")
        now += 20L
        shadow.insert("g")

        // Stale cursor echo from earlier keystroke (cursor=2)
        assertEquals(SelectionEcho.STALE, shadow.onSelection(2, 2))
        // Latest cursor echo (cursor=5)
        assertEquals(SelectionEcho.LATEST, shadow.onSelection(5, 5))
        // Stale read from 1 edit behind ("tiến") resolves to current shadow ("tiếng")
        assertEquals("tiếng", shadow.resolve("tiến", 16))
        // Chat app Send button resets cursor to 0 -> must NEVER be treated as STALE
        assertEquals(SelectionEcho.FOREIGN, shadow.onSelection(0, 0))
    }

    @Test
    fun `HostLagCircuitBreaker detects latency spikes, in-flight stalls, and recovers after cooldown`() {
        var now = 1000L
        val breaker = HostLagCircuitBreaker(clock = { now }, tripThresholdMs = 25L, cooldownMs = 500L)

        // Fast healthy calls stay green
        repeat(5) {
            val s = breaker.beginCall()
            now += 4L
            breaker.endCall(s)
            assertFalse(breaker.isHostLagging)
        }

        // In-flight stall trips immediately even before endCall() returns
        val stallStart = breaker.beginCall()
        now += 30L
        assertTrue(breaker.isHostLagging)
        breaker.endCall(stallStart)
        assertTrue(breaker.isHostLagging)
        assertEquals(1L, breaker.tripCount)

        // Still tripped during cooldown
        now += 250L
        assertTrue(breaker.isHostLagging)

        // Recovers after cooldown expires
        now += 300L
        assertFalse(breaker.isHostLagging)
    }

    @Test
    fun `ImeIpcActor coalesces rapid same-word composing edits and preserves strict FIFO barriers`() {
        val breaker = HostLagCircuitBreaker(clock = System::currentTimeMillis)
        val actor = ImeIpcActor(breaker, alwaysAsync = true)
        val firstWriteGate = CountDownLatch(1)
        val firstWriteEntered = CountDownLatch(1)
        val buf = StringBuilder()

        val stallingIc = object : BaseInputConnection(View(RuntimeEnvironment.getApplication()), true) {
            private var first = true
            override fun beginBatchEdit() = true
            override fun endBatchEdit() = true

            override fun deleteSurroundingTextInCodePoints(beforeLength: Int, afterLength: Int): Boolean {
                if (first) {
                    first = false
                    firstWriteEntered.countDown()
                    firstWriteGate.await(1500, TimeUnit.MILLISECONDS)
                }
                synchronized(buf) {
                    val keep = maxOf(0, buf.codePointCount(0, buf.length) - beforeLength)
                    buf.setLength(buf.offsetByCodePoints(0, keep))
                }
                return true
            }

            override fun commitText(text: CharSequence?, newCursorPosition: Int): Boolean {
                if (first) {
                    first = false
                    firstWriteEntered.countDown()
                    firstWriteGate.await(1500, TimeUnit.MILLISECONDS)
                }
                synchronized(buf) { buf.append(text) }
                return true
            }
        }

        try {
            // Op 1 enters worker and blocks on simulated host stall
            actor.enqueueComposingDelta(stallingIc, "", "t")
            assertTrue(firstWriteEntered.await(1500, TimeUnit.MILLISECONDS))

            // While host is stalled, rapid Telex edits for the same word coalesce into 1 delta!
            actor.enqueueComposingDelta(stallingIc, "t", "ti")
            actor.enqueueComposingDelta(stallingIc, "ti", "tie")
            actor.enqueueComposingDelta(stallingIc, "tie", "tiê")
            actor.enqueueComposingDelta(stallingIc, "tiê", "tiên")
            actor.enqueueComposingDelta(stallingIc, "tiên", "tiếng")

            // Barrier: Space commit must NOT merge with composing deltas before or after
            actor.enqueueCommitText(stallingIc, " ", 1)

            // Next word composing deltas also coalesce independently after the Space barrier
            actor.enqueueComposingDelta(stallingIc, "", "v")
            actor.enqueueComposingDelta(stallingIc, "v", "vi")
            actor.enqueueComposingDelta(stallingIc, "vi", "việt")
            actor.enqueueCommitText(stallingIc, ".", 1)

            // Release simulated host stall and drain
            firstWriteGate.countDown()
            assertTrue(actor.awaitDrain(2000L))

            assertEquals("tiếng việt.", buf.toString())
            assertTrue("Expected coalescing to collapse same-word edits, got ${actor.coalescedCount}", actor.coalescedCount >= 5L)
        } finally {
            firstWriteGate.countDown()
            actor.shutdown()
        }
    }

    @Test
    fun `ImeIpcActor advanceEpoch immediately drops stale queued ops on Send or field switch`() {
        val breaker = HostLagCircuitBreaker(clock = System::currentTimeMillis)
        val actor = ImeIpcActor(breaker, alwaysAsync = true)
        val gate = CountDownLatch(1)
        val entered = CountDownLatch(1)
        val committed = mutableListOf<String>()

        val ic = object : BaseInputConnection(View(RuntimeEnvironment.getApplication()), true) {
            private var first = true
            override fun commitText(text: CharSequence?, newCursorPosition: Int): Boolean {
                if (first) {
                    first = false
                    entered.countDown()
                    gate.await(1500, TimeUnit.MILLISECONDS)
                }
                synchronized(committed) { committed.add(text.toString()) }
                return true
            }
        }

        try {
            actor.enqueueCommitText(ic, "first", 1)
            assertTrue(entered.await(1500, TimeUnit.MILLISECONDS))
            actor.enqueueCommitText(ic, "stale1", 1)
            actor.enqueueCommitText(ic, "stale2", 1)

            // User pressed Send / switched field -> advance epoch!
            actor.advanceEpoch()
            actor.enqueueCommitText(ic, "fresh", 1)

            gate.countDown()
            assertTrue(actor.awaitDrain(2000L))

            assertEquals(listOf("first", "fresh"), committed)
            assertTrue(actor.droppedStaleCount >= 2L)
        } finally {
            gate.countDown()
            actor.shutdown()
        }
    }

    @Test
    fun `TrackedConnection bypasses blocking host reads once lag circuit breaker trips`() {
        var now = 1000L
        val breaker = HostLagCircuitBreaker(clock = { now }, tripThresholdMs = 25L, cooldownMs = 2000L)
        val shadow = EditorShadow(clock = { now }, circuitBreaker = breaker)
        val rawBeforeReads = AtomicInteger(0)
        val rawSelectedReads = AtomicInteger(0)

        val slowRaw = object : BaseInputConnection(View(RuntimeEnvironment.getApplication()), true) {
            private val text = StringBuilder("hello ")
            override fun commitText(t: CharSequence?, newCursorPosition: Int): Boolean {
                text.append(t)
                return true
            }
            override fun getTextBeforeCursor(n: Int, flags: Int): CharSequence {
                rawBeforeReads.incrementAndGet()
                // Simulate 45ms Binder stall on lagging host app
                now += 45L
                return text.toString().takeLast(n)
            }
            override fun getSelectedText(flags: Int): CharSequence? {
                rawSelectedReads.incrementAndGet()
                now += 45L
                return null
            }
        }

        val tracked = TrackedConnection(slowRaw, shadow)
        shadow.seedFromInitialText("hello ", selStart = 6, selEnd = 6)

        // First read measures 45ms stall and trips circuit breaker
        assertEquals("hello ", tracked.getTextBeforeCursor(16, 0)?.toString())
        assertTrue(breaker.isHostLagging)
        assertEquals(1, rawBeforeReads.get())

        // Subsequent 50 reads + selection checks serve 100% from local shadow with ZERO host IPC!
        tracked.commitText("world", 1)
        repeat(50) {
            assertEquals("hello world", tracked.getTextBeforeCursor(32, 0)?.toString())
            assertNull(tracked.getSelectedText(0))
        }
        assertEquals(1, rawBeforeReads.get())
        assertEquals(0, rawSelectedReads.get())
    }

    @Test
    fun `SpeculativeDecodeCache hits in O1 on exact context and invalidates cleanly`() {
        val cache = SpeculativeDecodeCache()
        val candidate = DecodedCandidate(word = "tiếng", score = 0.99f, isAutocorrect = true)
        cache.put(
            typedWord = "tieng",
            previousWord = "nói",
            languageMode = LanguageMode.VI_EN,
            autocorrectLevel = 2,
            splitMissingSpace = true,
            isStartOfSentence = false,
            decoded = listOf(candidate),
            fallbackAutoFix = "tiếng",
            postFixForPrevWord = null
        )

        val hit = cache.get("tieng", "nói", LanguageMode.VI_EN, 2, true, false)
        assertNotNull(hit)
        assertEquals("tiếng", hit?.decoded?.first()?.word)
        assertEquals("tiếng", hit?.fallbackAutoFix)

        // Context mismatch returns null
        assertNull(cache.get("tieng", "học", LanguageMode.VI_EN, 2, true, false))
        assertNull(cache.get("tiengs", "nói", LanguageMode.VI_EN, 2, true, false))

        // Invalidate clears snapshot
        cache.invalidate()
        assertNull(cache.get("tieng", "nói", LanguageMode.VI_EN, 2, true, false))
    }

    @Test
    fun `ConflatedFeedbackMailbox drops backlog under slow vibrator and executes latest tap`() {
        val firstStarted = CountDownLatch(1)
        val releaseFirst = CountDownLatch(1)
        val doneLatest = CountDownLatch(1)
        val execCount = AtomicInteger(0)
        val lastDur = AtomicReference<Long>(0L)

        val mailbox = ConflatedFeedbackMailbox(
            threadName = "test-feedback-mailbox",
            onVibrate = { _, dur, _ ->
                val n = execCount.incrementAndGet()
                lastDur.set(dur)
                if (n == 1) {
                    firstStarted.countDown()
                    releaseFirst.await(1500, TimeUnit.MILLISECONDS)
                }
                if (dur == 55L) {
                    doneLatest.countDown()
                }
            },
            onSound = { _, _, _ -> },
            onRefresh = {},
            onStop = {}
        )

        try {
            // First tap stalls inside vibrator
            mailbox.postVibrate(isLightTick = false, durationMs = 15L, strength = 0.5f)
            assertTrue(firstStarted.await(1500, TimeUnit.MILLISECONDS))

            // Burst 49 rapid taps while vibrator is stalled — latest has durationMs = 55L
            for (i in 1..48) {
                mailbox.postVibrate(isLightTick = false, durationMs = 20L, strength = 0.6f)
            }
            mailbox.postVibrate(isLightTick = false, durationMs = 55L, strength = 1.0f)

            releaseFirst.countDown()
            assertTrue(doneLatest.await(1500, TimeUnit.MILLISECONDS))

            // 50 rapid taps conflated to at most 2 executions instead of 50!
            assertTrue("Expected conflated <= 3 executions, got ${execCount.get()}", execCount.get() <= 3)
            assertEquals(55L, lastDur.get())
        } finally {
            releaseFirst.countDown()
            mailbox.stop()
        }
    }

    @Test
    fun `LocalKeyboardMirror recordLearnedBatch persists words and bigrams in one flush`() {
        val mirror = LocalKeyboardMirror(RuntimeEnvironment.getApplication())
        val (words, bigrams) = mirror.recordLearnedBatch(
            words = listOf("mượt", "mà", "mượt"),
            bigrams = listOf("rất" to "mượt", "mượt" to "mà")
        )
        assertEquals(2, words["mượt"])
        assertEquals(1, words["mà"])
        assertNotNull(bigrams)
        assertTrue(bigrams!!["rất"].orEmpty().contains("mượt"))
        assertTrue(bigrams["mượt"].orEmpty().contains("mà"))

        // Reload from disk confirms persistence
        assertEquals(2, mirror.loadLearnedWords()["mượt"])
        assertTrue(mirror.loadPersonalBigrams()["rất"].orEmpty().contains("mượt"))
    }
}
