package com.example

import android.content.Context
import android.os.Build
import android.text.InputType
import com.example.ai.AiAssistAction
import com.example.data.InputMethodMode
import com.example.data.LanguageMode
import com.example.data.LocalKeyboardMirror
import com.example.engine.SpacebarCursorController
import com.example.engine.VietnameseCompositionState
import com.example.engine.VietnameseInputEngine
import com.example.ui.KeyboardGesturesAndShield
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Red-Green TDD verification suite for all v2.0.0 pre-release fixes:
 * - Removing standalone w -> ư while preserving full standard Telex
 * - Bypassing Vietnamese diacritics inside technical tokens (URLs, emails, handles, paths, snake_case)
 * - Grapheme-cluster-safe spacebar cursor movement across emojis, flags, and ZWJ sequences
 * - Preventing horizontal spacebar drag vertical drift and blocking vertical steps on single-line inputs
 * - Raising HOME/END line boundary scan window beyond 256 chars with fallback
 * - Isolating sensitive local data from Google Auto Backup with seamless one-time migration
 * - Humanize AI rewrite action availability
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PreReleaseFixesTest {

    private fun typeTelex(input: String): String {
        var state = VietnameseCompositionState()
        for (ch in input) {
            state = VietnameseInputEngine.processKey(
                state = state,
                typedChar = ch,
                mode = InputMethodMode.TELEX,
                languageMode = LanguageMode.VI_EN,
                modernTonePlacement = true,
                autoRestoreEnglish = true
            )
        }
        return state.displayText
    }

    // 1. Removing standalone w -> ư (both initial and after consonant-only prefix)

    @Test
    fun standaloneWNeverMutatesIntoHornUWhileStandardTelexStaysIntact() {
        val rawWWords = listOf(
            "w", "W", "ww", "www", "wwww",
            "we", "was", "war", "way", "web", "win", "who", "why", "wow",
            "wifi", "word", "work", "world", "water",
            "tw", "two", "tweet", "twitter", "sw", "swift", "switch", "sweet", "dw", "dwell"
        )
        for (word in rawWWords) {
            assertEquals("Expected '$word' to stay untouched without standalone w->ư", word, typeTelex(word))
        }

        // Standard Telex with explicit vowel + w MUST remain 100% intact
        val standardTelex = mapOf(
            "uw" to "ư",
            "uwf" to "ừ",
            "uwngs" to "ứng",
            "tuw" to "tư",
            "tuwj" to "tự",
            "nhuw" to "như",
            "chuaw" to "chưa",
            "muaw" to "mưa",
            "nguoiwf" to "người",
            "nguowif" to "người",
            "dduowcj" to "được",
            "dduocwj" to "được",
            "luuw" to "lưu",
            "awn" to "ăn",
            "ow" to "ơ",
            "hoawcj" to "hoặc",
            "guiwr" to "gửi"
        )
        standardTelex.forEach { (raw, expected) ->
            assertEquals("Standard Telex failed for '$raw'", expected, typeTelex(raw))
        }
    }

    // 2. Technical token bypass in normal text fields

    @Test
    fun technicalTokenContextBypassesVietnameseWithoutBreakingNormalVietnamese() {
        assertTrue(KeyboardGesturesAndShield.shouldBypassVietnameseForTechnicalContext("https://"))
        assertTrue(KeyboardGesturesAndShield.shouldBypassVietnameseForTechnicalContext("Xem https://github.com/doc"))
        assertTrue(KeyboardGesturesAndShield.shouldBypassVietnameseForTechnicalContext("www."))
        assertTrue(KeyboardGesturesAndShield.shouldBypassVietnameseForTechnicalContext("Vào www.google.com/doc"))
        assertTrue(KeyboardGesturesAndShield.shouldBypassVietnameseForTechnicalContext("Mail: user@"))
        assertTrue(KeyboardGesturesAndShield.shouldBypassVietnameseForTechnicalContext("user@gmail.com"))
        assertTrue(KeyboardGesturesAndShield.shouldBypassVietnameseForTechnicalContext("biến api_"))
        assertTrue(KeyboardGesturesAndShield.shouldBypassVietnameseForTechnicalContext("my_var"))
        assertTrue(KeyboardGesturesAndShield.shouldBypassVietnameseForTechnicalContext("src/main/doc"))

        // After space or newline, normal Vietnamese resumes
        assertFalse(KeyboardGesturesAndShield.shouldBypassVietnameseForTechnicalContext(""))
        assertFalse(KeyboardGesturesAndShield.shouldBypassVietnameseForTechnicalContext("https://github.com "))
        assertFalse(KeyboardGesturesAndShield.shouldBypassVietnameseForTechnicalContext("user@gmail.com\n"))
        assertFalse(KeyboardGesturesAndShield.shouldBypassVietnameseForTechnicalContext("Xin chào. Hôm"))
        assertFalse(KeyboardGesturesAndShield.shouldBypassVietnameseForTechnicalContext("ok.nhung"))
    }

    // 3. Grapheme-safe spacebar cursor movement across emojis, flags, ZWJ sequences

    @Test
    fun graphemeTargetJumpsWholeEmojisFlagsAndZwjSequences() {
        // Plain ASCII
        assertEquals(7, KeyboardGesturesAndShield.graphemeTarget("hello", "world", pos = 5, steps = 2))
        assertEquals(3, KeyboardGesturesAndShield.graphemeTarget("hello", "world", pos = 5, steps = -2))

        // Surrogate-pair emoji 😀 (2 UTF-16 code units)
        assertEquals(3, KeyboardGesturesAndShield.graphemeTarget("hi 😀", " ok", pos = 5, steps = -1))
        assertEquals(5, KeyboardGesturesAndShield.graphemeTarget("hi ", "😀 ok", pos = 3, steps = 1))

        // Regional indicator flag 🇻🇳 (4 UTF-16 code units)
        val flag = "\uD83C\uDDFB\uD83C\uDDF3"
        assertEquals(3, KeyboardGesturesAndShield.graphemeTarget("VN $flag", "!", pos = 3 + flag.length, steps = -1))
        assertEquals(3 + flag.length, KeyboardGesturesAndShield.graphemeTarget("VN ", "$flag!", pos = 3, steps = 1))

        // ZWJ family emoji 👨‍👩‍👧‍👦 (11 UTF-16 code units)
        val family = "\uD83D\uDC68\u200D\uD83D\uDC69\u200D\uD83D\uDC67\u200D\uD83D\uDC66"
        assertEquals(2, KeyboardGesturesAndShield.graphemeTarget("a $family", " b", pos = 2 + family.length, steps = -1))
        assertEquals(2 + family.length, KeyboardGesturesAndShield.graphemeTarget("a ", "$family b", pos = 2, steps = 1))

        // Skin-tone modifier 👍🏽 (4 UTF-16 code units)
        val thumb = "\uD83D\uDC4D\uD83C\uDFFD"
        assertEquals(thumb.length, KeyboardGesturesAndShield.graphemeTarget("", "$thumb!", pos = 0, steps = 1))
        assertEquals(0, KeyboardGesturesAndShield.graphemeTarget(thumb, "!", pos = thumb.length, steps = -1))
    }

    // 4. Spacebar 2D drag vertical drift fix + single-line vertical guard

    @Test
    fun horizontalDragAtSlightDiagonalAngleDoesNotAccumulateVerticalLineJumps() {
        val controller = SpacebarCursorController(deadzonePx = 14f, baseStepPx = 18f, verticalStepPx = 42f)
        controller.reset()
        var totalX = 0
        var totalY = 0
        // Simulate ~15 degree angled horizontal swipe (tan(15 deg) ~= 0.268) across 40 pointer events
        repeat(40) {
            val (sx, sy) = controller.onDrag2D(dx = 8f, dy = 2.15f, sensitivity = 1.0f)
            totalX += sx
            totalY += sy
        }
        assertTrue("Expected horizontal movement during long swipe", totalX >= 10)
        assertEquals("Slight 15° horizontal drag must NOT trigger vertical line jumps", 0, totalY)

        // Deliberate vertical movement after locking still works
        val (_, verticalStep) = controller.onDrag2D(dx = 0f, dy = 50f, sensitivity = 1.0f)
        assertEquals(1, verticalStep)
    }

    @Test
    fun multiLineEditorCheckBlocksVerticalStepsOnSingleLineInputs() {
        assertFalse(KeyboardGesturesAndShield.isMultiLineEditor(InputType.TYPE_CLASS_TEXT))
        assertFalse(KeyboardGesturesAndShield.isMultiLineEditor(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI))
        assertTrue(KeyboardGesturesAndShield.isMultiLineEditor(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE))
        assertTrue(KeyboardGesturesAndShield.isMultiLineEditor(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_IME_MULTI_LINE))
    }

    // 5. HOME / END window > 256 chars + graceful fallback beyond 4096

    @Test
    fun lineBoundaryOffsetHandlesLongLinesAndFallsBackBeyondWindow() {
        val longLine = "a".repeat(400)
        assertEquals(
            0,
            KeyboardGesturesAndShield.lineBoundaryOffset(
                beforeText = longLine,
                afterText = "",
                cursorPos = 400,
                toEnd = false,
                windowSize = 4096
            )
        )
        assertEquals(
            400,
            KeyboardGesturesAndShield.lineBoundaryOffset(
                beforeText = "",
                afterText = longLine,
                cursorPos = 0,
                toEnd = true,
                windowSize = 4096
            )
        )
        // Line exceeds 4096 window with no newline -> return null so service uses system KEYCODE_MOVE_HOME/END
        val fullWindow = "x".repeat(4096)
        assertNull(
            KeyboardGesturesAndShield.lineBoundaryOffset(
                beforeText = fullWindow,
                afterText = "",
                cursorPos = 5000,
                toEnd = false,
                windowSize = 4096
            )
        )
        assertNull(
            KeyboardGesturesAndShield.lineBoundaryOffset(
                beforeText = "",
                afterText = fullWindow,
                cursorPos = 10,
                toEnd = true,
                windowSize = 4096
            )
        )
    }

    // 6. Sensitive local data isolation from Google Auto Backup + seamless migration

    @Test
    fun sensitiveDataMigratesOutOfBackedUpPrefsAndIsExcludedInBackupXml() {
        val app = RuntimeEnvironment.getApplication()
        val storageCtx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            app.createDeviceProtectedStorageContext()
        } else {
            app
        }
        val legacyPrefs = storageCtx.getSharedPreferences("luminakey_local_mirror", Context.MODE_PRIVATE)
        val sensitivePrefs = storageCtx.getSharedPreferences("luminakey_sensitive_local", Context.MODE_PRIVATE)
        legacyPrefs.edit().clear().commit()
        sensitivePrefs.edit().clear().commit()

        // Seed legacy single-file state as an upgrading user would have
        legacyPrefs.edit()
            .putString(LocalKeyboardMirror.KEY_INPUT_METHOD, "VNI")
            .putString(LocalKeyboardMirror.KEY_OPENROUTER_API_KEY, "sk-or-secret-user-key")
            .putString(LocalKeyboardMirror.KEY_OPENROUTER_SHARED_KEY, "sk-or-shared-key")
            .putString(LocalKeyboardMirror.KEY_CLIPBOARD_JSON, """[{"id":"c1","text":"Mật khẩu tạm","createdAtMillis":${System.currentTimeMillis()},"isPinned":true}]""")
            .putString(LocalKeyboardMirror.KEY_LEARNED_WORDS, """{"LuminaKey":5}""")
            .putStringSet(LocalKeyboardMirror.KEY_KEEP_RAW_WORDS, setOf("luminakey"))
            .putString(LocalKeyboardMirror.KEY_PERSONAL_BIGRAMS, """{"xin":["chào"]}""")
            .putString(LocalKeyboardMirror.KEY_BLOCKED_SUGGESTIONS, """["spam"]""")
            .putString(LocalKeyboardMirror.KEY_NEGATIVE_FEEDBACK, """{"bad":2}""")
            .putString(LocalKeyboardMirror.KEY_SPATIAL_OFFSETS, """{"a":[0.5,-0.5]}""")
            .commit()

        val mirror = LocalKeyboardMirror(app)

        // General settings stay in backed-up prefs
        assertEquals("VNI", mirror.loadSettings().inputMethod)
        assertEquals("VNI", legacyPrefs.getString(LocalKeyboardMirror.KEY_INPUT_METHOD, null))

        // Sensitive data is fully readable through LocalKeyboardMirror
        val loadedFeatures = mirror.loadGboardFeaturePrefs()
        assertEquals("sk-or-secret-user-key", loadedFeatures.openRouterApiKey)
        assertEquals("sk-or-shared-key", loadedFeatures.sharedOpenRouterApiKey)
        assertEquals(listOf("Mật khẩu tạm"), mirror.loadClipboardItems().map { it.text })
        assertEquals(5, mirror.loadLearnedWords()["LuminaKey"])
        assertTrue("luminakey" in mirror.loadKeepRawWords())
        assertEquals(listOf("chào"), mirror.loadPersonalBigrams()["xin"])
        assertTrue("spam" in mirror.loadBlockedSuggestions())
        assertEquals(0.5f to -0.5f, mirror.loadSpatialOffsets()['a'])

        // Sensitive keys MUST be purged from backed-up prefs and live ONLY in sensitive prefs
        val sensitiveKeys = listOf(
            LocalKeyboardMirror.KEY_OPENROUTER_API_KEY,
            LocalKeyboardMirror.KEY_OPENROUTER_SHARED_KEY,
            LocalKeyboardMirror.KEY_CLIPBOARD_JSON,
            LocalKeyboardMirror.KEY_LEARNED_WORDS,
            LocalKeyboardMirror.KEY_KEEP_RAW_WORDS,
            LocalKeyboardMirror.KEY_PERSONAL_BIGRAMS,
            LocalKeyboardMirror.KEY_BLOCKED_SUGGESTIONS,
            LocalKeyboardMirror.KEY_NEGATIVE_FEEDBACK,
            LocalKeyboardMirror.KEY_SPATIAL_OFFSETS
        )
        for (key in sensitiveKeys) {
            assertFalse("Backed-up prefs must NOT retain sensitive key '$key'", legacyPrefs.contains(key))
            assertTrue("Sensitive prefs must contain migrated key '$key'", sensitivePrefs.contains(key))
        }

        // Subsequent writes also stay strictly out of backed-up prefs
        mirror.saveGboardFeaturePrefs(loadedFeatures.copy(openRouterApiKey = "sk-or-updated"))
        mirror.addClipboardItem("Đoạn riêng tư mới", pinned = true)
        mirror.recordLearnedWord("SiêuTốc")
        assertFalse(legacyPrefs.contains(LocalKeyboardMirror.KEY_OPENROUTER_API_KEY))
        assertFalse(legacyPrefs.contains(LocalKeyboardMirror.KEY_CLIPBOARD_JSON))
        assertFalse(legacyPrefs.contains(LocalKeyboardMirror.KEY_LEARNED_WORDS))
        assertEquals("sk-or-updated", mirror.loadGboardFeaturePrefs().openRouterApiKey)

        // Change listener fires when sensitive prefs change
        val changedKeys = mutableListOf<String?>()
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, k -> changedKeys.add(k) }
        mirror.registerChangeListener(listener)
        sensitivePrefs.edit().putString(LocalKeyboardMirror.KEY_OPENROUTER_API_KEY, "sk-or-external").commit()
        mirror.unregisterChangeListener(listener)
        assertTrue("Listener must observe sensitive pref updates", LocalKeyboardMirror.KEY_OPENROUTER_API_KEY in changedKeys)

        // Backup XML rules must exclude both sensitive sharedpref and clipboard_images directory
        val backupXml = File("src/main/res/xml/backup_rules.xml").readText()
        val extractXml = File("src/main/res/xml/data_extraction_rules.xml").readText()
        assertTrue(backupXml.contains("""<exclude domain="sharedpref" path="luminakey_sensitive_local.xml""""))
        assertTrue(backupXml.contains("""<exclude domain="file" path="clipboard_images/""""))
        assertTrue(extractXml.contains("<cloud-backup>"))
        assertTrue(extractXml.contains("<device-transfer>"))
        assertTrue(extractXml.contains("""<exclude domain="sharedpref" path="luminakey_sensitive_local.xml""""))
        assertTrue(extractXml.contains("""<exclude domain="file" path="clipboard_images/""""))
    }

    // 7. Humanize AI rewrite mode

    @Test
    fun humanizeRewriteActionIsAvailableWithCleanVietnameseLabel() {
        val action = AiAssistAction.REWRITE_HUMANIZE
        assertTrue(action in AiAssistAction.entries)
        assertEquals("Tự nhiên", action.badge)
    }
}
