package com.example

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.ui.LiquidGlassKeyboard
import com.example.ui.theme.LuminaKeyTheme
import com.example.viewmodel.AiAssistUiState
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class KeyboardShotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun shot(name: String) {
        val settings = KeyboardSettings()
        val prefs = GboardFeaturePrefs()
        rule.setContent {
            LuminaKeyTheme(settings = settings, featurePrefs = prefs) {
                LiquidGlassKeyboard(
                    settings = settings, isShifted = false, isCapsLock = false, isSymbolsLayer = false,
                    isSensitiveField = false, suggestions = listOf("Việt", "Việc", "Viết"),
                    aiSuggestions = emptyList(), spellFix = null, matchingShortcutExpansion = null,
                    isFetchingAiSuggestions = false, aiAssistState = AiAssistUiState.Idle,
                    recentEmojis = emptyList(), onCharKey = {}, onPunctuationKey = {}, onBackspace = {},
                    onSpace = {}, onEnter = {}, onShift = {}, onToggleSymbols = {}, onToggleInputMethod = {},
                    onCycleLanguage = {}, onSetOneHanded = {}, onSuggestionClick = {}, onEmojiClick = {},
                    onRunAiAction = {}, onApplyAiResult = {}, onDismissAi = {}
                )
            }
        }
        rule.waitForIdle()
        val file = File("build/shots/$name.png").apply { parentFile?.mkdirs() }
        file.outputStream().use {
            screenshot(rule.activity).compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-notnight-xhdpi")
    fun keyboardLight() = shot("keyboard_light")

    @Test
    @Config(qualifiers = "w360dp-h780dp-night-xhdpi")
    fun keyboardDark() = shot("keyboard_dark")

    @Test
    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    fun keyboardLandscape() = shot("keyboard_landscape")
}
