package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.data.GboardToolId
import com.example.data.KeyKind
import com.example.ui.theme.AdaptiveKeyboardMetricsCalculator
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LuminaMotion
import com.example.viewmodel.KeyboardPanelMode

@Composable
internal fun LuminaAiPanel(
    state: KeyboardUiState,
    callbacks: KeyboardCallbacks
) {
    val core = state.core
    val panel = state.panel
    val tools = callbacks.tools
    val effectiveIncognito = core.settings.incognitoMode || core.isAutoIncognito
    AiKeyboardDrawer(
        privacyBlocked = core.isSensitiveField || effectiveIncognito || core.settings.offlinePrivacyMode,
        aiState = panel.aiAssistState,
        aiPromptText = panel.aiPromptText,
        isAiPromptActive = panel.isAiPromptActive,
        smartReplies = panel.smartReplies,
        onActivateAiPrompt = tools.onActivateAiPrompt,
        onClearAiPrompt = tools.onClearAiPrompt,
        onRunAction = tools.onRunAiAction,
        onRunCustomEdit = tools.onRunCustomAiEdit,
        onRegenerate = tools.onRegenerateAi,
        onInsertSmartReply = tools.onInsertSmartReply,
        onApply = tools.onApplyAiResult,
        onCopyResult = tools.onCopyAiResult,
        onDismiss = tools.onDismissAi,
        onClose = { callbacks.panel.onSelectPanel(KeyboardPanelMode.NONE) },
        onOpenAiSettings = { callbacks.panel.onInvokeTool(GboardToolId.SETTINGS) }
    )
}

@Composable
internal fun LuminaKeyboardInlineBar(
    state: KeyboardUiState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec
) {
    val core = state.core
    val effectiveIncognito = core.settings.incognitoMode || core.isAutoIncognito
    val reduceImeMotion = LocalReduceMotion.current
    val inlineMode = when {
        core.panelMode == KeyboardPanelMode.TRANSLATE -> KeyboardPanelMode.TRANSLATE
        core.panelMode == KeyboardPanelMode.AI && !layout.fullPanel -> KeyboardPanelMode.AI
        core.panelMode == KeyboardPanelMode.CLIPBOARD && !layout.fullPanel -> KeyboardPanelMode.CLIPBOARD
        core.panelMode == KeyboardPanelMode.RESIZE && !layout.fullPanel -> KeyboardPanelMode.RESIZE
        else -> KeyboardPanelMode.NONE
    }
    CompositionLocalProvider(LocalLumina provides layout.bedTokens) {
        AnimatedContent(
            targetState = inlineMode,
            transitionSpec = { LuminaMotion.imeStripTransform(reduceImeMotion) },
            label = "ime_inline_panel_transition"
        ) { activeInline ->
            when (activeInline) {
                KeyboardPanelMode.TRANSLATE -> {
                    val tools = callbacks.tools
                    InlineTranslateBar(
                        state = state.panel.inlineTranslateState,
                        privacyBlocked = core.isSensitiveField || effectiveIncognito || core.settings.offlinePrivacyMode,
                        onSelectSource = tools.onTranslateSelectSource,
                        onSelectTarget = tools.onTranslateSelectTarget,
                        onSelectTone = tools.onTranslateSelectTone,
                        onSwapLanguages = tools.onTranslateSwap,
                        onInsertResult = tools.onTranslateInsert,
                        onClear = tools.onTranslateClear,
                        onClose = { callbacks.panel.onSelectPanel(KeyboardPanelMode.NONE) },
                        compact = layout.landscape != null
                    )
                }
                KeyboardPanelMode.AI -> LuminaAiPanel(state = state, callbacks = callbacks)
                KeyboardPanelMode.CLIPBOARD -> ClipboardInlineEditBar(
                    isCreatingNew = state.panel.clipboardEditItemId == null,
                    text = state.panel.clipboardEditText,
                    onClear = callbacks.clipboard.onClipboardClearEdit,
                    onCancel = callbacks.clipboard.onClipboardCancelEdit,
                    onSave = { callbacks.clipboard.onClipboardSaveEdit(false) },
                    onSaveAndPaste = { callbacks.clipboard.onClipboardSaveEdit(true) }
                )
                KeyboardPanelMode.RESIZE -> InlineResizeBar(
                    currentScale = layout.scale,
                    bottomLiftDp = core.featurePrefs.bottomLiftDp,
                    onScaleChange = callbacks.panel.onHeightScaleChange,
                    onBottomLiftChange = callbacks.panel.onBottomLiftChange,
                    onDone = { callbacks.panel.onSelectPanel(KeyboardPanelMode.NONE) }
                )
                else -> {}
            }
        }
    }
}

@Composable
internal fun ColumnScope.LuminaKeyboardFullPanelHost(
    state: KeyboardUiState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    panelModeOverride: KeyboardPanelMode = state.core.panelMode
) {
    val core = state.core
    val density = LocalDensity.current
    val gridPx = runtime.gridHeightPx.intValue
    val measured = if (gridPx > 0) {
        with(density) { gridPx.toDp() }
    } else {
        val rows = if (core.settings.showNumberRow && layout.landscape?.showNumberRow != false) {
            4f + AdaptiveKeyboardMetricsCalculator.NUMBER_ROW_RATIO
        } else {
            4f
        }
        layout.keyHeight * rows + layout.keyVertPad * (if (rows > 4f) 10 else 8)
    }

    val keepStripForPanel = panelModeOverride == KeyboardPanelMode.TOOLS_GRID && layout.landscape == null
    val stableHeightDp = com.example.ime.ImeWindowGuards.computeStableFullPanelHeightDp(
        keepStrip = keepStripForPanel,
        stripHeightDp = layout.stripHeight,
        measuredGridHeightDp = measured.value
    ).dp
    Box(
        Modifier
            .fillMaxWidth()
            .then(
                layout.landscape?.let {
                    Modifier.padding(start = it.startInsetDp.dp, end = it.endInsetDp.dp)
                } ?: Modifier
            )
            .height(stableHeightDp)
    ) {
        CompositionLocalProvider(LocalLumina provides layout.bedTokens) {
            LuminaFullPanelContent(
                state = state,
                callbacks = callbacks,
                layout = layout,
                runtime = runtime,
                panelMode = panelModeOverride
            )
        }
    }
}

@Composable
private fun LuminaFullPanelContent(
    state: KeyboardUiState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    panelMode: KeyboardPanelMode
) {
    val core = state.core
    val panel = state.panel
    val tokens = LocalLumina.current
    val typing = callbacks.typing
    val panelCb = callbacks.panel
    val clipCb = callbacks.clipboard
    val toolCb = callbacks.tools
    val effectiveIncognito = core.settings.incognitoMode || core.isAutoIncognito
    val closePanel = { panelCb.onSelectPanel(KeyboardPanelMode.NONE) }

    when (panelMode) {
        KeyboardPanelMode.AI -> LuminaAiPanel(state = state, callbacks = callbacks)
        KeyboardPanelMode.RESIZE -> Box(Modifier.verticalScroll(rememberScrollState())) {
            InlineResizeBar(
                currentScale = layout.scale,
                bottomLiftDp = core.featurePrefs.bottomLiftDp,
                onScaleChange = panelCb.onHeightScaleChange,
                onBottomLiftChange = panelCb.onBottomLiftChange,
                onDone = closePanel,
                showBottomLift = false
            )
        }
        KeyboardPanelMode.TOOLS_GRID -> ToolsPanel(
            low = layout.landscape != null,
            featurePrefs = layout.toolPrefs,
            panelMode = core.panelMode,
            oneHandedMode = layout.oneHanded,
            incognitoMode = effectiveIncognito,
            examSafeMode = core.isExamSafeMode,
            showAiControls = core.showAiControls && !core.isExamSafeMode,
            lastCopied = panel.clipboardItems.maxByOrNull { it.createdAtMillis }
                ?.takeIf { core.featurePrefs.clipboardHistoryEnabled && !core.isSensitiveField && !effectiveIncognito && !core.isExamSafeMode },
            toolsDrag = runtime.toolsDrag,
            onPasteCopied = { item ->
                if (item.isImage) clipCb.onClipboardPasteImage?.invoke(item)
                else clipCb.onClipboardPaste(item.text)
            },
            onInvokeTool = panelCb.onInvokeTool,
            onTogglePinTool = panelCb.onTogglePinTool,
            onUpdateToolbarLayout = panelCb.onUpdateToolbarLayout,
            onDragHaptic = { runtime.fireKeyFeedback(true, KeyKind.LETTER) },
            onClose = closePanel
        )
        KeyboardPanelMode.EMOJI -> ExpressionDrawer(
            recentEmojis = panel.recentEmojis,
            customStickers = panel.customStickers,
            customGifs = panel.customGifs,
            litePerformanceMode = tokens.lite,
            allowNetwork = !core.settings.offlinePrivacyMode && !core.isExamSafeMode && !effectiveIncognito,
            lastCommittedWord = state.suggestion.lastCommittedWord,
            globalEmojiSkinTone = core.featurePrefs.globalEmojiSkinTone,
            emojiSizeScale = core.featurePrefs.emojiSizeScale,
            emojiKitchenFavorites = panel.emojiKitchenFavorites,
            activeUnicodeStyle = core.activeUnicodeStyle,
            onSelectUnicodeStyle = panelCb.onSelectUnicodeStyle,
            onToggleKitchenFavorite = panelCb.onToggleEmojiKitchenFavorite,
            onSetGlobalSkinTone = panelCb.onSetGlobalSkinTone,
            onEmojiSelected = {
                runtime.fireKeyFeedback(false, KeyKind.LETTER)
                panelCb.onEmojiClick(it)
            },
            onTextSymbolSelected = {
                runtime.fireKeyFeedback(false, KeyKind.LETTER)
                panelCb.onTextSymbolClick(it)
            },
            onSendMedia = panelCb.onSendMedia,
            onBackspace = {
                runtime.fireKeyFeedback(false, KeyKind.LETTER)
                typing.onBackspace()
            },
            onClose = closePanel
        )
        KeyboardPanelMode.CLIPBOARD -> ClipboardKeyboardDrawer(
            items = panel.clipboardItems,
            clipboardEnabled = core.featurePrefs.clipboardHistoryEnabled,
            onToggleEnabled = clipCb.onClipboardToggleEnabled,
            onPasteItem = clipCb.onClipboardPaste,
            onPasteImageItem = clipCb.onClipboardPasteImage,
            onOpenImageLightbox = { imgItem ->
                runtime.fireKeyFeedback(true, KeyKind.LETTER)
                runtime.lightboxImageItem.value = imgItem
            },
            onStartEditItem = clipCb.onClipboardStartEdit,
            onTogglePin = clipCb.onClipboardTogglePin,
            onDeleteItem = clipCb.onClipboardDelete,
            onAddManualPin = clipCb.onClipboardAddManual,
            onClearUnpinned = clipCb.onClipboardClearUnpinned,
            onClose = closePanel
        )
        KeyboardPanelMode.TEXT_EDIT -> TextEditingPanel(
            isSelectionActive = core.isSelectionActive,
            capabilities = core.textEditCapabilities,
            keyHeight = layout.keyHeight,
            cornerRadius = layout.keyCorner,
            canUndo = core.canUndo,
            canRedo = core.canRedo,
            onUndo = {
                runtime.fireKeyFeedback(false, KeyKind.LETTER)
                typing.onUndo()
            },
            onRedo = {
                runtime.fireKeyFeedback(false, KeyKind.LETTER)
                typing.onRedo()
            },
            onAction = {
                runtime.fireKeyFeedback(false, KeyKind.LETTER)
                toolCb.onTextEditAction(it)
            },
            onBackspace = {
                runtime.fireKeyFeedback(false, KeyKind.LETTER)
                typing.onBackspace()
            },
            onClose = closePanel
        )
        KeyboardPanelMode.NUMPAD -> NumpadKeyboardPanel(
            keyHeight = layout.keyHeight,
            cornerRadius = layout.keyCorner,
            fontFamily = layout.keyFontFamily,
            fontWeight = layout.keyFontWeight,
            fontScale = layout.keyFontScale,
            onSymbol = {
                runtime.fireKeyFeedback(false, KeyKind.LETTER)
                typing.onPunctuationKey(it)
            },
            onSpace = {
                runtime.fireKeyFeedback(false, KeyKind.LETTER)
                typing.onSpace()
            },
            onBackspace = {
                runtime.fireKeyFeedback(false, KeyKind.LETTER)
                typing.onBackspace()
            },
            onEnter = {
                runtime.fireKeyFeedback(false, KeyKind.LETTER)
                typing.onEnter()
            },
            onClose = closePanel
        )
        KeyboardPanelMode.HANDWRITING -> HandwritingCanvasPanel(
            isRecognizing = panel.isRecognizingHandwriting,
            statusMessage = panel.handwritingStatus,
            showAiControls = core.showAiControls && !core.isSensitiveField && !effectiveIncognito && !core.settings.offlinePrivacyMode,
            onRecognizeBitmap = toolCb.onRecognizeHandwriting,
            onSendSketchBitmap = toolCb.onSendHandwritingBitmap,
            onClose = closePanel
        )
        KeyboardPanelMode.OCR_CAMERA -> {
            val ctx = LocalContext.current
            InImeCameraPanel(
                mode = InImeCameraMode.OCR_SCAN,
                isProcessing = panel.isProcessingCamera,
                extractedBlocks = panel.cameraExtractedBlocks,
                statusMessage = panel.cameraStatusMessage,
                privacyBlocked = core.isSensitiveField || effectiveIncognito || core.settings.offlinePrivacyMode,
                onProcessFrameBitmap = { bmp -> toolCb.onProcessCameraFrame(InImeCameraMode.OCR_SCAN, bmp) },
                onInsertText = { txt -> panelCb.onQuickShortcutInsert(txt) },
                onClearResult = toolCb.onClearCameraResult,
                onRequestPermissionInApp = {
                    if (!com.example.voice.VoicePermissionActivity.requestCamera(ctx)) {
                        panelCb.onInvokeTool(GboardToolId.SETTINGS)
                    }
                },
                onClose = closePanel
            )
        }
        KeyboardPanelMode.QUICK_SHORTCUTS -> QuickShortcutsDrawer(
            shortcuts = panel.shortcuts,
            onInsertShortcut = {
                runtime.fireKeyFeedback(false, KeyKind.LETTER)
                panelCb.onQuickShortcutInsert(it)
            },
            onClose = closePanel
        )
        else -> {}
    }
}
