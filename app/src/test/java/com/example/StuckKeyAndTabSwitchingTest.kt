package com.example

import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.engine.KeyBounceFilter
import com.example.ui.ExpressionDrawer
import com.example.ui.KeyPopupOverlayState
import com.example.ui.KeyRolloverController
import com.example.ui.dismissPopupIfOwner
import com.example.ui.isPointerEventCancelled
import com.example.ui.theme.LuminaKeyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Regression suite covering stuck-key prevention and tab/panel switching fixes:
 * - Pointer cancellation classification (ACTION_CANCEL / consumed / missing pointer)
 * - Multi-touch popup ownership guard
 * - KeyRolloverController cancelPending() without phantom commit
 * - KeyBounceFilter reset() across IME lifecycle transitions
 * - Companion app tab switching (draft preservation & floating bar state)
 * - ExpressionDrawer tab switching (quick-search chip bar visibility)
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class StuckKeyAndTabSwitchingTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun pointerCancellationDetectsCancelWithoutFalsePositivesOnNormalRelease() {
        // Normal tap lift: pointer present, not pressed, not consumed -> NOT cancelled
        assertFalse(
            isPointerEventCancelled(
                pointerMissing = false,
                pressed = false,
                isConsumed = false,
                selfConsumesMove = false
            )
        )
        // System ACTION_CANCEL: pointer disappears from event stream -> cancelled
        assertTrue(
            isPointerEventCancelled(
                pointerMissing = true,
                pressed = false,
                isConsumed = false,
                selfConsumesMove = false
            )
        )
        // Parent (e.g. glide or scroll) stole the pointer -> cancelled
        assertTrue(
            isPointerEventCancelled(
                pointerMissing = false,
                pressed = true,
                isConsumed = true,
                selfConsumesMove = false
            )
        )
        // Self-consuming drag gesture (like spacebar cursor drag) is not cancelled while still pressed
        assertFalse(
            isPointerEventCancelled(
                pointerMissing = false,
                pressed = true,
                isConsumed = true,
                selfConsumesMove = true
            )
        )
        // Even self-consuming drag is cancelled if pointer is missing
        assertTrue(
            isPointerEventCancelled(
                pointerMissing = true,
                pressed = false,
                isConsumed = true,
                selfConsumesMove = true
            )
        )
    }

    @Test
    fun multiTouchPopupDismissOnlyClearsMatchingOwner() {
        val finger2Popup = KeyPopupOverlayState(
            primaryLabel = "e",
            ownerId = "key_e"
        )
        // Finger 1 lifting on "key_a" must NOT wipe Finger 2's active popup on "key_e"
        val afterFinger1Lift = dismissPopupIfOwner(finger2Popup, ownerId = "key_a")
        assertNotNull(afterFinger1Lift)
        assertEquals("e", afterFinger1Lift?.primaryLabel)

        // Finger 2 lifting on "key_e" MUST clear its own popup cleanly
        val afterFinger2Lift = dismissPopupIfOwner(afterFinger1Lift, ownerId = "key_e")
        assertNull(afterFinger2Lift)
    }

    @Test
    fun keyRolloverCancelPendingPreventsPhantomCommit() {
        val rollover = KeyRolloverController()
        val committed = mutableListOf<String>()

        rollover.onKeyDown { committed.add("a") }
        // Cancel (e.g. glide started or IME window hidden) must NOT commit "a"
        rollover.cancelPending()
        assertTrue(committed.isEmpty())

        // Subsequent key down after cancel must also not flush the cancelled key
        rollover.onKeyDown { committed.add("b") }
        assertTrue(committed.isEmpty())

        // Normal rapid rollover from "b" to "c" commits "b"
        val (tokenC, _) = rollover.onKeyDown { committed.add("c") }
        assertEquals(listOf("b"), committed)

        rollover.clearPending(tokenC)
        assertEquals(listOf("b"), committed)
    }

    @Test
    fun keyBounceFilterResetAllowsImmediatePressAfterReset() {
        val filter = KeyBounceFilter()
        assertTrue(filter.accept("a", 1000L))
        // Within 40ms debounce window -> blocked
        assertFalse(filter.accept("a", 1020L))
        // Reset (e.g. IME hide/show or panel switch) -> immediately allowed again even at close timestamp
        filter.reset()
        assertTrue(filter.accept("a", 1025L))
    }

    @Test
    fun switchingAppTabsPreservesUnsavedAppearanceDraftAndKeepsTabBarConsistent() {
        rule.onNodeWithTag("onboarding_next_step_1").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("onboarding_next_step_2").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("onboarding_skip_to_app").performClick()
        rule.waitForIdle()

        rule.onNodeWithTag("nav_tab_studio").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Đang dùng").assertIsDisplayed()

        // Pick another look without applying yet (creates unsaved draft)
        rule.onNodeWithContentDescription("Xanh").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("Dùng giao diện này").assertIsDisplayed()

        // Switch away to Shortcuts tab and back to Appearance tab
        rule.onNodeWithTag("nav_tab_shortcuts").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("nav_tab_studio").performClick()
        rule.waitForIdle()

        // Unsaved draft and floating tab bar must both remain intact
        rule.onNodeWithText("Dùng giao diện này").assertIsDisplayed()
        rule.onNodeWithTag("nav_tab_settings").assertIsDisplayed()

        // Open LookEditor detail page -> bottom tab bar must hide cleanly
        rule.onNodeWithTag("appearance_more").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("appearance_edit").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("nav_tab_settings").assertDoesNotExist()
    }

    @Test
    fun expressionDrawerQuickSearchHidesCleanlyOnKaomojiAndSymbolsTabs() {
        rule.activity.setContent {
            LuminaKeyTheme {
                ExpressionDrawer(
                    recentEmojis = listOf("😀", "🔥", "❤️"),
                    customStickers = emptyList(),
                    customGifs = emptyList(),
                    litePerformanceMode = true,
                    onEmojiSelected = {},
                    onSendMedia = null,
                    onBackspace = {},
                    onClose = {}
                )
            }
        }
        rule.waitForIdle()

        // Open quick-search filter chips on Emoji tab
        rule.onNodeWithTag("expr_search_toggle").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("expr_quick_search_chips").assertIsDisplayed()

        // Switch to Kaomoji -> quick-search chips and toggle must both hide (never trapped open)
        rule.onNodeWithTag("expr_tab_kaomoji").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("expr_quick_search_chips").assertDoesNotExist()
        rule.onNodeWithTag("expr_search_toggle").assertDoesNotExist()

        // Switch to Symbols -> still cleanly hidden
        rule.onNodeWithTag("expr_tab_symbols").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("expr_quick_search_chips").assertDoesNotExist()

        // Switch back to Emoji -> quick-search chips and toggle are restored cleanly
        rule.onNodeWithTag("expr_tab_emoji").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("expr_search_toggle").assertIsDisplayed()
        rule.onNodeWithTag("expr_quick_search_chips").assertIsDisplayed()
    }
}
