package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Shortcut
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.LocalLiquidGlass
import com.example.viewmodel.LuminaViewModel

private enum class LuminaDestination(
    val label: String,
    val icon: ImageVector,
    val testTag: String
) {
    SETTINGS("Cài đặt", Icons.Rounded.Tune, "nav_tab_settings"),
    STUDIO("Giao diện", Icons.Rounded.Palette, "nav_tab_studio"),
    COMMUNITY("Cộng đồng", Icons.Rounded.Public, "nav_tab_community"),
    SHORTCUTS("Gõ tắt", Icons.AutoMirrored.Rounded.Shortcut, "nav_tab_shortcuts")
}

/**
 * Adaptive 4-destination LuminaKey companion app shell:
 * Uses NavigationBar on compact phones and NavigationRail on tablets/foldables.
 */
@Composable
fun LuminaAppShell(
    viewModel: LuminaViewModel,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val featurePrefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        viewModel.refreshImeStatus(context)
        viewModel.refreshCustomFonts(context)
        if (featurePrefs.autoCheckUpdates) {
            viewModel.checkForAppUpdates(
                currentVersion = BuildConfig.VERSION_NAME,
                silentIfUpToDate = true
            )
        }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    LiquidGlassBackdrop {
        val glass = LocalLiquidGlass.current
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 720.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = glass.glassSurface.copy(alpha = 0.92f),
                            tonalElevation = 0.dp
                        ) {
                            LuminaDestination.entries.forEachIndexed { index, dest ->
                                NavigationBarItem(
                                    selected = selectedTabIndex == index,
                                    onClick = { selectedTabIndex = index },
                                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                                    label = { Text(dest.label, maxLines = 1) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = glass.glassSurface.copy(alpha = 0.88f),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            LuminaDestination.entries.forEachIndexed { index, dest ->
                                NavigationRailItem(
                                    selected = selectedTabIndex == index,
                                    onClick = { selectedTabIndex = index },
                                    icon = { Icon(dest.icon, contentDescription = dest.label) },
                                    label = { Text(dest.label, maxLines = 1) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        when (LuminaDestination.entries[selectedTabIndex]) {
                            LuminaDestination.SETTINGS -> SettingsTab(
                                viewModel = viewModel,
                                onSignedOut = onSignedOut,
                                modifier = Modifier.fillMaxSize()
                            )
                            LuminaDestination.STUDIO -> ThemesTab(
                                viewModel = viewModel,
                                modifier = Modifier.fillMaxSize()
                            )
                            LuminaDestination.COMMUNITY -> CommunityThemesTab(
                                viewModel = viewModel,
                                onNavigateToStudio = {
                                    selectedTabIndex = LuminaDestination.STUDIO.ordinal
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                            LuminaDestination.SHORTCUTS -> ShortcutsTab(
                                viewModel = viewModel,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }
}
