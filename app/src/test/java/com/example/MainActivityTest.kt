package com.example

import android.os.Looper
import java.time.Duration
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.junit.Assert.assertEquals
import com.example.data.LocalKeyboardMirror
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performScrollTo
import com.example.data.currentFirebaseUser
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MainActivityTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    /** Máy cá nhân build không có Firebase, GitHub build có: cả hai đều phải vào thẳng, không hỏi đăng nhập. */
    @Test
    fun opensOnTheTabBarSignedOut() {
        assertNull(currentFirebaseUser())
        rule.onNodeWithTag("nav_tab_settings").assertIsDisplayed()
        rule.onNodeWithTag("nav_tab_shortcuts").assertIsDisplayed()
    }

    /** Máy chưa bật bàn phím thì chỉ thấy hai bước, chưa thấy danh sách cài đặt. */
    @Test
    fun firstOpenShowsOnlyTheTwoSteps() {
        rule.onNodeWithTag("setup_enable").assertIsDisplayed()
        rule.onNodeWithTag("setup_select").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("settings_search").assertDoesNotExist()
    }

    /** Chạm chủ đề chỉ xem thử; bấm nút mới lưu và vẫn còn sau khi mở lại app. */
    @Test
    @Config(qualifiers = "w360dp-h780dp-xhdpi")
    fun chosenThemeIsSavedOnlyAfterTheButton() {
        rule.onNodeWithTag("nav_tab_studio").performClick()
        rule.onNodeWithText("Đang dùng").assertIsDisplayed()
        rule.onNodeWithContentDescription("Xanh").performScrollTo().performClick()
        rule.onNodeWithText("Dùng giao diện này").assertIsDisplayed()
        assertEquals("a_luc", LocalKeyboardMirror(rule.activity).loadSettings().selectedPresetId)
        rule.onNodeWithTag("appearance_apply").performClick()
        rule.onNodeWithText("Đang dùng").assertIsDisplayed()
        // Cài đặt được ghi xuống máy sau một nhịp ngắn.
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        rule.onNodeWithText("Đang dùng").assertIsDisplayed()
        assertEquals("d_xanh", LocalKeyboardMirror(rule.activity).loadSettings().selectedPresetId)
    }
}
