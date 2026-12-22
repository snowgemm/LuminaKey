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
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardRepository
import com.example.data.KeyboardSettings
import com.example.data.configureAppCheck
import com.example.ui.AuthScreen
import com.example.ui.LuminaAppShell
import com.example.ui.theme.LuminaKeyTheme
import com.example.ui.theme.resolveEffectiveDark
import com.example.viewmodel.LuminaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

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
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    val systemDark = isSystemInDarkTheme()

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        val defaultSettings = remember { KeyboardSettings() }
        val defaultPrefs = remember { GboardFeaturePrefs() }
        val effectiveDark = resolveEffectiveDark(defaultSettings, defaultPrefs, systemDark)
        SideEffect { onSystemBarThemeChanged(effectiveDark) }
        LuminaKeyTheme(settings = defaultSettings, featurePrefs = defaultPrefs) {
            AuthScreen(
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                }
            )
        }
    } else {
        val uid = user.uid
        val context = LocalContext.current
        key(uid) {
            val viewModel: LuminaViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        LuminaViewModel(repository = KeyboardRepository(context.applicationContext))
                    }
                }
            )
            // Keep settings listener subscribed while signed in; key(uid) detaches it on sign-out.
            viewModel.settingsState.collectAsStateWithLifecycle()
            val activeSettings by viewModel.activeSettings.collectAsStateWithLifecycle()
            val activeFeaturePrefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
            val effectiveDark = resolveEffectiveDark(activeSettings, activeFeaturePrefs, systemDark)
            SideEffect { onSystemBarThemeChanged(effectiveDark) }

            LuminaKeyTheme(settings = activeSettings, featurePrefs = activeFeaturePrefs) {
                LuminaAppShell(
                    viewModel = viewModel,
                    onSignedOut = {
                        currentUser = null
                    }
                )
            }
        }
    }
}
