package com.example.ui

import com.example.data.isToolHidden
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Shortcut
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BackHand
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Height
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.VerticalSplit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.ClipboardSmartChip
import com.example.data.GboardFeaturePrefs
import com.example.data.GboardToolId
import com.example.data.OneHandedMode
import com.example.data.orderedTools
import com.example.engine.QuickUndoBanner
import com.example.engine.TextTransformTools
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LuminaMotion
import com.example.ui.theme.keySp
import com.example.ui.theme.photoTextStyle
import com.example.viewmodel.KeyboardPanelMode
import com.example.voice.VoiceInputState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class TopStripCenterMode {
    VOICE_STATUS,
    SWIPE_DELETE,
    BLOCK_CONFIRM,
    EXAM_NOTICE,
    QUICK_UNDO_REDO,
    FRESH_CLIPBOARD,
    INLINE_AUTOFILL,
    UNICODE_STYLE,
    EXAM_BADGE,
    PINNED_TOOLS,
    SUGGESTIONS
}

/** Hoàn tác và Làm lại tự hiện trên thanh trên khi xóa đoạn dài nên không hiện trong bộ công cụ nhanh. */
internal fun GboardToolId.isExcludedFromQuickTools(): Boolean =
    this == GboardToolId.UNDO || this == GboardToolId.REDO

@androidx.compose.runtime.Immutable
internal data class SuggestionSlot(
    val text: String,
    val isShortcut: Boolean = false,
    val isSpellFix: Boolean = false,
    val isAi: Boolean = false,
    val isRaw: Boolean = false,
    val isEmoji: Boolean = false
)

internal fun GboardToolId.icon(): ImageVector = when (this) {
    GboardToolId.CLIPBOARD -> Icons.Outlined.ContentPaste
    GboardToolId.TRANSLATE -> Icons.Outlined.Translate
    GboardToolId.AI_ASSIST -> Icons.Outlined.EditNote
    GboardToolId.TEXT_EDIT -> Icons.Outlined.OpenWith
    GboardToolId.OCR_SCAN -> Icons.Outlined.DocumentScanner
    GboardToolId.UNDO -> Icons.AutoMirrored.Outlined.Undo
    GboardToolId.REDO -> Icons.AutoMirrored.Outlined.Redo
    GboardToolId.ONE_HANDED -> Icons.Outlined.BackHand
    GboardToolId.FLOATING -> Icons.Outlined.PictureInPictureAlt
    GboardToolId.SPLIT -> Icons.Outlined.VerticalSplit
    GboardToolId.RESIZE -> Icons.Outlined.Height
    GboardToolId.NUMPAD -> Icons.Outlined.Dialpad
    GboardToolId.HANDWRITING -> Icons.Outlined.Draw
    GboardToolId.QUICK_SHORTCUTS -> Icons.AutoMirrored.Outlined.Shortcut
    GboardToolId.INCOGNITO -> Icons.Outlined.Shield
    GboardToolId.EXAM_MODE -> Icons.Outlined.VerifiedUser
    GboardToolId.SETTINGS -> Icons.Outlined.Settings
}

/**
 * Thanh trên cao 54 dp: nút công cụ bên trái, gợi ý hoặc công cụ đã ghim ở giữa, mic hoặc hoàn tác bên phải.
 * Ở giữa lần lượt ưu tiên: báo số từ sắp xóa, xác nhận ẩn gợi ý, nội dung vừa sao chép, tự điền, rồi gợi ý.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TopStrip(
    panelMode: KeyboardPanelMode,
    showToolbarTools: Boolean,
    featurePrefs: GboardFeaturePrefs,
    oneHandedMode: OneHandedMode,
    incognitoMode: Boolean,
    isAutoIncognito: Boolean = false,
    isSensitiveField: Boolean,
    showAiControls: Boolean,
    swipeDeleteCount: Int,
    freshClipboardChip: String?,
    freshClipboardSmartChips: List<ClipboardSmartChip> = emptyList(),
    freshClipboardIsImage: Boolean,
    canUndo: Boolean,
    canRedo: Boolean = false,
    showQuickUndoRedo: Boolean = false,
    quickUndoBanner: QuickUndoBanner = QuickUndoBanner.HIDDEN,
    undoHistoryEntries: List<Pair<String, String>> = emptyList(),
    lastDeletedWordUndo: String?,
    smartComposeChip: String? = null,
    inlineSuggestionViews: List<View> = emptyList(),
    suggestions: List<SuggestionSlot>,
    isFetchingAi: Boolean,
    voiceState: VoiceInputState,
    voiceLanguageLabel: String = "",
    toolsDrag: ToolsDragCoordinator? = null,
    onUpdateToolbarLayout: (List<GboardToolId>, List<GboardToolId>) -> Unit = { _, _ -> },
    onDragHaptic: () -> Unit = {},
    onToggleToolsGrid: () -> Unit,
    onInvokeTool: (GboardToolId) -> Unit,
    onSuggestionClick: (String) -> Unit,
    onEmojiPredictionLongPress: (String) -> Unit = {},
    onBlockSuggestion: (String) -> Unit,
    onPasteFreshClipboard: () -> Unit,
    onPasteSmartClipboardPayload: ((String) -> Unit)? = null,
    onDismissFreshClipboard: (() -> Unit)? = null,
    onUndo: () -> Unit,
    onRedo: () -> Unit = {},
    onRestoreUndoEntry: (String) -> Unit = {},
    onQuickAiFix: () -> Unit = {},
    onVoiceToggle: () -> Unit,
    activeUnicodeStyle: TextTransformTools.UnicodeStyle? = null,
    onSelectUnicodeStyle: (TextTransformTools.UnicodeStyle?) -> Unit = {},
    isExamSafeMode: Boolean = false,
    examNoticeMessage: String? = null,
    examStartedAtMs: Long = 0L,
    onToggleExamSafeMode: () -> Unit = {},
    heightDp: Float = 54f,
    slotCount: Int = 3,
    modifier: Modifier = Modifier
) {
    val menu = LocalImeOverlayMenuController.current
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    val reduce = LocalReduceMotion.current
    var pendingBlockSuggestion by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(panelMode, suggestions) {
        val pending = pendingBlockSuggestion
        if (pending != null && (panelMode != KeyboardPanelMode.NONE || suggestions.none { it.text == pending })) {
            pendingBlockSuggestion = null
        }
    }

    val isPanelOpen = panelMode != KeyboardPanelMode.NONE
    val pinnedTools = remember(featurePrefs.pinnedToolbarTools, featurePrefs.keys.hiddenTools, showAiControls, isExamSafeMode) {
        val raw = featurePrefs.pinnedToolbarTools
            .mapNotNull { runCatching { GboardToolId.valueOf(it) }.getOrNull() }
            .filterNot { it.isExcludedFromQuickTools() }
            .filterNot { featurePrefs.isToolHidden(it) }
            .filter { showAiControls || (it != GboardToolId.AI_ASSIST && it != GboardToolId.TRANSLATE) }
            .filter { !isExamSafeMode || !com.example.ime.ExamSafeGuard.isToolBlockedInExam(it) }
            .take(4)
        if (raw.isNotEmpty()) {
            raw
        } else if (isExamSafeMode) {
            listOf(GboardToolId.TEXT_EDIT, GboardToolId.NUMPAD, GboardToolId.RESIZE, GboardToolId.EXAM_MODE)
        } else {
            listOf(
                GboardToolId.CLIPBOARD,
                GboardToolId.TEXT_EDIT,
                GboardToolId.ONE_HANDED,
                GboardToolId.FLOATING
            )
        }
    }

    val effectiveIncognito = incognitoMode || isAutoIncognito
    val stripModifier = modifier
        .fillMaxWidth()
        .height(heightDp.dp)
        .background(tokens.strip)
        .onGloballyPositioned { coords ->
            toolsDrag?.registerStripBounds(coords.boundsInRoot())
        }
        .padding(horizontal = 5.dp)
        .testTag("gboard_top_strip")

    Row(
        modifier = stripModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // Left: strictly 48dp [⊞] / [←] (with subtle auto-incognito shield indicator when active)
        Box(
            modifier = Modifier
                .width(48.dp)
                .fillMaxHeight()
                .clip(CircleShape)
                .combinedClickable(onClick = onToggleToolsGrid)
                .testTag("gboard_tools_grid_button"),
            contentAlignment = Alignment.Center
        ) {
            StripDisc(
                icon = when {
                    isPanelOpen -> Icons.AutoMirrored.Outlined.ArrowBack
                    effectiveIncognito -> Icons.Outlined.Shield
                    else -> Icons.Outlined.Apps
                },
                contentDescription = when {
                    isPanelOpen -> "Quay lại bàn phím"
                    isAutoIncognito -> "Đang bật ẩn danh tự động — mở công cụ"
                    incognitoMode -> "Đang bật ẩn danh — mở công cụ"
                    else -> "Bảng công cụ"
                },
                size = heightDp,
                fill = if (!isPanelOpen && effectiveIncognito) colors.primaryContainer else tokens.round,
                tint = if (!isPanelOpen && effectiveIncognito) colors.onPrimaryContainer else tokens.ink
            )
        }

        // Center area — chỉ crossfade khi đổi chế độ; giữ ổn định SUGGESTIONS ~280ms khi gõ/xóa nhanh để không chớp.
        val isVoiceActive = voiceState is VoiceInputState.Listening || voiceState is VoiceInputState.Error
        val isMainOrNumpad = panelMode == KeyboardPanelMode.NONE || panelMode == KeyboardPanelMode.NUMPAD
        val hasEphemeralOtp = freshClipboardSmartChips.any { it.isEphemeralSensitive }
        val showFreshClipboard = !isExamSafeMode &&
            (hasEphemeralOtp || featurePrefs.clipboardHistoryEnabled) &&
            (!freshClipboardChip.isNullOrBlank() || freshClipboardSmartChips.isNotEmpty())
        val showInlineAutofill = inlineSuggestionViews.isNotEmpty() && isMainOrNumpad && !isExamSafeMode
        val effectiveQuickBanner = when {
            quickUndoBanner != QuickUndoBanner.HIDDEN -> quickUndoBanner
            showQuickUndoRedo && (canUndo || !lastDeletedWordUndo.isNullOrBlank()) -> QuickUndoBanner.UNDO
            showQuickUndoRedo && canRedo -> QuickUndoBanner.REDO
            else -> QuickUndoBanner.HIDDEN
        }
        val rawCenterMode = when {
            panelMode == KeyboardPanelMode.TOOLS_GRID -> TopStripCenterMode.PINNED_TOOLS
            isVoiceActive && panelMode == KeyboardPanelMode.NONE -> TopStripCenterMode.VOICE_STATUS
            swipeDeleteCount > 0 -> TopStripCenterMode.SWIPE_DELETE
            pendingBlockSuggestion != null -> TopStripCenterMode.BLOCK_CONFIRM
            !examNoticeMessage.isNullOrBlank() -> TopStripCenterMode.EXAM_NOTICE
            effectiveQuickBanner != QuickUndoBanner.HIDDEN && panelMode == KeyboardPanelMode.NONE -> TopStripCenterMode.QUICK_UNDO_REDO
            isSensitiveField && showInlineAutofill -> TopStripCenterMode.INLINE_AUTOFILL
            showFreshClipboard && (isMainOrNumpad || !hasEphemeralOtp) -> TopStripCenterMode.FRESH_CLIPBOARD
            showInlineAutofill -> TopStripCenterMode.INLINE_AUTOFILL
            activeUnicodeStyle != null && panelMode == KeyboardPanelMode.NONE &&
                (showToolbarTools || (suggestions.isEmpty() && smartComposeChip.isNullOrBlank())) -> TopStripCenterMode.UNICODE_STYLE
            isExamSafeMode && panelMode == KeyboardPanelMode.NONE &&
                (showToolbarTools || (suggestions.isEmpty() && smartComposeChip.isNullOrBlank())) -> TopStripCenterMode.EXAM_BADGE
            showToolbarTools || (suggestions.isEmpty() && smartComposeChip.isNullOrBlank()) -> TopStripCenterMode.PINNED_TOOLS
            else -> TopStripCenterMode.SUGGESTIONS
        }
        var stableCenterMode by remember { mutableStateOf(rawCenterMode) }
        LaunchedEffect(rawCenterMode, showToolbarTools) {
            if (stableCenterMode == TopStripCenterMode.SUGGESTIONS &&
                rawCenterMode == TopStripCenterMode.PINNED_TOOLS &&
                !showToolbarTools
            ) {
                delay(280L)
            }
            stableCenterMode = rawCenterMode
        }
        val centerMode = if (
            stableCenterMode == TopStripCenterMode.SUGGESTIONS &&
            rawCenterMode == TopStripCenterMode.PINNED_TOOLS &&
            !showToolbarTools
        ) {
            TopStripCenterMode.SUGGESTIONS
        } else {
            rawCenterMode
        }
        AnimatedContent(
            targetState = centerMode,
            transitionSpec = { LuminaMotion.imeStripTransform(reduce) },
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            label = "top_strip_center_mode"
        ) { mode ->
            when (mode) {
                TopStripCenterMode.VOICE_STATUS -> {
                    val isError = voiceState is VoiceInputState.Error
                    val rmsDb = (voiceState as? VoiceInputState.Listening)?.rmsDb ?: 0f
                    val voiceText = when (voiceState) {
                        is VoiceInputState.Listening -> voiceState.partialText.ifBlank {
                            if (voiceLanguageLabel.isNotBlank()) "Đang nghe $voiceLanguageLabel..."
                            else "Đang nghe..."
                        }
                        is VoiceInputState.Error -> voiceState.message
                        VoiceInputState.Idle -> ""
                    }
                    val tailScroll = rememberScrollState()
                    LaunchedEffect(voiceText, tailScroll.maxValue) {
                        if (!isError && tailScroll.maxValue > 0) {
                            tailScroll.scrollTo(tailScroll.maxValue)
                        }
                    }
                    val levelNorm = ((rmsDb + 2f) / 12f).coerceIn(0.15f, 1f)
                    val contentTint = if (isError) colors.onErrorContainer else colors.onPrimaryContainer
                    Surface(
                        onClick = onVoiceToggle,
                        shape = RoundedCornerShape(16.dp),
                        color = if (isError) colors.errorContainer else colors.primaryContainer.copy(alpha = 0.88f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (heightDp < 44f) 30.dp else 34.dp)
                            .padding(horizontal = 4.dp)
                            .testTag("gboard_voice_status_pill")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!isError) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.testTag("voice_live_waveform")
                                ) {
                                    val bar1 = (5f + 7f * (levelNorm * 0.75f)).dp
                                    val bar2 = (6f + 10f * levelNorm).dp
                                    val bar3 = (5f + 8f * (levelNorm * 0.85f)).dp
                                    Box(Modifier.width(2.5.dp).height(bar1).clip(CircleShape).background(contentTint))
                                    Box(Modifier.width(2.5.dp).height(bar2).clip(CircleShape).background(contentTint))
                                    Box(Modifier.width(2.5.dp).height(bar3).clip(CircleShape).background(contentTint))
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                    .drawWithContent {
                                        drawContent()
                                        if (tailScroll.value > 2) {
                                            drawRect(
                                                brush = Brush.horizontalGradient(
                                                    0f to Color.Transparent,
                                                    0.14f to Color.Black,
                                                    1f to Color.Black
                                                ),
                                                blendMode = BlendMode.DstIn
                                            )
                                        }
                                    },
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = voiceText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = contentTint,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .horizontalScroll(tailScroll)
                                        .testTag("voice_live_tail_text")
                                )
                            }
                        }
                    }
                }

                TopStripCenterMode.SWIPE_DELETE -> {
                    Surface(
                        shape = CircleShape,
                        color = colors.errorContainer,
                        modifier = Modifier.height(34.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Thả tay để xóa $swipeDeleteCount từ",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onErrorContainer
                            )
                        }
                    }
                }

                TopStripCenterMode.BLOCK_CONFIRM -> {
                    val wordToBlock = pendingBlockSuggestion.orEmpty()
                    Box(Modifier.fillMaxSize().testTag("gboard_block_suggestion_confirm"), contentAlignment = Alignment.Center) {
                        Box(Modifier.fillMaxWidth().height(36.dp).background(colors.errorContainer, CircleShape))
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = colors.onErrorContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Ẩn \"$wordToBlock\"?",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onErrorContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 4.dp).weight(1f)
                            )
                            TouchTarget(
                                onClick = {
                                    onBlockSuggestion(wordToBlock)
                                    pendingBlockSuggestion = null
                                },
                                visual = Modifier.background(colors.error)
                            ) {
                                Text(
                                    text = "Xóa",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onError,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            TouchTarget(
                                onClick = { pendingBlockSuggestion = null },
                                visual = Modifier.background(colors.surface.copy(alpha = 0.72f))
                            ) {
                                Text(
                                    text = "Hủy",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                TopStripCenterMode.EXAM_NOTICE -> {
                    Surface(
                        shape = CircleShape,
                        color = colors.primaryContainer,
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("top_strip_exam_notice")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = examNoticeMessage.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                TopStripCenterMode.QUICK_UNDO_REDO -> {
                    // Gboard-style centered single pill: ONLY Undo first; tapping Undo switches in-place to ONLY Redo.
                    val isRedoMode = effectiveQuickBanner == QuickUndoBanner.REDO
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        TouchTarget(
                            onClick = { if (isRedoMode) onRedo() else onUndo() },
                            onLongClick = if (!isRedoMode && undoHistoryEntries.isNotEmpty()) {
                                {
                                    menu?.show(
                                        ImeOverlayMenuRequest(
                                            "Hoàn tác về",
                                            undoHistoryEntries.take(8).map { (label, snapshot) ->
                                                ImeOverlayMenuItem(
                                                    label,
                                                    subtitle = snapshot.take(40),
                                                    icon = Icons.Outlined.History
                                                ) { onRestoreUndoEntry(snapshot) }
                                            }
                                        )
                                    )
                                }
                            } else {
                                null
                            },
                            modifier = Modifier.testTag(
                                if (isRedoMode) "gboard_redo_quick_button" else "gboard_undo_quick_button"
                            ),
                            visual = Modifier
                                .height(36.dp)
                                .background(colors.secondaryContainer, CircleShape)
                                .border(1.dp, colors.outlineVariant.copy(alpha = 0.55f), CircleShape)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    imageVector = if (isRedoMode) Icons.AutoMirrored.Outlined.Redo else Icons.AutoMirrored.Outlined.Undo,
                                    contentDescription = if (isRedoMode) "Làm lại" else "Hoàn tác",
                                    tint = colors.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isRedoMode) "Làm lại" else "Hoàn tác",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSecondaryContainer,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                TopStripCenterMode.FRESH_CLIPBOARD -> {
                    val showDismissMenu = {
                        val dismiss = onDismissFreshClipboard
                        if (dismiss != null) {
                            menu?.show(
                                ImeOverlayMenuRequest(
                                    "Bảng nhớ",
                                    listOf(
                                        ImeOverlayMenuItem(
                                            "Ẩn gợi ý bảng nhớ",
                                            icon = Icons.Outlined.DeleteOutline,
                                            isDestructive = true
                                        ) { dismiss() }
                                    )
                                )
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        val fullLabel = freshClipboardChip.orEmpty()
                        val extraSmartChips = if (!freshClipboardIsImage && onPasteSmartClipboardPayload != null) {
                            freshClipboardSmartChips.take(3)
                        } else {
                            emptyList()
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // ALWAYS show full copied text/image chip FIRST — never replaced by a smart sub-chip
                            if (fullLabel.isNotBlank()) {
                                TouchTarget(
                                    onClick = onPasteFreshClipboard,
                                    onLongClick = showDismissMenu,
                                    modifier = Modifier.testTag("gboard_fresh_clipboard_chip"),
                                    visual = Modifier
                                        .widthIn(max = if (extraSmartChips.isEmpty()) 232.dp else 178.dp)
                                        .height(34.dp)
                                        .background(tokens.key)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (freshClipboardIsImage) Icons.Outlined.Image else Icons.Outlined.ContentPaste,
                                            contentDescription = "Dán từ bảng nhớ (nhấn giữ để ẩn)",
                                            tint = tokens.ink,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = fullLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = tokens.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            extraSmartChips.forEachIndexed { idx, chip ->
                                TouchTarget(
                                    onClick = { onPasteSmartClipboardPayload?.invoke(chip.pastePayload) },
                                    onLongClick = showDismissMenu,
                                    modifier = Modifier.testTag("gboard_smart_clip_chip_$idx"),
                                    visual = Modifier
                                        .height(32.dp)
                                        .widthIn(max = 156.dp)
                                        .background(colors.secondaryContainer.copy(alpha = 0.85f))
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = chip.chipLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onSecondaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                TopStripCenterMode.INLINE_AUTOFILL -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .horizontalScroll(rememberScrollState())
                            .testTag("gboard_inline_autofill_strip"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        inlineSuggestionViews.forEachIndexed { idx, view ->
                            AndroidView(
                                factory = {
                                    (view.parent as? ViewGroup)?.removeView(view)
                                    view
                                },
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("inline_autofill_chip_$idx")
                            )
                        }
                    }
                }

                TopStripCenterMode.UNICODE_STYLE -> {
                    val currentStyle = activeUnicodeStyle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (currentStyle != null) {
                            TouchTarget(
                                onClick = {
                                    menu?.show(
                                        ImeOverlayMenuRequest(
                                            title = "Đổi kiểu chữ đang gõ",
                                            items = buildList {
                                                add(
                                                    ImeOverlayMenuItem(
                                                        label = "Chữ thường (Tắt)",
                                                        subtitle = "Quay lại gõ bình thường",
                                                        selected = false
                                                    ) { onSelectUnicodeStyle(null) }
                                                )
                                                TextTransformTools.UnicodeStyle.entries.forEach { style ->
                                                    add(
                                                        ImeOverlayMenuItem(
                                                            label = style.sample,
                                                            subtitle = style.label,
                                                            selected = style == currentStyle
                                                        ) { onSelectUnicodeStyle(style) }
                                                    )
                                                }
                                            }
                                        )
                                    )
                                },
                                modifier = Modifier.testTag("top_strip_unicode_style_switcher"),
                                visual = Modifier
                                    .height(34.dp)
                                    .background(colors.primaryContainer, RoundedCornerShape(17.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, end = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = currentStyle.sample,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.ArrowDropDown,
                                        contentDescription = "Đổi kiểu chữ Unicode",
                                        tint = colors.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            TouchTarget(
                                onClick = { onSelectUnicodeStyle(null) },
                                modifier = Modifier.testTag("top_strip_unicode_style_off"),
                                visual = Modifier
                                    .size(34.dp)
                                    .background(tokens.key, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Tắt kiểu chữ Unicode",
                                    tint = tokens.ink,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                TopStripCenterMode.EXAM_BADGE -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TouchTarget(
                            onClick = { onInvokeTool(GboardToolId.TEXT_EDIT) },
                            modifier = Modifier.testTag("top_strip_exam_cursor_shortcut"),
                            visual = Modifier
                                .size(34.dp)
                                .background(tokens.key, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OpenWith,
                                contentDescription = "Con trỏ",
                                tint = tokens.ink,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        var examElapsedMs by remember(examStartedAtMs, isExamSafeMode) {
                            mutableLongStateOf(
                                if (examStartedAtMs > 0L) {
                                    (SystemClock.elapsedRealtime() - examStartedAtMs).coerceAtLeast(0L)
                                } else {
                                    0L
                                }
                            )
                        }
                        LaunchedEffect(isExamSafeMode, examStartedAtMs, featurePrefs.examShowTimerEnabled) {
                            if (!isExamSafeMode || !featurePrefs.examShowTimerEnabled || examStartedAtMs <= 0L) {
                                return@LaunchedEffect
                            }
                            while (true) {
                                examElapsedMs = (SystemClock.elapsedRealtime() - examStartedAtMs).coerceAtLeast(0L)
                                delay(1000L)
                            }
                        }
                        val examBadgeText = if (featurePrefs.examShowTimerEnabled && examStartedAtMs > 0L) {
                            "Chế độ thi ${com.example.ime.ExamSafeGuard.formatElapsedExamTimer(examElapsedMs)}"
                        } else {
                            "Chế độ thi"
                        }
                        Surface(
                            shape = RoundedCornerShape(17.dp),
                            color = colors.primaryContainer,
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("top_strip_exam_safe_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.VerifiedUser,
                                    contentDescription = "Chế độ thi an toàn đang bật",
                                    tint = colors.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = examBadgeText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onPrimaryContainer,
                                    maxLines = 1
                                )
                            }
                        }
                        TouchTarget(
                            onClick = {
                                if (menu != null) {
                                    menu.show(
                                        ImeOverlayMenuRequest(
                                            title = "Tắt chế độ thi",
                                            items = listOf(
                                                ImeOverlayMenuItem(
                                                    label = "Tiếp tục thi",
                                                    icon = Icons.Outlined.VerifiedUser,
                                                    onClick = {}
                                                ),
                                                ImeOverlayMenuItem(
                                                    label = "Tắt chế độ thi",
                                                    icon = Icons.Outlined.Close,
                                                    isDestructive = true,
                                                    onClick = onToggleExamSafeMode
                                                )
                                            )
                                        )
                                    )
                                } else {
                                    onToggleExamSafeMode()
                                }
                            },
                            modifier = Modifier.testTag("top_strip_exam_safe_off"),
                            visual = Modifier
                                .size(34.dp)
                                .background(tokens.key, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Tắt chế độ thi",
                                tint = tokens.ink,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                TopStripCenterMode.PINNED_TOOLS -> {
                    val scope = rememberCoroutineScope()
                    val density = LocalDensity.current
                    val dragCancelSlopPx = with(density) { 12.dp.toPx() }
                    val currentPinned by rememberUpdatedState(pinnedTools)
                    val currentOrder by rememberUpdatedState(featurePrefs.orderedTools())
                    val currentUpdateLayout by rememberUpdatedState(onUpdateToolbarLayout)
                    val currentInvoke by rememberUpdatedState(onInvokeTool)
                    val currentHaptic by rememberUpdatedState(onDragHaptic)
                    val touchResetEpoch = LocalTouchResetEpoch.current

                    // 4 Pinned Tools mathematically centered between symmetric 48dp edge slots
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        pinnedTools.forEachIndexed { slotIndex, tool ->
                            val isActive = isToolActive(tool, panelMode, featurePrefs, oneHandedMode, effectiveIncognito, isExamSafeMode)
                            val isDropHovered = toolsDrag?.hoveredStripSlot == slotIndex
                            val isBeingDragged = toolsDrag?.draggingTool == tool && toolsDrag.dragSource == ToolDragSource.TOP_STRIP
                            val toolBg by animateColorAsState(
                                targetValue = when {
                                    isDropHovered -> colors.primaryContainer.copy(alpha = 0.72f)
                                    isActive -> tokens.round
                                    else -> Color.Transparent
                                },
                                animationSpec = LuminaMotion.colorSpec(reduce, 110),
                                label = "pinned_tool_bg"
                            )
                            var slotOrigin by remember { mutableStateOf(Offset.Zero) }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .onGloballyPositioned { coords ->
                                        slotOrigin = coords.positionInRoot()
                                        toolsDrag?.registerStripSlotBounds(slotIndex, coords.boundsInRoot())
                                    }
                                    .alpha(if (isBeingDragged) 0.28f else 1f)
                                    .testTag("pinned_tool_${tool.name.lowercase()}")
                                    .pointerInput(tool, toolsDrag, touchResetEpoch) {
                                        if (toolsDrag == null) return@pointerInput
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            val startLocal = down.position
                                            var dragStarted = false
                                            var movedTooFarBeforeHold = false
                                            val holdJob = scope.launch {
                                                delay(ToolsDragCoordinator.HOLD_MS)
                                                if (!movedTooFarBeforeHold) {
                                                    dragStarted = true
                                                    currentHaptic()
                                                    toolsDrag.startDrag(
                                                        tool = tool,
                                                        source = ToolDragSource.TOP_STRIP,
                                                        rootPoint = slotOrigin + startLocal
                                                    )
                                                }
                                            }
                                            var endedUp = false
                                            try {
                                                while (true) {
                                                    val event = awaitPointerEvent()
                                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                    if (!change.pressed) {
                                                        endedUp = true
                                                        break
                                                    }
                                                    if (!dragStarted) {
                                                        if ((change.position - startLocal).getDistance() > dragCancelSlopPx) {
                                                            movedTooFarBeforeHold = true
                                                            holdJob.cancel()
                                                        }
                                                    } else {
                                                        change.consume()
                                                        toolsDrag.updateDrag(slotOrigin + change.position)
                                                    }
                                                }
                                            } finally {
                                                holdJob.cancel()
                                                if (dragStarted) {
                                                    val updated = if (endedUp) {
                                                        toolsDrag.finishDrop(currentPinned, currentOrder)
                                                    } else {
                                                        toolsDrag.cancelDrag()
                                                        null
                                                    }
                                                    if (updated != null) {
                                                        currentHaptic()
                                                        currentUpdateLayout(updated.first, updated.second)
                                                    }
                                                } else if (endedUp && !movedTooFarBeforeHold) {
                                                    currentInvoke(tool)
                                                }
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(toolBg)
                                        .then(
                                            if (isDropHovered) {
                                                Modifier.border(1.5.dp, colors.primary, CircleShape)
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = tool.icon(),
                                        contentDescription = tool.label,
                                        tint = if (isDropHovered) colors.onPrimaryContainer else tokens.ink,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                TopStripCenterMode.SUGGESTIONS -> {
                    // Authentic 3-Column Suggestion Strip + optional Smart Compose / 1-tap AI Fix
                    val effectiveSlots = remember(suggestions, smartComposeChip) {
                        val base = suggestions.toMutableList()
                        if (!smartComposeChip.isNullOrBlank() && base.none { it.text == smartComposeChip }) {
                            base.add(SuggestionSlot(smartComposeChip, isAi = true))
                        }
                        base
                    }
                    val orderedThree = remember(effectiveSlots, slotCount) {
                        if (slotCount > 3 && effectiveSlots.size > 3) spreadFromCenter(effectiveSlots.take(slotCount)) else when (effectiveSlots.size) {
                            0 -> listOf(null, null, null)
                            1 -> listOf(null, effectiveSlots[0], null)
                            2 -> if (effectiveSlots[1].isRaw) {
                                listOf(null, effectiveSlots[0], effectiveSlots[1])
                            } else {
                                listOf(effectiveSlots[1], effectiveSlots[0], null)
                            }
                            else -> listOf(effectiveSlots[1], effectiveSlots[0], effectiveSlots[2])
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Quick 1-tap AI "Sửa ngay" chip when AI is enabled and user is typing
                        if (showAiControls && !isSensitiveField && !incognitoMode && orderedThree[0] == null && orderedThree[2] == null) {
                            TouchTarget(
                                onClick = onQuickAiFix,
                                modifier = Modifier.padding(end = 4.dp).testTag("gboard_quick_ai_fix_chip"),
                                visual = Modifier.height(32.dp).background(tokens.key)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoFixHigh,
                                        contentDescription = "Sửa nhanh AI",
                                        tint = colors.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Sửa ngay",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.ink
                                    )
                                }
                            }
                        }
                        orderedThree.forEachIndexed { idx, slot ->
                            if (idx > 0 && slot != null && orderedThree[idx - 1] != null) {
                                Box(Modifier.width(1.dp).height(20.dp).background(tokens.ink.copy(alpha = 0.25f)))
                            }
                            val isCenter = if (orderedThree.size > 3) slot === effectiveSlots.first() else idx == 1
                            val isSmartCompose = slot != null && slot.text == smartComposeChip
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .then(
                                        if (slot != null) {
                                            Modifier.combinedClickable(
                                                onClick = { onSuggestionClick(slot.text) },
                                                onLongClick = {
                                                    if (slot.isEmoji) {
                                                        onEmojiPredictionLongPress(slot.text)
                                                    } else {
                                                        pendingBlockSuggestion = slot.text
                                                    }
                                                }
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .padding(horizontal = if (orderedThree.size > 3) 3.dp else 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (slot != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        if (slot.isSpellFix) {
                                            Icon(
                                                imageVector = Icons.Outlined.AutoFixHigh,
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        } else if (slot.isAi) {
                                            Icon(
                                                imageVector = Icons.Outlined.AutoAwesome,
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                        Text(
                                            text = slot.text,
                                            style = photoTextStyle(),
                                            fontSize = keySp(if (orderedThree.size > 3) 14.5f else 16f),
                                            fontStyle = if (isSmartCompose) FontStyle.Italic else FontStyle.Normal,
                                            fontWeight = if (isCenter || slot.isSpellFix || slot.isShortcut) {
                                                FontWeight.Bold
                                            } else {
                                                FontWeight.Medium
                                            },
                                            color = tokens.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                } else if (idx == 2 && isFetchingAi && !isSensitiveField) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(13.dp),
                                        strokeWidth = 1.6.dp,
                                        color = colors.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Right: Red Stop button ALWAYS takes top priority when voice is listening;
        // otherwise Voice Mic stays cleanly on the right (Undo/Redo is centered like Gboard!).
        val isVoiceListening = voiceState is VoiceInputState.Listening
        if (isVoiceListening) {
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .combinedClickable(onClick = onVoiceToggle)
                    .testTag("gboard_voice_mic_button"),
                contentAlignment = Alignment.Center
            ) {
                StripDisc(
                    icon = Icons.Outlined.Stop,
                    contentDescription = "Dừng nhập giọng nói",
                    size = heightDp,
                    fill = colors.errorContainer,
                    tint = colors.onErrorContainer
                )
            }
        } else if (featurePrefs.voiceButtonEnabled && !(isExamSafeMode && featurePrefs.examBlockVoiceEnabled)) {
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .combinedClickable(onClick = onVoiceToggle)
                    .testTag("gboard_voice_mic_button"),
                contentAlignment = Alignment.Center
            ) {
                StripDisc(
                    icon = Icons.Outlined.Mic,
                    contentDescription = "Nhập bằng giọng nói",
                    size = heightDp,
                    fill = tokens.round,
                    tint = tokens.ink
                )
            }
        } else {
            // Symmetric 48dp balancer so center pinned tools remain mathematically centered
            Spacer(modifier = Modifier.width(48.dp))
        }
    }
}

/** Gợi ý tốt nhất nằm giữa, các gợi ý sau lần lượt sang trái rồi phải; phím gốc luôn ngoài cùng bên phải. */
internal fun spreadFromCenter(slots: List<SuggestionSlot>): List<SuggestionSlot> {
    val raw = slots.lastOrNull()?.takeIf { it.isRaw }
    val rest = if (raw != null) slots.dropLast(1) else slots
    val left = rest.filterIndexed { i, _ -> i % 2 == 1 }.reversed()
    val right = rest.filterIndexed { i, _ -> i % 2 == 0 }
    return left + right + listOfNotNull(raw)
}

/** Nút tròn 38 dp ở hai đầu thanh gợi ý. */
@Composable
private fun StripDisc(
    icon: ImageVector,
    contentDescription: String,
    size: Float,
    fill: Color = LocalLumina.current.round,
    tint: Color = LocalLumina.current.ink
) {
    val reduce = LocalReduceMotion.current
    val animatedFill by animateColorAsState(
        targetValue = fill,
        animationSpec = LuminaMotion.colorSpec(reduce, 110),
        label = "strip_disc_fill"
    )
    val animatedTint by animateColorAsState(
        targetValue = tint,
        animationSpec = LuminaMotion.colorSpec(reduce, 110),
        label = "strip_disc_tint"
    )
    Box(
        Modifier.size(if (size < 48f) 32.dp else 38.dp).background(animatedFill, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription, tint = animatedTint, modifier = Modifier.size(if (size < 48f) 18.dp else 20.dp))
    }
}

/**
 * Optional Emoji Fast-Access Bar right above the QWERTY keys (when user enables it).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun EmojiFastAccessBar(
    recentEmojis: List<String>,
    onEmojiClick: (String) -> Unit
) {
    val emojis = remember(recentEmojis) {
        val fallback = listOf(
            "😂", "❤️", "😭", "🥰", "👍", "🔥", "✨", "🥹", "🫶", "🙏", "😎", "🥳",
            "😍", "🤣", "🥺", "💀", "🫠", "🫡", "👏", "🎉", "☕", "🧋", "🌸", "💯"
        )
        (recentEmojis + fallback).distinct().take(24)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        emojis.forEach { emoji ->
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .combinedClickable(onClick = { onEmojiClick(emoji) }),
                contentAlignment = Alignment.Center
            ) {
                Text(text = emoji, fontSize = 20.sp)
            }
        }
    }
}
