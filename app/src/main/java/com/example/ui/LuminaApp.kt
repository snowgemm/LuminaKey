package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Shortcut
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Shortcut
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.LocalLiquidGlass
import com.example.viewmodel.LuminaViewModel

enum class LuminaTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    STUDIO("Gõ thử", Icons.Rounded.Keyboard, Icons.Outlined.Keyboard, "nav_studio"),
    SHORTCUTS("Gõ tắt", Icons.Rounded.Shortcut, Icons.Outlined.Shortcut, "nav_shortcuts"),
    THEMES("Giao diện", Icons.Rounded.Palette, Icons.Outlined.Palette, "nav_themes"),
    SETTINGS("Bảo mật", Icons.Rounded.Shield, Icons.Outlined.Shield, "nav_settings")
}

@Composable
fun LuminaAppShell(
    viewModel: LuminaViewModel,
    onSignedOut: () -> Unit
) {
    var activeTab by rememberSaveable { mutableStateOf(LuminaTab.STUDIO) }
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val glass = LocalLiquidGlass.current

    // Return to primary Studio tab on system back when viewing secondary tabs
    BackHandler(enabled = activeTab != LuminaTab.STUDIO) {
        activeTab = LuminaTab.STUDIO
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    LiquidGlassBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 700.dp

            if (useNavRail) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = glass.glassSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                    ) {
                        LuminaTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }

                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        modifier = Modifier.weight(1f)
                    ) { innerPadding ->
                        LuminaTabContent(
                            tab = activeTab,
                            viewModel = viewModel,
                            onSignedOut = onSignedOut,
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
            } else {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        NavigationBar(
                            containerColor = glass.glassElevatedSurface,
                            tonalElevation = 0.dp
                        ) {
                            LuminaTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        LuminaTabContent(
                            tab = activeTab,
                            viewModel = viewModel,
                            onSignedOut = onSignedOut
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LuminaTabContent(
    tab: LuminaTab,
    viewModel: LuminaViewModel,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (tab) {
        LuminaTab.STUDIO -> StudioTab(viewModel = viewModel, modifier = modifier)
        LuminaTab.SHORTCUTS -> ShortcutsTab(viewModel = viewModel, modifier = modifier)
        LuminaTab.THEMES -> ThemesTab(viewModel = viewModel, modifier = modifier)
        LuminaTab.SETTINGS -> SettingsTab(
            viewModel = viewModel,
            onSignedOut = onSignedOut,
            modifier = modifier
        )
    }
}
