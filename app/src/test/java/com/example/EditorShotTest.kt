package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.data.LocalKeyboardMirror
import com.example.data.LookPrefs
import com.example.data.Palettes
import com.example.data.SavedLook
import com.example.ui.KeyboardLook
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** SHOTS_DIR đổi nơi ghi ảnh. Ảnh màn hình chỉnh, trang giao diện đã lưu và hai nhóm cài đặt: ./gradlew :app:testDebugUnitTest -Pshots --tests '*EditorShotTest' */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-notnight-xhdpi")
class EditorShotTest {
    @get:Rule(order = 0)
    val prepare = object : TestWatcher() {
        override fun starting(description: Description) {
            val app = RuntimeEnvironment.getApplication()
            app.getSharedPreferences("lumina_setup", Context.MODE_PRIVATE).edit().putBoolean("setup_done", true).commit()
            if (description.methodName.contains("big", ignoreCase = true)) RuntimeEnvironment.setFontScale(1.3f)
            val plain = KeyboardLook(KeyboardSettings(), GboardFeaturePrefs())
            val palettes = Palettes.load(app)
            LocalKeyboardMirror(app).saveLooks(
                listOf(
                    SavedLook.of("Đi học", plain.withPalette(palettes[31]).s, plain.withPalette(palettes[31]).p),
                    SavedLook.of("Buổi tối", plain.withPalette(palettes[95]).s, plain.withPalette(palettes[95]).p),
                    SavedLook.of("Lá xanh", plain.s, plain.p.copy(look = LookPrefs(keyOutline = "LEAF", keyFill = "OUTLINE")))
                )
            )
            warmPhotos(160, 540)
            warmPhotos(720, ids = listOf("a_luc"))
        }
    }

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<MainActivity>()

    private fun save(name: String) {
        // Font và bảng màu đọc ở luồng khác.
        repeat(6) { rule.waitForIdle(); Thread.sleep(60) }
        val file = File(System.getenv("SHOTS_DIR") ?: "build/shots", "$name.png").apply { parentFile?.mkdirs() }
        file.outputStream().use { screenshot(rule.activity).compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun shoot(tag: String) {
        rule.onNodeWithTag("nav_tab_studio").performClick()
        rule.onNodeWithTag("appearance_more").performClick()
        rule.onNodeWithTag("appearance_edit").performClick()
        listOf("Nền", "Màu", "Phím", "Chữ", "Chạm").forEachIndexed { i, tab ->
            rule.onNodeWithText(tab).performClick()
            if (tab == "Phím") {
                rule.onNodeWithTag("key_shape_LEAF").performScrollTo().performClick()
                rule.onNodeWithTag("key_gap_L").performScrollTo().performClick()
            }
            save("editor_${tag}_$i")
        }
        rule.onNodeWithText("Màu").performClick()
        rule.onNodeWithText("Từng phần").performClick()
        rule.onNodeWithText("Nền phím chữ").performScrollTo().performClick()
        save("editor_${tag}_5")
        rule.onNodeWithContentDescription("Quay lại").performClick()
        rule.onNodeWithTag("appearance_more").performClick()
        rule.onNode(hasText("Của bạn") and hasClickAction()).performClick()
        rule.onNodeWithText("Đi học").performClick()
        save("editor_${tag}_6")
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        rule.onNodeWithTag("nav_tab_settings").performClick()
        listOf("Phím và bố cục", "Gợi ý và sửa lỗi").forEachIndexed { i, group ->
            rule.onNodeWithText(group).performScrollTo().performClick()
            rule.onNodeWithTag("group_more").performScrollTo().performClick()
            save("editor_${tag}_${7 + i}")
            rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
            rule.waitForIdle()
        }
    }

    @Test
    fun light() = shoot("light")

    @Test
    @Config(qualifiers = "w360dp-h780dp-night-xhdpi")
    fun dark() = shoot("dark")

    @Test
    fun big() = shoot("big")
}
