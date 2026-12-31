package com.example

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.example.data.BottomKey
import com.example.data.DayNightMode
import com.example.data.GboardFeaturePrefs
import com.example.data.GboardToolId
import com.example.data.KeyKind
import com.example.data.KeyboardFieldType
import com.example.data.KeyboardSettings
import com.example.data.KeysPrefs
import com.example.data.LocalKeyboardMirror
import com.example.data.SavedLook
import com.example.data.bottomKeys
import com.example.data.orderedTools
import com.example.data.vibrationFor
import com.example.engine.ProgressiveBackspacePolicy
import com.example.ui.KeyboardCallbacks
import com.example.ui.KeyboardCoreState
import com.example.ui.KeyboardSuggestionState
import com.example.ui.KeyboardTypingCallbacks
import com.example.ui.KeyboardUiState
import com.example.ui.LuminaKeyboard
import com.example.ui.SuggestionSlot
import com.example.ui.minutesToNextSwitch
import com.example.ui.shownLook
import com.example.ui.spreadFromCenter
import com.example.ui.theme.LuminaKeyTheme
import com.example.viewmodel.AiAssistUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Các tùy chọn đổi cách phím hoạt động, thử trên bàn phím thật. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h780dp-notnight-xhdpi")
class KeyOptionsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var prefs by mutableStateOf(GboardFeaturePrefs())
    private var symbols by mutableStateOf(false)
    private var field by mutableStateOf(KeyboardFieldType.NORMAL)
    private var words by mutableStateOf(emptyList<String>())
    private val typed = StringBuilder()
    private val glided = mutableListOf<List<String>>()

    private fun show() = rule.setContent {
        val settings = KeyboardSettings()
        LuminaKeyTheme(settings = settings, featurePrefs = prefs) {
            LuminaKeyboard(
                state = KeyboardUiState(
                    core = KeyboardCoreState(
                        settings = settings,
                        featurePrefs = prefs,
                        isSymbolsLayer = symbols,
                        isToolbarPinned = false,
                        fieldType = field
                    ),
                    suggestion = KeyboardSuggestionState(suggestions = words)
                ),
                callbacks = KeyboardCallbacks(
                    typing = KeyboardTypingCallbacks(
                        onCharKey = { typed.append(it) },
                        onPunctuationKey = { typed.append(it) },
                        onToggleSymbols = { symbols = !symbols },
                        onGlideWord = { glided.add(it) },
                        onCursorMove = { typed.append(if (it < 0) "<" else ">") }
                    )
                )
            )
        }
    }

    private fun bounds(tag: String): Rect = rule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
    private fun center(key: String): Offset = rule.onNodeWithText(key, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.center

    private fun keys(change: KeysPrefs.() -> KeysPrefs) {
        prefs = prefs.copy(keys = prefs.keys.change())
        rule.waitForIdle()
    }

    @Test
    fun `bottom row follows the chosen order and keeps its edges`() {
        show()
        keys { copy(bottomRow = "ENTER,LEFT,SPACE,RIGHT,SYMBOLS") }
        assertTrue(bounds("key_enter").left < bounds("key_left").left)
        assertTrue(bounds("key_space").left < bounds("key_right").left)
        assertEquals(bounds("key_backspace").right, bounds("key_symbols_toggle").right, 2f)
        rule.onNodeWithTag("key_left", true).performClick()
        rule.onNodeWithTag("key_right", true).performClick()
        assertEquals("<>", typed.toString())
        // Ô email vẫn phải có @ và dấu chấm dù người dùng đã bỏ hai phím này.
        field = KeyboardFieldType.EMAIL
        rule.waitForIdle()
        rule.onNodeWithText("@", useUnmergedTree = true).performClick()
        rule.onNodeWithText(".", useUnmergedTree = true).performClick()
        assertEquals("<>@.", typed.toString())
    }

    @Test
    fun `damaged bottom row still has the keys needed to type`() {
        assertEquals(listOf(BottomKey.SPACE, BottomKey.SYMBOLS, BottomKey.ENTER), BottomKey.parse("SPACE,lạ,SPACE,,"))
        assertEquals(BottomKey.MAX_OPTIONAL, BottomKey.parse(BottomKey.entries.joinToString(",") { it.name }).count { !it.fixed })
        assertEquals(GboardFeaturePrefs().bottomKeys(), GboardFeaturePrefs(keys = KeysPrefs(bottomRow = "  ")).bottomKeys())
    }

    @Test
    fun `gliding reads the keys under the finger`() {
        show()
        rule.waitForIdle()
        val path = "toi".map { center(it.toString()) }
        rule.onNodeWithTag("lumina_keyboard_root").performTouchInput {
            down(path[0])
            path.zipWithNext().forEach { (from, to) -> (1..12).forEach { moveTo(from + (to - from) * (it / 12f)) } }
            up()
        }
        rule.waitForIdle()
        assertTrue("đọc được $glided", glided.singleOrNull()?.any { it.lowercase() in setOf("tôi", "tới", "tối", "toi") } == true)
    }

    @Test
    fun `palm margin swallows touches at the edge only`() {
        show()
        prefs = prefs.copy(glideTypingEnabled = false)
        keys { copy(palmMarginDp = 12) }
        val q = rule.onNodeWithText("q", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.center
        rule.onNodeWithTag("lumina_keyboard_root").performTouchInput { down(Offset(4f, q.y)); up() }
        assertEquals("", typed.toString())
        rule.onNodeWithTag("lumina_keyboard_root").performTouchInput { down(q); up() }
        assertEquals("q", typed.toString())
    }

    @Test
    fun `symbols can open on the second page`() {
        show()
        keys { copy(symbolsStart = "MORE") }
        rule.onNodeWithTag("key_symbols_toggle", true).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("123", useUnmergedTree = true).fetchSemanticsNode()
        rule.onNodeWithText("√", useUnmergedTree = true).fetchSemanticsNode()
    }

    @Test
    fun `five suggestions keep the best one in the middle`() {
        show()
        words = listOf("một", "hai", "ba", "bốn", "năm")
        rule.waitForIdle()
        assertEquals(0, rule.onAllNodes(androidx.compose.ui.test.hasText("bốn"), true).fetchSemanticsNodes().size)
        keys { copy(suggestionCount = 5) }
        val order = words.sortedBy { center(it).x }
        assertEquals(listOf("bốn", "hai", "một", "ba", "năm"), order)
        val raw = SuggestionSlot("max", isRaw = true)
        assertEquals(raw, spreadFromCenter(listOf(SuggestionSlot("a"), SuggestionSlot("b"), SuggestionSlot("c"), SuggestionSlot("d"), raw)).last())
    }

    @Test
    fun `strip height and programmer row follow their settings`() {
        show()
        val before = bounds("lumina_keyboard_root").height
        keys { copy(stripHeightDp = 64) }
        assertEquals(before + 20f, bounds("lumina_keyboard_root").height, 1f)
        assertEquals(0, rule.onAllNodesWithTag("programmer_utility_bar").fetchSemanticsNodes().size)
        keys { copy(programmerRowAlways = true) }
        assertEquals(1, rule.onAllNodesWithTag("programmer_utility_bar").fetchSemanticsNodes().size)
    }

    @Test
    fun `tools follow the chosen order and hidden ones disappear`() {
        val mine = GboardFeaturePrefs(keys = KeysPrefs(toolOrder = "UNDO,lạ,NUMPAD", hiddenTools = "NUMPAD,SETTINGS"))
        assertEquals(listOf(GboardToolId.UNDO, GboardToolId.NUMPAD), mine.orderedTools().take(2))
        assertEquals(GboardToolId.entries.toSet(), mine.orderedTools().toSet())
        assertEquals(GboardToolId.CLIPBOARD, GboardFeaturePrefs().orderedTools().first())
    }

    @Test
    fun `delete speed and word start change the repeat`() {
        assertEquals(55L, ProgressiveBackspacePolicy.nextStep(0, true).nextDelayMs)
        assertEquals(27L, ProgressiveBackspacePolicy.nextStep(0, true, speed = 2f).nextDelayMs)
        assertTrue(ProgressiveBackspacePolicy.nextStep(1200, true).deleteWholeWord)
        assertTrue(!ProgressiveBackspacePolicy.nextStep(1200, true, wordStartMs = 3000).deleteWholeWord)
    }

    @Test
    fun `space and delete vibrate like letters until changed`() {
        val same = GboardFeaturePrefs(vibrationStrength = 0.4f)
        assertEquals(listOf(0.4f, 0.4f, 0.4f), KeyKind.entries.map { same.vibrationFor(it) })
        assertEquals(0.9f, same.copy(keys = KeysPrefs(deleteVibration = 0.9f)).vibrationFor(KeyKind.DELETE))
    }

    @Test
    fun `clipboard keeps as many items as chosen, pinned first`() {
        val mirror = LocalKeyboardMirror(RuntimeEnvironment.getApplication())
        mirror.saveGboardFeaturePrefs(GboardFeaturePrefs(clipboardTtlMinutes = 0, keys = KeysPrefs(clipboardMaxItems = 10)))
        mirror.addClipboardItem("ghim", pinned = true, nowMillis = 1)
        repeat(30) { mirror.addClipboardItem("mục $it", nowMillis = 1000L + it) }
        val kept = mirror.loadClipboardItems(nowMillis = 9_000_000_000_000)
        assertEquals(11, kept.size)
        assertEquals(10, kept.count { !it.isPinned })
        assertEquals("ghim", kept.first().text)
        assertEquals("mục 29", kept[1].text)
    }

    @Test
    fun `day and night looks take turns and leave everything else alone`() {
        val day = SavedLook.of("Ngày", KeyboardSettings(selectedPresetId = "b_hong"), GboardFeaturePrefs(keyFontStyle = "LORA"))
        val night = SavedLook.of("Đêm", KeyboardSettings(selectedPresetId = "c_den"), GboardFeaturePrefs())
        val mine = GboardFeaturePrefs(longPressDelayMs = 333, keys = KeysPrefs(dayNightMode = DayNightMode.HOURS.name, dayLookId = day.id, nightLookId = night.id))
        fun at(hour: Int, dark: Boolean = false, prefs: GboardFeaturePrefs = mine) = shownLook(KeyboardSettings(inputMethod = "VNI"), prefs, listOf(day, night), dark, hour * 60)
        assertEquals("b_hong", at(12).settings.selectedPresetId)
        assertEquals("LORA", at(12).prefs.keyFontStyle)
        assertEquals("c_den", at(23).settings.selectedPresetId)
        assertEquals("c_den", at(3).settings.selectedPresetId)
        assertEquals(listOf(333, "VNI"), listOf(at(3).prefs.longPressDelayMs, at(3).settings.inputMethod))
        val system = mine.copy(keys = mine.keys.copy(dayNightMode = DayNightMode.SYSTEM.name))
        assertEquals(listOf("b_hong", "c_den"), listOf(at(12, false, system), at(12, true, system)).map { it.settings.selectedPresetId })
        val gone = mine.copy(keys = mine.keys.copy(dayLookId = "đã xóa"))
        assertEquals("a_luc", at(12, prefs = gone).settings.selectedPresetId)
        assertEquals(listOf(60, 11 * 60, 13 * 60), listOf(18, 19, 6).map { minutesToNextSwitch(mine.keys, it * 60) })
    }
}
