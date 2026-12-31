package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.data.LocalKeyboardMirror
import com.example.ui.KeyboardLook
import com.example.ui.LookHistory
import com.example.ui.SettingsIndex
import com.example.ui.options.OptionCatalog
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Màn hình Chỉnh phím và chữ: đổi, hoàn tác, lưu, gõ số, tìm tới đúng tùy chọn. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-notnight-mdpi")
class LookEditorTest {
    @get:Rule(order = 0)
    val prepare = object : TestWatcher() {
        override fun starting(description: Description) {
            val app = RuntimeEnvironment.getApplication()
            LocalKeyboardMirror(app).acceptLegalPolicy()
            app.getSharedPreferences("lumina_setup", Context.MODE_PRIVATE).edit().putBoolean("setup_done", true).commit()
        }
    }

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<MainActivity>()

    private fun saved(): GboardFeaturePrefs {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        rule.waitForIdle()
        return LocalKeyboardMirror(rule.activity).loadGboardFeaturePrefs()
    }

    private fun search(text: String) {
        rule.onNodeWithTag("nav_tab_settings").performClick()
        rule.onNodeWithTag("settings_search").performClick()
        rule.onNode(hasSetTextAction()).performTextReplacement(text)
        rule.waitForIdle()
    }

    private fun openEditor() {
        rule.onNodeWithTag("nav_tab_studio").performClick()
        rule.onNodeWithTag("appearance_more").performClick()
        rule.onNodeWithTag("appearance_edit").performClick()
        rule.waitForIdle()
    }

    @Test
    fun changesShowAtOnceUndoAndSaveOnlyOnTheButton() {
        openEditor()
        rule.onNodeWithTag("editor_tabs").assertIsDisplayed()
        rule.onNodeWithTag("appearance_preview").assertIsDisplayed()
        rule.onNodeWithText("Phím").performClick()
        rule.onNodeWithTag("key_shape_LEAF").performScrollTo().performClick()
        rule.onNodeWithTag("key_fill_OUTLINE").performScrollTo().performClick()
        assertEquals("", saved().look.keyOutline)
        rule.onNodeWithTag("editor_undo").performClick()
        rule.onNodeWithTag("appearance_apply").performClick()
        assertEquals("LEAF" to "", saved().look.run { keyOutline to keyFill })
        rule.onNodeWithTag("editor_redo").performClick()
        rule.onNodeWithTag("appearance_apply").performClick()
        assertEquals("OUTLINE", saved().look.keyFill)
        rule.onNodeWithTag("editor_menu").performClick()
        rule.onNodeWithTag("reset_options").performClick()
        rule.onNodeWithTag("appearance_apply").performClick()
        assertEquals(GboardFeaturePrefs().look, saved().look)
    }

    @Test
    fun aSliderValueCanBeTypedAndLongPressedBack() {
        search("nhan giu")
        rule.onNodeWithText("Độ trễ nhấn giữ").performClick()
        rule.onNodeWithTag("value_long_press", useUnmergedTree = true).performScrollTo().assertTextEquals("260 ms")
        rule.onNodeWithTag("value_long_press", useUnmergedTree = true).performClick()
        rule.onNodeWithTag("typed_value").performTextReplacement("9999")
        rule.onNodeWithTag("typed_value").performImeAction()
        assertEquals(600, saved().longPressDelayMs)
        rule.onNodeWithText("Độ trễ nhấn giữ").performTouchInput { longClick() }
        assertEquals(260, saved().longPressDelayMs)
    }

    @Test
    fun searchOpensTheRightTabOfTheEditor() {
        search("hieu ung khi cham")
        rule.onNodeWithText("Hiệu ứng khi chạm").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("editor_tabs").assertIsDisplayed()
        rule.onNodeWithText("Gợn").performScrollTo().performClick()
        rule.onNodeWithTag("appearance_apply").performClick()
        assertEquals("RIPPLE", saved().look.pressEffect)
    }

    @Test
    fun aLookIsSavedRenamedAndWornAgain() {
        openEditor()
        rule.onNodeWithTag("palette_random").performClick()
        rule.onNodeWithText("Từng phần").performClick()
        rule.onNodeWithTag("editor_menu").performClick()
        rule.onNodeWithTag("editor_save").performClick()
        rule.onNode(hasSetTextAction() and hasText("")).performTextReplacement("Xanh đi học")
        rule.onNodeWithText("Lưu").performClick()
        saved()
        val look = LocalKeyboardMirror(rule.activity).loadSavedLooks().single()
        assertEquals("Xanh đi học", look.name)
        assertEquals("CUSTOM", look.settings.themeMode)
        rule.onNodeWithContentDescription("Quay lại").performClick()
        rule.onNodeWithTag("appearance_more").performClick()
        rule.onNode(hasText("Của bạn") and hasClickAction()).performClick()
        rule.onNodeWithText("Nhân đôi").performScrollTo().performClick()
        saved()
        assertEquals(listOf("Xanh đi học", "Xanh đi học (bản sao)"), LocalKeyboardMirror(rule.activity).loadSavedLooks().map { it.name })
    }

    @Test
    fun historyKeepsThirtyStepsAndMergesOneDrag() {
        fun look(size: Int) = KeyboardLook(KeyboardSettings(), GboardFeaturePrefs(keyFontScale = 0.85f + size / 1000f))
        var history = LookHistory(look(0))
        repeat(50) { history = history.push("step$it", look(it + 1), it * 10L) }
        assertEquals(30, history.past.size)
        repeat(40) { history = history.undo() }
        assertEquals(look(20), history.now)
        repeat(40) { history = history.redo() }
        assertEquals(look(50), history.now)
        repeat(20) { history = history.push("drag", look(100 + it), 1000L + it * 16) }
        assertEquals(look(50), history.undo().now)
    }

    /** Gõ tên của bất kỳ tùy chọn nào, có dấu hay không dấu, đều ra đúng nó. */
    @Test
    fun everyOptionCanBeFound() {
        OptionCatalog.all.forEach { option ->
            listOf(option.title, SettingsIndex.plain(option.title)).forEach { query ->
                assertTrue("Không tìm thấy $query", SettingsIndex.find(query).any { it.option == option.id })
            }
        }
    }
}
