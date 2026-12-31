package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloseFullscreen
import androidx.compose.material.icons.outlined.KeyboardCapslock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.InputMethodMode
import com.example.data.KeyKind
import com.example.data.LanguageMode
import com.example.data.LatinKeyboardLayout
import com.example.data.OneHandedMode
import com.example.engine.GlideTypingEngine
import com.example.engine.KeyboardLanguage
import com.example.engine.LanguageKeyRows
import com.example.engine.MultiLanguageLayouts
import com.example.ui.theme.AdaptiveKeyboardMetricsCalculator
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LuminaMotion
import com.example.ui.theme.keySp
import com.example.ui.theme.readableOn
import com.example.viewmodel.KeyboardPanelMode

@Composable
internal fun LuminaKeyboardUtilityBars(
    state: KeyboardUiState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState
) {
    val core = state.core
    val keys = core.featurePrefs.keys
    if (layout.landscape != null || core.panelMode != KeyboardPanelMode.NONE) return

    if (keys.programmerRowAlways || (core.showProgrammerRow && core.featurePrefs.perAppProgrammerRowEnabled)) {
        ProgrammerUtilityBar(
            onKey = { key ->
                runtime.fireKeyFeedback(true, KeyKind.LETTER)
                callbacks.typing.onProgrammerKey(key)
            }
        )
    }

    if (core.featurePrefs.emojiFastAccessBar || (core.isSymbolsLayer && core.featurePrefs.showEmojisInSymbols)) {
        EmojiFastAccessBar(
            recentEmojis = state.panel.recentEmojis,
            onEmojiClick = {
                runtime.fireKeyFeedback(false, KeyKind.LETTER)
                callbacks.panel.onEmojiClick(it)
            }
        )
    }

    if (core.featurePrefs.labanAccentBarEnabled &&
        core.activeLanguage == KeyboardLanguage.VI &&
        !core.isSymbolsLayer &&
        !core.isSensitiveField
    ) {
        LabanQuickAccentBar(
            onDirectAccent = { code ->
                runtime.fireKeyFeedback(false, KeyKind.LETTER)
                callbacks.typing.onDirectAccent(code)
            }
        )
    }
}

@Composable
internal fun ColumnScope.LuminaKeyboardGrid(
    core: KeyboardCoreState,
    voiceListening: Boolean,
    lastCommittedWordProvider: () -> String,
    learnedWordsProvider: () -> Map<String, Int>,
    personalBigramsProvider: () -> Map<String, Map<String, Int>>,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    touchResetEpoch: Int
) {
    if (layout.slimBar) {
        PhysicalKeyboardBar(
            typing = if (core.activeLanguage == KeyboardLanguage.VI) {
                "Gõ ${InputMethodMode.fromRaw(core.settings.inputMethod).label}"
            } else {
                core.activeLanguage.spaceLabel
            },
            keysShown = core.showKeysWithPhysicalKeyboard,
            onToggleInputMethod = callbacks.typing.onToggleInputMethod,
            onToggleKeys = callbacks.panel.onToggleKeysWithPhysicalKeyboard
        )
    }
    if (layout.keysHidden) return

    val sidePad = (core.featurePrefs.sideMarginDp.coerceIn(0, 20) - 1).coerceAtLeast(0).dp
    Row(
        modifier = Modifier.then(
            if (layout.landscape != null) {
                Modifier
                    .fillMaxWidth()
                    .padding(
                        start = layout.landscape.startInsetDp.dp,
                        end = layout.landscape.endInsetDp.dp
                    )
            } else {
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = sidePad)
            }
        ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!layout.isFloating && layout.oneHanded == OneHandedMode.RIGHT) {
            OneHandedSideGutter(
                alignRight = true,
                onExpand = { callbacks.panel.onSetOneHanded(OneHandedMode.NONE) },
                onFlip = { callbacks.panel.onSetOneHanded(OneHandedMode.LEFT) }
            )
        }

        LuminaKeyBoardMatrix(
            core = core,
            voiceListening = voiceListening,
            lastCommittedWordProvider = lastCommittedWordProvider,
            learnedWordsProvider = learnedWordsProvider,
            personalBigramsProvider = personalBigramsProvider,
            callbacks = callbacks,
            layout = layout,
            runtime = runtime,
            touchResetEpoch = touchResetEpoch,
            modifier = Modifier.weight(1f)
        )

        if (!layout.isFloating && layout.oneHanded == OneHandedMode.LEFT) {
            OneHandedSideGutter(
                alignRight = false,
                onExpand = { callbacks.panel.onSetOneHanded(OneHandedMode.NONE) },
                onFlip = { callbacks.panel.onSetOneHanded(OneHandedMode.RIGHT) }
            )
        }
    }
}

@Composable
private fun LuminaKeyBoardMatrix(
    core: KeyboardCoreState,
    voiceListening: Boolean,
    lastCommittedWordProvider: () -> String,
    learnedWordsProvider: () -> Map<String, Int>,
    personalBigramsProvider: () -> Map<String, Map<String, Int>>,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    touchResetEpoch: Int,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLumina.current
    val density = LocalDensity.current
    val reduce = LocalReduceMotion.current
    val allowGlide = core.featurePrefs.glideTypingEnabled &&
        !core.isSensitiveField &&
        !core.isSymbolsLayer &&
        (core.activeLanguage == KeyboardLanguage.VI || core.activeLanguage == KeyboardLanguage.EN) &&
        layout.latinLayout == LatinKeyboardLayout.QWERTY
    val glideThresholdPx = with(density) { 42.dp.toPx() }
    val currentOnGlideWord by rememberUpdatedState(callbacks.typing.onGlideWord)
    val currentLangMode by rememberUpdatedState(core.settings.languageMode)
    val currentShifted by rememberUpdatedState(core.isShifted || core.isCapsLock)
    val currentPrevWordProvider by rememberUpdatedState(lastCommittedWordProvider)
    val currentLearnedProvider by rememberUpdatedState(learnedWordsProvider)
    val currentBigramsProvider by rememberUpdatedState(personalBigramsProvider)
    val gridOrigin = remember { KeyLayoutAnchor() }

    val isSplit = if (layout.landscape != null) {
        layout.landscape.splitGapDp > 0f && layout.oneHanded == OneHandedMode.NONE
    } else {
        core.featurePrefs.splitKeyboardMode && !layout.isFloating && layout.oneHanded == OneHandedMode.NONE
    }
    val targetSplitGap = if (isSplit) {
        layout.landscape?.splitGapDp?.dp ?: core.featurePrefs.splitGapDp.coerceIn(28, 96).dp
    } else {
        0.dp
    }
    val splitGap by animateDpAsState(
        targetValue = targetSplitGap,
        animationSpec = LuminaMotion.dpSpec(reduce, 150),
        label = "keyboard_split_gap"
    )
    val showSplitGap = splitGap > 0.5.dp

    val glideModifier = if (allowGlide) {
        Modifier.pointerInput(core.activeLanguage, touchResetEpoch) {
            awaitEachGesture {
                val down = awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial
                )
                val startPos = down.position
                val startKey = runtime.keyBoundsMap.keyAt(
                    startPos.x + gridOrigin.left,
                    startPos.y + gridOrigin.top
                ) ?: return@awaitEachGesture
                runtime.glidePoints.clear()
                runtime.glideLetters.clear()
                runtime.glidePoints.add(startPos)
                runtime.glideLetters.add(startKey)
                var localGliding = false

                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.count { it.pressed } > 1) {
                            localGliding = false
                            return@awaitEachGesture
                        }
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break

                        val pos = change.position
                        runtime.keyBoundsMap.keyAt(pos.x + gridOrigin.left, pos.y + gridOrigin.top)?.let { ch ->
                            if (runtime.glideLetters.lastOrNull() != ch) {
                                runtime.glideLetters.add(ch)
                            }
                        }

                        if (!localGliding &&
                            runtime.glideLetters.size >= 2 &&
                            (pos - startPos).getDistance() > glideThresholdPx &&
                            runtime.activePopupState.value?.isTrayExpanded != true &&
                            runtime.emojiQuickMenu.value == null
                        ) {
                            localGliding = true
                            runtime.isGliding.value = true
                            runtime.rollover.cancelPending()
                            runtime.activePopupState.value = null
                        }

                        if (localGliding) {
                            change.consume()
                            runtime.glidePoints.add(pos)
                        }
                    }

                    if (localGliding && runtime.glideLetters.size >= 2) {
                        val langMode = if (core.activeLanguage == KeyboardLanguage.EN) {
                            LanguageMode.EN
                        } else {
                            LanguageMode.fromRaw(currentLangMode)
                        }
                        val decoded = GlideTypingEngine.decode(
                            traversedKeys = runtime.glideLetters.toList(),
                            languageMode = langMode,
                            capitalizeFirst = currentShifted,
                            previousWord = currentPrevWordProvider(),
                            learnedWords = currentLearnedProvider(),
                            personalBigrams = currentBigramsProvider()
                        )
                        if (decoded.isNotEmpty()) {
                            runtime.fireKeyFeedback(false, KeyKind.LETTER)
                            currentOnGlideWord(decoded)
                        }
                    }
                } finally {
                    runtime.isGliding.value = false
                    runtime.glidePoints.clear()
                    runtime.glideLetters.clear()
                }
            }
        }
    } else {
        Modifier
    }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned {
                    val p = it.positionInRoot()
                    gridOrigin.updateOrigin(p.x, p.y)
                }
                .then(glideModifier),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            LuminaAlphaAndSymbolRows(
                core = core,
                callbacks = callbacks,
                layout = layout,
                runtime = runtime,
                allowGlide = allowGlide,
                isSplit = isSplit,
                showSplitGap = showSplitGap,
                splitGap = splitGap
            )
            LuminaKeyboardBottomRow(
                core = core,
                voiceListening = voiceListening,
                callbacks = callbacks,
                layout = layout,
                runtime = runtime,
                slotHeight = layout.keyHeight + layout.keyVertPad * 2,
                splitMode = showSplitGap,
                splitGap = splitGap,
                touchResetEpoch = touchResetEpoch
            )
        }

        GlideTrailOverlay(
            visible = runtime.isGliding.value && core.featurePrefs.showGlideTrail && !tokens.lite,
            pointsProvider = { runtime.glidePoints },
            trailColor = layout.glideTrailColor.copy(alpha = 0.80f),
            strokeWidthDp = core.featurePrefs.glideTrailThicknessDp.coerceIn(2f, 10f),
            modifier = Modifier.matchParentSize()
        )
        PalmGuard(core.featurePrefs.keys.palmMarginDp, Modifier.matchParentSize())
    }
}

@Composable
private fun LuminaAlphaAndSymbolRows(
    core: KeyboardCoreState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    allowGlide: Boolean,
    isSplit: Boolean,
    showSplitGap: Boolean,
    splitGap: Dp
) {
    val slotHeight = layout.keyHeight + layout.keyVertPad * 2
    val showNumRow = !core.isSymbolsLayer && (
        (core.settings.showNumberRow && (layout.landscape == null || layout.landscape.showNumberRow)) ||
            (core.isSensitiveField && core.featurePrefs.dynamicPasswordNumberRow) ||
            layout.latinLayout == LatinKeyboardLayout.PC
        )

    if (showNumRow) {
        KeyRowWithOptionalSplit(
            splitMode = showSplitGap,
            splitGap = splitGap,
            keys = ROW_NUMBERS,
            splitIndex = 5,
            onMergeSplit = callbacks.panel.onMergeSplitKeyboard,
            showMergeIcon = isSplit && splitGap >= 20.dp
        ) { _, num ->
            KeyButton(
                label = num,
                bare = true,
                secondaryHint = null,
                slotHeight = layout.keyHeight * AdaptiveKeyboardMetricsCalculator.NUMBER_ROW_RATIO + layout.keyVertPad * 2,
                corner = layout.keyCorner,
                horizPad = layout.keyHorizPad,
                vertPad = layout.keyVertPad,
                fontFamily = layout.keyFontFamily,
                fontWeight = layout.keyFontWeight,
                fontScale = layout.keyFontScale,
                letterSpacingSp = layout.keyLetterSpacingSp,
                hintScale = layout.hintScale,
                showHint = layout.showHintLabels,
                rolloverController = runtime.rolloverController,
                flickEnabled = false,
                showPopup = layout.effectiveShowPopup,
                longPressDelayMs = core.featurePrefs.longPressDelayMs.toLong(),
                containerLeftInRoot = runtime.containerLeftInRoot.floatValue,
                containerWidthPx = runtime.containerWidthPx.floatValue,
                trayOptions = PopupTrays.optionsFor(num, null, false, core.fieldType),
                onPressFeedback = { runtime.fireKeyFeedback(false, KeyKind.LETTER) },
                onTrayTickFeedback = { runtime.fireKeyFeedback(true, KeyKind.LETTER) },
                onPopupChange = { runtime.activePopupState.value = it },
                onPopupDismiss = runtime.dismissOwnedPopup,
                onClick = { callbacks.typing.onPunctuationKey(num) },
                onTrayCommit = { picked -> callbacks.typing.onPunctuationKey(picked) },
                modifier = Modifier.weight(1f)
            )
        }
    }

    val symbolSubPage = runtime.symbolSubPage.intValue
    val rows = remember(core.isSymbolsLayer, symbolSubPage, core.activeLanguage, core.isShifted, core.isCapsLock, layout.latinLayout) {
        if (core.isSymbolsLayer) {
            if (symbolSubPage == 0) LanguageKeyRows(SYM1_ROW_1, SYM1_ROW_2, SYM1_ROW_3)
            else LanguageKeyRows(SYM2_ROW_1, SYM2_ROW_2, SYM2_ROW_3)
        } else {
            MultiLanguageLayouts.rowsFor(core.activeLanguage, core.isShifted || core.isCapsLock, layout.latinLayout)
        }
    }
    val boundsLayout = listOf(
        core.activeLanguage,
        layout.latinLayout,
        core.isSymbolsLayer,
        symbolSubPage,
        layout.space,
        runtime.containerWidthPx.floatValue,
        isSplit
    )
    val showHints = !core.isSymbolsLayer &&
        (core.activeLanguage == KeyboardLanguage.VI || core.activeLanguage == KeyboardLanguage.EN)
    val allowSlide = !allowGlide && !core.isSymbolsLayer &&
        (core.activeLanguage == KeyboardLanguage.VI || core.activeLanguage == KeyboardLanguage.EN)

    // Row 1: exact 50/50 split when active
    KeyRowWithOptionalSplit(
        splitMode = showSplitGap,
        splitGap = splitGap,
        keys = rows.row1,
        splitIndex = (rows.row1.size + 1) / 2,
        onMergeSplit = callbacks.panel.onMergeSplitKeyboard,
        showMergeIcon = !showNumRow && isSplit && splitGap >= 20.dp
    ) { idx, raw ->
        CharacterGridKey(
            raw = raw,
            sub = if (showHints && !showNumRow) ROW_1_SUB.getOrNull(idx) else null,
            slotHeight = slotHeight,
            boundsLayout = boundsLayout,
            allowSlide = allowSlide,
            core = core,
            callbacks = callbacks,
            layout = layout,
            runtime = runtime
        )
    }

    // Row 2: exact 5.0u | splitGap | 5.0u uniform grid in split mode (9-key row adds ',' at far right of right wing)
    if (showSplitGap) {
        val leftCount = if (rows.row2.size == 9) 5 else (rows.row2.size + 1) / 2
        val rightCount = rows.row2.size - leftCount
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
                for (idx in 0 until leftCount) {
                    val raw = rows.row2[idx]
                    CharacterGridKey(
                        raw = raw,
                        sub = if (showHints) ROW_2_SUB.getOrNull(idx) else null,
                        slotHeight = slotHeight,
                        boundsLayout = boundsLayout,
                        allowSlide = allowSlide,
                        core = core,
                        callbacks = callbacks,
                        layout = layout,
                        runtime = runtime,
                        weight = SplitLayoutGeometry.LETTER_WEIGHT
                    )
                }
            }
            Spacer(modifier = Modifier.width(splitGap))
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (idx in leftCount until rows.row2.size) {
                    val raw = rows.row2[idx]
                    CharacterGridKey(
                        raw = raw,
                        sub = if (showHints) ROW_2_SUB.getOrNull(idx) else null,
                        slotHeight = slotHeight,
                        boundsLayout = boundsLayout,
                        allowSlide = allowSlide,
                        core = core,
                        callbacks = callbacks,
                        layout = layout,
                        runtime = runtime,
                        weight = SplitLayoutGeometry.LETTER_WEIGHT
                    )
                }
                if (rightCount < leftCount) {
                    SplitPunctuationFillerKey(
                        label = ",",
                        secondaryHint = ";",
                        trayOptions = listOf(",", ";", ":", "-"),
                        slotHeight = slotHeight,
                        core = core,
                        callbacks = callbacks,
                        layout = layout,
                        runtime = runtime,
                        weight = SplitLayoutGeometry.LETTER_WEIGHT
                    )
                }
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val needsIndent = rows.row2.size == 9
            if (needsIndent) Spacer(modifier = Modifier.weight(0.5f))
            rows.row2.forEachIndexed { idx, raw ->
                CharacterGridKey(
                    raw = raw,
                    sub = if (showHints) ROW_2_SUB.getOrNull(idx) else null,
                    slotHeight = slotHeight,
                    boundsLayout = boundsLayout,
                    allowSlide = allowSlide,
                    core = core,
                    callbacks = callbacks,
                    layout = layout,
                    runtime = runtime
                )
            }
            if (needsIndent) Spacer(modifier = Modifier.weight(0.5f))
        }
    }

    // Row 3: exact 5.0u | splitGap | 5.0u uniform grid in split mode:
    // Left wing (5.0u):  [Shift(1.0) Z(1.0) X(1.0) C(1.0) V(1.0)]
    // Right wing (5.0u): [B(1.0) N(1.0) M(1.0) ?(1.0) Backspace(1.0)]
    if (showSplitGap) {
        val leftCount = (rows.row3.size + 1) / 2
        val rightCount = rows.row3.size - leftCount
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
                ShiftActionKey(core, callbacks, layout, runtime, slotHeight, weight = SplitLayoutGeometry.SHIFT_WEIGHT)
                for (idx in 0 until leftCount) {
                    val raw = rows.row3[idx]
                    CharacterGridKey(
                        raw = raw,
                        sub = if (showHints) ROW_3_SUB.getOrNull(idx) else null,
                        slotHeight = slotHeight,
                        boundsLayout = boundsLayout,
                        allowSlide = allowSlide,
                        core = core,
                        callbacks = callbacks,
                        layout = layout,
                        runtime = runtime,
                        weight = SplitLayoutGeometry.LETTER_WEIGHT
                    )
                }
            }
            Spacer(modifier = Modifier.width(splitGap))
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (idx in leftCount until rows.row3.size) {
                    val raw = rows.row3[idx]
                    CharacterGridKey(
                        raw = raw,
                        sub = if (showHints) ROW_3_SUB.getOrNull(idx) else null,
                        slotHeight = slotHeight,
                        boundsLayout = boundsLayout,
                        allowSlide = allowSlide,
                        core = core,
                        callbacks = callbacks,
                        layout = layout,
                        runtime = runtime,
                        weight = SplitLayoutGeometry.LETTER_WEIGHT
                    )
                }
                if (rightCount < leftCount) {
                    val fillerLabel = if (core.isSymbolsLayer) {
                        if (symbolSubPage == 0) "," else "…"
                    } else {
                        "?"
                    }
                    val fillerHint = if (core.isSymbolsLayer) null else "!"
                    val fillerTray = if (core.isSymbolsLayer) {
                        listOf(",", "…", "!", "?")
                    } else {
                        listOf("?", "!", ":", ";")
                    }
                    SplitPunctuationFillerKey(
                        label = fillerLabel,
                        secondaryHint = fillerHint,
                        trayOptions = fillerTray,
                        slotHeight = slotHeight,
                        core = core,
                        callbacks = callbacks,
                        layout = layout,
                        runtime = runtime,
                        weight = SplitLayoutGeometry.LETTER_WEIGHT
                    )
                }
                BackspaceGridKey(core, callbacks, layout, runtime, slotHeight, weight = SplitLayoutGeometry.BACKSPACE_WEIGHT)
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ShiftActionKey(core, callbacks, layout, runtime, slotHeight)
            rows.row3.forEachIndexed { idx, raw ->
                CharacterGridKey(
                    raw = raw,
                    sub = if (showHints) ROW_3_SUB.getOrNull(idx) else null,
                    slotHeight = slotHeight,
                    boundsLayout = boundsLayout,
                    allowSlide = allowSlide,
                    core = core,
                    callbacks = callbacks,
                    layout = layout,
                    runtime = runtime
                )
            }
            BackspaceGridKey(core, callbacks, layout, runtime, slotHeight)
        }
    }
}

@Composable
private fun RowScope.CharacterGridKey(
    raw: String,
    sub: String?,
    slotHeight: Dp,
    boundsLayout: Any,
    allowSlide: Boolean,
    core: KeyboardCoreState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    weight: Float = 1f
) {
    val upper = core.isShifted || core.isCapsLock
    val display = formatKeyLabel(raw, core.isSymbolsLayer, upper, core.activeLanguage)
    val onSlideNeighborChar: ((Char) -> Unit)? = if (allowSlide) {
        { ch -> callbacks.typing.onCharKey(if (upper) ch.uppercaseChar() else ch) }
    } else {
        null
    }
    KeyButton(
        label = display,
        secondaryHint = sub,
        slotHeight = slotHeight,
        corner = layout.keyCorner,
        horizPad = layout.keyHorizPad,
        vertPad = layout.keyVertPad,
        fontFamily = layout.keyFontFamily,
        fontWeight = layout.keyFontWeight,
        fontScale = layout.keyFontScale,
        letterSpacingSp = layout.keyLetterSpacingSp,
        hintScale = layout.hintScale,
        showHint = layout.showHintLabels,
        rolloverController = runtime.rolloverController,
        slideToNeighborEnabled = allowSlide,
        keyBoundsMap = if (allowSlide) runtime.keyBoundsMap else null,
        onSlideCommitChar = onSlideNeighborChar,
        flickEnabled = core.featurePrefs.flickKeysEnabled,
        showPopup = layout.effectiveShowPopup,
        longPressDelayMs = core.featurePrefs.longPressDelayMs.toLong(),
        containerLeftInRoot = runtime.containerLeftInRoot.floatValue,
        containerWidthPx = runtime.containerWidthPx.floatValue,
        trayOptions = PopupTrays.optionsFor(raw, sub, upper, core.fieldType),
        onBoundsChanged = { rect ->
            if (raw.length == 1) {
                runtime.keyBoundsMap.put(boundsLayout, raw[0].lowercaseChar(), rect)
            }
        },
        onPressFeedback = { runtime.fireKeyFeedback(false, KeyKind.LETTER) },
        onTrayTickFeedback = { runtime.fireKeyFeedback(true, KeyKind.LETTER) },
        onPopupChange = { runtime.activePopupState.value = it },
        onPopupDismiss = runtime.dismissOwnedPopup,
        onClick = {
            if (core.isSymbolsLayer) callbacks.typing.onPunctuationKey(raw)
            else callbacks.typing.onCharKey(display.first())
        },
        onClickWithOffset = if (!core.isSymbolsLayer) {
            { dx, dy -> callbacks.typing.onCharKeyWithOffset(display.first(), dx, dy) }
        } else {
            null
        },
        onTrayCommit = { picked -> callbacks.typing.onPunctuationKey(picked) },
        modifier = Modifier.weight(weight)
    )
}

/** Phím dấu câu đối xứng cánh phải trong chế độ tách đôi (',' ở hàng 2, '?' ở hàng 3) giữ lưới 5×5 thẳng tắp. */
@Composable
private fun RowScope.SplitPunctuationFillerKey(
    label: String,
    secondaryHint: String?,
    trayOptions: List<String>,
    slotHeight: Dp,
    core: KeyboardCoreState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    weight: Float = SplitLayoutGeometry.LETTER_WEIGHT
) {
    KeyButton(
        label = label,
        secondaryHint = secondaryHint,
        slotHeight = slotHeight,
        corner = layout.corners.function,
        horizPad = layout.keyHorizPad,
        vertPad = layout.keyVertPad,
        fontFamily = layout.keyFontFamily,
        fontWeight = layout.keyFontWeight,
        fontScale = layout.keyFontScale,
        letterSpacingSp = layout.keyLetterSpacingSp,
        hintScale = layout.hintScale,
        showHint = layout.showHintLabels && !secondaryHint.isNullOrBlank(),
        isActionTint = true,
        rolloverController = runtime.rolloverController,
        flickEnabled = core.featurePrefs.flickKeysEnabled && !secondaryHint.isNullOrBlank(),
        showPopup = layout.effectiveShowPopup,
        longPressDelayMs = core.featurePrefs.longPressDelayMs.toLong(),
        containerLeftInRoot = runtime.containerLeftInRoot.floatValue,
        containerWidthPx = runtime.containerWidthPx.floatValue,
        trayOptions = trayOptions,
        onPressFeedback = { runtime.fireKeyFeedback(false, KeyKind.LETTER) },
        onTrayTickFeedback = { runtime.fireKeyFeedback(true, KeyKind.LETTER) },
        onPopupChange = { runtime.activePopupState.value = it },
        onPopupDismiss = runtime.dismissOwnedPopup,
        onClick = { callbacks.typing.onPunctuationKey(label) },
        onTrayCommit = { picked -> callbacks.typing.onPunctuationKey(picked) },
        modifier = Modifier.weight(weight)
    )
}

@Composable
private fun RowScope.ShiftActionKey(
    core: KeyboardCoreState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    slotHeight: Dp,
    weight: Float = EDGE_KEY_WEIGHT
) {
    val tokens = LocalLumina.current
    val reduce = LocalReduceMotion.current
    var shiftChordActivated by remember { mutableStateOf(false) }
    val targetBg = when {
        !core.isSymbolsLayer && core.isCapsLock -> tokens.bareInk
        !core.isSymbolsLayer && core.isShifted -> tokens.key
        else -> tokens.fnKey
    }
    val animatedBg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = LuminaMotion.colorSpec(reduce, 110),
        label = "shift_bg"
    )
    val targetTint = when {
        core.isCapsLock -> readableOn(
            tokens.bareInk.copy(alpha = 1f),
            if (tokens.photo == null || !tokens.isDark) tokens.bed else Color.Black
        )
        core.isShifted -> tokens.ink
        else -> tokens.fnInk
    }
    val animatedTint by animateColorAsState(
        targetValue = targetTint,
        animationSpec = LuminaMotion.colorSpec(reduce, 110),
        label = "shift_tint"
    )

    FastActionKey(
        slotHeight = slotHeight,
        corner = layout.corners.function,
        horizPad = layout.keyHorizPad,
        vertPad = layout.keyVertPad,
        background = animatedBg,
        alwaysFilled = !core.isSymbolsLayer && core.isCapsLock,
        rolloverController = runtime.rolloverController,
        chordingEnabled = core.featurePrefs.chordingEnabled && !core.isSymbolsLayer,
        onChordStart = {
            if (!core.isShifted && !core.isCapsLock) {
                shiftChordActivated = true
                callbacks.typing.onShift()
            } else {
                shiftChordActivated = false
            }
        },
        onChordReleaseAtRoot = { rootPt ->
            val target = runtime.keyBoundsMap.keyAt(rootPt)
            if (target != null) {
                val shouldReset = shiftChordActivated
                shiftChordActivated = false
                runtime.fireKeyFeedback(false, KeyKind.LETTER)
                callbacks.typing.onCharKey(target.uppercaseChar())
                if (shouldReset) callbacks.typing.onCancelShift()
                true
            } else {
                false
            }
        },
        onChordCancel = {
            if (shiftChordActivated && !core.isCapsLock) callbacks.typing.onCancelShift()
            shiftChordActivated = false
        },
        onPressFeedback = { runtime.fireKeyFeedback(false, KeyKind.LETTER) },
        onClick = {
            if (core.isSymbolsLayer) {
                runtime.symbolSubPage.intValue = if (runtime.symbolSubPage.intValue == 0) 1 else 0
            } else {
                callbacks.typing.onShift()
            }
        },
        modifier = Modifier
            .weight(weight)
            .testTag("key_shift")
    ) {
        if (core.isSymbolsLayer) {
            Text(
                text = if (runtime.symbolSubPage.intValue == 0) "=\\<" else "123",
                fontFamily = layout.keyFontFamily,
                fontSize = keySp(15f),
                fontWeight = FontWeight.Medium,
                color = tokens.fnInk
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.KeyboardCapslock,
                contentDescription = when {
                    core.isCapsLock -> "Khóa chữ hoa"
                    core.isShifted -> "Chữ hoa"
                    else -> "Chữ thường"
                },
                tint = animatedTint,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun RowScope.BackspaceGridKey(
    core: KeyboardCoreState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    slotHeight: Dp,
    weight: Float = EDGE_KEY_WEIGHT
) {
    val keys = core.featurePrefs.keys
    BackspaceKey(
        slotHeight = slotHeight,
        corner = layout.corners.function,
        horizPad = layout.keyHorizPad,
        vertPad = layout.keyVertPad,
        gestureDeleteEnabled = core.featurePrefs.gestureDeleteEnabled,
        progressiveEnabled = core.featurePrefs.progressiveBackspaceEnabled,
        speed = keys.deleteSpeed,
        wordStartMs = keys.wordDeleteStartMs,
        rolloverController = runtime.rolloverController,
        onPressFeedback = { runtime.fireKeyFeedback(false, KeyKind.DELETE) },
        onTapDelete = { callbacks.typing.onBackspace() },
        onRepeatDelete = {
            runtime.fireKeyFeedback(true, KeyKind.LETTER)
            callbacks.typing.onBackspaceRepeat()
        },
        onRepeatDeleteWord = {
            runtime.fireKeyFeedback(true, KeyKind.LETTER)
            callbacks.typing.onDeleteWords(1)
        },
        onSwipeCountChanged = { count ->
            if (count != runtime.swipeDeleteWords.intValue) {
                if (count > 0) runtime.fireKeyFeedback(true, KeyKind.LETTER)
                runtime.swipeDeleteWords.intValue = count
                callbacks.typing.onSwipeDeletePreview(count)
            }
        },
        onCommitSwipeDelete = { count ->
            runtime.swipeDeleteWords.intValue = 0
            if (count > 0) {
                runtime.fireKeyFeedback(false, KeyKind.LETTER)
                callbacks.typing.onDeleteWords(count)
            } else {
                callbacks.typing.onSwipeDeletePreview(0)
            }
        },
        modifier = Modifier.weight(weight)
    )
}

@Composable
internal fun KeyRowWithOptionalSplit(
    splitMode: Boolean,
    splitGap: Dp = 36.dp,
    keys: List<String>,
    splitIndex: Int,
    onMergeSplit: () -> Unit = {},
    showMergeIcon: Boolean = false,
    content: @Composable RowScope.(Int, String) -> Unit
) {
    val tokens = LocalLumina.current
    if (splitMode && splitIndex in 1 until keys.size) {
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
                for (idx in 0 until splitIndex) {
                    content(idx, keys[idx])
                }
            }
            if (showMergeIcon) {
                Box(
                    modifier = Modifier
                        .width(splitGap)
                        .height(34.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onMergeSplit)
                        .testTag("split_merge_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloseFullscreen,
                        contentDescription = "Gộp lại bàn phím thường",
                        tint = tokens.ink.copy(alpha = 0.78f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(splitGap))
            }
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (idx in splitIndex until keys.size) {
                    content(idx, keys[idx])
                }
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            keys.forEachIndexed { idx, key ->
                content(idx, key)
            }
        }
    }
}

internal fun formatKeyLabel(
    raw: String,
    isSymbolsLayer: Boolean,
    upper: Boolean,
    language: KeyboardLanguage
): String {
    if (isSymbolsLayer) return raw
    if (language == KeyboardLanguage.KO || language == KeyboardLanguage.TH) return raw
    return if (upper) raw.uppercase() else raw
}
