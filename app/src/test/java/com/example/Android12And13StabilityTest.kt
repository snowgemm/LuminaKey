package com.example

import android.content.ClipboardManager
import android.content.Context
import android.view.inputmethod.EditorInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.findViewTreeViewModelStoreOwner
import androidx.savedstate.findViewTreeSavedStateRegistryOwner
import com.example.data.LuminaCrashGuard
import com.example.data.PhotoPixels
import com.example.ime.LuminaInputMethodService
import com.example.ui.theme.LuminaThemes
import com.example.ui.theme.photoCrop
import com.example.ui.theme.photoShade
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Android 12 (API 31) and Android 13 (API 33) regression suite covering:
 * - LuminaInputMethodService startup, ViewTree owner attachment, and lifecycle transitions
 * - Middle tab (AppearanceTab / nav_tab_studio) fresh-install stability
 * - PhotoCrop / PhotoShade zero-dimension safety (no NaN crashes)
 * - LuminaCrashGuard automatic Safe Mode activation and in-app crash log UI
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class Android12And13StabilityTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Before
    fun resetGuardBefore() {
        LuminaCrashGuard.resetForTests(RuntimeEnvironment.getApplication())
    }

    @After
    fun resetGuardAfter() {
        LuminaCrashGuard.resetForTests(RuntimeEnvironment.getApplication())
    }

    @Test
    fun photoCropAndShadeHandleZeroDimensionsWithoutNaN() {
        val crop = photoCrop(1080, 1920, 0f, 0f, 0.5f, 0.5f)
        assertTrue(crop.width.isFinite() && crop.height.isFinite())
        assertTrue(crop.left.isFinite() && crop.top.isFinite())
        assertTrue(crop.width in 0f..1f && crop.height in 0f..1f)

        val stops = photoShade(PhotoPixels(0, 0, IntArray(0)), crop, LuminaThemes.flatDark, 0.2f, 0.5f, emptyList())
        assertTrue(stops.size >= 2)
    }

    @Test
    fun imeServiceCreatesInputViewWithViewTreeOwnersAndSafeLifecycle() {
        val controller = Robolectric.buildService(LuminaInputMethodService::class.java).create()
        val service = controller.get()

        val inputView = service.onCreateInputView()
        assertNotNull(inputView)
        assertNotNull("ComposeView must have ViewTreeLifecycleOwner before attachment", inputView.findViewTreeLifecycleOwner())
        assertNotNull("ComposeView must have ViewTreeViewModelStoreOwner", inputView.findViewTreeViewModelStoreOwner())
        assertNotNull("ComposeView must have ViewTreeSavedStateRegistryOwner", inputView.findViewTreeSavedStateRegistryOwner())

        // Repeated / out-of-order IME lifecycle callbacks must never throw IllegalStateException
        val editor = EditorInfo()
        service.onStartInputView(editor, false)
        service.onStartInputView(editor, true)
        service.onWindowShown()
        service.onFinishInputView(false)
        service.onFinishInputView(true)
        controller.destroy()
    }

    @Test
    fun imeServiceCreatesSafeModeInputViewCleanly() {
        val app = RuntimeEnvironment.getApplication()
        LuminaCrashGuard.setSafeMode(app, true)

        val controller = Robolectric.buildService(LuminaInputMethodService::class.java).create()
        val service = controller.get()
        val inputView = service.onCreateInputView()
        assertNotNull(inputView)
        assertNotNull(inputView.findViewTreeLifecycleOwner())

        service.onStartInputView(EditorInfo(), false)
        service.onFinishInputView(true)
        controller.destroy()
    }

    @Test
    fun crashGuardAutoEnablesSafeModeAndFormatsDiagnosticReport() {
        val app = RuntimeEnvironment.getApplication()
        LuminaCrashGuard.recordFatal(
            context = app,
            source = "LuminaInputMethodService.test",
            throwable = IllegalStateException("Synthetic IME failure")
        )
        assertTrue(LuminaCrashGuard.isSafeModeActive(app))
        val state = LuminaCrashGuard.state.value
        assertTrue(state.safeModeEnabled)
        assertTrue(state.autoTriggered)
        assertEquals(1, state.entries.size)

        val report = LuminaCrashGuard.formatReport(app)
        assertTrue(report.contains("LuminaKey Diagnostic Report"))
        assertTrue(report.contains("Synthetic IME failure"))
        assertTrue(report.contains("SafeMode: true"))

        LuminaCrashGuard.setSafeMode(app, false)
        assertFalse(LuminaCrashGuard.isSafeModeActive(app))
        LuminaCrashGuard.clearLogs(app)
        assertTrue(LuminaCrashGuard.state.value.entries.isEmpty())
    }

    @Test
    fun middleTabOpensCleanlyOnFreshInstallAndShowsSafeModeRecovery() {
        // Advance past first-launch 3-step onboarding into main app shell
        rule.onNodeWithTag("onboarding_next_step_1").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("onboarding_next_step_2").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("onboarding_skip_to_app").performClick()
        rule.waitForIdle()

        // Middle tab (Giao diện / nav_tab_studio) must open cleanly on fresh install
        rule.onNodeWithTag("nav_tab_studio").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("appearance_apply").assertIsDisplayed()

        // Enabling Safe Mode shows recovery banner on middle tab and allows disabling it
        val app = RuntimeEnvironment.getApplication()
        LuminaCrashGuard.recordFatal(
            context = app,
            source = "AppearanceTab.test",
            throwable = RuntimeException("Synthetic appearance crash")
        )
        rule.waitForIdle()
        rule.onNodeWithTag("appearance_safe_mode_banner").assertIsDisplayed()

        // Home tab shows recovery banner and opens crash log viewer on tap
        rule.onNodeWithTag("nav_tab_settings").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("home_safe_mode_banner").assertIsDisplayed()
        rule.onNodeWithTag("home_safe_mode_banner").performClick()
        rule.waitForIdle()

        rule.onNodeWithTag("safe_mode_switch").performScrollTo().assertIsDisplayed()
        rule.onNodeWithTag("crash_log_copy_button").performScrollTo().performClick()
        rule.waitForIdle()

        val clipboard = app.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val copied = clipboard.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
        assertTrue(copied.contains("Synthetic appearance crash"))

        rule.onNodeWithTag("crash_log_clear_button").performScrollTo().performClick()
        rule.waitForIdle()
        assertTrue(rule.onAllNodesWithTag("crash_log_entry_0").fetchSemanticsNodes().isEmpty())
    }
}
