package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.data.KeyboardVisualStyle
import com.example.ui.LiquidGlassKeyboard
import com.example.ui.theme.LuminaKeyTheme
import com.example.viewmodel.AiAssistUiState
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class KeyboardShotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun shot(
        name: String,
        settings: KeyboardSettings = KeyboardSettings(),
        prefs: GboardFeaturePrefs = GboardFeaturePrefs(),
        fontScale: Float = 1f,
        capsLock: Boolean = false
    ) {
        RuntimeEnvironment.setFontScale(fontScale)
        rule.setContent {
            LuminaKeyTheme(settings = settings, featurePrefs = prefs) {
                LiquidGlassKeyboard(
                    settings = settings, featurePrefs = prefs, isShifted = capsLock, isCapsLock = capsLock, isSymbolsLayer = false,
                    isToolbarPinned = false,
                    isSensitiveField = false, suggestions = listOf("trưa", "trường", "trước"),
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

    /** Ảnh giả nhiều mảng sáng tối, có vùng trắng để thử lớp phủ. */
    private fun fakePhoto(): String {
        val bitmap = Bitmap.createBitmap(720, 540, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(0xFF4A7A9C.toInt())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        listOf(0xFFFFFFFF, 0xFFF3C66B, 0xFF2E5B3A, 0xFFB5533C).forEachIndexed { i, color ->
            paint.color = color.toInt()
            canvas.drawCircle(110f + i * 170f, 150f + (i % 2) * 220f, 130f, paint)
        }
        val file = File.createTempFile("photo", ".png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file.absolutePath
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-notnight-xhdpi")
    fun keyboardLight() = shot("keyboard_light")

    @Test
    @Config(qualifiers = "w360dp-h780dp-night-xhdpi")
    fun keyboardDark() = shot("keyboard_dark")

    @Test
    @Config(qualifiers = "w360dp-h780dp-notnight-xhdpi")
    fun keyboardMenLam() = shot("keyboard_men_lam", KeyboardSettings(selectedPresetId = "men_lam"), capsLock = true)

    @Test
    @Config(qualifiers = "w360dp-h780dp-notnight-xhdpi")
    fun keyboardPhoto() = shot(
        "keyboard_photo",
        prefs = GboardFeaturePrefs(visualStyle = KeyboardVisualStyle.CUSTOM_WALLPAPER.name, wallpaperImagePath = fakePhoto())
    )

    @Test
    @Config(qualifiers = "w360dp-h780dp-notnight-xhdpi")
    fun keyboardBigFont() = shot("keyboard_big", fontScale = 1.3f)

    @Test
    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    fun keyboardLandscape() = shot("keyboard_landscape")
}
