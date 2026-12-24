package com.example.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.ui.theme.LocalKeyboardTokens
import com.example.ui.theme.LocalLumina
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
    // Hỏi máy trước khung hình đầu để người đã bật bàn phím không thấy khối hai bước chớp qua.
    remember(viewModel) { viewModel.refreshImeStatus(context) }
    val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()
    val ready = imeStatus.isEnabledInSystem && imeStatus.isSelectedDefault
    var setupDone by remember { mutableStateOf(ready || SetupState.isDone(context)) }
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val featurePrefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    var inDetail by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable { mutableStateOf(LuminaTab.KEYBOARD) }
    var wanted by remember { mutableStateOf<EditorRequest?>(null) }

    LaunchedEffect(Unit) {
        viewModel.refreshCustomFonts(context)
        viewModel.savedLooks.dropUnusedFiles(context, featurePrefs)
        if (featurePrefs.autoCheckUpdates) {
            viewModel.checkForAppUpdates(currentVersion = BuildConfig.VERSION_NAME, silentIfUpToDate = true)
        }
    }

    // Quay lại từ Cài đặt máy hoặc đóng bảng chọn bàn phím đều làm cửa sổ nhận lại tiêu điểm.
    val focused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(focused) {
        if (focused) {
            viewModel.refreshImeStatus(context)
            delay(500L)
            viewModel.refreshImeStatus(context)
        }
    }
    LaunchedEffect(ready) {
        if (ready) {
            setupDone = true
            SetupState.markDone(context)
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
    val overPhoto = tab == LuminaTab.KEYBOARD && !inDetail
    val statusOnDark = if (overPhoto) LocalKeyboardTokens.current.isDark else tokens.isDark
    LaunchedEffect(statusOnDark, tokens.isDark) { onSystemBars(statusOnDark, tokens.isDark) }

    BoxWithConstraints(Modifier.fillMaxSize().background(tokens.bed)) {
        val useRail = maxWidth >= 720.dp
        val showBar = !useRail && (tab == LuminaTab.SHORTCUTS || !inDetail)
        Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).imePadding()) {
            if (useRail) TabRail(tab) { tab = it }
            val body = Modifier.weight(1f).fillMaxHeight()
            when (tab) {
                LuminaTab.KEYBOARD -> HomeTab(
                    viewModel = viewModel,
                    setupDone = setupDone,
                    onOpenAppearance = { editor, option ->
                        wanted = EditorRequest(editor, option)
                        tab = LuminaTab.APPEARANCE
                    },
                    onDetailChange = { inDetail = it },
                    onSignedOut = onSignedOut,
                    modifier = body
                )
                LuminaTab.APPEARANCE -> AppearanceTab(
                    viewModel = viewModel,
                    request = wanted,
                    onRequestDone = { wanted = null },
                    onBack = if (useRail) null else ({ tab = LuminaTab.KEYBOARD }),
                    onDetailChange = { inDetail = it },
                    modifier = body
                )
                LuminaTab.SHORTCUTS -> ShortcutsTab(viewModel = viewModel, modifier = body)
            }
        }
        if (showBar) FloatingTabBar(tab, { tab = it }, Modifier.align(Alignment.BottomCenter))
        SnackbarHost(
            snackbarHostState,
            Modifier.align(Alignment.BottomCenter).imePadding().navigationBarsPadding().padding(bottom = if (showBar) 84.dp else 8.dp)
        )
    }
}

/** Thanh nổi: tab đang mở hiện biểu tượng và tên, hai tab kia chỉ hiện biểu tượng. */
@Composable
private fun FloatingTabBar(selected: LuminaTab, onSelect: (LuminaTab) -> Unit, modifier: Modifier = Modifier) {
    val tokens = LocalLumina.current
    Box(
        modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(0f to tokens.bed.copy(alpha = 0f), 0.6f to tokens.bed.copy(alpha = 0.92f)))
            .navigationBarsPadding()
            .padding(top = 28.dp, bottom = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            Modifier.shadow(10.dp, CircleShape).background(tokens.fnKey, CircleShape).height(60.dp).padding(6.dp).selectableGroup(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LuminaTab.entries.forEach { item ->
                val on = item == selected
                Row(
                    Modifier
                        .fillMaxHeight()
                        .widthIn(min = 60.dp)
                        .clip(CircleShape)
                        .background(if (on) tokens.ink else Color.Transparent)
                        .selectable(on, role = Role.Tab, onClick = { onSelect(item) })
                        .testTag(item.testTag)
                        .animateContentSize(tween(160))
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    Icon(
                        item.icon, contentDescription = if (on) null else item.label,
                        tint = if (on) tokens.bed else tokens.ink2, modifier = Modifier.size(24.dp)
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
    Column(
        Modifier.width(96.dp).fillMaxHeight().background(tokens.key).statusBarsPadding().padding(vertical = 24.dp).selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LuminaTab.entries.forEach { item ->
            val on = item == selected
            Column(
                Modifier
                    .fillMaxWidth()
                    .selectable(on, interactionSource = null, indication = null, role = Role.Tab, onClick = { onSelect(item) })
                    .testTag(item.testTag)
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(Modifier.background(if (on) tokens.ink else Color.Transparent, CircleShape).padding(horizontal = 18.dp, vertical = 6.dp)) {
                    Icon(item.icon, contentDescription = null, tint = if (on) tokens.bed else tokens.ink2, modifier = Modifier.size(22.dp))
                }
                Text(
                    item.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, textAlign = TextAlign.Center,
                    color = if (on) tokens.ink else tokens.ink2
                )
            }
        }
    }
}
