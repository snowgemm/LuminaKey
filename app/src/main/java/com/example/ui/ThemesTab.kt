package com.example.ui

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BuiltInWallpapers
import com.example.data.ClipboardImageStore
import com.example.data.CuratedPresets
import com.example.data.CustomFontEntry
import com.example.data.FontCategory
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyFontStyle
import com.example.data.KeyMaterialStyle
import com.example.data.KeyPressFxStyle
import com.example.data.KeyShapeStyle
import com.example.data.KeyboardSettings
import com.example.data.KeyboardVisualStyle
import com.example.data.ThemeMode
import com.example.data.TopStripStyle
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LuminaKeyTheme
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.resolveKeyFontFamily
import com.example.ui.theme.resolveKeyFontWeight
import com.example.viewmodel.AiAssistUiState
import com.example.viewmodel.DataUiState
import com.example.viewmodel.KeyboardPanelMode
import com.example.viewmodel.LuminaViewModel
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class StudioSubTab(val label: String) {
    GLASS("Chủ đề & Kính"),
    WALLPAPER("Ảnh nền"),
    FONTS("Font chữ"),
    KEYS("Phím & Bố cục"),
    COLORS("Màu sắc Pro"),
    EFFECTS("Hiệu ứng & Lưu")
}

private enum class PreviewKeyboardMode(val label: String) {
    ABC("ABC"),
    NUMPAD("123"),
    SYMBOLS("?123")
}

/**
 * Pro Theme Studio (6 Tabs + Pinned Interactive Multi-Mode Keyboard Preview + Studio Undo/Redo):
 * 1. Chủ đề & Kính (Visual Style, Material You, Glass Blur/Opacity/Shadow, Gradient Builder, Presets)
 * 2. Ảnh nền (Photo Picker, Built-in Art, X/Y Offset, Zoom, Blur, Dim, Saturation, Tint, Top Fade)
 * 3. Font chữ (24 Bundled Vietnamese Fonts + Search/Category + Zero-Permission SAF .ttf/.otf Upload + App Sync)
 * 4. Phím & Bố cục (Keycap Shape/Material, Alpha/Action Radii, H/V Gaps, Height/Margin/Lift, Top Strip Style)
 * 5. Màu sắc Pro (HSV + Hex + Swatches + Auto Palette Harmony for 8 Channels + Custom Key Border)
 * 6. Hiệu ứng & Lưu (KeyPress FX, Popup, Glide Trail Thickness/Rainbow, JSON Export/Import, Reset)
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun ThemesTab(
    viewModel: LuminaViewModel,
    headerContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val featurePrefs by viewModel.gboardFeaturePrefs.collectAsStateWithLifecycle()
    val themesState by viewModel.themesState.collectAsStateWithLifecycle()
    val customFonts by viewModel.customFonts.collectAsStateWithLifecycle()
    val hasMoreThemes by viewModel.hasMoreThemes.collectAsStateWithLifecycle()
    val isLoadingMoreThemes by viewModel.isLoadingMoreThemes.collectAsStateWithLifecycle()

    val currentMode = ThemeMode.fromRaw(settings.themeMode)
    val currentStyle = runCatching { KeyboardVisualStyle.valueOf(featurePrefs.visualStyle) }
        .getOrDefault(KeyboardVisualStyle.LIQUID_GLASS)

    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }
    var newThemeName by rememberSaveable { mutableStateOf("") }
    var showPublishDialog by rememberSaveable { mutableStateOf(false) }

    // Live Preview State
    var previewMode by remember { mutableStateOf(PreviewKeyboardMode.ABC) }
    var livePreviewText by remember { mutableStateOf("Tiếng Việt Liquid Glass ") }
    var previewShifted by remember { mutableStateOf(false) }

    // Studio Undo / Redo Stacks (up to 16 snapshots)
    val undoStack = remember { mutableStateListOf<Pair<KeyboardSettings, GboardFeaturePrefs>>() }
    val redoStack = remember { mutableStateListOf<Pair<KeyboardSettings, GboardFeaturePrefs>>() }

    fun pushStudioUndo() {
        val snap = settings to featurePrefs
        if (undoStack.lastOrNull() != snap) {
            undoStack.add(snap)
            if (undoStack.size > 16) undoStack.removeAt(0)
            redoStack.clear()
        }
    }

    fun applyStudioSettings(transform: (KeyboardSettings) -> KeyboardSettings) {
        pushStudioUndo()
        viewModel.updateSettings(transform)
    }

    fun applyStudioPrefs(transform: (GboardFeaturePrefs) -> GboardFeaturePrefs) {
        pushStudioUndo()
        viewModel.updateGboardFeaturePrefs(transform)
    }

    // Font Search & Category Filter + Rename Dialog
    var fontSearchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFontCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var renamingCustomFont by remember { mutableStateOf<CustomFontEntry?>(null) }
    var renameFontDraft by remember { mutableStateOf("") }

    // Zero-permission Photo Picker for Wallpaper
    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pushStudioUndo()
            viewModel.setCustomWallpaper(context, uri)
            viewModel.updateGboardFeaturePrefs {
                it.copy(
                    visualStyle = KeyboardVisualStyle.CUSTOM_WALLPAPER.name,
                    wallpaperPresetId = "",
                    gradientEnabled = false,
                    activeCommunityThemeId = ""
                )
            }
        }
    }

    // Zero-permission SAF Document Picker for Custom .ttf / .otf Fonts
    val fontFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pushStudioUndo()
            viewModel.importCustomFont(context, uri)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
        ) {
            // Pinned Header + Live Interactive Multi-Mode Keyboard Preview
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Studio Giao diện Pro",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Tùy biến toàn diện & xem trước trực tiếp",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = {
                                if (undoStack.isNotEmpty()) {
                                    redoStack.add(settings to featurePrefs)
                                    val prev = undoStack.removeAt(undoStack.lastIndex)
                                    viewModel.updateSettings { prev.first }
                                    viewModel.updateGboardFeaturePrefs { prev.second }
                                }
                            },
                            enabled = undoStack.isNotEmpty(),
                            modifier = Modifier.testTag("studio_undo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Hoàn tác Studio")
                        }
                        IconButton(
                            onClick = {
                                if (redoStack.isNotEmpty()) {
                                    undoStack.add(settings to featurePrefs)
                                    val next = redoStack.removeAt(redoStack.lastIndex)
                                    viewModel.updateSettings { next.first }
                                    viewModel.updateGboardFeaturePrefs { next.second }
                                }
                            },
                            enabled = redoStack.isNotEmpty(),
                            modifier = Modifier.testTag("studio_redo_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Làm lại Studio")
                        }
                        OutlinedButton(
                            onClick = { showPublishDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.testTag("studio_publish_community_button")
                        ) {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Đăng", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                // Live Interactive Keyboard Preview Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        // Top Preview Controls: Typed buffer + Mode Switcher (ABC / 123 / ?123 / Dark-Light)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = livePreviewText + "▌",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { livePreviewText = "" }
                            )
                            PreviewKeyboardMode.entries.forEach { mode ->
                                val selected = previewMode == mode
                                Surface(
                                    onClick = { previewMode = mode },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                    modifier = Modifier.testTag("studio_preview_mode_${mode.name.lowercase()}")
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    applyStudioPrefs { it.copy(customThemeDarkSurface = !it.customThemeDarkSurface) }
                                    viewModel.updateSettings { it.copy(themeMode = ThemeMode.CUSTOM.name) }
                                },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.testTag("studio_preview_dark_toggle")
                            ) {
                                Icon(
                                    imageVector = if (featurePrefs.customThemeDarkSurface) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                    contentDescription = "Chuyển nền Sáng / Tối",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(5.dp)
                                        .size(16.dp)
                                )
                            }
                        }

                        val previewPrefs = remember(featurePrefs) {
                            featurePrefs.copy(
                                floatingKeyboardMode = false,
                                splitKeyboardMode = false,
                                bottomLiftDp = 0
                            )
                        }
                        val previewPanel = if (previewMode == PreviewKeyboardMode.NUMPAD) {
                            KeyboardPanelMode.NUMPAD
                        } else {
                            KeyboardPanelMode.NONE
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                        ) {
                            LuminaKeyTheme(settings = settings, featurePrefs = previewPrefs) {
                                LiquidGlassKeyboard(
                                    settings = settings.copy(keyboardHeightScale = settings.keyboardHeightScale.coerceAtMost(0.90)),
                                    featurePrefs = previewPrefs,
                                    isShifted = previewShifted,
                                    isCapsLock = false,
                                    isSymbolsLayer = previewMode == PreviewKeyboardMode.SYMBOLS,
                                    panelMode = previewPanel,
                                    isSensitiveField = false,
                                    suggestions = listOf("LuminaKey", "Liquid Glass", "Tiếng Việt"),
                                    aiSuggestions = emptyList(),
                                    spellFix = null,
                                    matchingShortcutExpansion = null,
                                    isFetchingAiSuggestions = false,
                                    aiAssistState = AiAssistUiState.Idle,
                                    recentEmojis = listOf("✨", "❤️", "😂", "🔥"),
                                    showAiControls = false,
                                    onCharKey = { ch ->
                                        val out = if (previewShifted) ch.uppercaseChar() else ch.lowercaseChar()
                                        livePreviewText += out
                                        previewShifted = false
                                    },
                                    onPunctuationKey = { p -> livePreviewText += p },
                                    onBackspace = { if (livePreviewText.isNotEmpty()) livePreviewText = livePreviewText.dropLast(1) },
                                    onSpace = { livePreviewText += " " },
                                    onEnter = { livePreviewText += " " },
                                    onShift = { previewShifted = !previewShifted },
                                    onToggleSymbols = {
                                        previewMode = if (previewMode == PreviewKeyboardMode.SYMBOLS) {
                                            PreviewKeyboardMode.ABC
                                        } else {
                                            PreviewKeyboardMode.SYMBOLS
                                        }
                                    },
                                    onSelectPanel = { next ->
                                        if (next == KeyboardPanelMode.NONE) previewMode = PreviewKeyboardMode.ABC
                                    },
                                    onToggleInputMethod = {},
                                    onCycleLanguage = {},
                                    onSetOneHanded = {},
                                    onSuggestionClick = { s -> livePreviewText += "$s " },
                                    onEmojiClick = { e -> livePreviewText += e },
                                    onRunAiAction = {},
                                    onApplyAiResult = {},
                                    onDismissAi = {}
                                )
                            }
                        }
                    }
                }

                // 6 Studio Sub-Tab Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioSubTab.entries.forEachIndexed { idx, tab ->
                        FilterChip(
                            selected = selectedSubTab == idx,
                            onClick = { selectedSubTab = idx },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("studio_subtab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            // Scrollable Studio Controls Area
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                headerContent?.invoke()

                when (StudioSubTab.entries[selectedSubTab]) {
                    // ==================== TAB 1: CHỦ ĐỀ & KÍNH ====================
                    StudioSubTab.GLASS -> {
                        LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                StudioHeader(Icons.Rounded.AutoAwesome, "Phong cách & Độ trong suốt")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    KeyboardVisualStyle.entries.forEach { style ->
                                        FilterChip(
                                            selected = currentStyle == style,
                                            onClick = { applyStudioPrefs { it.copy(visualStyle = style.name) } },
                                            label = { Text(style.label) },
                                            modifier = Modifier.testTag("visual_style_${style.name.lowercase()}")
                                        )
                                    }
                                }

                                Surface(
                                    onClick = {
                                        applyStudioSettings { it.copy(themeMode = ThemeMode.SYSTEM_DYNAMIC.name) }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (currentMode == ThemeMode.SYSTEM_DYNAMIC) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (currentMode == ThemeMode.SYSTEM_DYNAMIC) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("theme_system_dynamic_card")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Material You theo hình nền Android", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "Tự đồng bộ bảng màu Sáng / Tối hệ thống",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (currentMode == ThemeMode.SYSTEM_DYNAMIC) {
                                            Icon(Icons.Rounded.Check, contentDescription = "Đang chọn", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }

                                StudioSliderRow(
                                    label = "Độ đục bề mặt kính",
                                    valueText = "${(settings.glassOpacity * 100).roundToInt()}%",
                                    value = settings.glassOpacity.toFloat().coerceIn(0.20f, 0.95f),
                                    valueRange = 0.20f..0.95f,
                                    onValueChange = { v -> viewModel.updateSettings { it.copy(glassOpacity = v.toDouble()) } },
                                    testTag = "slider_glass_opacity"
                                )
                                StudioSliderRow(
                                    label = "Độ mờ nền (Blur)",
                                    valueText = "${featurePrefs.glassBlurDp.roundToInt()} dp",
                                    value = featurePrefs.glassBlurDp.coerceIn(0f, 28f),
                                    valueRange = 0f..28f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(glassBlurDp = v) } },
                                    testTag = "slider_glass_blur"
                                )
                                StudioSliderRow(
                                    label = "Độ sáng viền phản quang",
                                    valueText = "${(featurePrefs.specularRimIntensity * 100).roundToInt()}%",
                                    value = featurePrefs.specularRimIntensity.coerceIn(0f, 1.0f),
                                    valueRange = 0f..1.0f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(specularRimIntensity = v) } },
                                    testTag = "slider_specular_rim"
                                )
                                StudioSliderRow(
                                    label = "Đổ bóng nổi của phím",
                                    valueText = "${featurePrefs.keyShadowElevationDp.roundToInt()} dp",
                                    value = featurePrefs.keyShadowElevationDp.coerceIn(0f, 8f),
                                    valueRange = 0f..8f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(keyShadowElevationDp = v) } },
                                    testTag = "slider_key_shadow"
                                )
                            }
                        }

                        // Multi-stop Gradient Builder
                        StudioGradientBuilderCard(
                            featurePrefs = featurePrefs,
                            onUpdateGradient = { enabled, startHex, endHex, angle, dark ->
                                applyStudioPrefs {
                                    it.copy(
                                        gradientEnabled = enabled,
                                        gradientStartHex = startHex,
                                        gradientEndHex = endHex,
                                        gradientAngleDeg = angle,
                                        customThemeDarkSurface = dark ?: it.customThemeDarkSurface,
                                        wallpaperPresetId = if (enabled) "" else it.wallpaperPresetId,
                                        activeCommunityThemeId = ""
                                    )
                                }
                                if (enabled) {
                                    viewModel.updateSettings { it.copy(themeMode = ThemeMode.CUSTOM.name) }
                                }
                            }
                        )

                        // Curated Presets
                        Text(
                            text = "Bộ chủ đề tuyển chọn",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CuratedPresets.all.forEach { preset ->
                                val isSelected = currentMode == ThemeMode.PRESET && settings.selectedPresetId == preset.id
                                val accentColor = parseHexColor(preset.accentHex, MaterialTheme.colorScheme.primary)
                                val tintColor = parseHexColor(preset.tintHex, MaterialTheme.colorScheme.surface)

                                Surface(
                                    onClick = {
                                        pushStudioUndo()
                                        viewModel.updateSettings {
                                            it.copy(
                                                themeMode = ThemeMode.PRESET.name,
                                                selectedPresetId = preset.id,
                                                glassOpacity = preset.glassOpacity,
                                                customAccentHex = preset.accentHex
                                            )
                                        }
                                        viewModel.updateGboardFeaturePrefs {
                                            it.copy(
                                                visualStyle = KeyboardVisualStyle.LIQUID_GLASS.name,
                                                customThemeDarkSurface = preset.darkSurface,
                                                gradientEnabled = false,
                                                wallpaperImagePath = "",
                                                wallpaperPresetId = preset.wallpaperPresetId,
                                                customKeyFillHex = "",
                                                customKeyTextHex = "",
                                                activeCommunityThemeId = ""
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(20.dp),
                                    color = tintColor.copy(alpha = 0.94f),
                                    border = BorderStroke(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) accentColor else accentColor.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier
                                        .width(152.dp)
                                        .testTag("theme_preset_${preset.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(accentColor)
                                            )
                                            if (isSelected) {
                                                Icon(Icons.Rounded.Check, contentDescription = "Đang dùng", tint = accentColor, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Text(
                                            text = preset.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (preset.darkSurface) Color.White else Color(0xFF0F172A),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = preset.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (preset.darkSurface) Color(0xFFCBD5E1) else Color(0xFF475569),
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }

                        // Save Personal Cloud Preset
                        LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                StudioHeader(Icons.Rounded.Save, "Lưu bộ phối cá nhân")
                                OutlinedTextField(
                                    value = newThemeName,
                                    onValueChange = { if (it.length <= 40) newThemeName = it },
                                    label = { Text("Tên chủ đề cá nhân") },
                                    placeholder = { Text("Ví dụ: Biển Đêm Liquid Glass") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("custom_theme_name_input")
                                )
                                Button(
                                    onClick = {
                                        val name = newThemeName.trim().ifEmpty { "Chủ đề cá nhân" }
                                        viewModel.saveCustomTheme(
                                            name = name,
                                            accentHex = settings.customAccentHex,
                                            tintHex = featurePrefs.wallpaperTintHex.ifBlank {
                                                if (featurePrefs.customThemeDarkSurface) "#0F172A" else "#F0F9FF"
                                            },
                                            glassOpacity = settings.glassOpacity,
                                            darkSurface = featurePrefs.customThemeDarkSurface
                                        )
                                        newThemeName = ""
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("save_custom_theme_button")
                                ) {
                                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Lưu lên đám mây")
                                }
                            }
                        }

                        val savedThemes = (themesState as? DataUiState.Success)?.data.orEmpty()
                        if (savedThemes.isNotEmpty()) {
                            Text(
                                text = "Chủ đề cá nhân (${savedThemes.size}) · Nhấn giữ để xóa",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            savedThemes.forEach { custom ->
                                var showMenu by remember(custom.id) { mutableStateOf(false) }
                                val swatch = parseHexColor(custom.accentHex, MaterialTheme.colorScheme.primary)
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    LiquidGlassCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .combinedClickable(
                                                    onClick = {
                                                        pushStudioUndo()
                                                        viewModel.updateGboardFeaturePrefs {
                                                            it.copy(customThemeDarkSurface = custom.darkSurface)
                                                        }
                                                        viewModel.updateSettings {
                                                            it.copy(
                                                                themeMode = ThemeMode.CUSTOM.name,
                                                                customAccentHex = custom.accentHex,
                                                                glassOpacity = custom.glassOpacity
                                                            )
                                                        }
                                                    },
                                                    onLongClick = { showMenu = true }
                                                )
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(swatch)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(custom.name, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    text = "${custom.accentHex} • Độ đục ${(custom.glassOpacity * 100).roundToInt()}%",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                        DropdownMenuItem(
                                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                            text = { Text("Xóa chủ đề này", color = MaterialTheme.colorScheme.error) },
                                            onClick = {
                                                showMenu = false
                                                viewModel.deleteCustomTheme(custom.id)
                                            }
                                        )
                                    }
                                }
                            }
                            if (hasMoreThemes) {
                                OutlinedButton(
                                    onClick = { viewModel.loadMoreThemes() },
                                    enabled = !isLoadingMoreThemes,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("load_more_themes_button")
                                ) {
                                    if (isLoadingMoreThemes) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Đang tải thêm...")
                                    } else {
                                        Text("Tải thêm chủ đề")
                                    }
                                }
                            }
                        }
                    }

                    // ==================== TAB 2: ẢNH NỀN ====================
                    StudioSubTab.WALLPAPER -> {
                        LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                StudioHeader(Icons.Rounded.Wallpaper, "Ảnh nền & Lớp phủ")
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            wallpaperPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("pick_keyboard_wallpaper_button")
                                    ) {
                                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Chọn ảnh từ máy")
                                    }
                                    if (featurePrefs.wallpaperImagePath.isNotBlank() || featurePrefs.wallpaperPresetId.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                pushStudioUndo()
                                                viewModel.clearCustomWallpaper()
                                                viewModel.updateGboardFeaturePrefs {
                                                    it.copy(
                                                        wallpaperPresetId = "",
                                                        visualStyle = KeyboardVisualStyle.LIQUID_GLASS.name
                                                    )
                                                }
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text("Bỏ ảnh")
                                        }
                                    }
                                }

                                if (featurePrefs.wallpaperImagePath.isNotBlank()) {
                                    val bmp by produceState<Bitmap?>(initialValue = null, key1 = featurePrefs.wallpaperImagePath) {
                                        value = withContext(Dispatchers.IO) {
                                            ClipboardImageStore.decodeThumbnail(featurePrefs.wallpaperImagePath, 420)
                                        }
                                    }
                                    val safeBmp = bmp
                                    if (safeBmp != null && !safeBmp.isRecycled) {
                                        Image(
                                            bitmap = safeBmp.asImageBitmap(),
                                            contentDescription = "Ảnh nền bàn phím đã chọn",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(86.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                        )
                                    }
                                }

                                Text("Ảnh nền nghệ thuật có sẵn", style = MaterialTheme.typography.titleSmall)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    BuiltInWallpapers.all.filter { it.drawableRes != null }.forEach { wp ->
                                        val isSelected = featurePrefs.wallpaperPresetId == wp.id && featurePrefs.wallpaperImagePath.isBlank()
                                        Box(
                                            modifier = Modifier
                                                .width(108.dp)
                                                .height(78.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .border(
                                                    width = if (isSelected) 2.5.dp else 1.dp,
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                    shape = RoundedCornerShape(14.dp)
                                                )
                                                .clickable {
                                                    applyStudioPrefs {
                                                        it.copy(
                                                            visualStyle = KeyboardVisualStyle.CUSTOM_WALLPAPER.name,
                                                            wallpaperImagePath = "",
                                                            wallpaperPresetId = wp.id,
                                                            gradientEnabled = false,
                                                            customThemeDarkSurface = wp.isDark
                                                        )
                                                    }
                                                }
                                                .testTag("wallpaper_preset_${wp.id}")
                                        ) {
                                            Image(
                                                painter = painterResource(id = wp.drawableRes!!),
                                                contentDescription = wp.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)))
                                                    )
                                            )
                                            Text(
                                                text = wp.name,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(6.dp)
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                StudioSliderRow(
                                    label = "Làm mờ ảnh nền (Blur)",
                                    valueText = "${featurePrefs.wallpaperBlurDp.roundToInt()} dp",
                                    value = featurePrefs.wallpaperBlurDp.coerceIn(0f, 24f),
                                    valueRange = 0f..24f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(wallpaperBlurDp = v) } }
                                )
                                StudioSliderRow(
                                    label = "Làm tối ảnh nền (Dim)",
                                    valueText = "${(featurePrefs.wallpaperDimAlpha * 100).roundToInt()}%",
                                    value = featurePrefs.wallpaperDimAlpha.coerceIn(0f, 0.75f),
                                    valueRange = 0f..0.75f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(wallpaperDimAlpha = v) } }
                                )
                                StudioSliderRow(
                                    label = "Độ bão hòa màu ảnh",
                                    valueText = "${(featurePrefs.wallpaperSaturation * 100).roundToInt()}%",
                                    value = featurePrefs.wallpaperSaturation.coerceIn(0f, 2.0f),
                                    valueRange = 0f..2.0f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(wallpaperSaturation = v) } }
                                )
                                StudioSliderRow(
                                    label = "Phủ lớp màu kính lên ảnh",
                                    valueText = "${(featurePrefs.wallpaperTintAlpha * 100).roundToInt()}%",
                                    value = featurePrefs.wallpaperTintAlpha.coerceIn(0f, 0.75f),
                                    valueRange = 0f..0.75f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(wallpaperTintAlpha = v) } }
                                )
                                StudioSliderRow(
                                    label = "Phóng to ảnh (Zoom)",
                                    valueText = "${(featurePrefs.wallpaperZoom * 100).roundToInt()}%",
                                    value = featurePrefs.wallpaperZoom.coerceIn(1.0f, 1.8f),
                                    valueRange = 1.0f..1.8f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(wallpaperZoom = v) } }
                                )
                                StudioSliderRow(
                                    label = "Dịch khung ngang (X)",
                                    valueText = "${(featurePrefs.wallpaperOffsetX * 100).roundToInt()}%",
                                    value = featurePrefs.wallpaperOffsetX.coerceIn(-1.0f, 1.0f),
                                    valueRange = -1.0f..1.0f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(wallpaperOffsetX = v) } }
                                )
                                StudioSliderRow(
                                    label = "Dịch khung dọc (Y)",
                                    valueText = "${(featurePrefs.wallpaperOffsetY * 100).roundToInt()}%",
                                    value = featurePrefs.wallpaperOffsetY.coerceIn(-1.0f, 1.0f),
                                    valueRange = -1.0f..1.0f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(wallpaperOffsetY = v) } }
                                )
                                StudioSwitchRow(
                                    title = "Làm mượt mép trên ảnh nền",
                                    subtitle = "Tạo chuyển tiếp êm dịu giữa ứng dụng và bàn phím",
                                    checked = featurePrefs.wallpaperTopFade,
                                    onCheckedChange = { checked ->
                                        applyStudioPrefs { it.copy(wallpaperTopFade = checked) }
                                    }
                                )
                            }
                        }
                    }

                    // ==================== TAB 3: FONT CHỮ (24 FONTS + SAF UPLOAD) ====================
                    StudioSubTab.FONTS -> {
                        // Upload Custom Font + App Sync Card
                        LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                StudioHeader(Icons.Rounded.FontDownload, "Font tùy chỉnh & Đồng bộ")
                                Button(
                                    onClick = {
                                        fontFilePicker.launch(
                                            arrayOf(
                                                "font/ttf",
                                                "font/otf",
                                                "application/x-font-ttf",
                                                "application/x-font-opentype",
                                                "application/octet-stream",
                                                "*/*"
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("studio_upload_custom_font_button")
                                ) {
                                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Tải font từ máy (.ttf / .otf)")
                                }

                                StudioSwitchRow(
                                    title = "Đồng bộ font cho toàn ứng dụng",
                                    subtitle = "Áp dụng font bàn phím cho cả app cài đặt LuminaKey",
                                    checked = featurePrefs.syncFontToCompanionApp,
                                    onCheckedChange = { checked ->
                                        applyStudioPrefs { it.copy(syncFontToCompanionApp = checked) }
                                    }
                                )

                                // Uploaded Custom Fonts List (Long-press to Rename / Delete)
                                if (customFonts.isNotEmpty()) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                    Text(
                                        text = "Font bạn đã tải lên (${customFonts.size}) · Nhấn giữ để đổi tên / xóa",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    customFonts.forEach { entry ->
                                        val isActive = featurePrefs.keyFontStyle == KeyFontStyle.CUSTOM_UPLOADED.name &&
                                            featurePrefs.customFontPath == entry.filePath
                                        val customFamily = remember(entry.filePath) {
                                            resolveKeyFontFamily(KeyFontStyle.CUSTOM_UPLOADED.name, entry.filePath)
                                        }
                                        var showFontMenu by remember(entry.id) { mutableStateOf(false) }

                                        Box(modifier = Modifier.fillMaxWidth()) {
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                                border = BorderStroke(
                                                    width = if (isActive) 1.6.dp else 1.dp,
                                                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .combinedClickable(
                                                        onClick = {
                                                            applyStudioPrefs {
                                                                it.copy(
                                                                    keyFontStyle = KeyFontStyle.CUSTOM_UPLOADED.name,
                                                                    customFontPath = entry.filePath,
                                                                    customFontDisplayName = entry.displayName
                                                                )
                                                            }
                                                        },
                                                        onLongClick = { showFontMenu = true }
                                                    )
                                                    .testTag("custom_font_item_${entry.id}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = entry.displayName,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = "Tiếng Việt chuẩn • AaBbCc 0123",
                                                            fontFamily = customFamily,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1
                                                        )
                                                    }
                                                    if (isActive) {
                                                        Icon(Icons.Rounded.Check, contentDescription = "Đang dùng", tint = MaterialTheme.colorScheme.primary)
                                                    }
                                                }
                                            }
                                            DropdownMenu(expanded = showFontMenu, onDismissRequest = { showFontMenu = false }) {
                                                DropdownMenuItem(
                                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                                    text = { Text("Đổi tên font") },
                                                    onClick = {
                                                        showFontMenu = false
                                                        renamingCustomFont = entry
                                                        renameFontDraft = entry.displayName
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                                    text = { Text("Xóa font này", color = MaterialTheme.colorScheme.error) },
                                                    onClick = {
                                                        showFontMenu = false
                                                        viewModel.deleteCustomFont(context, entry.id)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 24 Bundled Vietnamese Fonts Library with Search & Category Chips
                        LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                StudioHeader(Icons.Rounded.FontDownload, "Kho 24 Font Tiếng Việt cài sẵn")
                                OutlinedTextField(
                                    value = fontSearchQuery,
                                    onValueChange = { fontSearchQuery = it },
                                    placeholder = { Text("Tìm font (Inter, Nunito, JetBrains, Dancing...)") },
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("studio_font_search_input")
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FilterChip(
                                        selected = selectedFontCategory == null,
                                        onClick = { selectedFontCategory = null },
                                        label = { Text("Tất cả") }
                                    )
                                    FontCategory.entries.filter { it != FontCategory.CUSTOM }.forEach { cat ->
                                        FilterChip(
                                            selected = selectedFontCategory == cat.name,
                                            onClick = {
                                                selectedFontCategory = if (selectedFontCategory == cat.name) null else cat.name
                                            },
                                            label = { Text(cat.label) }
                                        )
                                    }
                                }

                                val filteredFonts = remember(fontSearchQuery, selectedFontCategory) {
                                    val q = fontSearchQuery.trim().lowercase()
                                    KeyFontStyle.entries.filter { style ->
                                        style != KeyFontStyle.CUSTOM_UPLOADED &&
                                            (selectedFontCategory == null || style.category.name == selectedFontCategory) &&
                                            (q.isEmpty() || style.label.lowercase().contains(q) || style.category.label.lowercase().contains(q))
                                    }
                                }

                                // 2-column symmetric font grid
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    filteredFonts.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            pair.forEach { font ->
                                                val selected = featurePrefs.keyFontStyle == font.name
                                                val previewFamily = remember(font.name) {
                                                    resolveKeyFontFamily(font.name)
                                                }
                                                Surface(
                                                    onClick = {
                                                        applyStudioPrefs {
                                                            it.copy(
                                                                keyFontStyle = font.name,
                                                                customFontPath = ""
                                                            )
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = if (selected) {
                                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                                    },
                                                    border = BorderStroke(
                                                        width = if (selected) 1.8.dp else 1.dp,
                                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("studio_font_${font.name.lowercase()}")
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(11.dp),
                                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = font.label,
                                                                style = MaterialTheme.typography.labelLarge,
                                                                fontWeight = FontWeight.SemiBold,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            if (selected) {
                                                                Icon(
                                                                    Icons.Rounded.Check,
                                                                    contentDescription = "Đang dùng",
                                                                    tint = MaterialTheme.colorScheme.primary,
                                                                    modifier = Modifier.size(16.dp)
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            text = "Tiếng Việt 123",
                                                            fontFamily = previewFamily,
                                                            fontWeight = resolveKeyFontWeight(featurePrefs.keyFontWeightLevel),
                                                            fontSize = 15.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = font.category.label,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                            if (pair.size == 1) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                StudioSliderRow(
                                    label = "Độ đậm nét chữ",
                                    valueText = when (featurePrefs.keyFontWeightLevel.coerceIn(0, 3)) {
                                        0 -> "Mảnh"
                                        1 -> "Thường"
                                        2 -> "Bán đậm"
                                        else -> "Đậm"
                                    },
                                    value = featurePrefs.keyFontWeightLevel.coerceIn(0, 3).toFloat(),
                                    valueRange = 0f..3f,
                                    steps = 2,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(keyFontWeightLevel = v.roundToInt().coerceIn(0, 3)) } }
                                )
                                StudioSliderRow(
                                    label = "Kích thước chữ trên phím",
                                    valueText = "${(featurePrefs.keyFontScale * 100).roundToInt()}%",
                                    value = featurePrefs.keyFontScale.coerceIn(0.82f, 1.30f),
                                    valueRange = 0.82f..1.30f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(keyFontScale = v) } }
                                )
                                StudioSliderRow(
                                    label = "Giãn cách ký tự (Letter Spacing)",
                                    valueText = "${String.format("%.1f", featurePrefs.keyLetterSpacingSp)} sp",
                                    value = featurePrefs.keyLetterSpacingSp.coerceIn(-0.5f, 2.0f),
                                    valueRange = -0.5f..2.0f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(keyLetterSpacingSp = v) } }
                                )
                                StudioSliderRow(
                                    label = "Cỡ ký hiệu phụ (góc phải)",
                                    valueText = "${(featurePrefs.secondaryHintScale * 100).roundToInt()}%",
                                    value = featurePrefs.secondaryHintScale.coerceIn(0.75f, 1.35f),
                                    valueRange = 0.75f..1.35f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(secondaryHintScale = v) } }
                                )
                                StudioSliderRow(
                                    label = "Độ rõ ký hiệu phụ",
                                    valueText = "${(featurePrefs.secondaryHintAlpha * 100).roundToInt()}%",
                                    value = featurePrefs.secondaryHintAlpha.coerceIn(0.30f, 1.0f),
                                    valueRange = 0.30f..1.0f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(secondaryHintAlpha = v) } }
                                )
                            }
                        }
                    }

                    // ==================== TAB 4: PHÍM & BỐ CỤC ====================
                    StudioSubTab.KEYS -> {
                        LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                StudioHeader(Icons.Rounded.Keyboard, "Hình dáng & Chất liệu Phím")

                                Text("Kiểu hình dáng phím", style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    KeyShapeStyle.entries.forEach { shape ->
                                        FilterChip(
                                            selected = featurePrefs.keyShapeStyle == shape.name,
                                            onClick = { applyStudioPrefs { it.copy(keyShapeStyle = shape.name) } },
                                            label = { Text(shape.label) },
                                            modifier = Modifier.testTag("key_shape_${shape.name.lowercase()}")
                                        )
                                    }
                                }

                                Text("Chất liệu bề mặt phím", style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    KeyMaterialStyle.entries.forEach { mat ->
                                        FilterChip(
                                            selected = featurePrefs.keyMaterialStyle == mat.name,
                                            onClick = { applyStudioPrefs { it.copy(keyMaterialStyle = mat.name) } },
                                            label = { Text(mat.label) },
                                            modifier = Modifier.testTag("key_mat_${mat.name.lowercase()}")
                                        )
                                    }
                                }

                                Text("Kiểu thanh công cụ trên", style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    TopStripStyle.entries.forEach { style ->
                                        FilterChip(
                                            selected = featurePrefs.topStripStyle == style.name,
                                            onClick = { applyStudioPrefs { it.copy(topStripStyle = style.name) } },
                                            label = { Text(style.label) }
                                        )
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                StudioSliderRow(
                                    label = "Bo góc phím chữ",
                                    valueText = "${settings.keyCornerRadiusDp.roundToInt()} dp",
                                    value = settings.keyCornerRadiusDp.toFloat().coerceIn(4f, 22f),
                                    valueRange = 4f..22f,
                                    onValueChange = { v -> viewModel.updateSettings { it.copy(keyCornerRadiusDp = v.toDouble()) } }
                                )
                                StudioSliderRow(
                                    label = "Bo góc phím chức năng (Shift / Enter)",
                                    valueText = "${featurePrefs.actionKeyCornerRadiusDp.roundToInt()} dp",
                                    value = featurePrefs.actionKeyCornerRadiusDp.coerceIn(4f, 24f),
                                    valueRange = 4f..24f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(actionKeyCornerRadiusDp = v) } }
                                )
                                StudioSliderRow(
                                    label = "Khoảng cách ngang giữa phím",
                                    valueText = "${featurePrefs.keyGapDp.roundToInt()} dp",
                                    value = featurePrefs.keyGapDp.coerceIn(2f, 8f),
                                    valueRange = 2f..8f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(keyGapDp = v) } }
                                )
                                StudioSliderRow(
                                    label = "Khoảng cách dọc giữa hàng",
                                    valueText = "${featurePrefs.keyVerticalGapDp.roundToInt()} dp",
                                    value = featurePrefs.keyVerticalGapDp.coerceIn(3f, 10f),
                                    valueRange = 3f..10f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(keyVerticalGapDp = v) } }
                                )
                                StudioSliderRow(
                                    label = "Chiều cao bàn phím",
                                    valueText = "${(settings.keyboardHeightScale * 100).roundToInt()}%",
                                    value = settings.keyboardHeightScale.toFloat().coerceIn(0.80f, 1.30f),
                                    valueRange = 0.80f..1.30f,
                                    onValueChange = { v -> viewModel.updateSettings { it.copy(keyboardHeightScale = v.toDouble()) } }
                                )
                                StudioSliderRow(
                                    label = "Lề hai bên bàn phím",
                                    valueText = "${featurePrefs.sideMarginDp} dp",
                                    value = featurePrefs.sideMarginDp.toFloat().coerceIn(0f, 16f),
                                    valueRange = 0f..16f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(sideMarginDp = v.roundToInt()) } }
                                )
                                StudioSliderRow(
                                    label = "Đẩy đáy bàn phím lên thêm",
                                    valueText = "${featurePrefs.bottomLiftDp} dp",
                                    value = featurePrefs.bottomLiftDp.toFloat().coerceIn(0f, 28f),
                                    valueRange = 0f..28f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(bottomLiftDp = v.roundToInt()) } }
                                )
                            }
                        }
                    }

                    // ==================== TAB 5: MÀU SẮC PRO ====================
                    StudioSubTab.COLORS -> {
                        StudioColorMixerCard(
                            settings = settings,
                            featurePrefs = featurePrefs,
                            onUpdateAccent = { hex ->
                                applyStudioSettings {
                                    it.copy(themeMode = ThemeMode.CUSTOM.name, customAccentHex = hex)
                                }
                            },
                            onUpdatePrefColor = { slot, hex ->
                                applyStudioPrefs {
                                    when (slot) {
                                        ColorSlotTarget.TINT -> it.copy(wallpaperTintHex = hex, activeCommunityThemeId = "")
                                        ColorSlotTarget.KEY_FILL -> it.copy(customKeyFillHex = hex, activeCommunityThemeId = "")
                                        ColorSlotTarget.KEY_TEXT -> it.copy(customKeyTextHex = hex, activeCommunityThemeId = "")
                                        ColorSlotTarget.KEY_BORDER -> it.copy(customKeyBorderHex = hex, activeCommunityThemeId = "")
                                        ColorSlotTarget.TOOLBAR -> it.copy(customToolbarHex = hex, activeCommunityThemeId = "")
                                        ColorSlotTarget.HINT_TEXT -> it.copy(customSecondaryTextHex = hex, activeCommunityThemeId = "")
                                        ColorSlotTarget.GLIDE_TRAIL -> it.copy(customGlideTrailHex = hex, activeCommunityThemeId = "")
                                        ColorSlotTarget.ACCENT -> it
                                    }
                                }
                            },
                            onApplyHarmonyPalette = { accentHex, tintHex, keyFillHex, keyTextHex, dark ->
                                pushStudioUndo()
                                viewModel.updateSettings {
                                    it.copy(themeMode = ThemeMode.CUSTOM.name, customAccentHex = accentHex)
                                }
                                viewModel.updateGboardFeaturePrefs {
                                    it.copy(
                                        wallpaperTintHex = tintHex,
                                        customKeyFillHex = keyFillHex,
                                        customKeyTextHex = keyTextHex,
                                        customThemeDarkSurface = dark,
                                        activeCommunityThemeId = ""
                                    )
                                }
                            }
                        )

                        LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                StudioSliderRow(
                                    label = "Độ dày viền phím tùy chỉnh",
                                    valueText = "${String.format("%.1f", featurePrefs.customKeyBorderWidthDp)} dp",
                                    value = featurePrefs.customKeyBorderWidthDp.coerceIn(0f, 2.5f),
                                    valueRange = 0f..2.5f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(customKeyBorderWidthDp = v) } }
                                )
                            }
                        }
                    }

                    // ==================== TAB 6: HIỆU ỨNG & LƯU ====================
                    StudioSubTab.EFFECTS -> {
                        LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                StudioHeader(Icons.Rounded.Tune, "Hiệu ứng nhấn & Glide Typing")

                                Text("Hiệu ứng khi chạm phím", style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    KeyPressFxStyle.entries.forEach { fx ->
                                        FilterChip(
                                            selected = featurePrefs.keyPressFxStyle == fx.name,
                                            onClick = { applyStudioPrefs { it.copy(keyPressFxStyle = fx.name) } },
                                            label = { Text(fx.label) },
                                            modifier = Modifier.testTag("key_press_fx_${fx.name.lowercase()}")
                                        )
                                    }
                                }

                                StudioSwitchRow(
                                    title = "Popup phóng to phím khi chạm",
                                    subtitle = "Tự động tắt lúc gõ siêu nhanh để giảm độ trễ",
                                    checked = featurePrefs.showKeyPopupPreview,
                                    onCheckedChange = { checked ->
                                        applyStudioPrefs { it.copy(showKeyPopupPreview = checked) }
                                    }
                                )

                                StudioSwitchRow(
                                    title = "Hiển thị vệt sáng khi lướt Glide Typing",
                                    subtitle = "Vẽ đường lướt mượt theo ngón tay",
                                    checked = featurePrefs.showGlideTrail,
                                    onCheckedChange = { checked ->
                                        applyStudioPrefs { it.copy(showGlideTrail = checked) }
                                    }
                                )

                                if (featurePrefs.showGlideTrail) {
                                    StudioSliderRow(
                                        label = "Độ dày vệt lướt Glide",
                                        valueText = "${featurePrefs.glideTrailThicknessDp.roundToInt()} dp",
                                        value = featurePrefs.glideTrailThicknessDp.coerceIn(2f, 9f),
                                        valueRange = 2f..9f,
                                        onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(glideTrailThicknessDp = v) } }
                                    )
                                    StudioSwitchRow(
                                        title = "Vệt lướt cầu vồng (Rainbow Trail)",
                                        subtitle = "Tự động chuyển sắc rực rỡ khi vuốt chữ",
                                        checked = featurePrefs.glideTrailRainbow,
                                        onCheckedChange = { checked ->
                                            applyStudioPrefs { it.copy(glideTrailRainbow = checked) }
                                        }
                                    )
                                }
                            }
                        }

                        // Export / Import Studio JSON
                        StudioJsonShareCard(
                            onExportJson = { viewModel.exportStudioThemeJson(context) },
                            onImportJson = { raw ->
                                pushStudioUndo()
                                viewModel.importStudioThemeJson(raw)
                            }
                        )

                        // Reset Studio Defaults
                        OutlinedButton(
                            onClick = {
                                pushStudioUndo()
                                val defaults = GboardFeaturePrefs()
                                viewModel.updateSettings {
                                    it.copy(
                                        themeMode = ThemeMode.SYSTEM_DYNAMIC.name,
                                        glassOpacity = 0.72,
                                        keyCornerRadiusDp = 14.0,
                                        keyboardHeightScale = 1.0
                                    )
                                }
                                viewModel.updateGboardFeaturePrefs {
                                    it.copy(
                                        visualStyle = defaults.visualStyle,
                                        glassBlurDp = defaults.glassBlurDp,
                                        specularRimIntensity = defaults.specularRimIntensity,
                                        keyShapeStyle = defaults.keyShapeStyle,
                                        keyMaterialStyle = defaults.keyMaterialStyle,
                                        keyFontStyle = defaults.keyFontStyle,
                                        customFontPath = "",
                                        customFontDisplayName = "",
                                        keyFontWeightLevel = defaults.keyFontWeightLevel,
                                        keyFontScale = defaults.keyFontScale,
                                        keyLetterSpacingSp = defaults.keyLetterSpacingSp,
                                        customKeyFillHex = "",
                                        customKeyTextHex = "",
                                        customKeyBorderHex = "",
                                        customKeyBorderWidthDp = defaults.customKeyBorderWidthDp,
                                        customToolbarHex = "",
                                        customSecondaryTextHex = "",
                                        customGlideTrailHex = "",
                                        wallpaperTintHex = "",
                                        wallpaperPresetId = "",
                                        wallpaperImagePath = "",
                                        gradientEnabled = false,
                                        keyGapDp = defaults.keyGapDp,
                                        keyVerticalGapDp = defaults.keyVerticalGapDp,
                                        actionKeyCornerRadiusDp = defaults.actionKeyCornerRadiusDp,
                                        keyShadowElevationDp = defaults.keyShadowElevationDp,
                                        keyPressFxStyle = defaults.keyPressFxStyle,
                                        topStripStyle = defaults.topStripStyle,
                                        activeCommunityThemeId = ""
                                    )
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("studio_reset_defaults_button")
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Khôi phục mặc định Studio")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }

    // Rename Custom Font Dialog
    renamingCustomFont?.let { target ->
        AlertDialog(
            onDismissRequest = { renamingCustomFont = null },
            title = { Text("Đổi tên font tùy chỉnh") },
            text = {
                OutlinedTextField(
                    value = renameFontDraft,
                    onValueChange = { if (it.length <= 40) renameFontDraft = it },
                    label = { Text("Tên hiển thị") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.renameCustomFont(context, target.id, renameFontDraft)
                        renamingCustomFont = null
                    }
                ) {
                    Text("Lưu")
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingCustomFont = null }) {
                    Text("Hủy")
                }
            }
        )
    }

    if (showPublishDialog) {
        PublishCommunityThemeDialog(
            currentSettings = settings,
            currentPrefs = featurePrefs,
            onDismiss = { showPublishDialog = false },
            onPublish = { title, desc, cat ->
                viewModel.publishCurrentThemeToCommunity(title, desc, cat)
                showPublishDialog = false
            }
        )
    }
}

@Composable
private fun StudioHeader(icon: ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onValueChange: (Float) -> Unit,
    testTag: String? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
private fun StudioSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
