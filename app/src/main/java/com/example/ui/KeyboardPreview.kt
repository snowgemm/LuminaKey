package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.ui.theme.LuminaKeyTheme
import com.example.viewmodel.AiAssistUiState

/** Bàn phím thật dùng để xem thử: phím bấm được nhưng không gõ vào đâu cả. */
@Composable
internal fun KeyboardPreview(
    settings: KeyboardSettings,
    prefs: GboardFeaturePrefs,
    bottomInset: Dp,
    modifier: Modifier = Modifier
) {
    var shifted by remember { mutableStateOf(false) }
    var symbols by remember { mutableStateOf(false) }
    LuminaKeyTheme(settings, prefs) {
        LiquidGlassKeyboard(
            settings = settings,
            featurePrefs = prefs,
            isShifted = shifted,
            isCapsLock = false,
            isSymbolsLayer = symbols,
            isToolbarPinned = false,
            isSensitiveField = false,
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
            modifier = modifier.testTag("appearance_preview")
        )
    }
}
