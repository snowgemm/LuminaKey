package com.example

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.ui.LuminaKeyboard
import com.example.ui.theme.LuminaKeyTheme
import com.example.viewmodel.AiAssistUiState
import java.io.File
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Ảnh các bố cục: hàng cuối, chữ phóng to ở hàng trên cùng, thanh mỏng khi cắm bàn phím rời, cầm ngang. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LayoutShotTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var prefs by mutableStateOf(GboardFeaturePrefs())
    private var physical by mutableStateOf(false)
    private var keysShown by mutableStateOf(false)

    @Before
    fun warm() = warmPhotos(720, ids = listOf("a_luc"))

    private fun show() = rule.setContent {
        val settings = KeyboardSettings()
        LuminaKeyTheme(settings = settings, featurePrefs = prefs) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                LuminaKeyboard(
                    settings = settings, featurePrefs = prefs, isShifted = false, isCapsLock = false, isSymbolsLayer = false,
                    isToolbarPinned = false, isPhysicalKeyboardAttached = physical, showKeysWithPhysicalKeyboard = keysShown,
                    isSensitiveField = false, suggestions = listOf("trưa", "trường", "trước"), aiSuggestions = emptyList(), spellFix = null,
                    matchingShortcutExpansion = null, isFetchingAiSuggestions = false, aiAssistState = AiAssistUiState.Idle,
                    recentEmojis = emptyList(), onCharKey = {}, onPunctuationKey = {}, onBackspace = {},
                    onSpace = {}, onEnter = {}, onShift = {}, onToggleSymbols = {}, onToggleInputMethod = {},
                    onCycleLanguage = {}, onSetOneHanded = {}, onSuggestionClick = {}, onEmojiClick = {},
                    onRunAiAction = {}, onApplyAiResult = {}, onDismissAi = {}
                )
            }
        }
    }

    private fun save(name: String) {
        rule.waitForIdle()
        val file = File("build/shots/layout_$name.png").apply { parentFile?.mkdirs() }
        file.outputStream().use { screenshot(rule.activity).compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-notnight-xhdpi")
    fun bottomRowPopupAndSlimBar() {
        show()
        for (hide in listOf(false, true)) for (globe in listOf(false, true)) {
            prefs = GboardFeaturePrefs(hideCommaPeriod = hide, showGlobeKey = globe)
            save("hang_cuoi_${if (hide) "an_dau" else "co_dau"}_${if (globe) "co_cau" else "khong_cau"}")
        }
        prefs = GboardFeaturePrefs()
        physical = true
        save("ban_phim_roi_an_phim")
        keysShown = true
        save("ban_phim_roi_hien_phim")
        physical = false
        rule.waitForIdle()
        rule.onNodeWithText("q", useUnmergedTree = true).performTouchInput { down(center) }
        rule.waitUntil { rule.onAllNodes(hasTestTag("key_popup"), true).fetchSemanticsNodes().isNotEmpty() }
        save("chu_phong_to")
    }

    @Test
    @Config(qualifiers = "w780dp-h360dp-land-notnight-xhdpi")
    fun landscape() {
        show()
        save("cam_ngang")
    }
}
