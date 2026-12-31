package com.example.ui

import android.graphics.Rect as AndroidRect
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.zIndex
import com.example.data.ClipboardItem
import com.example.data.KeyKind
import com.example.data.LandscapeLayoutMode
import com.example.data.LandscapeNumberRow
import com.example.data.LatinKeyboardLayout
import com.example.data.OneHandedMode
import com.example.data.SymbolsStart
import com.example.engine.KeyBounceFilter
import com.example.ui.theme.AdaptiveKeyboardMetricsCalculator
import com.example.ui.theme.KeyboardBed
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LuminaMotion
import com.example.ui.theme.onBed
import com.example.ui.theme.resolveKeyCorners
import com.example.ui.theme.resolveKeyFontFamily
import com.example.ui.theme.resolveKeyFontWeight
import com.example.viewmodel.KeyboardPanelMode
import com.example.voice.VoiceInputState
import kotlin.math.roundToInt

internal val ROW_NUMBERS = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
internal val ROW_1_SUB = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
internal val ROW_2_SUB = listOf("@", "#", "₫", "_", "&", "-", "+", "(", ")")
internal val ROW_3_SUB = listOf("*", "\"", "'", ":", ";", "!", "?")

// Symbols 1 & 2 (complete with '/' and '\' and '%')
internal val SYM1_ROW_1 = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
internal val SYM1_ROW_2 = listOf("@", "#", "₫", "_", "&", "-", "+", "(", ")", "/")
internal val SYM1_ROW_3 = listOf("*", "\"", "'", ":", ";", "!", "?")

internal val SYM2_ROW_1 = listOf("~", "`", "|", "•", "√", "π", "÷", "×", "§", "Δ")
internal val SYM2_ROW_2 = listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}", "\\")
internal val SYM2_ROW_3 = listOf("%", "©", "®", "™", "✓", "[", "]")

internal val LABAN_ACCENT_BAR_KEYS: List<Pair<String, Char>> = listOf(
    "´ sắc" to 's',
    "` huyền" to 'f',
    "ˀ hỏi" to 'r',
    "~ ngã" to 'x',
    ". nặng" to 'j',
    "✕ xóa" to 'z',
    "^ mũ" to '^',
    "ơ/ư" to 'w',
    "đ" to 'd'
)

@Composable
fun LuminaKeyboard(
    state: KeyboardUiState,
    callbacks: KeyboardCallbacks = KeyboardCallbacks(),
    /** Chỗ cửa sổ thật sự có. Null thì lấy theo cửa sổ đang chứa bàn phím. */
    availableSpace: DpSize? = null,
    /** Khung cửa sổ nổi hiện tại để chặn vuốt cạnh hệ thống đúng vùng bàn phím nổi. */
    floatingWindowRect: AndroidRect? = null,
    /** Nền thay thế, dùng khi bàn phím nằm trên tấm ảnh lớn ở tab Giao diện. */
    bed: (@Composable (Modifier) -> Unit)? = null,
    /** Bộ đếm phiên chạm từ IME Service để hủy tức thì mọi phím đang giữ khi ẩn hoặc đổi bảng. */
    touchResetEpoch: Int = 0,
    /** Cờ hiển thị cửa sổ IME từ service: ẩn là xóa sạch vùng chặn vuốt để không chặn xoay/video fullscreen. */
    isWindowVisible: Boolean = true,
    modifier: Modifier = Modifier
) {
    val core = state.core
    val layout = rememberKeyboardLayoutSpec(state = state, availableSpace = availableSpace)
    val runtime = rememberKeyboardRuntimeState(state = state, callbacks = callbacks, layout = layout)
    val hostView = LocalView.current

    // Android 10+ Full-Keyboard System Back-Gesture Shield (clears immediately when hidden so rotation/fullscreen video is never blocked!)
    DisposableEffect(
        hostView,
        runtime.containerWidthPx.floatValue,
        runtime.containerHeightPx.floatValue,
        layout.isFloating,
        floatingWindowRect,
        bed,
        isWindowVisible
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (com.example.ime.ImeWindowGuards.shouldClearGestureExclusion(isWindowVisible, bed != null)) {
                if (bed == null) {
                    runCatching { hostView.systemGestureExclusionRects = emptyList() }
                }
            } else {
                val rects = KeyboardGesturesAndShield.exclusionRectsFor(
                    widthPx = runtime.containerWidthPx.floatValue.roundToInt(),
                    heightPx = runtime.containerHeightPx.floatValue.roundToInt(),
                    isFloating = layout.isFloating,
                    floatingRect = floatingWindowRect
                )
                runCatching { hostView.systemGestureExclusionRects = rects }
            }
        }
        onDispose {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && bed == null) {
                runCatching { hostView.systemGestureExclusionRects = emptyList() }
            }
        }
    }

    LaunchedEffect(touchResetEpoch, core.panelMode, core.activeLanguage) {
        runtime.activePopupState.value = null
        runtime.rollover.cancelPending()
        runtime.bounceFilter.reset()
        runtime.isGliding.value = false
        runtime.glidePoints.clear()
        runtime.glideLetters.clear()
        if (runtime.swipeDeleteWords.intValue != 0) {
            runtime.swipeDeleteWords.intValue = 0
            callbacks.typing.onSwipeDeletePreview(0)
        }
        runtime.menuRequest.value = null
        runtime.emojiQuickMenu.value = null
        runtime.lightboxImageItem.value = null
        runtime.toolsDrag.cancelDrag()
    }

    CompositionLocalProvider(
        LocalImeOverlayMenuController provides runtime.menuController,
        LocalKeyBounceFilter provides runtime.bounceFilter,
        LocalTouchResetEpoch provides touchResetEpoch
    ) {
        LuminaKeyboardScaffold(
            state = state,
            callbacks = callbacks,
            layout = layout,
            runtime = runtime,
            bed = bed,
            touchResetEpoch = touchResetEpoch,
            modifier = modifier
        )
    }
}

@Composable
private fun rememberKeyboardLayoutSpec(
    state: KeyboardUiState,
    availableSpace: DpSize?
): KeyboardLayoutSpec {
    val core = state.core
    val tokens = LocalLumina.current
    val density = LocalDensity.current
    val space = availableSpace ?: with(density) { LocalWindowInfo.current.containerSize.toSize().toDpSize() }
    val cutout = WindowInsets.displayCutout.union(WindowInsets.navigationBars).asPaddingValues()
    val cutoutStartDp = cutout.calculateLeftPadding(LayoutDirection.Ltr).value
    val cutoutEndDp = cutout.calculateRightPadding(LayoutDirection.Ltr).value
    val isAiPromptActive = state.panel.isAiPromptActive
    val isClipboardEditActive = state.panel.isClipboardEditActive
    val isEmojiSearchActive = state.panel.isEmojiSearchActive
    val isWebSearchInputActive = state.panel.isWebSearchInputActive
    val keyFontFamily = remember(core.featurePrefs.keyFontStyle, core.featurePrefs.customFontPath) {
        resolveKeyFontFamily(core.featurePrefs.keyFontStyle, core.featurePrefs.customFontPath)
    }
    val keyFontWeight = remember(core.featurePrefs.keyFontWeightLevel) {
        resolveKeyFontWeight(core.featurePrefs.keyFontWeightLevel)
    }
    val bedTokens = remember(tokens) { tokens.onBed() }
    val stripTokens = remember(tokens) { if (tokens.strip.alpha == 0f) bedTokens else tokens.onBed(tokens.stripInk) }

    return remember(
        core.settings,
        core.featurePrefs,
        core.panelMode,
        core.isSensitiveField,
        core.isExamSafeMode,
        core.isPhysicalKeyboardAttached,
        core.showKeysWithPhysicalKeyboard,
        core.safeBottomInsetDp,
        isAiPromptActive,
        isClipboardEditActive,
        isEmojiSearchActive,
        isWebSearchInputActive,
        space,
        cutoutStartDp,
        cutoutEndDp,
        keyFontFamily,
        keyFontWeight,
        bedTokens,
        stripTokens,
        tokens.trail
    ) {
        val isFloating = core.featurePrefs.floatingKeyboardMode && !core.isExamSafeMode
        val keys = core.featurePrefs.keys
        val landscapeNumbers = LandscapeNumberRow.fromRaw(keys.landscapeNumberRow)
        val oneHanded = OneHandedMode.fromRaw(core.settings.oneHandedMode)
        val scale = if (isFloating) {
            core.featurePrefs.floatingHeightScale.coerceIn(0.72f, 1.28f)
        } else {
            core.settings.keyboardHeightScale.toFloat().coerceIn(0.8f, 1.3f)
        }
        val compactBar = core.panelMode == KeyboardPanelMode.TRANSLATE ||
            (core.panelMode == KeyboardPanelMode.EMOJI && isEmojiSearchActive) ||
            (core.panelMode == KeyboardPanelMode.AI && isAiPromptActive) ||
            (core.panelMode == KeyboardPanelMode.CLIPBOARD && isClipboardEditActive) ||
            (core.panelMode == KeyboardPanelMode.WEB_SEARCH && isWebSearchInputActive)

        val landscape = if (!isFloating && usesLowLayout(space)) {
            AdaptiveKeyboardMetricsCalculator.compute(
                widthDp = space.width.value,
                viewportHeightDp = space.height.value,
                wantNumberRow = lowLayoutWantsNumberRow(space, core.settings.showNumberRow, landscapeNumbers),
                heightScale = keys.landscapeHeight.takeIf { it >= 0f } ?: scale,
                rowGapDp = core.featurePrefs.keyVerticalGapDp,
                sideMarginDp = core.featurePrefs.sideMarginDp.toFloat(),
                cutoutStartDp = cutoutStartDp,
                cutoutEndDp = cutoutEndDp,
                bottomPadDp = core.safeBottomInsetDp.value + 4f,
                mode = LandscapeLayoutMode.fromRaw(core.featurePrefs.landscapeLayout),
                splitGapDp = core.featurePrefs.splitGapDp.toFloat(),
                topBarDp = if (compactBar) 52f else 34f,
                forceNumberRow = landscapeNumbers == LandscapeNumberRow.ON
            )
        } else {
            null
        }

        val keyHeight = landscape?.keyHeightDp?.dp ?: (47f * scale).dp
        val keyFontScale = (core.featurePrefs.keyFontScale.coerceIn(0.85f, 1.30f) * (landscape?.keyFontScaleFactor ?: 1f))
            .coerceIn(0.72f, 1.30f)
        val rawCorners = resolveKeyCorners(core.settings, core.featurePrefs)
        val corners = if (landscape != null) {
            val cap = landscape.maxKeyCornerDp.dp
            rawCorners.copy(
                letter = minOf(rawCorners.letter, cap),
                function = minOf(rawCorners.function, cap),
                space = minOf(rawCorners.space, cap),
                enter = minOf(rawCorners.enter, cap)
            )
        } else {
            rawCorners
        }
        val keyHorizPad = (core.featurePrefs.keyGapDp.coerceIn(1.5f, 8f) * 11f / 18f).dp
        val keyVertPad = landscape?.let { (it.rowGapDp / 2f).dp }
            ?: (core.featurePrefs.keyVerticalGapDp.coerceIn(2f, 10f) * 7f / 11f).dp
        val latinLayout = runCatching { LatinKeyboardLayout.valueOf(core.featurePrefs.latinLayout) }
            .getOrDefault(LatinKeyboardLayout.QWERTY)
        val containerShape = when {
            isFloating -> RoundedCornerShape(26.dp)
            landscape != null -> RoundedCornerShape(0.dp)
            else -> RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
        }
        val bottomLift = if (isFloating) 4.dp else {
            core.safeBottomInsetDp + (4 + if (landscape != null) 0 else core.featurePrefs.bottomLiftDp.coerceIn(0, 56)).dp
        }
        val slimBar = core.isPhysicalKeyboardAttached && core.panelMode == KeyboardPanelMode.NONE
        val keysHidden = slimBar && !core.showKeysWithPhysicalKeyboard
        val toolPrefs = if (landscape == null) {
            core.featurePrefs
        } else {
            core.featurePrefs.copy(
                splitKeyboardMode = LandscapeLayoutMode.fromRaw(core.featurePrefs.landscapeLayout) == LandscapeLayoutMode.SPLIT_THUMB
            )
        }
        val fullPanel = when (core.panelMode) {
            KeyboardPanelMode.NONE, KeyboardPanelMode.TRANSLATE -> false
            KeyboardPanelMode.RESIZE -> landscape != null
            KeyboardPanelMode.EMOJI -> !isEmojiSearchActive
            KeyboardPanelMode.AI -> !isAiPromptActive
            KeyboardPanelMode.CLIPBOARD -> !isClipboardEditActive
            KeyboardPanelMode.WEB_SEARCH -> !isWebSearchInputActive
            else -> true
        }

        KeyboardLayoutSpec(
            isFloating = isFloating,
            oneHanded = oneHanded,
            scale = scale,
            space = space,
            compactBar = compactBar,
            landscape = landscape,
            keyHeight = keyHeight,
            keyFontFamily = keyFontFamily,
            keyFontWeight = keyFontWeight,
            keyFontScale = keyFontScale,
            keyLetterSpacingSp = core.featurePrefs.keyLetterSpacingSp.coerceIn(-0.5f, 2.0f),
            hintScale = core.featurePrefs.secondaryHintScale.coerceIn(0.75f, 1.30f),
            showHintLabels = core.featurePrefs.showSecondaryHints || (landscape != null && !landscape.showNumberRow),
            corners = corners,
            keyCorner = corners.letter,
            keyHorizPad = keyHorizPad,
            keyVertPad = keyVertPad,
            effectiveShowPopup = core.featurePrefs.showKeyPopupPreview && !core.isSensitiveField,
            glideTrailColor = tokens.trail,
            latinLayout = latinLayout,
            symbolsStart = SymbolsStart.fromRaw(keys.symbolsStart),
            containerShape = containerShape,
            bottomLift = bottomLift,
            bedTokens = bedTokens,
            stripTokens = stripTokens,
            slimBar = slimBar,
            keysHidden = keysHidden,
            toolPrefs = toolPrefs,
            fullPanel = fullPanel,
            keepStrip = core.panelMode == KeyboardPanelMode.TOOLS_GRID && landscape == null,
            stripHeight = landscape?.topStripHeightDp ?: keys.stripHeightDp.toFloat()
        )
    }
}

@Composable
private fun rememberKeyboardRuntimeState(
    state: KeyboardUiState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec
): KeyboardRuntimeState {
    val core = state.core
    val haptic = LocalHapticFeedback.current
    val symbolSubPage = remember(core.isSymbolsLayer, layout.symbolsStart) {
        mutableIntStateOf(if (layout.symbolsStart == SymbolsStart.MORE) 1 else 0)
    }
    val activePopupState = remember { mutableStateOf<KeyPopupOverlayState?>(null) }
    val swipeDeleteWords = remember { mutableIntStateOf(0) }
    val containerLeftInRoot = remember { mutableFloatStateOf(0f) }
    val containerTopInRoot = remember { mutableFloatStateOf(0f) }
    val containerWidthPx = remember { mutableFloatStateOf(1080f) }
    val containerHeightPx = remember { mutableFloatStateOf(640f) }
    val gridHeightPx = remember(layout.landscape != null, layout.isFloating) { mutableIntStateOf(0) }
    val keyBoundsMap = remember { KeyBoundsMap() }
    val rollover = remember { KeyRolloverController() }
    val glidePoints = remember { mutableStateListOf<Offset>() }
    val glideLetters = remember { mutableStateListOf<Char>() }
    val isGliding = remember { mutableStateOf(false) }
    val menuRequest = remember { mutableStateOf<ImeOverlayMenuRequest?>(null) }
    val menuController = remember {
        ImeOverlayMenuController(show = { menuRequest.value = it }, dismiss = { menuRequest.value = null })
    }
    val emojiQuickMenu = remember { mutableStateOf<EmojiQuickMenuState?>(null) }
    val lightboxImageItem = remember { mutableStateOf<ClipboardItem?>(null) }
    val toolsDrag = remember { ToolsDragCoordinator() }
    val bounceFilter = remember { KeyBounceFilter() }
    val dismissOwnedPopup: (Any) -> Unit = remember {
        { owner -> activePopupState.value = dismissPopupIfOwner(activePopupState.value, owner) }
    }
    val latestCore = rememberUpdatedState(core)
    val latestTyping = rememberUpdatedState(callbacks.typing)
    val fireKeyFeedback: (Boolean, KeyKind) -> Unit = remember(haptic) {
        { isLight, kind ->
            val currentCore = latestCore.value
            val currentTyping = latestTyping.value
            if (currentCore.settings.hapticFeedback) {
                val trigger = currentTyping.onTriggerHaptic
                if (trigger != null) trigger(isLight, kind)
                else haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            if (currentCore.featurePrefs.keypressSoundEnabled && !isLight) {
                currentTyping.onPlayKeySound()
            }
        }
    }

    val rolloverEnabled = core.featurePrefs.keyRolloverEnabled
    return remember(
        symbolSubPage,
        gridHeightPx,
        rolloverEnabled,
        fireKeyFeedback
    ) {
        KeyboardRuntimeState(
            symbolSubPage = symbolSubPage,
            activePopupState = activePopupState,
            swipeDeleteWords = swipeDeleteWords,
            containerLeftInRoot = containerLeftInRoot,
            containerTopInRoot = containerTopInRoot,
            containerWidthPx = containerWidthPx,
            containerHeightPx = containerHeightPx,
            gridHeightPx = gridHeightPx,
            keyBoundsMap = keyBoundsMap,
            rollover = rollover,
            rolloverController = rollover.takeIf { rolloverEnabled },
            glidePoints = glidePoints,
            glideLetters = glideLetters,
            isGliding = isGliding,
            menuRequest = menuRequest,
            menuController = menuController,
            emojiQuickMenu = emojiQuickMenu,
            lightboxImageItem = lightboxImageItem,
            toolsDrag = toolsDrag,
            bounceFilter = bounceFilter,
            dismissOwnedPopup = dismissOwnedPopup,
            fireKeyFeedback = fireKeyFeedback
        )
    }
}

@Composable
private fun LuminaKeyboardScaffold(
    state: KeyboardUiState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    bed: (@Composable (Modifier) -> Unit)?,
    touchResetEpoch: Int,
    modifier: Modifier
) {
    val core = state.core
    val tokens = LocalLumina.current
    val reduce = LocalReduceMotion.current
    val density = LocalDensity.current
    val mergedSuggestions = rememberMergedSuggestions(state.suggestion, core.featurePrefs.keys.suggestionCount)
    val floatingResizeMode = remember { mutableStateOf(false) }
    LaunchedEffect(layout.isFloating, touchResetEpoch) {
        if (!layout.isFloating) floatingResizeMode.value = false
    }

    // Outer Box is UNCLIPPED so Row 1 / Number Row KeyPopupOverlay floats cleanly ABOVE the keyboard!
    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                runtime.containerLeftInRoot.floatValue = pos.x
                runtime.containerTopInRoot.floatValue = pos.y
                runtime.containerWidthPx.floatValue = coords.size.width.toFloat().coerceAtLeast(320f)
                runtime.containerHeightPx.floatValue = coords.size.height.toFloat().coerceAtLeast(160f)
            }
            .testTag("lumina_keyboard_root")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(layout.containerShape)
                .then(
                    if (layout.isFloating) {
                        Modifier.border(
                            width = if (core.isNearBottomDock) 2.dp else 1.dp,
                            color = if (core.isNearBottomDock) tokens.ink else tokens.hairline,
                            shape = layout.containerShape
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            val keysHeight = (layout.keyHeight + layout.keyVertPad * 2) * 4 + layout.bottomLift + if (layout.isFloating) 40.dp else 0.dp
            val keysHeightPx = if (layout.fullPanel || layout.keepStrip || layout.keysHidden) 0f else with(density) { keysHeight.toPx() }
            if (bed != null) {
                bed(Modifier.matchParentSize())
            } else {
                KeyboardBed(Modifier.matchParentSize(), keysHeightPx, panel = core.panelMode != KeyboardPanelMode.NONE)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = layout.bottomLift)
            ) {
                val stripModifier = layout.landscape?.let {
                    Modifier
                        .fillMaxWidth()
                        .padding(start = it.startInsetDp.dp, end = it.endInsetDp.dp)
                } ?: Modifier
                val replaceTopStripWithTranslate = core.panelMode == KeyboardPanelMode.TRANSLATE
                val activeFullPanel = if (layout.fullPanel) core.panelMode else KeyboardPanelMode.NONE

                // TopStrip nằm BÊN TRONG AnimatedContent cùng nhánh phím/công cụ để khi đóng/mở bảng toàn phần
                // (Emoji, Bảng nhớ, Con trỏ, Bàn số...), thanh trên và bảng cũ không bao giờ xếp chồng làm nhảy +54dp!
                AnimatedContent(
                    targetState = activeFullPanel,
                    transitionSpec = {
                        LuminaMotion.imePanelTransform(
                            openingPanel = targetState != KeyboardPanelMode.NONE,
                            reduce = reduce
                        )
                    },
                    label = "ime_full_panel_transition"
                ) { panelTarget ->
                    if (panelTarget != KeyboardPanelMode.NONE) {
                        val targetKeepStrip = panelTarget == KeyboardPanelMode.TOOLS_GRID && layout.landscape == null
                        Column(Modifier.fillMaxWidth()) {
                            if (targetKeepStrip) {
                                LuminaKeyboardTopStripHost(
                                    state = state,
                                    callbacks = callbacks,
                                    layout = layout,
                                    runtime = runtime,
                                    mergedSuggestions = mergedSuggestions,
                                    modifier = stripModifier
                                )
                            }
                            LuminaKeyboardFullPanelHost(
                                state = state,
                                callbacks = callbacks,
                                layout = layout,
                                runtime = runtime,
                                panelModeOverride = panelTarget
                            )
                        }
                    } else {
                        val inlineAboveStrip = core.panelMode == KeyboardPanelMode.EMOJI && state.panel.isEmojiSearchActive
                        Column(Modifier.fillMaxWidth()) {
                            if (inlineAboveStrip) {
                                LuminaKeyboardInlineBar(state = state, callbacks = callbacks, layout = layout)
                            }
                            if (!replaceTopStripWithTranslate && !(layout.compactBar && layout.landscape != null)) {
                                LuminaKeyboardTopStripHost(
                                    state = state,
                                    callbacks = callbacks,
                                    layout = layout,
                                    runtime = runtime,
                                    mergedSuggestions = mergedSuggestions,
                                    modifier = stripModifier
                                )
                            }
                            if (!inlineAboveStrip) {
                                LuminaKeyboardInlineBar(state = state, callbacks = callbacks, layout = layout)
                            }
                            Column(
                                Modifier
                                    .fillMaxWidth()
                                    .onSizeChanged {
                                        if (core.panelMode == KeyboardPanelMode.NONE && !layout.keysHidden) {
                                            runtime.gridHeightPx.intValue = it.height
                                        }
                                    }
                            ) {
                                LuminaKeyboardUtilityBars(state = state, callbacks = callbacks, layout = layout, runtime = runtime)
                                val latestSuggestion = rememberUpdatedState(state.suggestion)
                                LuminaKeyboardGrid(
                                    core = core,
                                    voiceListening = state.panel.voiceState is VoiceInputState.Listening,
                                    lastCommittedWordProvider = { latestSuggestion.value.lastCommittedWord },
                                    learnedWordsProvider = {
                                        latestSuggestion.value.learnedWordsProvider?.invoke()
                                            ?: latestSuggestion.value.learnedWords
                                    },
                                    personalBigramsProvider = {
                                        latestSuggestion.value.personalBigramsProvider?.invoke()
                                            ?: latestSuggestion.value.personalBigrams
                                    },
                                    callbacks = callbacks,
                                    layout = layout,
                                    runtime = runtime,
                                    touchResetEpoch = touchResetEpoch
                                )
                            }
                        }
                    }
                }

                if (layout.isFloating) {
                    LuminaKeyboardFloatingBar(
                        isNearBottomDock = core.isNearBottomDock,
                        resizeModeActive = floatingResizeMode.value,
                        onToggleFloating = callbacks.panel.onToggleFloating,
                        onToggleResizeMode = { floatingResizeMode.value = !floatingResizeMode.value },
                        onResetFloatingSize = {
                            callbacks.panel.onResetFloatingSize()
                            floatingResizeMode.value = false
                        },
                        onFloatingDragDelta = callbacks.panel.onFloatingDragDelta,
                        onFloatingWidthDelta = callbacks.panel.onFloatingWidthDelta,
                        onFloatingDragEnd = callbacks.panel.onFloatingDragEnd
                    )
                }
            }

            if (layout.isFloating) {
                FloatingCornerResizeHandles(
                    resizeModeActive = floatingResizeMode.value,
                    dimmedWhileTyping = state.suggestion.composingWord.isNotEmpty(),
                    onDismissResizeMode = { floatingResizeMode.value = false },
                    onCornerResize = callbacks.panel.onFloatingCornerResize,
                    onResizeEnd = callbacks.panel.onFloatingDragEnd
                )
            }
        }

        ImeOverlayMenuHost(
            menuRequestProvider = { runtime.menuRequest.value },
            reduce = reduce,
            onDismiss = { runtime.menuRequest.value = null },
            modifier = Modifier
                .matchParentSize()
                .zIndex(95f)
        )

        ClipboardLightboxHost(
            lightboxItemProvider = { runtime.lightboxImageItem.value },
            clipboardItems = state.panel.clipboardItems,
            onPaste = { item -> callbacks.clipboard.onClipboardPasteImage?.invoke(item) },
            onTogglePin = callbacks.clipboard.onClipboardTogglePin,
            onDelete = callbacks.clipboard.onClipboardDelete,
            onDismiss = { runtime.lightboxImageItem.value = null },
            modifier = Modifier.matchParentSize()
        )

        ToolsDragFloatingChip(
            coordinator = runtime.toolsDrag,
            containerLeftInRoot = runtime.containerLeftInRoot.floatValue,
            containerTopInRoot = runtime.containerTopInRoot.floatValue
        )

        EmojiQuickMenuOverlayHost(
            stateProvider = { runtime.emojiQuickMenu.value },
            containerLeftInRootProvider = { runtime.containerLeftInRoot.floatValue },
            containerTopInRootProvider = { runtime.containerTopInRoot.floatValue },
            containerWidthPxProvider = { runtime.containerWidthPx.floatValue }
        )

        KeyPopupOverlayHost(
            popupProvider = { runtime.activePopupState.value },
            containerLeftInRoot = runtime.containerLeftInRoot.floatValue,
            containerTopInRoot = runtime.containerTopInRoot.floatValue,
            containerWidthPx = runtime.containerWidthPx.floatValue,
            scale = core.featurePrefs.look.popupScale.coerceIn(0.8f, 1.5f)
        )
    }
}

@Composable
private fun ImeOverlayMenuHost(
    menuRequestProvider: () -> ImeOverlayMenuRequest?,
    reduce: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeMenu = menuRequestProvider()
    val lastMenu = remember { mutableStateOf<ImeOverlayMenuRequest?>(null) }
    if (activeMenu != null) lastMenu.value = activeMenu
    AnimatedVisibility(
        visible = activeMenu != null,
        enter = LuminaMotion.imeOverlayEnter(reduce),
        exit = LuminaMotion.imeOverlayExit(reduce),
        modifier = modifier
    ) {
        lastMenu.value?.let { request ->
            ActiveImeOverlayMenu(
                request = request,
                onDismiss = onDismiss,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun ClipboardLightboxHost(
    lightboxItemProvider: () -> ClipboardItem?,
    clipboardItems: List<ClipboardItem>,
    onPaste: (ClipboardItem) -> Unit,
    onTogglePin: (String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rawLightbox = lightboxItemProvider()
    val syncedLightbox = rawLightbox?.let { target ->
        clipboardItems.firstOrNull { it.id == target.id } ?: target
    }
    ClipboardImageLightbox(
        item = syncedLightbox,
        onPaste = onPaste,
        onTogglePin = onTogglePin,
        onDelete = onDelete,
        onDismiss = onDismiss,
        modifier = modifier
    )
}

@Composable
private fun EmojiQuickMenuOverlayHost(
    stateProvider: () -> EmojiQuickMenuState?,
    containerLeftInRootProvider: () -> Float,
    containerTopInRootProvider: () -> Float,
    containerWidthPxProvider: () -> Float
) {
    EmojiQuickMenuOverlay(
        state = stateProvider(),
        containerLeftInRoot = containerLeftInRootProvider(),
        containerTopInRoot = containerTopInRootProvider(),
        containerWidthPx = containerWidthPxProvider()
    )
}

@Composable
private fun LuminaKeyboardTopStripHost(
    state: KeyboardUiState,
    callbacks: KeyboardCallbacks,
    layout: KeyboardLayoutSpec,
    runtime: KeyboardRuntimeState,
    mergedSuggestions: List<SuggestionSlot>,
    modifier: Modifier
) {
    val core = state.core
    val sug = state.suggestion
    CompositionLocalProvider(LocalLumina provides layout.stripTokens) {
        TopStrip(
            panelMode = core.panelMode,
            showToolbarTools = sug.mathResultChip == null &&
                (core.isToolbarPinned || (core.panelMode != KeyboardPanelMode.NONE && !layout.keepStrip)),
            featurePrefs = layout.toolPrefs,
            oneHandedMode = layout.oneHanded,
            incognitoMode = core.settings.incognitoMode,
            isAutoIncognito = core.isAutoIncognito,
            isSensitiveField = core.isSensitiveField,
            showAiControls = core.showAiControls,
            swipeDeleteCount = runtime.swipeDeleteWords.intValue,
            freshClipboardChip = sug.freshClipboardChip,
            freshClipboardSmartChips = sug.freshClipboardSmartChips,
            freshClipboardIsImage = sug.freshClipboardIsImage,
            canUndo = core.canUndo,
            canRedo = core.canRedo,
            showQuickUndoRedo = core.showQuickUndoRedo,
            undoHistoryEntries = core.undoHistoryEntries,
            lastDeletedWordUndo = sug.lastDeletedWordUndo,
            smartComposeChip = sug.smartComposeChip,
            inlineSuggestionViews = sug.inlineSuggestionViews,
            suggestions = mergedSuggestions,
            isFetchingAi = sug.isFetchingAiSuggestions,
            voiceState = state.panel.voiceState,
            voiceLanguageLabel = core.activeLanguage.spaceLabel,
            toolsDrag = runtime.toolsDrag,
            onUpdateToolbarLayout = callbacks.panel.onUpdateToolbarLayout,
            onDragHaptic = { runtime.fireKeyFeedback(true, KeyKind.LETTER) },
            onToggleToolsGrid = {
                callbacks.panel.onSelectPanel(
                    if (core.panelMode != KeyboardPanelMode.NONE) KeyboardPanelMode.NONE
                    else KeyboardPanelMode.TOOLS_GRID
                )
            },
            onInvokeTool = callbacks.panel.onInvokeTool,
            onSuggestionClick = callbacks.panel.onSuggestionClick,
            onBlockSuggestion = callbacks.panel.onBlockSuggestion,
            onPasteFreshClipboard = callbacks.clipboard.onPasteFreshClipboard,
            onPasteSmartClipboardPayload = callbacks.clipboard.onPasteSmartClipboardPayload,
            onDismissFreshClipboard = callbacks.clipboard.onDismissFreshClipboard,
            onUndo = callbacks.typing.onUndo,
            onRedo = callbacks.typing.onRedo,
            onRestoreUndoEntry = callbacks.typing.onRestoreUndoEntry,
            onQuickAiFix = callbacks.tools.onQuickAiFix,
            onVoiceToggle = callbacks.panel.onVoiceToggle,
            activeUnicodeStyle = core.activeUnicodeStyle,
            onSelectUnicodeStyle = callbacks.panel.onSelectUnicodeStyle,
            isExamSafeMode = core.isExamSafeMode,
            examNoticeMessage = core.examNoticeMessage,
            examStartedAtMs = core.examStartedAtMs,
            onToggleExamSafeMode = callbacks.panel.onToggleExamSafeMode,
            heightDp = layout.stripHeight,
            slotCount = core.featurePrefs.keys.suggestionCount.coerceIn(3, 5),
            modifier = modifier
        )
    }
}

@Composable
private fun rememberMergedSuggestions(
    s: KeyboardSuggestionState,
    suggestionCount: Int
): List<SuggestionSlot> = remember(
    s.composingWord,
    s.suggestions,
    s.aiSuggestions,
    s.spellFix,
    s.matchingShortcutExpansion,
    s.mathResultChip,
    s.emojiPrediction,
    s.rawKeysChoice,
    suggestionCount
) {
    val list = mutableListOf<SuggestionSlot>()
    if (!s.mathResultChip.isNullOrBlank()) {
        list.add(SuggestionSlot(s.mathResultChip, isShortcut = true))
    }
    if (!s.matchingShortcutExpansion.isNullOrBlank() && list.none { it.text == s.matchingShortcutExpansion }) {
        list.add(SuggestionSlot(s.matchingShortcutExpansion, isShortcut = true))
    }
    if (!s.spellFix.isNullOrBlank() && list.none { it.text == s.spellFix }) {
        list.add(SuggestionSlot(s.spellFix, isSpellFix = true))
    }
    s.suggestions.forEach { word ->
        if (list.none { it.text.equals(word, ignoreCase = false) }) {
            list.add(SuggestionSlot(word))
        }
    }
    if (s.composingWord.length >= 2 && list.isNotEmpty() && list[0].text != s.composingWord) {
        list.removeAll { it.text == s.composingWord }
        list.add(1, SuggestionSlot(s.composingWord))
    }
    s.aiSuggestions.forEach { word ->
        if (list.none { it.text == word }) list.add(SuggestionSlot(word, isAi = true))
    }
    val slots = suggestionCount.coerceIn(3, 5)
    val top = list.take(slots).toMutableList()
    val hasRaw = !s.rawKeysChoice.isNullOrBlank()
    val hasEmoji = !s.emojiPrediction.isNullOrBlank() && top.none { it.text == s.emojiPrediction }
    if (hasRaw && hasEmoji && slots >= 3) {
        // Keep primary word at index 0 (center), emoji at index 1 (left), and raw keys at last index (right).
        val rawText = s.rawKeysChoice!!
        val emojiText = s.emojiPrediction!!
        top.removeAll { it.text == rawText || it.text == emojiText }
        while (top.size > slots - 2) top.removeAt(top.lastIndex)
        if (top.isNotEmpty()) {
            top.add(1, SuggestionSlot(emojiText))
        } else {
            top.add(SuggestionSlot(emojiText))
        }
        top.add(SuggestionSlot(rawText, isRaw = true))
    } else {
        if (hasEmoji) {
            val emojiText = s.emojiPrediction!!
            if (top.size >= slots) top[slots - 1] = SuggestionSlot(emojiText)
            else top.add(SuggestionSlot(emojiText))
        }
        // Phím gốc luôn là gợi ý cuối
        if (hasRaw) {
            val rawText = s.rawKeysChoice!!
            top.removeAll { it.text == rawText }
            while (top.size > slots - 1) top.removeAt(top.lastIndex)
            top.add(SuggestionSlot(rawText, isRaw = true))
        }
    }
    top
}
