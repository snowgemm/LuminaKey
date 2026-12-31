package com.example.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.BottomKey
import com.example.data.GboardToolId
import com.example.data.InputMethodMode
import com.example.data.KeyKind
import com.example.data.KeyboardFieldType
import com.example.data.KeyboardImeAction
import com.example.data.OneHandedMode
import com.example.data.SymbolsStart
import com.example.engine.KeyboardLanguage
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.keySp
import com.example.ui.theme.keySurface
import com.example.viewmodel.KeyboardPanelMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun LuminaKeyboardBottomRow(
    core: KeyboardCoreState,
    voiceListening: Boolean,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    slotHeight: Dp,
    splitMode: Boolean = false,
    splitGap: Dp = 0.dp,
    touchResetEpoch: Int = 0
) {
    if (splitMode && splitGap > 0.5.dp) {
        // Strict 5.0u | splitGap | 5.0u mirror-symmetric split bottom row:
        // Left wing (5.0u):  [123/ABC (1.25f)] [',' / '<' (with Emoji quick menu) or Dialpad on phone 123 (1.0f)] [Space-L (2.75f)]
        // Center gap:        [splitGap]
        // Right wing (5.0u): [Space-R (2.75f)] ['.' / '>' (1.0f)] [Enter (1.25f)]
        val showNumpadShortcutInSplit = core.isSymbolsLayer && core.fieldType == KeyboardFieldType.NUMBER_PHONE
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SymbolsBottomKey(core, callbacks, layout, runtime, slotHeight, weight = SplitLayoutGeometry.EDGE_BOTTOM_WEIGHT)
                if (showNumpadShortcutInSplit) {
                    EmojiOrNumpadBottomKey(core, callbacks, layout, runtime, slotHeight, touchResetEpoch, weight = SplitLayoutGeometry.AUX_BOTTOM_WEIGHT)
                } else {
                    CommaBottomKey(core, callbacks, layout, runtime, slotHeight, touchResetEpoch, weight = SplitLayoutGeometry.AUX_BOTTOM_WEIGHT)
                }
                SpaceBottomKey(core, callbacks, layout, runtime, slotHeight, spaceWeight = SplitLayoutGeometry.SPACE_WING_WEIGHT)
            }
            Spacer(modifier = Modifier.width(splitGap))
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SpaceBottomKey(core, callbacks, layout, runtime, slotHeight, spaceWeight = SplitLayoutGeometry.SPACE_WING_WEIGHT)
                PeriodBottomKey(core, callbacks, layout, runtime, slotHeight, weight = SplitLayoutGeometry.AUX_BOTTOM_WEIGHT)
                EnterBottomKey(core, callbacks, layout, runtime, slotHeight, weight = SplitLayoutGeometry.EDGE_BOTTOM_WEIGHT)
            }
        }
        return
    }

    val bottomRow = remember(core.featurePrefs, core.fieldType, core.isSymbolsLayer) {
        bottomRowFor(
            prefs = core.featurePrefs,
            needsPunctuation = core.isSymbolsLayer ||
                core.fieldType == KeyboardFieldType.EMAIL ||
                core.fieldType == KeyboardFieldType.URI,
            isSymbolsLayer = core.isSymbolsLayer,
            fieldType = core.fieldType
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(0.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        bottomRow.forEach { bottomKey ->
            when (bottomKey) {
                BottomKey.SYMBOLS -> SymbolsBottomKey(core, callbacks, layout, runtime, slotHeight)
                BottomKey.EMOJI -> EmojiOrNumpadBottomKey(core, callbacks, layout, runtime, slotHeight, touchResetEpoch)
                BottomKey.GLOBE -> GlobeBottomKey(core, callbacks, layout, runtime, slotHeight)
                BottomKey.COMMA -> CommaBottomKey(core, callbacks, layout, runtime, slotHeight, touchResetEpoch)
                BottomKey.SPACE -> SpaceBottomKey(core, callbacks, layout, runtime, slotHeight, spaceBarWeight(bottomRow))
                BottomKey.PERIOD -> PeriodBottomKey(core, callbacks, layout, runtime, slotHeight)
                BottomKey.ENTER -> EnterBottomKey(core, callbacks, layout, runtime, slotHeight)
                else -> ExtraBottomKey(
                    key = bottomKey,
                    slotHeight = slotHeight,
                    corner = layout.corners.function,
                    horizPad = layout.keyHorizPad,
                    vertPad = layout.keyVertPad,
                    listening = voiceListening,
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

private fun showLanguageOverlayMenu(
    menu: ImeOverlayMenuController?,
    core: KeyboardCoreState,
    typing: KeyboardTypingCallbacks,
    runtime: KeyboardRuntimeState
) {
    runtime.fireKeyFeedback(false, KeyKind.LETTER)
    val langs = core.featurePrefs.enabledLanguages
        .map { KeyboardLanguage.fromCode(it) }
        .distinct()
        .ifEmpty { listOf(KeyboardLanguage.VI, KeyboardLanguage.EN) }
    menu?.show(
        ImeOverlayMenuRequest(
            "Ngôn ngữ và bàn phím",
            buildList {
                langs.forEach { lang ->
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

@Composable
private fun RowScope.SymbolsBottomKey(
    core: KeyboardCoreState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    slotHeight: Dp,
    weight: Float = EDGE_KEY_WEIGHT
) {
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
            .weight(weight)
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
    core: KeyboardCoreState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    slotHeight: Dp,
    touchResetEpoch: Int,
    weight: Float = 1f
) {
    val isSymbolsLayer = core.isSymbolsLayer
    val tokens = LocalLumina.current
    if (isSymbolsLayer) {
        FastActionKey(
            slotHeight = slotHeight,
            corner = layout.corners.function,
            horizPad = layout.keyHorizPad,
            vertPad = layout.keyVertPad,
            background = tokens.fnKey,
            rolloverController = runtime.rolloverController,
            onPressFeedback = { runtime.fireKeyFeedback(false, KeyKind.LETTER) },
            onClick = { callbacks.panel.onSelectPanel(KeyboardPanelMode.NUMPAD) },
            modifier = Modifier
                .weight(weight)
                .testTag("key_emoji_or_numpad")
        ) {
            Icon(
                imageVector = Icons.Outlined.Dialpad,
                contentDescription = "Bàn phím số",
                tint = tokens.fnInk,
                modifier = Modifier.size(22.dp)
            )
        }
        return
    }

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val slotWidthPx = with(density) { EmojiQuickMenuLayout.ITEM_SLOT_DP.dp.toPx() }
    val currentOneHanded by rememberUpdatedState(layout.oneHanded)
    val currentPanelCb by rememberUpdatedState(callbacks.panel)
    val currentFeedback by rememberUpdatedState(runtime.fireKeyFeedback)
    var isPressed by remember { mutableStateOf(false) }
    val keyAnchor = remember { KeyLayoutAnchor() }

    LaunchedEffect(touchResetEpoch) {
        isPressed = false
    }

    Box(
        modifier = Modifier
            .weight(weight)
            .height(slotHeight)
            .padding(horizontal = layout.keyHorizPad, vertical = layout.keyVertPad)
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                keyAnchor.update(pos.x, pos.y, pos.x + coords.size.width, pos.y + coords.size.height)
            }
            .testTag("key_emoji_or_numpad")
            .pointerInput(touchResetEpoch) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    currentFeedback(false, KeyKind.LETTER)
                    val actions = EmojiQuickMenuLayout.FULL_EMOJI_KEY_ACTIONS
                    val defaultIdx = actions.indexOf(EmojiQuickAction.EMOJI).coerceAtLeast(0)
                    var menuOpened = false
                    var selectedIdx = defaultIdx
                    val startX = down.position.x
                    val holdJob = scope.launch {
                        delay(230L)
                        menuOpened = true
                        currentFeedback(true, KeyKind.LETTER)
                        runtime.emojiQuickMenu.value = EmojiQuickMenuState(
                            anchorCenterXInRoot = keyAnchor.centerX,
                            anchorTopYInRoot = keyAnchor.top,
                            actions = actions,
                            defaultIndex = defaultIdx,
                            selectedIndex = selectedIdx
                        )
                    }
                    var releasedCleanly = false
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                releasedCleanly = true
                                break
                            }
                            if (menuOpened) {
                                change.consume()
                                val nextIdx = EmojiQuickMenuLayout.selectedIndexForDragDelta(
                                    initialIndex = defaultIdx,
                                    dragDeltaXPx = change.position.x - startX,
                                    slotWidthPx = slotWidthPx,
                                    itemCount = actions.size
                                )
                                if (nextIdx != selectedIdx) {
                                    selectedIdx = nextIdx
                                    currentFeedback(true, KeyKind.LETTER)
                                    runtime.emojiQuickMenu.value = EmojiQuickMenuState(
                                        anchorCenterXInRoot = keyAnchor.centerX,
                                        anchorTopYInRoot = keyAnchor.top,
                                        actions = actions,
                                        defaultIndex = defaultIdx,
                                        selectedIndex = selectedIdx
                                    )
                                }
                            }
                        }
                    } finally {
                        holdJob.cancel()
                        isPressed = false
                        val activeMenu = runtime.emojiQuickMenu.value
                        runtime.emojiQuickMenu.value = null
                        if (releasedCleanly) {
                            if (menuOpened && activeMenu != null) {
                                dispatchEmojiQuickAction(
                                    action = activeMenu.selectedAction,
                                    currentOneHanded = currentOneHanded,
                                    panelCallbacks = currentPanelCb
                                )
                            } else {
                                currentPanelCb.onSelectPanel(KeyboardPanelMode.EMOJI)
                            }
                        }
                    }
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .keySurface(
                    fill = tokens.fnKey,
                    corner = layout.corners.function,
                    isPressed = isPressed
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.SentimentSatisfiedAlt,
                contentDescription = "Biểu tượng cảm xúc (nhấn giữ để mở nhanh)",
                tint = tokens.fnInk,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun RowScope.GlobeBottomKey(
    core: KeyboardCoreState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    slotHeight: Dp
) {
    val tokens = LocalLumina.current
    val menu = LocalImeOverlayMenuController.current
    FastActionKey(
        slotHeight = slotHeight,
        corner = layout.corners.function,
        horizPad = layout.keyHorizPad,
        vertPad = layout.keyVertPad,
        background = tokens.fnKey,
        rolloverController = runtime.rolloverController,
        onPressFeedback = { runtime.fireKeyFeedback(false, KeyKind.LETTER) },
        onClick = { callbacks.typing.onCycleLanguage() },
        onLongClick = { showLanguageOverlayMenu(menu, core, callbacks.typing, runtime) },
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

internal data class BottomPunctuationSpec(
    val primaryLabel: String,
    val secondaryHint: String? = null,
    val showEmojiHint: Boolean = false,
    val quickMenuActions: List<EmojiQuickAction> = emptyList(),
    val quickMenuDefaultIndex: Int = 0,
    val trayOptions: List<String> = emptyList()
)

internal object BottomPunctuationResolver {
    private val LESS_THAN_TRAY = listOf("<", "≤", "«", "‹", ",")
    private val GREATER_THAN_TRAY = listOf(">", "≥", "»", "›", ".")

    fun resolveLeftKey(
        isSymbolsLayer: Boolean,
        symbolSubPage: Int,
        fieldType: KeyboardFieldType
    ): BottomPunctuationSpec {
        if (isSymbolsLayer && symbolSubPage == 1) {
            return BottomPunctuationSpec(
                primaryLabel = "<",
                trayOptions = LESS_THAN_TRAY
            )
        }
        if (isSymbolsLayer) {
            return BottomPunctuationSpec(
                primaryLabel = ",",
                quickMenuActions = EmojiQuickMenuLayout.SYMBOLS_COMMA_ACTIONS,
                quickMenuDefaultIndex = 0
            )
        }
        val label = when (fieldType) {
            KeyboardFieldType.EMAIL -> "@"
            KeyboardFieldType.URI -> "/"
            else -> ","
        }
        return BottomPunctuationSpec(
            primaryLabel = label,
            showEmojiHint = true,
            quickMenuActions = EmojiQuickMenuLayout.LETTERS_COMMA_ACTIONS,
            quickMenuDefaultIndex = 1
        )
    }

    fun resolveRightKey(
        isSymbolsLayer: Boolean,
        symbolSubPage: Int,
        fieldType: KeyboardFieldType
    ): BottomPunctuationSpec {
        if (isSymbolsLayer && symbolSubPage == 1) {
            return BottomPunctuationSpec(
                primaryLabel = ">",
                trayOptions = GREATER_THAN_TRAY
            )
        }
        return BottomPunctuationSpec(
            primaryLabel = ".",
            secondaryHint = if (fieldType == KeyboardFieldType.EMAIL || fieldType == KeyboardFieldType.URI) ".com" else "!",
            trayOptions = PopupTrays.optionsFor(".", null, false, fieldType)
        )
    }
}

private fun dispatchEmojiQuickAction(
    action: EmojiQuickAction,
    currentOneHanded: OneHandedMode,
    panelCallbacks: KeyboardPanelCallbacks
) {
    when (action) {
        EmojiQuickAction.ONE_HANDED -> {
            panelCallbacks.onSetOneHanded(
                if (currentOneHanded == OneHandedMode.NONE) OneHandedMode.RIGHT
                else OneHandedMode.NONE
            )
        }
        EmojiQuickAction.EMOJI -> panelCallbacks.onSelectPanel(KeyboardPanelMode.EMOJI)
        EmojiQuickAction.CLIPBOARD -> panelCallbacks.onSelectPanel(KeyboardPanelMode.CLIPBOARD)
        EmojiQuickAction.SETTINGS -> panelCallbacks.onInvokeTool(GboardToolId.SETTINGS)
    }
}

@Composable
private fun RowScope.CommaBottomKey(
    core: KeyboardCoreState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    slotHeight: Dp,
    touchResetEpoch: Int,
    weight: Float = 1f
) {
    val spec = BottomPunctuationResolver.resolveLeftKey(
        isSymbolsLayer = core.isSymbolsLayer,
        symbolSubPage = runtime.symbolSubPage.intValue,
        fieldType = core.fieldType
    )

    // Trang ký hiệu 2 (=\<): phím dấu phẩy biến đổi thành '<' kèm khay trượt < ≤ « ‹ ,
    if (spec.quickMenuActions.isEmpty()) {
        KeyButton(
            label = spec.primaryLabel,
            secondaryHint = spec.secondaryHint,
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
            trayOptions = spec.trayOptions,
            onPressFeedback = { runtime.fireKeyFeedback(false, KeyKind.LETTER) },
            onTrayTickFeedback = { runtime.fireKeyFeedback(true, KeyKind.LETTER) },
            onPopupChange = { runtime.activePopupState.value = it },
            onPopupDismiss = runtime.dismissOwnedPopup,
            onClick = { callbacks.typing.onPunctuationKey(spec.primaryLabel) },
            onTrayCommit = { callbacks.typing.onPunctuationKey(it) },
            modifier = Modifier
                .weight(weight)
                .testTag("key_comma_bottom")
        )
        return
    }

    // Lớp chữ và trang ký hiệu 1: nhấn nhanh gõ ',' (hoặc '@' / '/'), nhấn giữ mở thanh nổi Gboard.
    val tokens = LocalLumina.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val slotWidthPx = with(density) { EmojiQuickMenuLayout.ITEM_SLOT_DP.dp.toPx() }
    val holdDelayMs = core.featurePrefs.longPressDelayMs.coerceIn(180, 320).toLong()
    val currentSpec by rememberUpdatedState(spec)
    val currentOneHanded by rememberUpdatedState(layout.oneHanded)
    val currentPanelCb by rememberUpdatedState(callbacks.panel)
    val currentTypingCb by rememberUpdatedState(callbacks.typing)
    val currentFeedback by rememberUpdatedState(runtime.fireKeyFeedback)
    var isPressed by remember { mutableStateOf(false) }
    val keyAnchor = remember { KeyLayoutAnchor() }

    LaunchedEffect(touchResetEpoch) {
        isPressed = false
    }

    Box(
        modifier = Modifier
            .weight(weight)
            .height(slotHeight)
            .padding(horizontal = layout.keyHorizPad, vertical = layout.keyVertPad)
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                keyAnchor.update(pos.x, pos.y, pos.x + coords.size.width, pos.y + coords.size.height)
            }
            .testTag("key_comma_bottom")
            .pointerInput(touchResetEpoch, holdDelayMs) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    currentFeedback(false, KeyKind.LETTER)
                    val activeSpec = currentSpec
                    val actions = activeSpec.quickMenuActions
                    val defaultIdx = activeSpec.quickMenuDefaultIndex.coerceIn(0, (actions.size - 1).coerceAtLeast(0))
                    var menuOpened = false
                    var selectedIdx = defaultIdx
                    val startX = down.position.x
                    val holdJob = scope.launch {
                        delay(holdDelayMs)
                        menuOpened = true
                        currentFeedback(true, KeyKind.LETTER)
                        runtime.emojiQuickMenu.value = EmojiQuickMenuState(
                            anchorCenterXInRoot = keyAnchor.centerX,
                            anchorTopYInRoot = keyAnchor.top,
                            actions = actions,
                            defaultIndex = defaultIdx,
                            selectedIndex = selectedIdx
                        )
                    }
                    var releasedCleanly = false
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                releasedCleanly = true
                                break
                            }
                            if (menuOpened) {
                                change.consume()
                                val nextIdx = EmojiQuickMenuLayout.selectedIndexForDragDelta(
                                    initialIndex = defaultIdx,
                                    dragDeltaXPx = change.position.x - startX,
                                    slotWidthPx = slotWidthPx,
                                    itemCount = actions.size
                                )
                                if (nextIdx != selectedIdx) {
                                    selectedIdx = nextIdx
                                    currentFeedback(true, KeyKind.LETTER)
                                    runtime.emojiQuickMenu.value = EmojiQuickMenuState(
                                        anchorCenterXInRoot = keyAnchor.centerX,
                                        anchorTopYInRoot = keyAnchor.top,
                                        actions = actions,
                                        defaultIndex = defaultIdx,
                                        selectedIndex = selectedIdx
                                    )
                                }
                            }
                        }
                    } finally {
                        holdJob.cancel()
                        isPressed = false
                        val activeMenu = runtime.emojiQuickMenu.value
                        runtime.emojiQuickMenu.value = null
                        if (releasedCleanly) {
                            if (menuOpened && activeMenu != null) {
                                dispatchEmojiQuickAction(
                                    action = activeMenu.selectedAction,
                                    currentOneHanded = currentOneHanded,
                                    panelCallbacks = currentPanelCb
                                )
                            } else {
                                currentTypingCb.onPunctuationKey(activeSpec.primaryLabel)
                            }
                        }
                    }
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .keySurface(
                    fill = tokens.fnKey,
                    corner = layout.corners.function,
                    isPressed = isPressed
                ),
            contentAlignment = Alignment.Center
        ) {
            if (spec.showEmojiHint) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SentimentSatisfiedAlt,
                        contentDescription = "Nhấn giữ để mở biểu tượng cảm xúc",
                        tint = tokens.fnInk.copy(alpha = 0.62f),
                        modifier = Modifier
                            .size(11.dp)
                            .offset(y = 1.dp)
                    )
                    Text(
                        text = spec.primaryLabel,
                        fontFamily = layout.keyFontFamily,
                        fontSize = keySp(17f * layout.keyFontScale),
                        fontWeight = layout.keyFontWeight,
                        color = tokens.fnInk,
                        modifier = Modifier.offset(y = (-2).dp)
                    )
                }
            } else {
                Text(
                    text = spec.primaryLabel,
                    fontFamily = layout.keyFontFamily,
                    fontSize = keySp(19f * layout.keyFontScale),
                    fontWeight = layout.keyFontWeight,
                    color = tokens.fnInk
                )
            }
        }
    }
}

@Composable
private fun RowScope.SpaceBottomKey(
    core: KeyboardCoreState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    slotHeight: Dp,
    spaceWeight: Float
) {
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
                showLanguageOverlayMenu(menu, core, typing, runtime)
            }
        )
    }
}

@Composable
private fun RowScope.PeriodBottomKey(
    core: KeyboardCoreState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    slotHeight: Dp,
    weight: Float = 1f
) {
    val spec = BottomPunctuationResolver.resolveRightKey(
        isSymbolsLayer = core.isSymbolsLayer,
        symbolSubPage = runtime.symbolSubPage.intValue,
        fieldType = core.fieldType
    )
    KeyButton(
        label = spec.primaryLabel,
        secondaryHint = spec.secondaryHint,
        slotHeight = slotHeight,
        corner = layout.corners.function,
        horizPad = layout.keyHorizPad,
        vertPad = layout.keyVertPad,
        fontFamily = layout.keyFontFamily,
        fontWeight = layout.keyFontWeight,
        fontScale = layout.keyFontScale,
        isActionTint = true,
        rolloverController = runtime.rolloverController,
        flickEnabled = core.featurePrefs.flickKeysEnabled && spec.secondaryHint != null,
        showPopup = layout.effectiveShowPopup,
        longPressDelayMs = core.featurePrefs.longPressDelayMs.toLong(),
        containerLeftInRoot = runtime.containerLeftInRoot.floatValue,
        containerWidthPx = runtime.containerWidthPx.floatValue,
        trayOptions = spec.trayOptions,
        onPressFeedback = { runtime.fireKeyFeedback(false, KeyKind.LETTER) },
        onTrayTickFeedback = { runtime.fireKeyFeedback(true, KeyKind.LETTER) },
        onPopupChange = { runtime.activePopupState.value = it },
        onPopupDismiss = runtime.dismissOwnedPopup,
        onClick = { callbacks.typing.onPunctuationKey(spec.primaryLabel) },
        onTrayCommit = { callbacks.typing.onPunctuationKey(it) },
        modifier = Modifier
            .weight(weight)
            .testTag("key_period_bottom")
    )
}

@Composable
private fun RowScope.EnterBottomKey(
    core: KeyboardCoreState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    slotHeight: Dp,
    weight: Float = EDGE_KEY_WEIGHT
) {
    val tokens = LocalLumina.current
    val menu = LocalImeOverlayMenuController.current
    val enterIcon = when (core.imeAction) {
        KeyboardImeAction.SEARCH -> Icons.Outlined.Search
        KeyboardImeAction.SEND -> Icons.Outlined.ArrowUpward
        KeyboardImeAction.GO, KeyboardImeAction.NEXT -> Icons.AutoMirrored.Outlined.ArrowForward
        KeyboardImeAction.DONE -> Icons.Outlined.Check
        KeyboardImeAction.NEWLINE -> Icons.AutoMirrored.Outlined.KeyboardReturn
    }
    Box(modifier = Modifier.weight(weight)) {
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
