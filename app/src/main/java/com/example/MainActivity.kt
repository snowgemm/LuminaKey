package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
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
import com.example.data.KeyboardRepository
import com.example.data.configureAppCheck
import com.example.data.currentFirebaseUser
import com.example.data.firebaseAuthOrNull
import com.example.ui.LuminaAppShell
import com.example.ui.theme.LuminaKeyTheme
import com.example.ui.theme.resolveEffectiveDark
import com.example.viewmodel.LuminaViewModel
import com.google.firebase.auth.FirebaseAuth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase ops.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            LuminaKeyRoot(
                onSystemBarThemeChanged = { dark ->
                    val style = if (dark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                }
            )
        }
    }
}

@Composable
private fun LuminaKeyRoot(
    onSystemBarThemeChanged: (Boolean) -> Unit
) {
    var currentUser by remember { mutableStateOf(currentFirebaseUser()) }
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current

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
        val activeSettings by viewModel.activeSettings.collectAsStateWithLifecycle()
        val activeFeaturePrefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
        val effectiveDark = resolveEffectiveDark(activeSettings, activeFeaturePrefs, systemDark)
        SideEffect { onSystemBarThemeChanged(effectiveDark) }

        LuminaKeyTheme(settings = activeSettings, featurePrefs = activeFeaturePrefs) {
            LuminaAppShell(viewModel = viewModel, onSignedOut = {})
        }
    }
}
