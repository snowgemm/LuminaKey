package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class MainActivityTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun opensOnTheTabBarWithoutFirebase() {
        assertTrue(FirebaseApp.getApps(RuntimeEnvironment.getApplication()).isEmpty())
        rule.onNodeWithTag("nav_tab_settings").assertIsDisplayed()
        rule.onNodeWithTag("nav_tab_shortcuts").assertIsDisplayed()
    }
}
