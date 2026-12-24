package com.example

import android.content.Context
import android.graphics.Bitmap
import android.view.inputmethod.InputMethodInfo
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performScrollTo
import java.io.File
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

/** Chụp ảnh để tự nhìn: ./gradlew :app:testDebugUnitTest -Pshots --tests com.example.ShotTest */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h780dp-notnight-xhdpi")
class ShotTest {
    /** Chạy trước khi mở app: test "setup…" chụp lần mở đầu, còn lại chụp như máy đã bật bàn phím xong. */
    @get:Rule(order = 0)
    val prepare = object : TestWatcher() {
        override fun starting(description: Description) {
            val app = RuntimeEnvironment.getApplication()
            app.getSharedPreferences("lumina_setup", Context.MODE_PRIVATE)
                .edit().putBoolean("setup_done", !description.methodName.startsWith("setup")).commit()
            if (description.methodName.endsWith("Enabled")) {
                val imm = app.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                shadowOf(imm).setEnabledInputMethodInfoList(listOf(InputMethodInfo(app.packageName, "x", "LuminaKey", null)))
            }
            if (description.methodName.contains("BigFont")) RuntimeEnvironment.setFontScale(1.3f)
        }
    }

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<MainActivity>()

    private fun save(name: String) {
        rule.waitForIdle()
        val file = File("build/shots/$name.png").apply { parentFile?.mkdirs() }
        file.outputStream().use {
            screenshot(rule.activity).compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun shootAppTabs(suffix: String) {
        save("home$suffix")
        rule.onNodeWithText("Kiểu gõ").performClick()
        save("typing$suffix")
        rule.onNodeWithTag("typing_more").performClick()
        save("typing_more$suffix")
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.onNodeWithTag("nav_tab_shortcuts").performClick()
        save("shortcuts$suffix")
        rule.onNodeWithTag("nav_tab_studio").performClick()
        save("look$suffix")
        rule.onNodeWithText("Men lam").performClick()
        save("look_men_lam$suffix")
        rule.onNodeWithTag("appearance_edit").performClick()
        save("look_edit$suffix")
    }

    @Test
    fun appLight() = shootAppTabs("")

    @Test
    @Config(qualifiers = "w360dp-h780dp-night-xhdpi")
    fun appDark() = shootAppTabs("_dark")

    @Test
    fun appBigFont() = shootAppTabs("_big")

    @Test
    fun setupFirst() = save("setup")

    @Test
    fun setupEnabled() = save("setup_enabled")

    @Test
    fun groupsStillOpen() {
        val titles = listOf(
            "Phím và bố cục", "Gợi ý và sửa lỗi", "Bảng nhớ tạm", "Dịch và trợ lý viết",
            "Riêng tư và dữ liệu", "Phiên bản ${BuildConfig.VERSION_NAME}"
        )
        titles.forEachIndexed { index, title ->
            rule.onNodeWithText(title).performScrollTo().performClick()
            save("group_$index")
            if (rule.onAllNodesWithTag("group_more").fetchSemanticsNodes().isNotEmpty()) {
                rule.onNodeWithTag("group_more").performScrollTo().performClick()
                save("group_${index}_more")
            }
            rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        }
        rule.onNodeWithTag("nav_tab_studio").performClick()
        rule.onNodeWithText("Cộng đồng").performClick()
        rule.onNodeWithText("Anh đào").performClick()
        save("look_community")
        rule.onNodeWithText("Của bạn").performClick()
        save("look_own")
    }
}
