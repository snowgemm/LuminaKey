package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShortText
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import com.example.ui.theme.LocalLumina
import com.example.viewmodel.LuminaViewModel
import kotlinx.coroutines.delay

private enum class LuminaTab(val label: String, val icon: ImageVector, val testTag: String) {
    KEYBOARD("Bàn phím", Icons.Outlined.Keyboard, "nav_tab_settings"),
    APPEARANCE("Giao diện", Icons.Outlined.Palette, "nav_tab_studio"),
    SHORTCUTS("Gõ tắt", Icons.AutoMirrored.Outlined.ShortText, "nav_tab_shortcuts")
}

/** Khung của app: ba tab, thanh dưới trên điện thoại và cột bên trên máy rộng. */
@Composable
fun LuminaAppShell(
    viewModel: LuminaViewModel,
    onSignedOut: () -> Unit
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

    LaunchedEffect(Unit) {
        viewModel.refreshCustomFonts(context)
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
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp
        // Tab Giao diện đặt bàn phím thật ở đáy nên thanh điều hướng nhường chỗ.
        val keyboardDocked = tab == LuminaTab.APPEARANCE
        val showTabs = !keyboardDocked && !(tab == LuminaTab.KEYBOARD && inDetail)
        val lit = setupDone || tab != LuminaTab.KEYBOARD
        Scaffold(
            containerColor = tokens.bed,
            contentColor = tokens.ink,
            contentWindowInsets = if (keyboardDocked) {
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            } else {
                WindowInsets.safeDrawing
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = { if (!useRail && showTabs) TabBar(tab, lit) { tab = it } }
        ) { innerPadding ->
            Row(Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) TabRail(tab, lit) { tab = it }
                val body = Modifier.weight(1f).fillMaxHeight()
                when (tab) {
                    LuminaTab.KEYBOARD -> HomeTab(
                        viewModel = viewModel,
                        setupDone = setupDone,
                        onOpenAppearance = { tab = LuminaTab.APPEARANCE },
                        onDetailChange = { inDetail = it },
                        onSignedOut = onSignedOut,
                        modifier = body
                    )
                    LuminaTab.APPEARANCE -> AppearanceTab(
                        viewModel = viewModel,
                        bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                        onBack = if (useRail) null else ({ tab = LuminaTab.KEYBOARD }),
                        modifier = body
                    )
                    LuminaTab.SHORTCUTS -> ShortcutsTab(viewModel = viewModel, modifier = body)
                }
            }
        }
    }
}

@Composable
private fun TabBar(selected: LuminaTab, lit: Boolean, onSelect: (LuminaTab) -> Unit) {
    val tokens = LocalLumina.current
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        HorizontalDivider(color = tokens.hairline)
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 4.dp).selectableGroup()) {
            LuminaTab.entries.forEach { TabItem(it, it == selected, lit, { onSelect(it) }, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun TabRail(selected: LuminaTab, lit: Boolean, onSelect: (LuminaTab) -> Unit) {
    Column(
        Modifier.width(96.dp).fillMaxHeight().background(MaterialTheme.colorScheme.surface).padding(vertical = 24.dp).selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LuminaTab.entries.forEach { TabItem(it, it == selected, lit, { onSelect(it) }, Modifier.fillMaxWidth()) }
    }
}

/** [lit] false khi màn hình đã có nút chính sáng: mỗi màn hình chỉ một chỗ sáng. */
@Composable
private fun TabItem(tab: LuminaTab, selected: Boolean, lit: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val tokens = LocalLumina.current
    val pill = if (!selected) Color.Transparent else if (lit) tokens.accent else tokens.fnKey
    Column(
        modifier
            .selectable(selected, interactionSource = null, indication = null, role = Role.Tab, onClick = onClick)
            .testTag(tab.testTag)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(Modifier.background(pill, CircleShape).padding(horizontal = 18.dp, vertical = 4.dp)) {
            Icon(
                tab.icon, contentDescription = null,
                tint = if (!selected) tokens.ink2 else if (lit) tokens.onAccent else tokens.ink,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, textAlign = TextAlign.Center,
            color = if (selected) tokens.ink else tokens.ink2
        )
    }
}
