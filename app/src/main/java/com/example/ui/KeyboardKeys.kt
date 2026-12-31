package com.example.ui

import androidx.compose.foundation.layout.offset
import com.example.ui.theme.show
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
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
import com.example.engine.KeyBounceFilter
import com.example.engine.ProgressiveBackspacePolicy
import com.example.engine.SpacebarCursorController
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.keySp
import com.example.ui.theme.keySurface
import com.example.ui.theme.photoTextStyle
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Một bộ lọc nảy phím dùng chung cho mọi phím của bàn phím. */
internal val LocalKeyBounceFilter = staticCompositionLocalOf { KeyBounceFilter() }

/**
 * Bộ đếm phiên chạm dùng chung: tăng mỗi khi ẩn bàn phím, đổi ô nhập, đổi bảng
 * hoặc đổi lớp phím để hủy tức thì mọi cử chỉ đang giữ (tránh kẹt sáng, kẹt lặp xóa/mũi tên).
 */
internal val LocalTouchResetEpoch = staticCompositionLocalOf { 0 }

/**
 * Phân biệt nhấc tay thật (UP bình thường) với hủy chạm hệ thống (ACTION_CANCEL / bị giành mất).
 * Khi cử chỉ đang tự tiêu thụ bước di chuyển (chording, tray, swipe, trackpad), chỉ coi là bị hủy
 * ở sự kiện nhả tay nếu change.isConsumed == true (tín hiệu ACTION_CANCEL trong Compose).
 */
internal fun isPointerEventCancelled(
    pointerMissing: Boolean,
    pressed: Boolean,
    isConsumed: Boolean,
    selfConsumesMove: Boolean
): Boolean {
    if (pointerMissing) return true
    if (!selfConsumesMove && isConsumed) return true
    if (selfConsumesMove && !pressed && isConsumed) return true
    return false
}

/**
 * Phím chức năng (Shift, 123, biểu tượng, Enter): bấm, giữ, và giữ rồi trượt sang phím khác.
 * Vùng chạm phủ cả khe giữa các phím.
 */
@Composable
internal fun FastActionKey(
    slotHeight: Dp,
    corner: Dp,
    horizPad: Dp = 2.dp,
    vertPad: Dp = 3.dp,
    background: Color,
    alwaysFilled: Boolean = false,
    chordingEnabled: Boolean = false,
    onChordStart: (() -> Unit)? = null,
    onChordReleaseAtRoot: ((Offset) -> Boolean)? = null,
    onChordCancel: (() -> Unit)? = null,
    rolloverController: KeyRolloverController? = null,
    onPressFeedback: () -> Unit,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tokens = LocalLumina.current
    val bounceFilter = LocalKeyBounceFilter.current
    val touchResetEpoch = LocalTouchResetEpoch.current
    val keyId = remember { Any() }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val currentClick by rememberUpdatedState(onClick)
    val currentLongClick by rememberUpdatedState(onLongClick)
    val currentFeedback by rememberUpdatedState(onPressFeedback)
    val currentChordEnabled by rememberUpdatedState(chordingEnabled)
    val currentChordStart by rememberUpdatedState(onChordStart)
    val currentChordRelease by rememberUpdatedState(onChordReleaseAtRoot)
    val currentChordCancel by rememberUpdatedState(onChordCancel)
    val currentRollover by rememberUpdatedState(rolloverController)
    var isPressed by remember { mutableStateOf(false) }
    val keyOrigin = remember { KeyLayoutAnchor() }
    val chordThresholdPx = with(density) { 28.dp.toPx() }
    val cancelSlopPx = with(density) { 18.dp.toPx() }

    Box(
        modifier = modifier
            .height(slotHeight)
            .onGloballyPositioned { coords ->
                val p = coords.positionInRoot()
                keyOrigin.updateOrigin(p.x, p.y)
            }
            .pointerInput(touchResetEpoch) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!bounceFilter.accept(keyId, down.uptimeMillis)) return@awaitEachGesture
                    // Flush any held letter key BEFORE firing Space/Enter/Shift/123/Action!
                    currentRollover?.flushPending()
                    val startPos = down.position
                    isPressed = true
                    currentFeedback()
                    var cancelled = false
                    var slidOff = false
                    var firedLong = false
                    var enteredChording = false
                    var chordResolved = false
                    var lastPos = startPos

                    val longJob = if (currentLongClick != null) {
                        scope.launch {
                            delay(420L)
                            if (isActive && isPressed && !cancelled && !slidOff && !enteredChording) {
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
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (isPointerEventCancelled(
                                    pointerMissing = change == null,
                                    pressed = change?.pressed == true,
                                    isConsumed = change?.isConsumed == true,
                                    selfConsumesMove = enteredChording
                                )
                            ) {
                                cancelled = true
                                break
                            }
                            val activeChange = change ?: break
                            lastPos = activeChange.position
                            if (!activeChange.pressed) break
                            if (currentChordEnabled && !enteredChording && !firedLong &&
                                (activeChange.position - startPos).getDistance() > chordThresholdPx
                            ) {
                                enteredChording = true
                                longJob?.cancel()
                                currentChordStart?.invoke()
                            }
                            if (enteredChording) {
                                activeChange.consume()
                            } else if (!firedLong) {
                                val outside = activeChange.position.x < -cancelSlopPx ||
                                    activeChange.position.x > size.width + cancelSlopPx ||
                                    activeChange.position.y < -cancelSlopPx ||
                                    activeChange.position.y > size.height + cancelSlopPx
                                slidOff = outside
                                isPressed = !outside
                                if (outside) longJob?.cancel()
                            }
                        }
                        if (!cancelled && !firedLong && enteredChording) {
                            val rootRelease = Offset(
                                keyOrigin.left + lastPos.x,
                                keyOrigin.top + lastPos.y
                            )
                            chordResolved = currentChordRelease?.invoke(rootRelease) == true
                        }
                    } finally {
                        longJob?.cancel()
                        isPressed = false
                        if (enteredChording && !chordResolved) {
                            currentChordCancel?.invoke()
                        }
                    }
                    if (!cancelled && !firedLong && !enteredChording && !slidOff) {
                        currentClick()
                    }
                }
            }
            .padding(horizontal = horizPad, vertical = vertPad)
            .keySurface(background, corner, isPressed, alwaysFilled),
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
        val isRapidBurst = lastKeyDownMs > 0L && (now - lastKeyDownMs) in 1L..165L
        lastKeyDownMs = now
        val prevCommit = pendingCommit
        pendingCommit = null
        prevCommit?.invoke()
        val token = activeToken + 1L
        activeToken = token
        pendingCommit = commitPreviousCandidate
        return token to isRapidBurst
    }

    fun flushPending() {
        val prevCommit = pendingCommit
        pendingCommit = null
        prevCommit?.invoke()
    }

    /** Hủy sạch phím đang chờ mà không phát ký tự (dùng khi hủy chạm, đổi bảng hoặc bắt đầu lướt từ). */
    fun cancelPending() {
        activeToken += 1L
        pendingCommit = null
    }

    fun clearPending(token: Long) {
        if (activeToken == token) {
            pendingCommit = null
        }
    }
}

@Composable
internal fun KeyButton(
    label: String,
    secondaryHint: String?,
    slotHeight: Dp,
    corner: Dp,
    horizPad: Dp = 2.dp,
    vertPad: Dp = 3.dp,
    fontFamily: FontFamily = FontFamily.SansSerif,
    fontWeight: FontWeight = FontWeight.Normal,
    fontScale: Float = 1.0f,
    letterSpacingSp: Float = 0f,
    hintScale: Float = 1.0f,
    showHint: Boolean = false,
    rolloverController: KeyRolloverController? = null,
    isActionTint: Boolean = false,
    /** Chữ nằm thẳng trên nền, dùng cho hàng số. */
    bare: Boolean = false,
    flickEnabled: Boolean = true,
    showPopup: Boolean = true,
    longPressDelayMs: Long = 280L,
    containerLeftInRoot: Float = 0f,
    containerWidthPx: Float = 1080f,
    trayOptions: List<String> = emptyList(),
    onBoundsChanged: ((Rect) -> Unit)? = null,
    slideToNeighborEnabled: Boolean = false,
    keyBoundsMap: KeyBoundsMap? = null,
    onSlideCommitChar: ((Char) -> Unit)? = null,
    onPressFeedback: () -> Unit = {},
    onTrayTickFeedback: () -> Unit = {},
    onPopupChange: (KeyPopupOverlayState?) -> Unit,
    onPopupDismiss: (Any) -> Unit = { onPopupChange(null) },
    onClick: () -> Unit,
    onClickWithOffset: ((Float, Float) -> Unit)? = null,
    onTrayCommit: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLumina.current
    val bounceFilter = LocalKeyBounceFilter.current
    val touchResetEpoch = LocalTouchResetEpoch.current
    val keyId = remember { Any() }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val currentClick by rememberUpdatedState(onClick)
    val currentClickWithOffset by rememberUpdatedState(onClickWithOffset)
    val currentTrayCommit by rememberUpdatedState(onTrayCommit)
    val currentTrayOptions by rememberUpdatedState(trayOptions)
    val shownLabel = tokens.style.labelCase.show(label)
    val currentLabel by rememberUpdatedState(shownLabel)
    val currentHint by rememberUpdatedState(secondaryHint)
    val currentFlickEnabled by rememberUpdatedState(flickEnabled)
    val currentShowPopup by rememberUpdatedState(showPopup)
    val currentFeedback by rememberUpdatedState(onPressFeedback)
    val currentTrayTick by rememberUpdatedState(onTrayTickFeedback)
    val currentContainerLeft by rememberUpdatedState(containerLeftInRoot)
    val currentContainerWidth by rememberUpdatedState(containerWidthPx)
    val currentSlideEnabled by rememberUpdatedState(slideToNeighborEnabled)
    val currentSlideCommit by rememberUpdatedState(onSlideCommitChar)
    val currentPopupChange by rememberUpdatedState(onPopupChange)
    val currentPopupDismiss by rememberUpdatedState(onPopupDismiss)
    val currentRollover by rememberUpdatedState(rolloverController)

    var isPressed by remember { mutableStateOf(false) }
    val keyAnchor = remember { KeyLayoutAnchor() }

    val flickThresholdPx = with(density) { 30.dp.toPx() }
    val slideCancelMarginPx = with(density) { 42.dp.toPx() }

    Box(
        modifier = modifier
            .height(slotHeight)
            .onGloballyPositioned { coords ->
                val r = coords.boundsInRoot()
                keyAnchor.update(r.left, r.top, r.right, r.bottom)
                onBoundsChanged?.invoke(r)
            }
            .pointerInput(longPressDelayMs, touchResetEpoch) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!bounceFilter.accept(keyId, down.uptimeMillis)) return@awaitEachGesture
                    val startPos = down.position
                    val normDx = if (size.width > 0) ((startPos.x / size.width.toFloat()) - 0.5f).coerceIn(-0.5f, 0.5f) else 0f
                    val normDy = if (size.height > 0) ((startPos.y / size.height.toFloat()) - 0.5f).coerceIn(-0.5f, 0.5f) else 0f
                    isPressed = true
                    currentFeedback()
                    var trayOpen = false
                    var selectedIdx = 0
                    var trayMetrics: PopupTrayMetrics? = null
                    var flickCommitted = false
                    var committedByRollover = false
                    var driftedNeighbor: Char? = null
                    var slidFarOff = false
                    var cancelled = false

                    val rolloverPair = currentRollover?.onKeyDown {
                        if (!committedByRollover && !trayOpen && !flickCommitted && !cancelled && !slidFarOff) {
                            committedByRollover = true
                            currentPopupDismiss(keyId)
                            val target = driftedNeighbor
                            if (target != null && currentSlideCommit != null) {
                                currentSlideCommit?.invoke(target)
                            } else {
                                val offsetCb = currentClickWithOffset
                                if (offsetCb != null) offsetCb(normDx, normDy) else currentClick()
                            }
                        }
                    }
                    val rolloverToken = rolloverPair?.first ?: 0L
                    val isRapidBurst = rolloverPair?.second == true

                    // Suppress floating popup bubble during ultra-fast bursts (>6 keys/sec) for zero UI jank
                    if (currentShowPopup && !isRapidBurst) {
                        currentPopupChange(
                            KeyPopupOverlayState(
                                primaryLabel = currentLabel,
                                options = currentTrayOptions,
                                isTrayExpanded = false,
                                centerXInRoot = keyAnchor.centerX,
                                topYInRoot = keyAnchor.top,
                                ownerId = keyId
                            )
                        )
                    }

                    val longPressJob = if (currentTrayOptions.isNotEmpty()) {
                        scope.launch {
                            delay(longPressDelayMs)
                            if (isActive && isPressed && !cancelled && !flickCommitted && !committedByRollover &&
                                driftedNeighbor == null && !slidFarOff && currentTrayOptions.isNotEmpty()
                            ) {
                                currentRollover?.clearPending(rolloverToken)
                                val metrics = computePopupTrayMetrics(
                                    options = currentTrayOptions,
                                    centerXInRoot = keyAnchor.centerX,
                                    containerLeftInRoot = currentContainerLeft,
                                    containerWidthPx = currentContainerWidth,
                                    density = density
                                )
                                trayMetrics = metrics
                                trayOpen = true
                                selectedIdx = metrics.defaultIndex
                                currentTrayTick()
                                currentPopupChange(
                                    KeyPopupOverlayState(
                                        primaryLabel = currentLabel,
                                        options = currentTrayOptions,
                                        selectedOptionIndex = selectedIdx,
                                        isTrayExpanded = true,
                                        centerXInRoot = keyAnchor.centerX,
                                        topYInRoot = keyAnchor.top,
                                        ownerId = keyId
                                    )
                                )
                            }
                        }
                    } else {
                        null
                    }

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (isPointerEventCancelled(
                                    pointerMissing = change == null,
                                    pressed = change?.pressed == true,
                                    isConsumed = change?.isConsumed == true,
                                    selfConsumesMove = trayOpen
                                )
                            ) {
                                cancelled = true
                                currentRollover?.clearPending(rolloverToken)
                                break
                            }
                            val activeChange = change ?: break
                            if (!activeChange.pressed) {
                                break
                            }
                            if (trayOpen && currentTrayOptions.isNotEmpty()) {
                                activeChange.consume()
                                val metrics = trayMetrics ?: computePopupTrayMetrics(
                                    options = currentTrayOptions,
                                    centerXInRoot = keyAnchor.centerX,
                                    containerLeftInRoot = currentContainerLeft,
                                    containerWidthPx = currentContainerWidth,
                                    density = density
                                )
                                val fingerXInRoot = keyAnchor.left + activeChange.position.x
                                val nextIdx = resolveTrayOptionIndex(
                                    metrics = metrics,
                                    optionCount = currentTrayOptions.size,
                                    fingerXInRoot = fingerXInRoot,
                                    containerLeftInRoot = currentContainerLeft
                                )
                                if (nextIdx != selectedIdx) {
                                    selectedIdx = nextIdx
                                    currentTrayTick()
                                    currentPopupChange(
                                        KeyPopupOverlayState(
                                            primaryLabel = currentLabel,
                                            options = currentTrayOptions,
                                            selectedOptionIndex = selectedIdx,
                                            isTrayExpanded = true,
                                            centerXInRoot = keyAnchor.centerX,
                                            topYInRoot = keyAnchor.top,
                                            ownerId = keyId
                                        )
                                    )
                                }
                            } else if (currentFlickEnabled && !currentHint.isNullOrBlank() && !committedByRollover) {
                                // Flick-Down Quick Symbol: decisive steep downward drag commits secondaryHint!
                                val dy = activeChange.position.y - startPos.y
                                val dx = abs(activeChange.position.x - startPos.x)
                                if (dy > flickThresholdPx && dy > dx * 1.85f) {
                                    activeChange.consume()
                                    currentRollover?.clearPending(rolloverToken)
                                    flickCommitted = true
                                    break
                                }
                            }
                            if (!trayOpen && !flickCommitted && !committedByRollover) {
                                val outsideKey = activeChange.position.x < 0f || activeChange.position.x > size.width ||
                                    activeChange.position.y < 0f || activeChange.position.y > size.height
                                if (outsideKey) {
                                    val rootX = keyAnchor.left + activeChange.position.x
                                    val rootY = keyAnchor.top + activeChange.position.y
                                    val neighbor = if (currentSlideEnabled && keyBoundsMap != null && currentSlideCommit != null) {
                                        keyBoundsMap.keyAt(rootX, rootY)
                                    } else {
                                        null
                                    }
                                    val farOut = activeChange.position.x < -slideCancelMarginPx ||
                                        activeChange.position.x > size.width + slideCancelMarginPx ||
                                        activeChange.position.y < -slideCancelMarginPx ||
                                        activeChange.position.y > size.height + slideCancelMarginPx
                                    if (neighbor != null) {
                                        slidFarOff = false
                                        if (driftedNeighbor != neighbor) {
                                            driftedNeighbor = neighbor
                                            longPressJob?.cancel()
                                            if (currentShowPopup) {
                                                val neighborLabel = if (currentLabel.firstOrNull()?.isUpperCase() == true) {
                                                    neighbor.uppercase()
                                                } else {
                                                    neighbor.toString()
                                                }
                                                currentPopupChange(
                                                    KeyPopupOverlayState(
                                                        primaryLabel = neighborLabel,
                                                        options = emptyList(),
                                                        isTrayExpanded = false,
                                                        centerXInRoot = rootX,
                                                        topYInRoot = keyAnchor.top,
                                                        ownerId = keyId
                                                    )
                                                )
                                            }
                                        }
                                    } else if (farOut) {
                                        driftedNeighbor = null
                                        slidFarOff = true
                                        isPressed = false
                                        longPressJob?.cancel()
                                        currentRollover?.clearPending(rolloverToken)
                                        currentPopupDismiss(keyId)
                                    }
                                } else {
                                    driftedNeighbor = null
                                    slidFarOff = false
                                    isPressed = true
                                }
                            }
                        }
                    } finally {
                        longPressJob?.cancel()
                        currentRollover?.clearPending(rolloverToken)
                        isPressed = false
                        currentPopupDismiss(keyId)
                    }

                    if (!cancelled && !committedByRollover && !slidFarOff) {
                        val neighbor = driftedNeighbor
                        when {
                            flickCommitted && !currentHint.isNullOrBlank() -> {
                                currentTrayTick()
                                currentTrayCommit(currentHint.orEmpty())
                            }
                            trayOpen && currentTrayOptions.isNotEmpty() -> {
                                currentTrayCommit(currentTrayOptions[selectedIdx.coerceIn(0, currentTrayOptions.lastIndex)])
                            }
                            neighbor != null && currentSlideCommit != null -> {
                                currentSlideCommit?.invoke(neighbor)
                            }
                            else -> {
                                val offsetCb = currentClickWithOffset
                                if (offsetCb != null) offsetCb(normDx, normDy) else currentClick()
                            }
                        }
                    }
                }
            }
            .padding(horizontal = horizPad, vertical = vertPad)
            .keySurface(if (isActionTint) tokens.fnKey else tokens.key, corner, isPressed, bare = bare)
    ) {
        if (showHint && !secondaryHint.isNullOrBlank()) {
            Text(
                text = secondaryHint,
                fontFamily = fontFamily,
                fontSize = keySp(10f * hintScale),
                color = tokens.hint,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 4.dp)
            )
        }
        val baseSp = when {
            label.length > 2 -> 13f
            label.length == 1 && label[0].isDigit() -> 17f
            else -> 21f
        }
        Text(
            text = shownLabel,
            fontFamily = fontFamily,
            fontSize = keySp(baseSp * fontScale),
            letterSpacing = letterSpacingSp.sp,
            fontWeight = fontWeight,
            color = if (bare) tokens.bareInk else if (isActionTint) tokens.fnInk else tokens.ink,
            maxLines = 1,
            style = if (bare) photoTextStyle() else LocalTextStyle.current,
            modifier = Modifier.align(Alignment.Center).offset(y = tokens.style.labelOffsetDp.dp)
        )
    }
}

@Composable
internal fun BackspaceKey(
    slotHeight: Dp,
    corner: Dp,
    horizPad: Dp = 2.dp,
    vertPad: Dp = 3.dp,
    gestureDeleteEnabled: Boolean,
    progressiveEnabled: Boolean = true,
    speed: Float = 1f,
    wordStartMs: Int = 1150,
    rolloverController: KeyRolloverController? = null,
    onPressFeedback: () -> Unit,
    onTapDelete: () -> Unit,
    onRepeatDelete: () -> Unit,
    onRepeatDeleteWord: () -> Unit = onRepeatDelete,
    onSwipeCountChanged: (Int) -> Unit,
    onCommitSwipeDelete: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLumina.current
    val bounceFilter = LocalKeyBounceFilter.current
    val touchResetEpoch = LocalTouchResetEpoch.current
    val keyId = remember { Any() }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val currentFeedback by rememberUpdatedState(onPressFeedback)
    val currentTap by rememberUpdatedState(onTapDelete)
    val currentRepeat by rememberUpdatedState(onRepeatDelete)
    val currentRepeatWord by rememberUpdatedState(onRepeatDeleteWord)
    val currentProgressive by rememberUpdatedState(progressiveEnabled)
    val currentSpeed by rememberUpdatedState(speed)
    val currentWordStart by rememberUpdatedState(wordStartMs)
    val currentSwipeChanged by rememberUpdatedState(onSwipeCountChanged)
    val currentCommitSwipe by rememberUpdatedState(onCommitSwipeDelete)
    val currentRollover by rememberUpdatedState(rolloverController)

    var isPressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .height(slotHeight)
            .testTag("key_backspace")
            .pointerInput(gestureDeleteEnabled, touchResetEpoch) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!bounceFilter.accept(keyId, down.uptimeMillis)) return@awaitEachGesture
                    // Flush any held letter key BEFORE deleting so fast 2-thumb delete removes the right char!
                    currentRollover?.flushPending()
                    isPressed = true
                    currentFeedback()

                    var enteredSwipeMode = false
                    var swipingWords = 0
                    var didRepeat = false
                    var cancelled = false
                    val wordStepPx = with(density) { 46.dp.toPx() }
                    val swipeEngagePx = with(density) { 34.dp.toPx() }
                    val startX = down.position.x

                    val firedImmediateDown = !gestureDeleteEnabled
                    if (firedImmediateDown) {
                        currentTap()
                    }

                    val repeatJob = scope.launch {
                        delay(300L)
                        if (isActive && isPressed && !enteredSwipeMode && !cancelled) {
                            didRepeat = true
                            val holdStartMs = System.currentTimeMillis()
                            if (!firedImmediateDown) {
                                currentTap()
                            } else {
                                currentRepeat()
                            }
                            while (isActive && isPressed && !enteredSwipeMode && !cancelled) {
                                val elapsed = System.currentTimeMillis() - holdStartMs
                                val step = ProgressiveBackspacePolicy.nextStep(elapsed, currentProgressive, currentSpeed, currentWordStart.toLong())
                                delay(step.nextDelayMs)
                                if (!isActive || !isPressed || enteredSwipeMode || cancelled) break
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
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (isPointerEventCancelled(
                                    pointerMissing = change == null,
                                    pressed = change?.pressed == true,
                                    isConsumed = change?.isConsumed == true,
                                    selfConsumesMove = enteredSwipeMode
                                )
                            ) {
                                cancelled = true
                                break
                            }
                            val activeChange = change ?: break
                            if (!activeChange.pressed) break

                            if (gestureDeleteEnabled && !didRepeat) {
                                val leftDrag = startX - activeChange.position.x
                                if (!enteredSwipeMode && leftDrag > swipeEngagePx) {
                                    enteredSwipeMode = true
                                    repeatJob.cancel()
                                }
                                if (enteredSwipeMode) {
                                    activeChange.consume()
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

                    if (!cancelled) {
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
            }
            .padding(horizontal = horizPad, vertical = vertPad)
            .keySurface(tokens.fnKey, corner, isPressed),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.Backspace,
            contentDescription = "Xóa",
            tint = tokens.fnInk,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
internal fun SpacebarKey(
    label: String,
    slotHeight: Dp,
    corner: Dp,
    horizPad: Dp = 2.dp,
    vertPad: Dp = 3.dp,
    fontFamily: FontFamily = FontFamily.SansSerif,
    cursorTrackpadEnabled: Boolean,
    sensitivity: Float = 1.0f,
    rolloverController: KeyRolloverController? = null,
    onPressFeedback: () -> Unit,
    onTapSpace: () -> Unit,
    onCursorStep2D: (Int, Int) -> Unit,
    onLongPressLanguageMenu: () -> Unit
) {
    val tokens = LocalLumina.current
    val bounceFilter = LocalKeyBounceFilter.current
    val touchResetEpoch = LocalTouchResetEpoch.current
    val keyId = remember { Any() }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val currentFeedback by rememberUpdatedState(onPressFeedback)
    val currentTap by rememberUpdatedState(onTapSpace)
    val currentStep2D by rememberUpdatedState(onCursorStep2D)
    val currentLongPress by rememberUpdatedState(onLongPressLanguageMenu)
    val currentSensitivity by rememberUpdatedState(sensitivity)
    val currentRollover by rememberUpdatedState(rolloverController)
    val cancelSlopPx = with(density) { 26.dp.toPx() }

    var isPressed by remember { mutableStateOf(false) }
    var isTrackingCursor by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(slotHeight)
            .pointerInput(cursorTrackpadEnabled, touchResetEpoch) {
                val controller = SpacebarCursorController(
                    deadzonePx = with(density) { 10.dp.toPx() },
                    baseStepPx = with(density) { 16.dp.toPx() },
                    verticalStepPx = with(density) { 38.dp.toPx() }
                )
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (!bounceFilter.accept(keyId, down.uptimeMillis)) return@awaitEachGesture
                    // Flush any held letter key BEFORE space so fast 2-thumb "t " never becomes " t"!
                    currentRollover?.flushPending()
                    controller.reset()
                    isPressed = true
                    currentFeedback()
                    var didMoveCursor = false
                    var didOpenMenu = false
                    var slidOff = false
                    var cancelled = false
                    var lastX = down.position.x
                    var lastY = down.position.y

                    val menuJob = scope.launch {
                        delay(460L)
                        if (isActive && isPressed && !cancelled && !didMoveCursor && !slidOff && !controller.isActive) {
                            didOpenMenu = true
                            currentLongPress()
                        }
                    }

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (isPointerEventCancelled(
                                    pointerMissing = change == null,
                                    pressed = change?.pressed == true,
                                    isConsumed = change?.isConsumed == true,
                                    selfConsumesMove = controller.isActive
                                )
                            ) {
                                cancelled = true
                                break
                            }
                            val activeChange = change ?: break
                            if (!activeChange.pressed) break
                            if (cursorTrackpadEnabled && !didOpenMenu) {
                                val dx = activeChange.position.x - lastX
                                val dy = activeChange.position.y - lastY
                                lastX = activeChange.position.x
                                lastY = activeChange.position.y
                                val (stepsX, stepsY) = controller.onDrag2D(dx, dy, currentSensitivity)
                                if (controller.isActive) {
                                    menuJob.cancel()
                                    isTrackingCursor = true
                                    slidOff = false
                                }
                                if (stepsX != 0 || stepsY != 0) {
                                    activeChange.consume()
                                    didMoveCursor = true
                                    currentStep2D(stepsX, stepsY)
                                }
                            }
                            if (!controller.isActive && !didOpenMenu) {
                                val farOutside = activeChange.position.y < -cancelSlopPx ||
                                    activeChange.position.y > size.height + cancelSlopPx
                                slidOff = farOutside
                                isPressed = !farOutside
                                if (farOutside) menuJob.cancel()
                            }
                        }
                    } finally {
                        menuJob.cancel()
                        controller.reset()
                        isPressed = false
                        isTrackingCursor = false
                    }
                    if (!cancelled && !didMoveCursor && !didOpenMenu && !slidOff) {
                        currentTap()
                    }
                }
            }
            .padding(horizontal = horizPad, vertical = vertPad)
            .keySurface(tokens.key, corner, isPressed)
            .testTag("key_space"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (isTrackingCursor) "◀  Con trỏ  ▶" else label,
            fontFamily = fontFamily,
            fontSize = keySp(13.5f),
            color = tokens.ink,
            fontWeight = if (isTrackingCursor) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Chặn lần chạm nảy cho phím dùng onClick thường. */
@Composable
internal fun Modifier.ignoreBounce(key: Any): Modifier {
    val filter = LocalKeyBounceFilter.current
    val touchResetEpoch = LocalTouchResetEpoch.current
    return pointerInput(key, filter, touchResetEpoch) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (filter.accept(key, down.uptimeMillis)) return@awaitEachGesture
            down.consume()
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
        }
    }
}
