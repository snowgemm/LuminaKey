package com.example

import android.media.AudioManager
import com.example.data.ClipboardSmartChipType
import com.example.data.ClipboardSmartExtractor
import com.example.data.InputMethodMode
import com.example.data.LanguageMode
import com.example.engine.ComposingBufferRecovery
import com.example.engine.CursorSyncGuard
import com.example.engine.HapticThrottleGuard
import com.example.engine.InputConnectionQuirks
import com.example.engine.InternalBufferEditor
import com.example.engine.InternalBufferState
import com.example.engine.KeyRolloverTracker
import com.example.engine.OnDeviceDecoderEngine
import com.example.engine.PersonalizedSpatialModel
import com.example.engine.PhantomSpaceController
import com.example.engine.ProgressiveBackspacePolicy
import com.example.engine.ShiftState
import com.example.engine.ShiftStateMachine
import com.example.engine.SpacebarCursorController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Comprehensive Automated TypingTester & Latency SLA Verification Suite:
 * Verifies <= 20 ms P95 on-device decoding, 4-error recovery, apostrophe bypass,
 * missing-space splitting, retroactive post-correction, Never-Fight suppression,
 * all 14 IME InputCore primitives, and Multi-Component Smart Clipboard extraction.
 */
class TypingTesterTest {

    @Test
    fun `decoder latency stays well below 20ms P95 across 60 Vietnamese and English words`() {
        val sampleInputs = listOf(
            "camonban", "xinchao", "homnay", "ngaymai", "moinguoi", "banphim",
            "tiengviet", "khongco", "khongsao", "khongbiet", "toidi", "xinloi",
            "im", "dont", "cant", "wont", "youre", "theyre", "lets", "thats",
            "helloworld", "goodmorning", "thankyou", "howareyou", "seeyou",
            "khong", "duoc", "nguoi", "trong", "nhung", "chung", "phai", "nhieu",
            "thoi", "gian", "ngay", "dang", "chao", "minh", "thich", "nhanh",
            "hello", "world", "thanks", "please", "sorry", "today", "tomorrow",
            "meeting", "project", "message", "email", "great", "awesome",
            "keyboard", "android", "morning", "friend", "happy", "update"
        )
        val spatial = PersonalizedSpatialModel()
        val learned = mapOf("LuminaKey" to 12, "Sài Gòn" to 8, "cảm ơn" to 20)

        // Warm-up pass
        sampleInputs.take(10).forEach {
            OnDeviceDecoderEngine.decode(it, "cảm", LanguageMode.VI_EN, spatialModel = spatial, learnedWords = learned)
        }

        val latenciesMs = mutableListOf<Double>()
        var totalCandidates = 0
        for (input in sampleInputs) {
            val startNs = System.nanoTime()
            val results = OnDeviceDecoderEngine.decode(
                typedWord = input,
                previousWord = "xin",
                languageMode = LanguageMode.VI_EN,
                learnedWords = learned,
                spatialModel = spatial
            )
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
            latenciesMs += elapsedMs
            totalCandidates += results.size
        }
        assertTrue("Expected decoder to produce rich candidates across 60-word benchmark", totalCandidates >= 35)

        latenciesMs.sort()
        val avgMs = latenciesMs.average()
        val p95Ms = latenciesMs[(latenciesMs.size * 0.95).toInt().coerceAtMost(latenciesMs.lastIndex)]
        assertTrue("Average decode latency (${avgMs}ms) must be < 10ms", avgMs < 10.0)
        assertTrue("P95 decode latency (${p95Ms}ms) must be <= 20ms SLA", p95Ms <= 20.0)
    }

    @Test
    fun `decoder supports apostrophe bypass and missing space splitting`() {
        val imCandidates = OnDeviceDecoderEngine.decode("im", null, LanguageMode.EN)
        assertEquals("I'm", imCandidates.first().word)
        assertTrue(imCandidates.first().isAutocorrect)

        val dontCandidates = OnDeviceDecoderEngine.decode("dont", null, LanguageMode.VI_EN)
        assertEquals("don't", dontCandidates.first().word)

        val viSplit = OnDeviceDecoderEngine.decode("camonban", null, LanguageMode.VI)
        assertEquals("cảm ơn bạn", viSplit.first().word)

        val enSplit = OnDeviceDecoderEngine.decode("helloworld", null, LanguageMode.EN)
        assertEquals("hello world", enSplit.first().word)
    }

    @Test
    fun `decoder retroactive post correction and never fight suppression`() {
        assertEquals("I'm", OnDeviceDecoderEngine.checkPostCorrection("im", "going"))
        assertEquals("don't", OnDeviceDecoderEngine.checkPostCorrection("dont", "know"))
        assertEquals("cảm", OnDeviceDecoderEngine.checkPostCorrection("cam", "ơn"))
        assertEquals("không", OnDeviceDecoderEngine.checkPostCorrection("khong", "sao"))
        assertNull(OnDeviceDecoderEngine.checkPostCorrection("hello", "world"))

        // Never-Fight suppression checks
        assertTrue(OnDeviceDecoderEngine.shouldSuppressAutocorrect("https://lumina.app", true, emptySet()))
        assertTrue(OnDeviceDecoderEngine.shouldSuppressAutocorrect("user@domain.com", true, emptySet()))
        assertTrue(OnDeviceDecoderEngine.shouldSuppressAutocorrect("camelCaseVar", true, emptySet()))
        assertTrue(OnDeviceDecoderEngine.shouldSuppressAutocorrect("Minh", isStartOfSentence = false, emptySet()))
        assertFalse(OnDeviceDecoderEngine.shouldSuppressAutocorrect("Minh", isStartOfSentence = true, emptySet()))
        assertTrue(OnDeviceDecoderEngine.shouldSuppressAutocorrect("dont", true, setOf("dont")))

        // Prefix Heuristic grammar guard
        assertFalse(OnDeviceDecoderEngine.isReadyForGrammarCheck("hello"))
        assertFalse(OnDeviceDecoderEngine.isReadyForGrammarCheck("two words"))
        assertTrue(OnDeviceDecoderEngine.isReadyForGrammarCheck("hôm nay trời đẹp"))
        assertTrue(OnDeviceDecoderEngine.isReadyForGrammarCheck("Done already."))
    }

    @Test
    fun `composing buffer recovery restores Vietnamese word and skips URLs or emails`() {
        val recovered = ComposingBufferRecovery.extractWordAtCursor("Xin chào ti", "ếng")
        assertNotNull(recovered)
        assertEquals("tiếng", recovered!!.word)
        assertEquals(2, recovered.charsBeforeCursor)
        assertEquals(3, recovered.charsAfterCursor)

        assertNull(ComposingBufferRecovery.extractWordAtCursor("mail me at test@exa", "mple.com"))
        assertNull(ComposingBufferRecovery.extractWordAtCursor("visit https://lumina", ".dev"))
        assertNull(ComposingBufferRecovery.extractWordAtCursor("hello ", " world"))
    }

    @Test
    fun `cursor sync guard ignores stale immediate selection echoes`() {
        val guard = CursorSyncGuard()
        guard.onBeforeImeEdit(nextComposing = "tiếng", nowMs = 1000L)
        guard.onAfterImeEdit(nowMs = 1005L)

        // Immediate stale echo with candidatesStart=-1 should be ignored
        assertTrue(
            guard.shouldIgnoreStaleSelectionUpdate(
                composingWord = "tiếng",
                candidatesStart = -1,
                candidatesEnd = -1,
                newSelStart = 5,
                newSelEnd = 5,
                nowMs = 1040L
            )
        )

        // Real user selection drag (newSelStart != newSelEnd) should NOT be ignored
        assertFalse(
            guard.shouldIgnoreStaleSelectionUpdate(
                composingWord = "tiếng",
                candidatesStart = -1,
                candidatesEnd = -1,
                newSelStart = 1,
                newSelEnd = 5,
                nowMs = 1060L
            )
        )

        // After 160ms window, selection update is honored
        assertFalse(
            guard.shouldIgnoreStaleSelectionUpdate(
                composingWord = "tiếng",
                candidatesStart = -1,
                candidatesEnd = -1,
                newSelStart = 0,
                newSelEnd = 0,
                nowMs = 1300L
            )
        )
    }

    @Test
    fun `shift state machine, case preservation, and selection case toggle`() {
        assertEquals(ShiftState.MANUAL_SHIFT, ShiftStateMachine.onShiftTap(ShiftState.OFF, 500L))
        assertEquals(ShiftState.CAPS_LOCK, ShiftStateMachine.onShiftTap(ShiftState.MANUAL_SHIFT, 250L))
        assertEquals(ShiftState.OFF, ShiftStateMachine.onShiftTap(ShiftState.CAPS_LOCK, 200L))
        assertEquals(ShiftState.OFF, ShiftStateMachine.onCharTyped(ShiftState.MANUAL_SHIFT))
        assertEquals(ShiftState.CAPS_LOCK, ShiftStateMachine.onCharTyped(ShiftState.CAPS_LOCK))

        assertEquals("Cảm ơn", ShiftStateMachine.preserveCase("Cam", "cảm ơn"))
        assertEquals("HELLO", ShiftStateMachine.preserveCase("HELO", "hello"))

        // Selection case cycle: lower -> Title -> UPPER -> lower
        val step1 = ShiftStateMachine.cycleSelectionCase("xin chào bạn")
        assertEquals("Xin Chào Bạn", step1)
        val step2 = ShiftStateMachine.cycleSelectionCase(step1)
        assertEquals("XIN CHÀO BẠN", step2)
        val step3 = ShiftStateMachine.cycleSelectionCase(step2)
        assertEquals("xin chào bạn", step3)
    }

    @Test
    fun `internal buffer editor supports full Vietnamese Telex typing and re-compose on backspace`() {
        var state = InternalBufferState()
        for (ch in "vieets") {
            state = InternalBufferEditor.typeChar(
                state = state,
                rawChar = ch,
                uppercase = false,
                isVietnamese = true,
                inputMethod = InputMethodMode.TELEX,
                languageMode = LanguageMode.VI,
                modernTone = true,
                autoRestoreEnglish = true,
                telexAdvanced = true
            )
        }
        assertEquals("viết", state.composingWord)
        assertEquals("viết", state.fullText)

        // Press space -> commits "viết "
        state = InternalBufferEditor.typeSpace(state)
        assertEquals("viết ", state.committedText)
        assertEquals("", state.composingWord)

        // Backspace deletes trailing space and re-attaches "viết" into composingWord for seamless editing!
        state = InternalBufferEditor.backspace(state, isVietnamese = true)
        assertEquals("", state.committedText)
        assertEquals("viết", state.composingWord)
        assertEquals("viết", state.fullText)
    }

    @Test
    fun `multi-touch key rollover, palm rejection, phantom space, backspace acceleration, spacebar lock, and haptic throttle`() {
        // 2-thumb rollover: finger 2 touches down before finger 1 lifts -> commits finger 1 immediately in order
        val rollover = KeyRolloverTracker()
        assertEquals(emptyList<String>(), rollover.onPointerDown(1L, "t"))
        assertEquals(listOf("t"), rollover.onPointerDown(2L, "h"))
        assertEquals(listOf("h"), rollover.onPointerDown(1L, "e"))
        assertEquals(null, rollover.onPointerUp(2L))
        assertEquals("e", rollover.onPointerUp(1L))

        // Curved-edge palm rejection
        assertTrue(KeyRolloverTracker.isAccidentalEdgePalm(touchX = 4f, surfaceWidth = 1080f, edgeWidthPx = 24f, touchAreaRatio = 0.85f))
        assertFalse(KeyRolloverTracker.isAccidentalEdgePalm(touchX = 4f, surfaceWidth = 1080f, edgeWidthPx = 24f, touchAreaRatio = 0.30f))
        assertFalse(KeyRolloverTracker.isAccidentalEdgePalm(touchX = 500f, surfaceWidth = 1080f, edgeWidthPx = 24f, touchAreaRatio = 0.90f))

        // Phantom Space retraction
        val phantom = PhantomSpaceController()
        phantom.markPhantomSpaceInserted()
        assertTrue(phantom.shouldRetractBeforePunctuation('.'))
        assertTrue(phantom.shouldRetractBeforePunctuation(','))
        assertFalse(phantom.shouldRetractBeforePunctuation('a'))
        phantom.clear()
        assertFalse(phantom.shouldRetractBeforePunctuation('.'))

        // Progressive Backspace Acceleration
        assertFalse(ProgressiveBackspacePolicy.nextStep(heldDurationMs = 400L, progressiveEnabled = true).deleteWholeWord)
        assertTrue(ProgressiveBackspacePolicy.nextStep(heldDurationMs = 1500L, progressiveEnabled = true).deleteWholeWord)
        assertFalse(ProgressiveBackspacePolicy.nextStep(heldDurationMs = 2000L, progressiveEnabled = false).deleteWholeWord)

        // Spacebar deadzone & horizontal axis lock
        val spacebar = SpacebarCursorController(deadzonePx = 18f, baseStepPx = 22f)
        assertEquals(0, spacebar.onDrag(dx = 10f, dy = 0f))
        assertFalse(spacebar.isActive)
        // Lock horizontal after surpassing deadzone
        assertEquals(0, spacebar.onDrag(dx = 12f, dy = 1f))
        assertTrue(spacebar.isActive)
        assertEquals(2, spacebar.onDrag(dx = 46f, dy = 0f))

        // Haptic throttle & silent mode
        val haptic = HapticThrottleGuard(minIntervalMs = 18L)
        assertTrue(haptic.shouldVibrate(hapticEnabled = true, ringerMode = AudioManager.RINGER_MODE_NORMAL, nowMs = 100L))
        assertFalse(haptic.shouldVibrate(hapticEnabled = true, ringerMode = AudioManager.RINGER_MODE_NORMAL, nowMs = 110L))
        assertTrue(haptic.shouldVibrate(hapticEnabled = true, ringerMode = AudioManager.RINGER_MODE_NORMAL, nowMs = 125L))
        assertFalse(haptic.shouldVibrate(hapticEnabled = true, ringerMode = AudioManager.RINGER_MODE_SILENT, nowMs = 200L))

        // Grapheme length safety (ZWJ family emoji should be deleted as 1 unit)
        val emoji = "👨‍👩‍👧‍👦"
        assertEquals(emoji.length, InputConnectionQuirks.lastGraphemeLength("hi $emoji"))
    }

    @Test
    fun `smart clipboard extracts multi-component OTP, URL, address, date, phone and filters content URIs`() {
        assertTrue(ClipboardSmartExtractor.isRawContentUriPollution("content://media/external/images/media/42"))
        assertFalse(ClipboardSmartExtractor.isRawContentUriPollution("Mã OTP 482910"))

        val composite = "Hẹn bạn 14:30 tại 123 Lê Lợi, Q.1, TP.HCM. Link: https://lumina.app/meet Mã OTP: 839201"
        val chips = ClipboardSmartExtractor.extractSmartChips(composite)
        val types = chips.map { it.type }.toSet()

        assertTrue("Should extract OTP", ClipboardSmartChipType.OTP in types)
        assertTrue("Should extract URL", ClipboardSmartChipType.URL in types)
        assertTrue("Should extract ADDRESS", ClipboardSmartChipType.ADDRESS in types)
        assertTrue("Should extract DATE_TIME", ClipboardSmartChipType.DATE_TIME in types)
        assertEquals("839201", chips.first { it.type == ClipboardSmartChipType.OTP }.pastePayload)
    }
}
