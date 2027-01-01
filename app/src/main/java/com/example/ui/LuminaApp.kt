package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.UpdateCheckResult
import com.example.ui.theme.LocalKeyboardTokens
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LuminaMotion
import com.example.viewmodel.LuminaViewModel
import kotlinx.coroutines.delay

private enum class LuminaTab(val label: String, val icon: ImageVector, val testTag: String) {
    KEYBOARD("Bàn phím", Icons.Outlined.Keyboard, "nav_tab_settings"),
    APPEARANCE("Giao diện", Icons.Outlined.Palette, "nav_tab_studio"),
    SHORTCUTS("Gõ tắt", Icons.Outlined.Bolt, "nav_tab_shortcuts")
}

/** Khung của app: ba tab, thanh dưới trên điện thoại và cột bên trên máy rộng. */
@Composable
fun LuminaAppShell(
    viewModel: LuminaViewModel,
    onSignedOut: () -> Unit,
    /** Chữ và biểu tượng trên thanh trạng thái, thanh điều hướng của máy có cần màu sáng không. */
    onSystemBars: (statusOnDark: Boolean, navigationOnDark: Boolean) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    // Hỏi máy trước khung hình đầu (không đổi state khi đang compose) để người đã bật bàn phím không thấy bước cài đặt chớp qua.
    val initialImeStatus = remember(context) { viewModel.queryImeStatus(context) }
    LaunchedEffect(viewModel) { viewModel.refreshImeStatus(context) }
    val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()
    val ready = imeStatus.isEnabledInSystem && imeStatus.isSelectedDefault
    val initialReady = initialImeStatus.isEnabledInSystem && initialImeStatus.isSelectedDefault
    var setupDone by remember { mutableStateOf(ready || initialReady || SetupState.isDone(context)) }
    var onboardingDone by remember {
        mutableStateOf(ready || initialReady || SetupState.isDone(context) || SetupState.isOnboardingDone(context))
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val featurePrefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val activeSettings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val updateResult by viewModel.updateCheckResult.collectAsStateWithLifecycle()
    val showUpdateDialog by viewModel.showUpdateDialog.collectAsStateWithLifecycle()
    val apkDownloadState by viewModel.apkDownloadState.collectAsStateWithLifecycle()
    val activeAnnouncement by viewModel.activeAnnouncement.collectAsStateWithLifecycle()
    val reduceMotion = LocalReduceMotion.current
    var homeInDetail by rememberSaveable { mutableStateOf(false) }
    var appearanceInDetail by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable { mutableStateOf(LuminaTab.KEYBOARD) }
    var wanted by remember { mutableStateOf<EditorRequest?>(null) }
    var appearanceDraft by remember { mutableStateOf<LookHistory?>(null) }
    val tabStateHolder = rememberSaveableStateHolder()
    val focusManager = LocalFocusManager.current
    val inDetail = when (tab) {
        LuminaTab.KEYBOARD -> homeInDetail
        LuminaTab.APPEARANCE -> appearanceInDetail
        LuminaTab.SHORTCUTS -> false
    }

    LaunchedEffect(tab) {
        focusManager.clearFocus()
    }

    LaunchedEffect(Unit) {
        viewModel.refreshCustomFonts(context)
        viewModel.savedLooks.dropUnusedFiles(context, featurePrefs)
        if (featurePrefs.autoCheckUpdates) {
            viewModel.checkForAppUpdates(currentVersion = BuildConfig.VERSION_NAME, silentIfUpToDate = true)
        }
    }

    // Quay lại từ Cài đặt máy hoặc đóng bảng chọn bàn phím đều làm cửa sổ nhận lại tiêu điểm.
    val focused = LocalWindowInfo.current.isWindowFocused
    var autoPickerShownOnHome by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(focused) {
        if (focused) {
            viewModel.refreshImeStatus(context)
            delay(500L)
            viewModel.refreshImeStatus(context)
        }
    }
    LaunchedEffect(focused, setupDone, onboardingDone, imeStatus.isEnabledInSystem, imeStatus.isSelectedDefault) {
        if (onboardingDone && !setupDone && focused && imeStatus.isEnabledInSystem && !imeStatus.isSelectedDefault && !autoPickerShownOnHome) {
            autoPickerShownOnHome = true
            delay(220L)
            runCatching {
                (context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager)
                    ?.showInputMethodPicker()
            }
        }
    }
    LaunchedEffect(ready) {
        if (ready) {
            setupDone = true
            SetupState.markDone(context)
        }
    }
    LaunchedEffect(apkDownloadState) {
        val completed = apkDownloadState as? com.example.data.ApkDownloadState.Completed ?: return@LaunchedEffect
        if (com.example.data.AppUpdateDownloader.markAutoInstallTriggered(completed.downloadId)) {
            viewModel.installDownloadedApk(context)
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val tokens = LocalLumina.current
    val overPhoto = onboardingDone && tab == LuminaTab.KEYBOARD && !inDetail
    val statusOnDark = if (overPhoto) LocalKeyboardTokens.current.isDark else tokens.isDark
    LaunchedEffect(statusOnDark, tokens.isDark) { onSystemBars(statusOnDark, tokens.isDark) }

    if (!onboardingDone) {
        OnboardingFlow(
            viewModel = viewModel,
            onCompleted = {
                onboardingDone = true
                if (ready || SetupState.isDone(context)) {
                    setupDone = true
                }
            }
        )
        return
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(tokens.bed)) {
        val useRail = maxWidth >= 720.dp
        val showBar = !useRail && (tab == LuminaTab.SHORTCUTS || !inDetail)
        BackHandler(enabled = tab != LuminaTab.KEYBOARD && !inDetail) {
            tab = LuminaTab.KEYBOARD
        }
        Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).imePadding()) {
            if (useRail) TabRail(tab) { tab = it }
            val body = Modifier.weight(1f).fillMaxHeight()
            AnimatedContent(
                targetState = tab,
                transitionSpec = { LuminaMotion.tabFadeThrough(reduceMotion) },
                label = "lumina_tab_transition",
                modifier = body
            ) { activeTab ->
                tabStateHolder.SaveableStateProvider(activeTab) {
                    when (activeTab) {
                        LuminaTab.KEYBOARD -> HomeTab(
                            viewModel = viewModel,
                            setupDone = setupDone,
                            onOpenAppearance = { editor, option ->
                                wanted = EditorRequest(editor, option)
                                if (editor != null) appearanceInDetail = true
                                tab = LuminaTab.APPEARANCE
                            },
                            onOpenShortcuts = { tab = LuminaTab.SHORTCUTS },
                            onDetailChange = { homeInDetail = it },
                            onSignedOut = onSignedOut,
                            modifier = Modifier.fillMaxSize()
                        )
                        LuminaTab.APPEARANCE -> AppearanceTab(
                            viewModel = viewModel,
                            request = wanted,
                            onRequestDone = { wanted = null },
                            onBack = if (useRail) null else ({ tab = LuminaTab.KEYBOARD }),
                            onDetailChange = { appearanceInDetail = it },
                            draftHistory = appearanceDraft,
                            onDraftHistoryChange = { appearanceDraft = it },
                            modifier = Modifier.fillMaxSize()
                        )
                        LuminaTab.SHORTCUTS -> ShortcutsTab(viewModel = viewModel, modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = showBar,
            enter = if (reduceMotion) EnterTransition.None else {
                fadeIn(tween(160, easing = LuminaMotion.EmphasizedDecelerate)) +
                    slideInVertically(tween(180, easing = LuminaMotion.EmphasizedDecelerate)) { it / 2 }
            },
            exit = if (reduceMotion) ExitTransition.None else {
                fadeOut(tween(110, easing = FastOutLinearInEasing)) +
                    slideOutVertically(tween(130, easing = FastOutLinearInEasing)) { it / 2 }
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            FloatingTabBar(tab, { tab = it })
        }
        SnackbarHost(
            snackbarHostState,
            Modifier.align(Alignment.BottomCenter).imePadding().navigationBarsPadding().padding(bottom = if (showBar) 84.dp else 8.dp)
        )
    }

    val announcement = activeAnnouncement
    val availableUpdate = updateResult as? UpdateCheckResult.UpdateAvailable
    if (announcement != null) {
        RemoteAnnouncementDialog(
            announcement = announcement,
            onDismiss = viewModel::dismissActiveAnnouncement
        )
    } else if (showUpdateDialog && availableUpdate != null) {
        ZalithUpdateDialog(
            update = availableUpdate,
            downloadState = apkDownloadState,
            onStartDownload = { viewModel.startApkDownload(context) },
            onCancelDownload = { viewModel.cancelApkDownload(context) },
            onOpenDownloads = { viewModel.installDownloadedApk(context) },
            onIgnoreVersion = viewModel::ignoreCurrentUpdateVersion,
            onDismiss = viewModel::dismissUpdateDialog
        )
    }
}

/** Thanh nổi: tab đang mở hiện biểu tượng và tên, hai tab kia chỉ hiện biểu tượng. Hỗ trợ cả chạm lẫn kéo ngang để trượt qua các tab. */
@Composable
private fun FloatingTabBar(selected: LuminaTab, onSelect: (LuminaTab) -> Unit, modifier: Modifier = Modifier) {
    val tokens = LocalLumina.current
    val reduce = LocalReduceMotion.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val currentSelected by rememberUpdatedState(selected)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val flickThresholdPx = with(density) { 28.dp.toPx() }
    val tabs = LuminaTab.entries
    Box(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(0f to tokens.bed.copy(alpha = 0f), 0.6f to tokens.bed.copy(alpha = 0.92f)))
            .navigationBarsPadding()
            .padding(top = 28.dp, bottom = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier
                .shadow(10.dp, CircleShape)
                .background(tokens.fnKey, CircleShape)
                .height(60.dp)
                .padding(6.dp)
                .pointerInput(tabs.size, flickThresholdPx) {
                    var startIndex = 0
                    var lastIndex = 0
                    var accumDrag = 0f
                    detectHorizontalDragGestures(
                        onDragStart = {
                            startIndex = currentSelected.ordinal
                            lastIndex = startIndex
                            accumDrag = 0f
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            accumDrag += dragAmount
                            val width = size.width.toFloat()
                            if (width > 0f) {
                                val x = change.position.x.coerceIn(0f, width - 1f)
                                val hit = ((x / width) * tabs.size).toInt().coerceIn(0, tabs.lastIndex)
                                if (hit != lastIndex) {
                                    lastIndex = hit
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentOnSelect(tabs[hit])
                                }
                            }
                        },
                        onDragEnd = {
                            if (lastIndex == startIndex && abs(accumDrag) >= flickThresholdPx) {
                                val step = if (accumDrag > 0f) 1 else -1
                                val next = (startIndex + step).coerceIn(0, tabs.lastIndex)
                                if (next != startIndex) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    currentOnSelect(tabs[next])
                                }
                            }
                        }
                    )
                }
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LuminaTab.entries.forEach { item ->
                val on = item == selected
                val pillBg by animateColorAsState(
                    targetValue = if (on) tokens.ink else Color.Transparent,
                    animationSpec = LuminaMotion.colorSpec(reduce),
                    label = "floating_tab_bg"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (on) tokens.bed else tokens.ink2,
                    animationSpec = LuminaMotion.colorSpec(reduce),
                    label = "floating_tab_tint"
                )
                Row(
                    Modifier
                        .fillMaxHeight()
                        .widthIn(min = 60.dp)
                        .clip(CircleShape)
                        .background(pillBg)
                        .selectable(on, role = Role.Tab, onClick = { onSelect(item) })
                        .testTag(item.testTag)
                        .animateContentSize(
                            if (reduce) tween(0) else tween(170, easing = LuminaMotion.EmphasizedDecelerate)
                        )
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    Icon(
                        item.icon, contentDescription = if (on) null else item.label,
                        tint = iconTint, modifier = Modifier.size(24.dp)
                    )
                    if (on) Text(item.label, style = MaterialTheme.typography.titleSmall, color = tokens.bed, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun TabRail(selected: LuminaTab, onSelect: (LuminaTab) -> Unit) {
    val tokens = LocalLumina.current
    val reduce = LocalReduceMotion.current
    Column(
        Modifier.width(96.dp).fillMaxHeight().background(tokens.key).statusBarsPadding().padding(vertical = 24.dp).selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LuminaTab.entries.forEach { item ->
            val on = item == selected
            val pillBg by animateColorAsState(
                targetValue = if (on) tokens.ink else Color.Transparent,
                animationSpec = LuminaMotion.colorSpec(reduce),
                label = "rail_tab_bg"
            )
            val iconTint by animateColorAsState(
                targetValue = if (on) tokens.bed else tokens.ink2,
                animationSpec = LuminaMotion.colorSpec(reduce),
                label = "rail_tab_icon"
            )
            val labelColor by animateColorAsState(
                targetValue = if (on) tokens.ink else tokens.ink2,
                animationSpec = LuminaMotion.colorSpec(reduce),
                label = "rail_tab_label"
            )
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                    .selectable(on, role = Role.Tab, onClick = { onSelect(item) })
                    .testTag(item.testTag)
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(Modifier.background(pillBg, CircleShape).padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Icon(item.icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
                }
                Text(
                    item.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, textAlign = TextAlign.Center,
                    color = labelColor
                )
            }
        }
    }
}
