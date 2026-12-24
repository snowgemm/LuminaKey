package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.KeyPressFxStyle
import com.example.engine.ProgressiveBackspacePolicy
import com.example.engine.SpacebarCursorController
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.liquidGlassSurface
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Zero-dead-zone fast-touch action key (Shift, ?123, Emoji, Globe, Enter)
 * with 5-layer Liquid Glass optics, optional long-press, and Chording (hold-slide-release).
 */
@Composable
internal fun GboardFastActionKey(
    slotHeight: Dp,
    keyShape: Shape,
    horizPad: Dp = 2.dp,
    vertPad: Dp = 3.dp,
    background: Color,
    showBorder: Boolean = true,
    chordingEnabled: Boolean = false,
    onChordStart: (() -> Unit)? = null,
    onChordReleaseAtRoot: ((Offset) -> Boolean)? = null,
    onPressFeedback: () -> Unit,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val glass = LocalLiquidGlass.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val currentClick by rememberUpdatedState(onClick)
    val currentLongClick by rememberUpdatedState(onLongClick)
    val currentFeedback by rememberUpdatedState(onPressFeedback)
    val currentChordEnabled by rememberUpdatedState(chordingEnabled)
    val currentChordStart by rememberUpdatedState(onChordStart)
    val currentChordRelease by rememberUpdatedState(onChordReleaseAtRoot)
    var isPressed by remember { mutableStateOf(false) }
    var keyOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    val chordThresholdPx = with(density) { 28.dp.toPx() }

    Box(
        modifier = modifier
            .height(slotHeight)
            .onGloballyPositioned { coords ->
                keyOriginInRoot = coords.positionInRoot()
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    isPressed = true
                    currentFeedback()
                    var cancelled = false
                    var firedLong = false
                    var enteredChording = false
                    var lastPos = startPos

                    val longJob = if (currentLongClick != null) {
                        scope.launch {
                            delay(420L)
                            if (isPressed && !cancelled && !enteredChording) {
                                firedLong = true
                                currentLongClick?.invoke()
                            }
                        }
                    } else {
                        null
                    }
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            lastPos = change.position
                            if (!change.pressed) break
                            if (change.isConsumed && !enteredChording) {
                                cancelled = true
                                break
                            }
                            if (currentChordEnabled && !enteredChording && !firedLong &&
                                (change.position - startPos).getDistance() > chordThresholdPx
                            ) {
                                enteredChording = true
                                longJob?.cancel()
                                currentChordStart?.invoke()
                            }
                            if (enteredChording) {
                                change.consume()
                            }
                        }
                    } finally {
                        longJob?.cancel()
                        isPressed = false
                    }
                    if (!cancelled && !firedLong) {
                        if (enteredChording) {
                            val rootRelease = Offset(
                                keyOriginInRoot.x + lastPos.x,
                                keyOriginInRoot.y + lastPos.y
                            )
                            currentChordRelease?.invoke(rootRelease)
                        } else {
                            currentClick()
                        }
                    }
                }
            }
            .padding(horizontal = horizPad, vertical = vertPad)
            .then(
                if (showBorder) {
                    Modifier.liquidGlassSurface(
                        shape = keyShape,
                        tokens = glass,
                        fillColor = background,
                        isPressed = isPressed,
                        isActionKey = true
                    )
                } else {
                    Modifier
                        .clip(keyShape)
                        .background(if (isPressed) background.copy(alpha = 0.80f) else background)
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * Ultra-fast 2-thumb N-Key Rollover tracker:
 * When Finger 2 presses a new key while Finger 1 is still held down (and not in long-press tray),
 * immediately commits Finger 1 on Finger 2's ACTION_DOWN for <16ms typing cadence!
 */
internal class KeyRolloverController {
    private var activeToken: Long = 0L
    private var pendingCommit: (() -> Unit)? = null
    var lastKeyDownMs: Long = 0L
        private set

    fun onKeyDown(commitPreviousCandidate: () -> Unit): Pair<Long, Boolean> {
        val now = android.os.SystemClock.uptimeMillis()
        val isRapidBurst = (now - lastKeyDownMs) in 1L..165L
        lastKeyDownMs = now
        val prevCommit = pendingCommit
        pendingCommit = null
        prevCommit?.invoke()
        val token = activeToken + 1L
        activeToken = token
        pendingCommit = commitPreviousCandidate
        return token to isRapidBurst
    }

    fun clearPending(token: Long) {
        if (activeToken == token) {
            pendingCommit = null
        }
    }
}

@Composable
internal fun GboardKeyButton(
    label: String,
    secondaryHint: String?,
    slotHeight: Dp,
    keyShape: Shape,
    horizPad: Dp = 2.dp,
    vertPad: Dp = 3.dp,
    fontFamily: FontFamily = FontFamily.SansSerif,
    fontWeight: FontWeight = FontWeight.Normal,
    fontScale: Float = 1.0f,
    letterSpacingSp: Float = 0f,
    hintScale: Float = 1.0f,
    hintAlpha: Float = 0.48f,
    pressFxStyle: KeyPressFxStyle = KeyPressFxStyle.GLASS_GLOW,
    rolloverController: KeyRolloverController? = null,
    customTextColor: Color? = null,
    isActionTint: Boolean = false,
    flickEnabled: Boolean = true,
    showPopup: Boolean = true,
    longPressDelayMs: Long = 280L,
    containerLeftInRoot: Float = 0f,
    containerWidthPx: Float = 1080f,
    trayOptions: List<String> = emptyList(),
    onBoundsChanged: ((Rect) -> Unit)? = null,
    onPressFeedback: () -> Unit = {},
    onTrayTickFeedback: () -> Unit = {},
    onPopupChange: (KeyPopupOverlayState?) -> Unit,
    onClick: () -> Unit,
    onTrayCommit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val currentClick by rememberUpdatedState(onClick)
    val currentTrayCommit by rememberUpdatedState(onTrayCommit)
    val currentTrayOptions by rememberUpdatedState(trayOptions)
    val currentLabel by rememberUpdatedState(label)
    val currentHint by rememberUpdatedState(secondaryHint)
    val currentFlickEnabled by rememberUpdatedState(flickEnabled)
    val currentShowPopup by rememberUpdatedState(showPopup)
    val currentFeedback by rememberUpdatedState(onPressFeedback)
    val currentTrayTick by rememberUpdatedState(onTrayTickFeedback)
    val currentContainerLeft by rememberUpdatedState(containerLeftInRoot)
    val currentContainerWidth by rememberUpdatedState(containerWidthPx)

    var isPressed by remember { mutableStateOf(false) }
    var keyRect by remember { mutableStateOf(Rect.Zero) }

    val bgColor = when {
        isPressed && (pressFxStyle == KeyPressFxStyle.GLASS_GLOW || pressFxStyle == KeyPressFxStyle.NEON_RIM) -> colors.primary.copy(alpha = 0.34f)
        isPressed && pressFxStyle != KeyPressFxStyle.MINIMAL -> colors.primaryContainer.copy(alpha = 0.86f)
        isActionTint -> glass.keyActionSurface
        else -> glass.keySurface
    }
    val flickThresholdPx = with(density) { 26.dp.toPx() }
    val scaleFactor = if (isPressed && (pressFxStyle == KeyPressFxStyle.SCALE || pressFxStyle == KeyPressFxStyle.GLASS_GLOW) && !glass.litePerformanceMode) 0.94f else 1f

    Box(
        modifier = modifier
            .height(slotHeight)
            .onGloballyPositioned { coords ->
                val r = coords.boundsInRoot()
                keyRect = r
                onBoundsChanged?.invoke(r)
            }
            .pointerInput(longPressDelayMs) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startPos = down.position
                    isPressed = true
                    currentFeedback()
                    var trayOpen = false
                    var selectedIdx = 0
                    var trayMetrics: PopupTrayMetrics? = null
                    var flickCommitted = false
                    var committedByRollover = false

                    val rolloverPair = rolloverController?.onKeyDown {
                        if (!committedByRollover && !trayOpen && !flickCommitted) {
                            committedByRollover = true
                            onPopupChange(null)
                            currentClick()
                        }
                    }
                    val rolloverToken = rolloverPair?.first ?: 0L
                    val isRapidBurst = rolloverPair?.second == true

                    // Suppress floating popup bubble during ultra-fast bursts (>6 keys/sec) for zero UI jank
                    if (currentShowPopup && !isRapidBurst) {
                        onPopupChange(
                            KeyPopupOverlayState(
                                primaryLabel = currentLabel,
                                options = currentTrayOptions,
                                isTrayExpanded = false,
                                centerXInRoot = keyRect.center.x,
                                topYInRoot = keyRect.top
                            )
                        )
                    }

                    val longPressJob = scope.launch {
                        delay(longPressDelayMs)
                        if (isPressed && !flickCommitted && !committedByRollover && currentTrayOptions.isNotEmpty()) {
                            rolloverController?.clearPending(rolloverToken)
                            val metrics = computePopupTrayMetrics(
                                options = currentTrayOptions,
                                centerXInRoot = keyRect.center.x,
                                containerLeftInRoot = currentContainerLeft,
                                containerWidthPx = currentContainerWidth,
                                density = density
                            )
                            trayMetrics = metrics
                            trayOpen = true
                            selectedIdx = metrics.defaultIndex
                            currentTrayTick()
                            onPopupChange(
                                KeyPopupOverlayState(
                                    primaryLabel = currentLabel,
                                    options = currentTrayOptions,
                                    selectedOptionIndex = selectedIdx,
                                    isTrayExpanded = true,
                                    centerXInRoot = keyRect.center.x,
                                    topYInRoot = keyRect.top
                                )
                            )
                        }
                    }

                    var cancelled = false

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                break
                            }
                            if (trayOpen && currentTrayOptions.isNotEmpty()) {
                                change.consume()
                                val metrics = trayMetrics ?: computePopupTrayMetrics(
                                    options = currentTrayOptions,
                                    centerXInRoot = keyRect.center.x,
                                    containerLeftInRoot = currentContainerLeft,
                                    containerWidthPx = currentContainerWidth,
                                    density = density
                                )
                                val fingerXInRoot = keyRect.left + change.position.x
                                val nextIdx = resolveTrayOptionIndex(
                                    metrics = metrics,
                                    optionCount = currentTrayOptions.size,
                                    fingerXInRoot = fingerXInRoot,
                                    containerLeftInRoot = currentContainerLeft
                                )
                                if (nextIdx != selectedIdx) {
                                    selectedIdx = nextIdx
                                    currentTrayTick()
                                    onPopupChange(
                                        KeyPopupOverlayState(
                                            primaryLabel = currentLabel,
                                            options = currentTrayOptions,
                                            selectedOptionIndex = selectedIdx,
                                            isTrayExpanded = true,
                                            centerXInRoot = keyRect.center.x,
                                            topYInRoot = keyRect.top
                                        )
                                    )
                                }
                            } else if (change.isConsumed) {
                                cancelled = true
                                rolloverController?.clearPending(rolloverToken)
                                break
                            } else if (currentFlickEnabled && !currentHint.isNullOrBlank() && !committedByRollover) {
                                // Gboard Flick-Down Quick Symbol: rapid downward drag commits secondaryHint!
                                val dy = change.position.y - startPos.y
                                val dx = abs(change.position.x - startPos.x)
                                if (dy > flickThresholdPx && dy > dx * 1.4f) {
                                    change.consume()
                                    rolloverController?.clearPending(rolloverToken)
                                    flickCommitted = true
                                    break
                                }
                            }
                        }
                    } finally {
                        longPressJob.cancel()
                        rolloverController?.clearPending(rolloverToken)
                        isPressed = false
                        onPopupChange(null)
                    }

                    if (!cancelled && !committedByRollover) {
                        when {
                            flickCommitted && !currentHint.isNullOrBlank() -> {
                                currentTrayTick()
                                currentTrayCommit(currentHint!!)
                            }
                            trayOpen && currentTrayOptions.isNotEmpty() -> {
                                currentTrayCommit(currentTrayOptions[selectedIdx.coerceIn(0, currentTrayOptions.lastIndex)])
                            }
                            else -> {
                                currentClick()
                            }
                        }
                    }
                }
            }
            .padding(horizontal = horizPad, vertical = vertPad)
            .graphicsLayer {
                scaleX = scaleFactor
                scaleY = scaleFactor
            }
            .liquidGlassSurface(
                shape = keyShape,
                tokens = glass,
                fillColor = bgColor,
                isPressed = isPressed,
                isActionKey = isActionTint
            )
    ) {
        if (!secondaryHint.isNullOrBlank()) {
            val hintTint = glass.secondaryHintColor ?: customTextColor ?: colors.onSurfaceVariant
            Text(
                text = secondaryHint,
                fontFamily = fontFamily,
                fontSize = (8.5f * hintScale * fontScale.coerceAtMost(1.12f)).sp,
                color = hintTint.copy(alpha = hintAlpha),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 3.dp, end = 6.dp)
            )
        }
        val baseSp = if (label.length > 2) 13f else 20f
        Text(
            text = label,
            fontFamily = fontFamily,
            fontSize = (baseSp * fontScale).sp,
            letterSpacing = letterSpacingSp.sp,
            fontWeight = fontWeight,
            color = customTextColor ?: if (isActionTint) glass.keyActionContent else colors.onSurface,
            maxLines = 1,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
internal fun GboardBackspaceKey(
    slotHeight: Dp,
    keyShape: Shape,
    horizPad: Dp = 2.dp,
    vertPad: Dp = 3.dp,
    gestureDeleteEnabled: Boolean,
    progressiveEnabled: Boolean = true,
    onPressFeedback: () -> Unit,
    onTapDelete: () -> Unit,
    onRepeatDelete: () -> Unit,
    onRepeatDeleteWord: () -> Unit = onRepeatDelete,
    onSwipeCountChanged: (Int) -> Unit,
    onCommitSwipeDelete: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val currentFeedback by rememberUpdatedState(onPressFeedback)
    val currentTap by rememberUpdatedState(onTapDelete)
    val currentRepeat by rememberUpdatedState(onRepeatDelete)
    val currentRepeatWord by rememberUpdatedState(onRepeatDeleteWord)
    val currentProgressive by rememberUpdatedState(progressiveEnabled)
    val currentSwipeChanged by rememberUpdatedState(onSwipeCountChanged)
    val currentCommitSwipe by rememberUpdatedState(onCommitSwipeDelete)

    var isPressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .height(slotHeight)
            .testTag("key_backspace")
            .pointerInput(gestureDeleteEnabled) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    currentFeedback()

                    var enteredSwipeMode = false
                    var swipingWords = 0
                    var didRepeat = false
                    val wordStepPx = with(density) { 46.dp.toPx() }
                    val swipeEngagePx = with(density) { 38.dp.toPx() }
                    val startX = down.position.x

                    val firedImmediateDown = !gestureDeleteEnabled
                    if (firedImmediateDown) {
                        currentTap()
                    }

                    val repeatJob = scope.launch {
                        delay(300L)
                        if (isPressed && !enteredSwipeMode) {
                            didRepeat = true
                            val holdStartMs = System.currentTimeMillis()
                            if (!firedImmediateDown) {
                                currentTap()
                            } else {
                                currentRepeat()
                            }
                            while (isPressed && !enteredSwipeMode) {
                                val elapsed = System.currentTimeMillis() - holdStartMs
                                val step = ProgressiveBackspacePolicy.nextStep(elapsed, currentProgressive)
                                delay(step.nextDelayMs)
                                if (!isPressed || enteredSwipeMode) break
                                if (step.deleteWholeWord) {
                                    currentRepeatWord()
                                } else {
                                    currentRepeat()
                                }
                            }
                        }
                    }

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break

                            if (gestureDeleteEnabled && !didRepeat) {
                                val leftDrag = startX - change.position.x
                                if (!enteredSwipeMode && leftDrag > swipeEngagePx) {
                                    enteredSwipeMode = true
                                    repeatJob.cancel()
                                }
                                if (enteredSwipeMode) {
                                    change.consume()
                                    val count = if (leftDrag < swipeEngagePx * 0.45f) {
                                        0
                                    } else {
                                        ((leftDrag - swipeEngagePx * 0.35f) / wordStepPx).toInt().coerceIn(1, 14)
                                    }
                                    if (count != swipingWords) {
                                        swipingWords = count
                                        currentSwipeChanged(count)
                                    }
                                }
                            }
                        }
                    } finally {
                        repeatJob.cancel()
                        isPressed = false
                        if (swipingWords > 0) {
                            currentSwipeChanged(0)
                        }
                    }

                    when {
                        enteredSwipeMode -> {
                            if (swipingWords > 0) {
                                currentCommitSwipe(swipingWords)
                            }
                        }
                        !didRepeat && !firedImmediateDown -> {
                            currentTap()
                        }
                    }
                }
            }
            .padding(horizontal = horizPad, vertical = vertPad)
            .liquidGlassSurface(
                shape = keyShape,
                tokens = glass,
                fillColor = if (isPressed) colors.errorContainer.copy(alpha = 0.78f) else glass.keyActionSurface,
                isPressed = isPressed,
                isActionKey = true
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Backspace,
            contentDescription = "Xóa",
            tint = glass.keyActionContent,
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
internal fun GboardSpacebarKey(
    label: String,
    slotHeight: Dp,
    keyShape: Shape,
    horizPad: Dp = 2.dp,
    vertPad: Dp = 3.dp,
    fontFamily: FontFamily = FontFamily.SansSerif,
    cursorTrackpadEnabled: Boolean,
    sensitivity: Float = 1.0f,
    onPressFeedback: () -> Unit,
    onTapSpace: () -> Unit,
    onCursorStep2D: (Int, Int) -> Unit,
    onLongPressLanguageMenu: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val currentFeedback by rememberUpdatedState(onPressFeedback)
    val currentTap by rememberUpdatedState(onTapSpace)
    val currentStep2D by rememberUpdatedState(onCursorStep2D)
    val currentLongPress by rememberUpdatedState(onLongPressLanguageMenu)
    val currentSensitivity by rememberUpdatedState(sensitivity)

    var isPressed by remember { mutableStateOf(false) }
    var isTrackingCursor by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(slotHeight)
            .pointerInput(cursorTrackpadEnabled) {
                val controller = SpacebarCursorController(
                    deadzonePx = with(density) { 10.dp.toPx() },
                    baseStepPx = with(density) { 16.dp.toPx() }
                )
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    controller.reset()
                    isPressed = true
                    currentFeedback()
                    var didMoveCursor = false
                    var didOpenMenu = false
                    var lastX = down.position.x
                    var lastY = down.position.y

                    val menuJob = scope.launch {
                        delay(460L)
                        if (isPressed && !didMoveCursor && !controller.isActive) {
                            didOpenMenu = true
                            currentLongPress()
                        }
                    }

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            if (cursorTrackpadEnabled && !didOpenMenu) {
                                val dx = change.position.x - lastX
                                val dy = change.position.y - lastY
                                lastX = change.position.x
                                lastY = change.position.y
                                val stepsX = controller.onDrag(dx, dy, currentSensitivity)
                                if (controller.isActive) {
                                    menuJob.cancel()
                                    isTrackingCursor = true
                                }
                                if (stepsX != 0) {
                                    change.consume()
                                    didMoveCursor = true
                                    currentStep2D(stepsX, 0)
                                }
                            }
                        }
                    } finally {
                        menuJob.cancel()
                        controller.reset()
                        isPressed = false
                        isTrackingCursor = false
                    }
                    if (!didMoveCursor && !didOpenMenu) {
                        currentTap()
                    }
                }
            }
            .padding(horizontal = horizPad, vertical = vertPad)
            .liquidGlassSurface(
                shape = keyShape,
                tokens = glass,
                fillColor = if (isPressed) colors.primaryContainer.copy(alpha = 0.78f) else glass.keySurface,
                isPressed = isPressed,
                isActionKey = false
            )
            .testTag("key_space"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isTrackingCursor) "◀  Con trỏ  ▶" else label,
            fontFamily = fontFamily,
            style = MaterialTheme.typography.labelMedium,
            color = if (isTrackingCursor) colors.primary else colors.onSurfaceVariant,
            fontWeight = if (isTrackingCursor) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
