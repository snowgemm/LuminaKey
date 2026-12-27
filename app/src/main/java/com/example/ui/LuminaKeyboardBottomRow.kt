package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardReturn
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SentimentSatisfiedAlt
import androidx.compose.material.icons.outlined.StayCurrentPortrait
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.BottomKey
import com.example.data.InputMethodMode
import com.example.data.KeyKind
import com.example.data.KeyboardFieldType
import com.example.data.KeyboardImeAction
import com.example.data.OneHandedMode
import com.example.data.SymbolsStart
import com.example.engine.KeyboardLanguage
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.keySp
import com.example.viewmodel.KeyboardPanelMode
import com.example.voice.VoiceInputState

@Composable
internal fun LuminaKeyboardBottomRow(
    state: KeyboardUiState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    slotHeight: Dp
) {
    val core = state.core
    val bottomRow = remember(core.featurePrefs, core.fieldType, core.isSymbolsLayer) {
        bottomRowFor(
            core.featurePrefs,
            needsPunctuation = core.isSymbolsLayer ||
                core.fieldType == KeyboardFieldType.EMAIL ||
                core.fieldType == KeyboardFieldType.URI
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(0.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        bottomRow.forEach { bottomKey ->
            when (bottomKey) {
                BottomKey.SYMBOLS -> SymbolsBottomKey(state, callbacks, layout, runtime, slotHeight)
                BottomKey.EMOJI -> EmojiOrNumpadBottomKey(state, callbacks, layout, runtime, slotHeight)
                BottomKey.GLOBE -> GlobeBottomKey(callbacks, layout, runtime, slotHeight)
                BottomKey.COMMA -> CommaBottomKey(state, callbacks, layout, runtime, slotHeight)
                BottomKey.SPACE -> SpaceBottomKey(state, callbacks, layout, runtime, slotHeight, spaceBarWeight(bottomRow))
                BottomKey.PERIOD -> PeriodBottomKey(state, callbacks, layout, runtime, slotHeight)
                BottomKey.ENTER -> EnterBottomKey(state, callbacks, layout, runtime, slotHeight)
                else -> ExtraBottomKey(
                    key = bottomKey,
                    slotHeight = slotHeight,
                    corner = layout.corners.function,
                    horizPad = layout.keyHorizPad,
                    vertPad = layout.keyVertPad,
                    listening = state.panel.voiceState is VoiceInputState.Listening,
                    rolloverController = runtime.rolloverController,
                    onPressFeedback = { runtime.fireKeyFeedback(false, KeyKind.LETTER) },
                    onClick = {
                        when (bottomKey) {
                            BottomKey.MIC -> callbacks.panel.onVoiceToggle()
                            BottomKey.CLIPBOARD -> callbacks.panel.onSelectPanel(KeyboardPanelMode.CLIPBOARD)
                            BottomKey.LEFT -> callbacks.typing.onCursorMove(-1)
                            else -> callbacks.typing.onCursorMove(1)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RowScope.SymbolsBottomKey(
    state: KeyboardUiState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    slotHeight: Dp
) {
    val core = state.core
    val typing = callbacks.typing
    val tokens = LocalLumina.current
    val exitSymbols = {
        typing.onExitSymbols?.invoke() ?: if (core.isSymbolsLayer) typing.onToggleSymbols() else Unit
    }
    var symbolsChordActivated by remember { mutableStateOf(false) }

    FastActionKey(
        slotHeight = slotHeight,
        corner = layout.corners.function,
        horizPad = layout.keyHorizPad,
        vertPad = layout.keyVertPad,
        background = tokens.fnKey,
        rolloverController = runtime.rolloverController,
        chordingEnabled = core.featurePrefs.chordingEnabled && !core.isSymbolsLayer && layout.symbolsStart != SymbolsStart.NUMPAD,
        onChordStart = {
            if (!core.isSymbolsLayer) {
                symbolsChordActivated = true
                typing.onToggleSymbols()
            } else {
                symbolsChordActivated = false
            }
        },
        onChordReleaseAtRoot = { rootPt ->
            val target = runtime.keyBoundsMap.keyAt(rootPt)
            if (target != null && core.isSymbolsLayer) {
                symbolsChordActivated = false
                runtime.fireKeyFeedback(false, KeyKind.LETTER)
                typing.onPunctuationKey(target.toString())
                exitSymbols()
                true
            } else {
                false
            }
        },
        onChordCancel = {
            if (symbolsChordActivated) exitSymbols()
            symbolsChordActivated = false
        },
        onPressFeedback = { runtime.fireKeyFeedback(false, KeyKind.LETTER) },
        onClick = { typing.onToggleSymbols() },
        modifier = Modifier
            .weight(EDGE_KEY_WEIGHT)
            .testTag("key_symbols_toggle")
    ) {
        Text(
            text = if (core.isSymbolsLayer) "ABC" else "123",
            fontFamily = layout.keyFontFamily,
            fontSize = keySp(15f),
            fontWeight = FontWeight.Medium,
            color = tokens.fnInk
        )
    }
}

@Composable
private fun RowScope.EmojiOrNumpadBottomKey(
    state: KeyboardUiState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    slotHeight: Dp
) {
    val isSymbolsLayer = state.core.isSymbolsLayer
    val tokens = LocalLumina.current
    FastActionKey(
        slotHeight = slotHeight,
        corner = layout.corners.function,
        horizPad = layout.keyHorizPad,
        vertPad = layout.keyVertPad,
        background = tokens.fnKey,
        rolloverController = runtime.rolloverController,
        onPressFeedback = { runtime.fireKeyFeedback(false, KeyKind.LETTER) },
        onClick = {
            callbacks.panel.onSelectPanel(
                if (isSymbolsLayer) KeyboardPanelMode.NUMPAD else KeyboardPanelMode.EMOJI
            )
        },
        modifier = Modifier
            .weight(1f)
            .testTag("key_emoji_or_numpad")
    ) {
        Icon(
            imageVector = if (isSymbolsLayer) Icons.Outlined.Dialpad else Icons.Outlined.SentimentSatisfiedAlt,
            contentDescription = if (isSymbolsLayer) "Bàn phím số" else "Biểu tượng cảm xúc",
            tint = tokens.fnInk,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun RowScope.GlobeBottomKey(
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    slotHeight: Dp
) {
    val tokens = LocalLumina.current
    FastActionKey(
        slotHeight = slotHeight,
        corner = layout.corners.function,
        horizPad = layout.keyHorizPad,
        vertPad = layout.keyVertPad,
        background = tokens.fnKey,
        rolloverController = runtime.rolloverController,
        onPressFeedback = { runtime.fireKeyFeedback(false, KeyKind.LETTER) },
        onClick = { callbacks.typing.onCycleLanguage() },
        onLongClick = { callbacks.typing.onSwitchInputMethodPicker() },
        modifier = Modifier
            .weight(1f)
            .testTag("key_globe_language")
    ) {
        Icon(
            imageVector = Icons.Outlined.Language,
            contentDescription = "Đổi ngôn ngữ hoặc bàn phím",
            tint = tokens.fnInk,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun RowScope.CommaBottomKey(
    state: KeyboardUiState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    slotHeight: Dp
) {
    val core = state.core
    val leftPunct = when {
        core.isSymbolsLayer -> ","
        core.fieldType == KeyboardFieldType.EMAIL -> "@"
        core.fieldType == KeyboardFieldType.URI -> "/"
        else -> ","
    }
    KeyButton(
        label = leftPunct,
        secondaryHint = null,
        slotHeight = slotHeight,
        corner = layout.corners.function,
        horizPad = layout.keyHorizPad,
        vertPad = layout.keyVertPad,
        fontFamily = layout.keyFontFamily,
        fontWeight = layout.keyFontWeight,
        fontScale = layout.keyFontScale,
        isActionTint = true,
        rolloverController = runtime.rolloverController,
        flickEnabled = false,
        showPopup = layout.effectiveShowPopup,
        longPressDelayMs = core.featurePrefs.longPressDelayMs.toLong(),
        containerLeftInRoot = runtime.containerLeftInRoot.floatValue,
        containerWidthPx = runtime.containerWidthPx.floatValue,
        trayOptions = listOf(",", "@", "/", "-", "_"),
        onPressFeedback = { runtime.fireKeyFeedback(false, KeyKind.LETTER) },
        onTrayTickFeedback = { runtime.fireKeyFeedback(true, KeyKind.LETTER) },
        onPopupChange = { runtime.activePopupState.value = it },
        onPopupDismiss = runtime.dismissOwnedPopup,
        onClick = { callbacks.typing.onPunctuationKey(leftPunct) },
        onTrayCommit = { callbacks.typing.onPunctuationKey(it) },
        modifier = Modifier.weight(1f)
    )
}

@Composable
private fun RowScope.SpaceBottomKey(
    state: KeyboardUiState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    slotHeight: Dp,
    spaceWeight: Float
) {
    val core = state.core
    val typing = callbacks.typing
    val menu = LocalImeOverlayMenuController.current
    val spaceLabel = remember(core.activeLanguage, core.featurePrefs.katakanaMode) {
        when (core.activeLanguage) {
            KeyboardLanguage.VI -> "Tiếng Việt"
            KeyboardLanguage.JA -> if (core.featurePrefs.katakanaMode) "カタカナ" else "ひらがな"
            else -> core.activeLanguage.spaceLabel
        }
    }
    Box(modifier = Modifier.weight(spaceWeight)) {
        SpacebarKey(
            label = spaceLabel,
            slotHeight = slotHeight,
            corner = layout.corners.space,
            horizPad = layout.keyHorizPad,
            vertPad = layout.keyVertPad,
            fontFamily = layout.keyFontFamily,
            cursorTrackpadEnabled = core.featurePrefs.spacebarCursorEnabled,
            sensitivity = core.featurePrefs.spacebarSensitivity,
            rolloverController = runtime.rolloverController,
            onPressFeedback = { runtime.fireKeyFeedback(false, KeyKind.SPACE) },
            onTapSpace = { typing.onSpace() },
            onCursorStep2D = { dx, dy ->
                runtime.fireKeyFeedback(true, KeyKind.LETTER)
                typing.onCursorMove2D(dx, dy)
            },
            onLongPressLanguageMenu = {
                runtime.fireKeyFeedback(false, KeyKind.LETTER)
                menu?.show(
                    ImeOverlayMenuRequest(
                        "Ngôn ngữ và kiểu gõ",
                        buildList {
                            core.featurePrefs.enabledLanguages
                                .map { KeyboardLanguage.fromCode(it) }
                                .distinct()
                                .ifEmpty { listOf(KeyboardLanguage.VI, KeyboardLanguage.EN) }
                                .forEach { lang ->
                                    add(
                                        ImeOverlayMenuItem(
                                            lang.displayName,
                                            selected = lang == core.activeLanguage
                                        ) { typing.onSelectLanguage(lang) }
                                    )
                                }
                            if (core.activeLanguage == KeyboardLanguage.VI) {
                                val next = if (InputMethodMode.fromRaw(core.settings.inputMethod) == InputMethodMode.TELEX) "VNI" else "Telex"
                                add(ImeOverlayMenuItem("Đổi kiểu gõ sang $next") { typing.onToggleInputMethod() })
                            } else if (core.activeLanguage == KeyboardLanguage.JA) {
                                add(
                                    ImeOverlayMenuItem(
                                        if (core.featurePrefs.katakanaMode) "Chuyển sang Hiragana" else "Chuyển sang Katakana"
                                    ) { typing.onToggleKatakana() }
                                )
                            }
                            add(ImeOverlayMenuItem("Chọn bàn phím khác") { typing.onSwitchInputMethodPicker() })
                        }
                    )
                )
            }
        )
    }
}

@Composable
private fun RowScope.PeriodBottomKey(
    state: KeyboardUiState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    slotHeight: Dp
) {
    val core = state.core
    KeyButton(
        label = ".",
        secondaryHint = if (core.fieldType == KeyboardFieldType.EMAIL || core.fieldType == KeyboardFieldType.URI) ".com" else "!",
        slotHeight = slotHeight,
        corner = layout.corners.function,
        horizPad = layout.keyHorizPad,
        vertPad = layout.keyVertPad,
        fontFamily = layout.keyFontFamily,
        fontWeight = layout.keyFontWeight,
        fontScale = layout.keyFontScale,
        isActionTint = true,
        rolloverController = runtime.rolloverController,
        flickEnabled = core.featurePrefs.flickKeysEnabled,
        showPopup = layout.effectiveShowPopup,
        longPressDelayMs = core.featurePrefs.longPressDelayMs.toLong(),
        containerLeftInRoot = runtime.containerLeftInRoot.floatValue,
        containerWidthPx = runtime.containerWidthPx.floatValue,
        trayOptions = PopupTrays.optionsFor(".", null, false, core.fieldType),
        onPressFeedback = { runtime.fireKeyFeedback(false, KeyKind.LETTER) },
        onTrayTickFeedback = { runtime.fireKeyFeedback(true, KeyKind.LETTER) },
        onPopupChange = { runtime.activePopupState.value = it },
        onPopupDismiss = runtime.dismissOwnedPopup,
        onClick = { callbacks.typing.onPunctuationKey(".") },
        onTrayCommit = { callbacks.typing.onPunctuationKey(it) },
        modifier = Modifier.weight(1f)
    )
}

@Composable
private fun RowScope.EnterBottomKey(
    state: KeyboardUiState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    slotHeight: Dp
) {
    val core = state.core
    val tokens = LocalLumina.current
    val menu = LocalImeOverlayMenuController.current
    val enterIcon = when (core.imeAction) {
        KeyboardImeAction.SEARCH -> Icons.Outlined.Search
        KeyboardImeAction.SEND -> Icons.Outlined.ArrowUpward
        KeyboardImeAction.GO, KeyboardImeAction.NEXT -> Icons.AutoMirrored.Outlined.ArrowForward
        KeyboardImeAction.DONE -> Icons.Outlined.Check
        KeyboardImeAction.NEWLINE -> Icons.AutoMirrored.Outlined.KeyboardReturn
    }
    Box(modifier = Modifier.weight(EDGE_KEY_WEIGHT)) {
        FastActionKey(
            slotHeight = slotHeight,
            corner = layout.corners.enter,
            horizPad = layout.keyHorizPad,
            vertPad = layout.keyVertPad,
            background = tokens.accent,
            alwaysFilled = tokens.style.enterBackground,
            rolloverController = runtime.rolloverController,
            onPressFeedback = { runtime.fireKeyFeedback(false, KeyKind.LETTER) },
            onClick = { callbacks.typing.onEnter() },
            onLongClick = {
                runtime.fireKeyFeedback(false, KeyKind.LETTER)
                menu?.show(
                    ImeOverlayMenuRequest(
                        "Phím Enter",
                        listOf(
                            ImeOverlayMenuItem("Xuống dòng", icon = Icons.AutoMirrored.Outlined.KeyboardReturn) {
                                callbacks.typing.onPunctuationKey("\n")
                            },
                            ImeOverlayMenuItem(
                                if (layout.oneHanded == OneHandedMode.NONE) "Chế độ một tay" else "Tắt chế độ một tay",
                                icon = Icons.Outlined.StayCurrentPortrait
                            ) {
                                callbacks.panel.onSetOneHanded(
                                    if (layout.oneHanded == OneHandedMode.NONE) OneHandedMode.RIGHT else OneHandedMode.NONE
                                )
                            },
                            ImeOverlayMenuItem("Mở bảng emoji", icon = Icons.Outlined.EmojiEmotions) {
                                callbacks.panel.onSelectPanel(KeyboardPanelMode.EMOJI)
                            }
                        )
                    )
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("key_enter")
        ) {
            Icon(
                imageVector = enterIcon,
                contentDescription = "Xác nhận",
                tint = if (tokens.style.enterBackground) tokens.onAccent else tokens.bareInk,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
