package com.example

import com.example.viewmodel.KeyboardPanelMode
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.data.KeyboardVisualStyle
import com.example.ui.KeyboardCoreState
import com.example.ui.KeyboardPanelState
import com.example.ui.KeyboardSuggestionState
import com.example.ui.KeyboardUiState
import com.example.ui.LuminaKeyboard
import com.example.ui.theme.LuminaKeyTheme
import com.example.ui.theme.LuminaThemes
import com.example.ai.AiAssistAction
import com.example.viewmodel.AiAssistUiState
import com.example.viewmodel.InlineTranslateState
import com.example.data.ClipboardItem
import java.io.File
import org.junit.Before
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

    @Before
    fun warm() = warmPhotos(720, ids = listOf("a_luc", "d_xanh", "b_hong", "c_den"))

    private fun shot(
        name: String,
        settings: KeyboardSettings = KeyboardSettings(),
        prefs: GboardFeaturePrefs = GboardFeaturePrefs(),
        fontScale: Float = 1f,
        capsLock: Boolean = false,
        panel: KeyboardPanelMode = KeyboardPanelMode.NONE
    ) {
        RuntimeEnvironment.setFontScale(fontScale)
        draw(settings, prefs, capsLock) { panel }
        save(name)
    }

    private fun draw(
        settings: KeyboardSettings = KeyboardSettings(),
        prefs: GboardFeaturePrefs = GboardFeaturePrefs(),
        capsLock: Boolean = false,
        panelProvider: () -> KeyboardPanelMode
    ) {
        rule.setContent { Keyboard(settings, prefs, capsLock, panelProvider()) }
    }

    @Composable
    private fun Keyboard(
        settings: KeyboardSettings,
        prefs: GboardFeaturePrefs = GboardFeaturePrefs(),
        capsLock: Boolean = false,
        panel: KeyboardPanelMode = KeyboardPanelMode.NONE
    ) {
        LuminaKeyTheme(settings = settings, featurePrefs = prefs) {
            LuminaKeyboard(
                state = KeyboardUiState(
                    core = KeyboardCoreState(
                        settings = settings,
                        featurePrefs = prefs,
                        isShifted = capsLock,
                        isCapsLock = capsLock,
                        isToolbarPinned = false,
                        panelMode = panel,
                        safeBottomInsetDp = 16.dp
                    ),
                    suggestion = KeyboardSuggestionState(
                        suggestions = listOf("trưa", "trường", "trước")
                    ),
                    panel = KeyboardPanelState(
                        aiAssistState = if (panel == KeyboardPanelMode.AI) rewritten else AiAssistUiState.Idle,
                        clipboardItems = clips,
                        inlineTranslateState = translated
                    )
                )
            )
        }
    }

    private val clips = listOf(
        ClipboardItem("1", "Bến xe Giáp Bát, cổng số 2, xe chạy lúc 6 giờ 15", System.currentTimeMillis()),
        ClipboardItem("2", "Số nhà 12, ngõ 45 đường Láng", System.currentTimeMillis(), isPinned = true)
    )
    private val translated = InlineTranslateState(inputText = "Mai mấy giờ mình đi", translatedText = "What time are we leaving tomorrow")
    private val rewritten = AiAssistUiState.Success(AiAssistAction.entries.first(), "Tới nơi khoảng giờ trưa nhé.")

    private fun save(name: String) {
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
    fun everyPhoto() {
        var id by mutableStateOf(LuminaThemes.default.id)
        rule.setContent { Keyboard(KeyboardSettings(selectedPresetId = id)) }
        LuminaThemes.all.forEach { row ->
            warmPhotos(720, ids = listOf(row.id))
            id = row.id
            save("keyboard_${row.id}")
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-notnight-xhdpi")
    fun keyboardCapsLock() = shot("keyboard_caps", KeyboardSettings(selectedPresetId = "d_xanh"), capsLock = true)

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

    @Test
    @Config(qualifiers = "w780dp-h360dp-land-xhdpi")
    fun panelsLandscape() {
        var panel by mutableStateOf(KeyboardPanelMode.NONE)
        draw(panelProvider = { panel })
        for (mode in listOf(KeyboardPanelMode.NONE, KeyboardPanelMode.TRANSLATE, KeyboardPanelMode.RESIZE)) {
            panel = mode
            save("land_${mode.name.lowercase()}")
        }
    }

    private val panels = listOf(
        KeyboardPanelMode.NONE, KeyboardPanelMode.TOOLS_GRID, KeyboardPanelMode.CLIPBOARD, KeyboardPanelMode.TRANSLATE,
        KeyboardPanelMode.AI, KeyboardPanelMode.TEXT_EDIT, KeyboardPanelMode.NUMPAD, KeyboardPanelMode.HANDWRITING,
        KeyboardPanelMode.OCR_CAMERA, KeyboardPanelMode.EMOJI, KeyboardPanelMode.QUICK_SHORTCUTS, KeyboardPanelMode.RESIZE
    )

    private fun allPanels(suffix: String, theme: String) {
        var panel by mutableStateOf(KeyboardPanelMode.NONE)
        draw(KeyboardSettings(selectedPresetId = theme), panelProvider = { panel })
        for (mode in panels) {
            panel = mode
            save("panel_${mode.name.lowercase()}$suffix")
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-notnight-xhdpi")
    fun panelsLight() = allPanels("", "b_hong")

    @Test
    @Config(qualifiers = "w360dp-h780dp-night-xhdpi")
    fun panelsDark() = allPanels("_dark", "c_den")
}
