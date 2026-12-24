package com.example

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.ui.LuminaKeyboard
import com.example.ui.theme.LuminaKeyTheme
import com.example.viewmodel.AiAssistUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Vị trí thật của phím sau khi dựng bàn phím. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h780dp-notnight-xhdpi")
class KeyboardLayoutTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var prefs by mutableStateOf(GboardFeaturePrefs())

    private fun show() = rule.setContent {
        val settings = KeyboardSettings()
        LuminaKeyTheme(settings = settings, featurePrefs = prefs) {
            LuminaKeyboard(
                settings = settings, featurePrefs = prefs, isShifted = false, isCapsLock = false, isSymbolsLayer = false,
                isSensitiveField = false, suggestions = emptyList(), aiSuggestions = emptyList(), spellFix = null,
                matchingShortcutExpansion = null, isFetchingAiSuggestions = false, aiAssistState = AiAssistUiState.Idle,
                recentEmojis = emptyList(), onCharKey = {}, onPunctuationKey = {}, onBackspace = {},
                onSpace = {}, onEnter = {}, onShift = {}, onToggleSymbols = {}, onToggleInputMethod = {},
                onCycleLanguage = {}, onSetOneHanded = {}, onSuggestionClick = {}, onEmojiClick = {},
                onRunAiAction = {}, onApplyAiResult = {}, onDismissAi = {}
            )
        }
    }

    private fun bounds(tag: String): Rect = rule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    @Test
    fun `bottom row edges line up with shift and delete in every combination`() {
        show()
        for (hide in listOf(false, true)) for (globe in listOf(false, true)) {
            prefs = GboardFeaturePrefs(hideCommaPeriod = hide, showGlobeKey = globe)
            rule.waitForIdle()
            val name = "ẩn dấu=$hide, quả địa cầu=$globe"
            assertEquals(name, bounds("key_shift").right, bounds("key_symbols_toggle").right, 2f)
            assertEquals(name, bounds("key_backspace").left, bounds("key_enter").left, 2f)
        }
    }

    @Test
    fun `popup of a top row key stays inside the keyboard`() {
        show()
        rule.onNodeWithText("q", useUnmergedTree = true).performTouchInput { down(center) }
        rule.mainClock.advanceTimeBy(100)
        rule.waitUntil { rule.onAllNodes(hasTestTag("key_popup"), true).fetchSemanticsNodes().isNotEmpty() }
        val node = rule.onNodeWithTag("key_popup", useUnmergedTree = true).fetchSemanticsNode()
        assertEquals("không bị cắt", node.size.height.toFloat(), node.boundsInRoot.height, 1f)
        assertTrue(node.positionInRoot.y >= bounds("lumina_keyboard_root").top)
        assertTrue(node.positionInRoot.x >= 0f)
    }
}
