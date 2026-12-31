package com.example.ui

import android.graphics.Bitmap
import android.view.View
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.example.ai.AiAssistAction
import com.example.ai.TranslateLanguage
import com.example.ai.TranslateTone
import com.example.data.ClipboardItem
import com.example.data.ClipboardSmartChip
import com.example.data.GboardFeaturePrefs
import com.example.data.GboardToolId
import com.example.data.KeyKind
import com.example.data.KeyboardFieldType
import com.example.data.KeyboardImeAction
import com.example.data.KeyboardSettings
import com.example.data.LatinKeyboardLayout
import com.example.data.OneHandedMode
import com.example.data.SymbolsStart
import com.example.data.TextShortcut
import com.example.engine.KeyBounceFilter
import com.example.engine.KeyboardLanguage
import com.example.engine.TextTransformTools
import com.example.ui.theme.AdaptiveKeyboardMetrics
import com.example.ui.theme.KeyCorners
import com.example.ui.theme.LuminaTokens
import com.example.viewmodel.AiAssistUiState
import com.example.viewmodel.InlineTranslateState
import com.example.viewmodel.KeyboardPanelMode
import com.example.viewmodel.TextEditAction
import com.example.voice.VoiceInputState
import java.io.File

/** Core keyboard configuration, active layers, and hardware flags. */
@Immutable
data class KeyboardCoreState(
    val settings: KeyboardSettings,
    val featurePrefs: GboardFeaturePrefs = GboardFeaturePrefs(),
    val activeLanguage: KeyboardLanguage = KeyboardLanguage.VI,
    val fieldType: KeyboardFieldType = KeyboardFieldType.NORMAL,
    val imeAction: KeyboardImeAction = KeyboardImeAction.NEWLINE,
    val isShifted: Boolean = false,
    val isCapsLock: Boolean = false,
    val isSymbolsLayer: Boolean = false,
    val panelMode: KeyboardPanelMode = KeyboardPanelMode.NONE,
    val isToolbarPinned: Boolean = true,
    val isSensitiveField: Boolean = false,
    val isSelectionActive: Boolean = false,
    val textEditCapabilities: com.example.ime.TextEditCapabilities = com.example.ime.TextEditCapabilities(
        hasText = true,
        hasSelection = isSelectionActive,
        canMoveLeft = true,
        canMoveRight = true,
        canMoveUp = true,
        canMoveDown = true,
        canHome = true,
        canEnd = true,
        canCycleCase = true,
        canWrap = isSelectionActive,
        canBackspace = true,
        canPaste = true,
        canToggleSelect = true
    ),
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val showQuickUndoRedo: Boolean = false,
    val undoHistoryEntries: List<Pair<String, String>> = emptyList(),
    val showAiControls: Boolean = true,
    val isNearBottomDock: Boolean = false,
    val isPhysicalKeyboardAttached: Boolean = false,
    val showKeysWithPhysicalKeyboard: Boolean = false,
    val showProgrammerRow: Boolean = false,
    val safeBottomInsetDp: Dp = 0.dp,
    val isAutoIncognito: Boolean = false,
    val isExamSafeMode: Boolean = false,
    val isAutoExamSafeMode: Boolean = false,
    val examNoticeMessage: String? = null,
    val examStartedAtMs: Long = 0L,
    val activeUnicodeStyle: TextTransformTools.UnicodeStyle? = null
)

/** Suggestions, clipboard preview chips, and language model context. */
@Immutable
data class KeyboardSuggestionState(
    val composingWord: String = "",
    val suggestions: List<String> = emptyList(),
    val aiSuggestions: List<String> = emptyList(),
    val spellFix: String? = null,
    val matchingShortcutExpansion: String? = null,
    val mathResultChip: String? = null,
    val rawKeysChoice: String? = null,
    val emojiPrediction: String? = null,
    val smartComposeChip: String? = null,
    val inlineSuggestionViews: List<View> = emptyList(),
    val freshClipboardChip: String? = null,
    val freshClipboardSmartChips: List<ClipboardSmartChip> = emptyList(),
    val freshClipboardIsImage: Boolean = false,
    val lastDeletedWordUndo: String? = null,
    val isFetchingAiSuggestions: Boolean = false,
    val learnedWords: Map<String, Int> = emptyMap(),
    val personalBigrams: Map<String, Map<String, Int>> = emptyMap(),
    val learnedWordsProvider: (() -> Map<String, Int>)? = null,
    val personalBigramsProvider: (() -> Map<String, Map<String, Int>>)? = null,
    val lastCommittedWord: String = ""
)

/** Data displayed inside secondary keyboard panels (AI, Translate, Emoji, Clipboard, OCR, Handwriting). */
@Immutable
data class KeyboardPanelState(
    val aiAssistState: AiAssistUiState = AiAssistUiState.Idle,
    val aiPromptText: String = "",
    val isAiPromptActive: Boolean = false,
    val smartReplies: List<String> = emptyList(),
    val inlineTranslateState: InlineTranslateState = InlineTranslateState(),
    val voiceState: VoiceInputState = VoiceInputState.Idle,
    val recentEmojis: List<String> = emptyList(),
    val emojiKitchenFavorites: List<String> = emptyList(),
    val shortcuts: List<TextShortcut> = emptyList(),
    val clipboardItems: List<ClipboardItem> = emptyList(),
    val customStickers: List<String> = emptyList(),
    val customGifs: List<String> = emptyList(),
    val isRecognizingHandwriting: Boolean = false,
    val handwritingStatus: String? = null,
    val isProcessingCamera: Boolean = false,
    val cameraExtractedBlocks: List<String> = emptyList(),
    val cameraStatusMessage: String? = null,
    val clipboardEditItemId: String? = null,
    val clipboardEditText: String = "",
    val isClipboardEditActive: Boolean = false,
    val emojiSearchQuery: String = "",
    val isEmojiSearchActive: Boolean = false,
    val activeExpressionTab: ExpressionTab = ExpressionTab.EMOJI,
    val webSearchQuery: String = "",
    val isWebSearchInputActive: Boolean = false,
    val webLookupState: com.example.engine.WebLookupUiState = com.example.engine.WebLookupUiState.Idle
)

/** Top-level immutable state container passed into [LuminaKeyboard]. */
@Immutable
data class KeyboardUiState(
    val core: KeyboardCoreState,
    val suggestion: KeyboardSuggestionState = KeyboardSuggestionState(),
    val panel: KeyboardPanelState = KeyboardPanelState()
)

/** Key typing, editing, layer switching, and haptic/sound feedback callbacks. */
@Immutable
class KeyboardTypingCallbacks(
    val onCharKey: (Char) -> Unit = {},
    val onCharKeyWithOffset: (Char, Float, Float) -> Unit = { ch, _, _ -> onCharKey(ch) },
    val onPunctuationKey: (String) -> Unit = {},
    val onDirectAccent: (Char) -> Unit = {},
    val onGlideWord: (List<String>) -> Unit = {},
    val onBackspace: () -> Unit = {},
    val onBackspaceRepeat: () -> Unit = onBackspace,
    val onSwipeDeletePreview: (Int) -> Unit = {},
    val onDeleteWords: (Int) -> Unit = {},
    val onUndo: () -> Unit = {},
    val onRedo: () -> Unit = {},
    val onRestoreUndoEntry: (String) -> Unit = {},
    val onSpace: () -> Unit = {},
    val onCursorMove: (Int) -> Unit = {},
    val onCursorMove2D: (Int, Int) -> Unit = { dx, _ -> onCursorMove(dx) },
    val onEnter: () -> Unit = {},
    val onShift: () -> Unit = {},
    val onCancelShift: () -> Unit = {},
    val onToggleSymbols: () -> Unit = {},
    val onExitSymbols: (() -> Unit)? = null,
    val onToggleInputMethod: () -> Unit = {},
    val onCycleLanguage: () -> Unit = {},
    val onSwitchInputMethodPicker: () -> Unit = {},
    val onSelectLanguage: (KeyboardLanguage) -> Unit = {},
    val onToggleKatakana: () -> Unit = {},
    val onProgrammerKey: (String) -> Unit = { onPunctuationKey(it) },
    val onPlayKeySound: () -> Unit = {},
    val onTriggerHaptic: ((Boolean, KeyKind) -> Unit)? = null
)

/** Toolbar, panel navigation, floating/resize controls, and emoji/suggestion actions. */
@Immutable
class KeyboardPanelCallbacks(
    val onInvokeTool: (GboardToolId) -> Unit = {},
    val onTogglePinTool: (GboardToolId) -> Unit = {},
    val onUpdateToolbarLayout: (List<GboardToolId>, List<GboardToolId>) -> Unit = { _, _ -> },
    val onSelectPanel: (KeyboardPanelMode) -> Unit = {},
    val onSetOneHanded: (OneHandedMode) -> Unit = {},
    val onMergeSplitKeyboard: () -> Unit = {},
    val onToggleFloating: () -> Unit = {},
    val onFloatingDragDelta: (Float, Float) -> Unit = { _, _ -> },
    val onFloatingWidthDelta: (Float) -> Unit = {},
    val onFloatingCornerResize: (Float, Float, Boolean, Boolean) -> Unit = { _, _, _, _ -> },
    val onFloatingDragEnd: () -> Unit = {},
    val onResetFloatingSize: () -> Unit = {},
    val onHeightScaleChange: (Float) -> Unit = {},
    val onBottomLiftChange: (Int) -> Unit = {},
    val onToggleKeysWithPhysicalKeyboard: () -> Unit = {},
    val onSetGlobalSkinTone: (String) -> Unit = {},
    val onToggleEmojiKitchenFavorite: (String) -> Unit = {},
    val onSelectUnicodeStyle: (TextTransformTools.UnicodeStyle?) -> Unit = {},
    val onVoiceToggle: () -> Unit = {},
    val onSuggestionClick: (String) -> Unit = {},
    val onBlockSuggestion: (String) -> Unit = {},
    val onEmojiClick: (String) -> Unit = {},
    val onTextSymbolClick: (String) -> Unit = onEmojiClick,
    val onToggleExamSafeMode: () -> Unit = {},
    val onSendMedia: ((File, String, String) -> Unit)? = null,
    val onQuickShortcutInsert: (String) -> Unit = {},
    val onStartEmojiSearch: (ExpressionTab) -> Unit = {},
    val onCloseEmojiSearch: () -> Unit = {},
    val onClearEmojiSearch: () -> Unit = {},
    val onSelectExpressionTab: (ExpressionTab) -> Unit = {}
)

/** Clipboard panel and fresh clipboard bar actions. */
@Immutable
class KeyboardClipboardCallbacks(
    val onClipboardPaste: (String) -> Unit = {},
    val onClipboardPasteImage: ((ClipboardItem) -> Unit)? = null,
    val onClipboardTogglePin: (String) -> Unit = {},
    val onClipboardDelete: (String) -> Unit = {},
    val onClipboardBulkPin: (Set<String>) -> Unit = {},
    val onClipboardBulkDelete: (Set<String>) -> Unit = {},
    val onClipboardAddManual: (String) -> Unit = {},
    val onClipboardPinCurrentSelection: (() -> Unit)? = null,
    val onClipboardClearUnpinned: () -> Unit = {},
    val onClipboardToggleEnabled: (Boolean) -> Unit = {},
    val onPasteFreshClipboard: () -> Unit = {},
    val onPasteSmartClipboardPayload: ((String) -> Unit)? = null,
    val onDismissFreshClipboard: (() -> Unit)? = null,
    val onClipboardStartEdit: (ClipboardItem?) -> Unit = {},
    val onClipboardCancelEdit: () -> Unit = {},
    val onClipboardSaveEdit: (Boolean) -> Unit = {},
    val onClipboardClearEdit: () -> Unit = {}
)

/** Text editing, Translate, Handwriting, Camera OCR, and AI assistant callbacks. */
@Immutable
class KeyboardToolCallbacks(
    val onTextEditAction: (TextEditAction) -> Unit = {},
    val onTranslateSelectSource: (TranslateLanguage) -> Unit = {},
    val onTranslateSelectTarget: (TranslateLanguage) -> Unit = {},
    val onTranslateSelectTone: (TranslateTone) -> Unit = {},
    val onTranslateSwap: () -> Unit = {},
    val onTranslateInsert: () -> Unit = {},
    val onTranslateClear: () -> Unit = {},
    val onRecognizeHandwriting: (Bitmap) -> Unit = {},
    val onSendHandwritingBitmap: ((Bitmap) -> Unit)? = null,
    val onProcessCameraFrame: (InImeCameraMode, Bitmap) -> Unit = { _, _ -> },
    val onClearCameraResult: () -> Unit = {},
    val onActivateAiPrompt: () -> Unit = {},
    val onClearAiPrompt: () -> Unit = {},
    val onRunAiAction: (AiAssistAction) -> Unit = {},
    val onRunCustomAiEdit: (String) -> Unit = {},
    val onRegenerateAi: (() -> Unit)? = null,
    val onInsertSmartReply: ((String) -> Unit)? = null,
    val onQuickAiFix: () -> Unit = {},
    val onApplyAiResult: () -> Unit = {},
    val onCopyAiResult: (String) -> Unit = {},
    val onDismissAi: () -> Unit = {},
    val onActivateWebSearchInput: () -> Unit = {},
    val onWebSearchSubmit: () -> Unit = {},
    val onWebSearchClear: () -> Unit = {},
    val onWebOpenArticle: (String) -> Unit = {},
    val onWebBackToResults: () -> Unit = {},
    val onWebInsertText: (String) -> Unit = {},
    val onWebOpenExternal: (String) -> Unit = {}
)

/** Top-level callback container passed into [LuminaKeyboard]. */
@Immutable
class KeyboardCallbacks(
    val typing: KeyboardTypingCallbacks = KeyboardTypingCallbacks(),
    val panel: KeyboardPanelCallbacks = KeyboardPanelCallbacks(),
    val clipboard: KeyboardClipboardCallbacks = KeyboardClipboardCallbacks(),
    val tools: KeyboardToolCallbacks = KeyboardToolCallbacks()
)

/** Internal computed layout/visual metrics shared across sub-composables without bloating lambda captures. */
@Immutable
internal data class KeyboardLayoutSpec(
    val isFloating: Boolean,
    val oneHanded: OneHandedMode,
    val scale: Float,
    val space: DpSize,
    val compactBar: Boolean,
    val landscape: AdaptiveKeyboardMetrics?,
    val keyHeight: Dp,
    val keyFontFamily: FontFamily,
    val keyFontWeight: FontWeight,
    val keyFontScale: Float,
    val keyLetterSpacingSp: Float,
    val hintScale: Float,
    val showHintLabels: Boolean,
    val corners: KeyCorners,
    val keyCorner: Dp,
    val keyHorizPad: Dp,
    val keyVertPad: Dp,
    val effectiveShowPopup: Boolean,
    val glideTrailColor: Color,
    val latinLayout: LatinKeyboardLayout,
    val symbolsStart: SymbolsStart,
    val containerShape: RoundedCornerShape,
    val bottomLift: Dp,
    val bedTokens: LuminaTokens,
    val stripTokens: LuminaTokens,
    val slimBar: Boolean,
    val keysHidden: Boolean,
    val toolPrefs: GboardFeaturePrefs,
    val fullPanel: Boolean,
    val keepStrip: Boolean,
    val stripHeight: Float
)

/** Internal mutable runtime holders scoped to a single [LuminaKeyboard] composition. */
@Stable
internal class KeyboardRuntimeState(
    val symbolSubPage: MutableIntState,
    val activePopupState: MutableState<KeyPopupOverlayState?>,
    val swipeDeleteWords: MutableIntState,
    val containerLeftInRoot: MutableFloatState,
    val containerTopInRoot: MutableFloatState,
    val containerWidthPx: MutableFloatState,
    val containerHeightPx: MutableFloatState,
    val gridHeightPx: MutableIntState,
    val keyBoundsMap: KeyBoundsMap,
    val rollover: KeyRolloverController,
    val rolloverController: KeyRolloverController?,
    val glidePoints: SnapshotStateList<Offset>,
    val glideLetters: SnapshotStateList<Char>,
    val isGliding: MutableState<Boolean>,
    val menuRequest: MutableState<ImeOverlayMenuRequest?>,
    val menuController: ImeOverlayMenuController,
    val emojiQuickMenu: MutableState<EmojiQuickMenuState?>,
    val lightboxImageItem: MutableState<ClipboardItem?>,
    val toolsDrag: ToolsDragCoordinator,
    val bounceFilter: KeyBounceFilter,
    val dismissOwnedPopup: (Any) -> Unit,
    val fireKeyFeedback: (Boolean, KeyKind) -> Unit
)
