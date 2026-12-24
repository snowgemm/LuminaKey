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
            settings = settings,
            featurePrefs = prefs,
            isShifted = shifted,
            isCapsLock = false,
            isSymbolsLayer = symbols,
            isToolbarPinned = false,
            isSensitiveField = false,
            imeAction = KeyboardImeAction.SEND,
            suggestions = listOf("trưa", "trường", "trước"),
            aiSuggestions = emptyList(),
            spellFix = null,
            matchingShortcutExpansion = null,
            isFetchingAiSuggestions = false,
            aiAssistState = AiAssistUiState.Idle,
            recentEmojis = emptyList(),
            safeBottomInsetDp = bottomInset,
            onCharKey = { shifted = false },
            onPunctuationKey = {},
            onBackspace = {},
            onSpace = {},
            onEnter = {},
            onShift = { shifted = !shifted },
            onToggleSymbols = { symbols = !symbols },
            onToggleInputMethod = {},
            onCycleLanguage = {},
            onSetOneHanded = {},
            onSuggestionClick = {},
            onEmojiClick = {},
            onRunAiAction = {},
            onApplyAiResult = {},
            onDismissAi = {},
            onPlayKeySound = { feedback?.playSound(prefs) },
            onTriggerHaptic = feedback?.let { f -> { light, kind -> f.vibrate(settings.hapticFeedback, prefs, light, kind) } },
            availableSpace = space,
            bed = bed,
            modifier = modifier.testTag("appearance_preview")
        )
    }
}
