package com.example.ui

import com.example.ime.KeyFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardImeAction
import com.example.data.KeyboardSettings
import com.example.ui.theme.LuminaKeyTheme
import com.example.viewmodel.AiAssistUiState

/** Bàn phím thật dùng để xem thử: phím bấm được nhưng không gõ vào đâu cả. */
@Composable
internal fun KeyboardPreview(
    settings: KeyboardSettings,
    prefs: GboardFeaturePrefs,
    bottomInset: Dp,
    modifier: Modifier = Modifier,
    space: DpSize? = null,
    /** Bấm phím thì rung và kêu đúng như đang chọn. Chỉ bật ở màn hình chỉnh. */
    live: Boolean = false,
    bed: (@Composable (Modifier) -> Unit)? = null
) {
    var shifted by remember { mutableStateOf(false) }
    var symbols by remember { mutableStateOf(false) }
    val context = LocalContext.current.applicationContext
    val feedback = remember(live) { if (live) KeyFeedback(context) else null }
    DisposableEffect(feedback) {
        feedback?.start()
        onDispose { feedback?.stop() }
    }
    LuminaKeyTheme(settings, prefs) {
        LuminaKeyboard(
            state = KeyboardUiState(
                core = KeyboardCoreState(
                    settings = settings,
                    featurePrefs = prefs,
                    isShifted = shifted,
                    isSymbolsLayer = symbols,
                    isToolbarPinned = false,
                    imeAction = KeyboardImeAction.SEND,
                    safeBottomInsetDp = bottomInset
                ),
                suggestion = KeyboardSuggestionState(
                    suggestions = listOf("trưa", "trường", "trước")
                )
            ),
            callbacks = KeyboardCallbacks(
                typing = KeyboardTypingCallbacks(
                    onCharKey = { shifted = false },
                    onShift = { shifted = !shifted },
                    onToggleSymbols = { symbols = !symbols },
                    onPlayKeySound = { feedback?.playSound(prefs) },
                    onTriggerHaptic = feedback?.let { f ->
                        { light, kind -> f.vibrate(settings.hapticFeedback, prefs, light, kind) }
                    }
                )
            ),
            availableSpace = space,
            bed = bed,
            modifier = modifier.testTag("appearance_preview")
        )
    }
}
