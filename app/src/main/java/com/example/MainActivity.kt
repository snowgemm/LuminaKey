package com.example

import android.content.ComponentCallbacks2
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppUpdateDownloader
import com.example.data.KeyboardRepository
import com.example.data.LocalKeyboardMirror
import com.example.data.LuminaCrashGuard
import com.example.data.WallpaperBitmapCache
import com.example.data.configureAppCheck
import com.example.data.currentFirebaseUser
import com.example.data.firebaseAuthOrNull
import com.example.ui.FirstLaunchLegalConsentDialog
import com.example.ui.LuminaAppShell
import com.example.ui.theme.LuminaAppTheme
import com.example.viewmodel.LuminaViewModel
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LuminaCrashGuard.install(applicationContext)
        AppUpdateDownloader.cleanupOldApks(applicationContext)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase ops.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            LuminaKeyRoot(
                onSystemBars = { statusOnDark, navigationOnDark ->
                    enableEdgeToEdge(statusBarStyle = barStyle(statusOnDark), navigationBarStyle = barStyle(navigationOnDark))
                },
                onDeclineLegalAndExit = {
                    runCatching { finishAndRemoveTask() }
                    finishAffinity()
                }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        AppUpdateDownloader.tryAutoResumePendingInstall(this)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            AppUpdateDownloader.tryAutoResumePendingInstall(this)
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) WallpaperBitmapCache.trim()
    }

    private fun barStyle(onDark: Boolean) =
        if (onDark) SystemBarStyle.dark(AndroidColor.TRANSPARENT) else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
}

@Composable
private fun LuminaKeyRoot(
    onSystemBars: (statusOnDark: Boolean, navigationOnDark: Boolean) -> Unit,
    onDeclineLegalAndExit: () -> Unit
) {
    var currentUser by remember { mutableStateOf(currentFirebaseUser()) }
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val deviceMirror = remember(context) { LocalKeyboardMirror(context.applicationContext) }
    var legalAccepted by remember(deviceMirror) { mutableStateOf(deviceMirror.hasAcceptedLegalPolicy()) }

    if (!legalAccepted) {
        val initialSettings = remember(deviceMirror) { deviceMirror.loadSettings() }
        val initialPrefs = remember(deviceMirror) { deviceMirror.loadGboardFeaturePrefs() }
        LuminaAppTheme(initialSettings, initialPrefs, dark = systemDark) {
            FirstLaunchLegalConsentDialog(
                onAgree = {
                    deviceMirror.acceptLegalPolicy()
                    legalAccepted = true
                },
                onDeclineAndExit = onDeclineLegalAndExit
            )
        }
        return
    }

    DisposableEffect(Unit) {
        val auth = firebaseAuthOrNull()
        val listener = FirebaseAuth.AuthStateListener { currentUser = it.currentUser }
        auth?.addAuthStateListener(listener)
        onDispose { auth?.removeAuthStateListener(listener) }
    }

    // Đổi tài khoản thì dựng ViewModel mới; chưa đăng nhập thì chạy trên máy.
    val uid = currentUser?.uid ?: "local"
    key(uid) {
        val viewModel: LuminaViewModel = viewModel(
            key = uid,
            factory = viewModelFactory {
                initializer {
                    LuminaViewModel(repository = KeyboardRepository(context.applicationContext))
                }
            }
        )
        // Keep settings listener subscribed; key(uid) detaches it on sign-in/out.
        viewModel.settingsState.collectAsStateWithLifecycle()
        val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
        val prefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()

        LuminaAppTheme(settings, prefs, dark = systemDark) {
            LuminaAppShell(viewModel = viewModel, onSignedOut = {}, onSystemBars = onSystemBars)
        }
    }
}
