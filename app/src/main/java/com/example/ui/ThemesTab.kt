package com.example.ui

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ClipboardImageStore
import com.example.data.CuratedPresets
import com.example.data.KeyFontStyle
import com.example.data.KeyMaterialStyle
import com.example.data.KeyShapeStyle
import com.example.data.KeyboardVisualStyle
import com.example.data.OneHandedMode
import com.example.data.ThemeMode
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LuminaKeyTheme
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.resolveKeyFontFamily
import com.example.ui.theme.resolveKeyFontWeight
import com.example.viewmodel.AiAssistUiState
import com.example.viewmodel.DataUiState
import com.example.viewmodel.LuminaViewModel
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val ACCENT_SWATCHES = listOf(
    "#0E7490", // Arctic Cyan
    "#2563EB", // Sapphire Blue
    "#6366F1", // Aurora Indigo
    "#059669", // Jade Emerald
    "#E11D48", // Crystal Rose
    "#D97706", // Amber Gold
    "#7C3AED", // Amethyst
    "#0F766E"  // Deep Teal
)

private val KEY_FILL_SWATCHES = listOf(
    "" to "Tự động",
    "#FFFFFF" to "Trắng pha lê",
    "#F1F5F9" to "Xám sương",
    "#0F172A" to "Đêm mực",
    "#1E293B" to "Than kính",
    "#1E1B4B" to "Chàm sâu",
    "#064E3B" to "Ngọc lục",
    "#4C0519" to "Hồng rượu"
)

private val KEY_TEXT_SWATCHES = listOf(
    "" to "Tự động",
    "#0F172A" to "Đen tuyền",
    "#F8FAFC" to "Trắng tinh",
    "#38BDF8" to "Xanh băng",
    "#F472B6" to "Hồng đào",
    "#34D399" to "Bạc hà",
    "#FBBF24" to "Vàng kim"
)

private data class WallpaperPresetOption(
    val id: String,
    val label: String,
    val drawableRes: Int
)

private val CURATED_WALLPAPER_PRESETS = listOf(
    WallpaperPresetOption("aurora_glass", "Cực quang Kính", R.drawable.img_bg_aurora_glass_1797939628900),
    WallpaperPresetOption("sakura_mist", "Sương Anh Đào", R.drawable.img_bg_sakura_mist_1797939627259),
    WallpaperPresetOption("emerald_dusk", "Hoàng hôn Ngọc", R.drawable.img_bg_emerald_dusk_1797939628906)
)

private enum class StudioSubTab(val label: String) {
    GLASS("Kính & Chủ đề"),
    WALLPAPER("Ảnh nền"),
    FONTS("Font chữ"),
    KEYS("Nút & Màu")
}

/**
 * Deep Liquid Glass Theme Studio:
 * Pinned Live Interactive Keyboard Preview + 4 focused customization tabs
 * (Optics/Presets, Wallpaper/Photo Picker, 6 Bundled Vietnamese Google Fonts, Keycap Shape/Material/Colors)
 * + Cloud Save & Publish directly to Community Theme Gallery.
 */
@OptIn(ExperimentalLayoutApi::class)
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
    val hasMoreThemes by viewModel.hasMoreThemes.collectAsStateWithLifecycle()
    val isLoadingMoreThemes by viewModel.isLoadingMoreThemes.collectAsStateWithLifecycle()

    val currentMode = ThemeMode.fromRaw(settings.themeMode)
    val currentStyle = runCatching { KeyboardVisualStyle.valueOf(featurePrefs.visualStyle) }
        .getOrDefault(KeyboardVisualStyle.LIQUID_GLASS)
    val oneHanded = OneHandedMode.fromRaw(settings.oneHandedMode)

    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }
    var newThemeName by rememberSaveable { mutableStateOf("") }
    var showPublishDialog by rememberSaveable { mutableStateOf(false) }
    var livePreviewText by remember { mutableStateOf("Tiếng Việt Liquid Glass ") }
    var previewShifted by remember { mutableStateOf(false) }
    var previewSymbols by remember { mutableStateOf(false) }

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.setCustomWallpaper(context, uri)
            viewModel.updateGboardFeaturePrefs {
                it.copy(
                    visualStyle = KeyboardVisualStyle.CUSTOM_WALLPAPER.name,
                    wallpaperPresetId = ""
                )
            }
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
            // Pinned Live Interactive Keyboard Preview Header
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
                            text = "Studio Giao diện Liquid Glass",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Gõ thử trực tiếp — mọi thay đổi cập nhật tức thì",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { showPublishDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("studio_publish_community_button")
                    ) {
                        Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Đăng chia sẻ", style = MaterialTheme.typography.labelMedium)
                    }
                }

                // Live Interactive Keyboard Preview wrapped in current LuminaKeyTheme
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = livePreviewText + "▌",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Xóa",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clickable { livePreviewText = "" }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        val previewPrefs = remember(featurePrefs) {
                            featurePrefs.copy(
                                floatingKeyboardMode = false,
                                splitKeyboardMode = false
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                        ) {
                            LuminaKeyTheme(settings = settings, featurePrefs = previewPrefs) {
                                LiquidGlassKeyboard(
                                    settings = settings.copy(keyboardHeightScale = settings.keyboardHeightScale.coerceAtMost(0.92)),
                                    featurePrefs = previewPrefs,
                                    isShifted = previewShifted,
                                    isCapsLock = false,
                                    isSymbolsLayer = previewSymbols,
                                    isSensitiveField = false,
                                    suggestions = listOf("LuminaKey", "Kính lỏng", "Tiếng Việt"),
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
                                    onToggleSymbols = { previewSymbols = !previewSymbols },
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

                // 4 Studio Sub-Tab Chips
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
                    StudioSubTab.GLASS -> {
                        // Visual Style Mode
                        LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                StudioHeader(Icons.Rounded.AutoAwesome, "Chế độ Hiển thị & Quang học Kính lỏng")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    KeyboardVisualStyle.entries.forEach { style ->
                                        FilterChip(
                                            selected = currentStyle == style,
                                            onClick = {
                                                viewModel.updateGboardFeaturePrefs { it.copy(visualStyle = style.name) }
                                            },
                                            label = { Text(style.label) },
                                            modifier = Modifier.testTag("visual_style_${style.name.lowercase()}")
                                        )
                                    }
                                }

                                // Material You Dynamic Color Card
                                Surface(
                                    onClick = {
                                        viewModel.updateSettings { it.copy(themeMode = ThemeMode.SYSTEM_DYNAMIC.name) }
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
                                            Text("Material You tự động theo hình nền Android", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "Đồng bộ màu Sáng / Tối hệ thống thông minh",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (currentMode == ThemeMode.SYSTEM_DYNAMIC) {
                                            Icon(Icons.Rounded.Check, contentDescription = "Đang chọn", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }

                                // Optical Sliders
                                StudioSliderRow(
                                    label = "Độ đục bề mặt Kính (Glass Opacity)",
                                    valueText = "${(settings.glassOpacity * 100).roundToInt()}%",
                                    value = settings.glassOpacity.toFloat().coerceIn(0.20f, 0.95f),
                                    valueRange = 0.20f..0.95f,
                                    onValueChange = { v -> viewModel.updateSettings { it.copy(glassOpacity = v.toDouble()) } },
                                    testTag = "slider_glass_opacity"
                                )
                                StudioSliderRow(
                                    label = "Độ nhòe khúc xạ nền (Backdrop Blur)",
                                    valueText = "${featurePrefs.glassBlurDp.roundToInt()} dp",
                                    value = featurePrefs.glassBlurDp.coerceIn(0f, 28f),
                                    valueRange = 0f..28f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(glassBlurDp = v) } },
                                    testTag = "slider_glass_blur"
                                )
                                StudioSliderRow(
                                    label = "Cường độ viền sáng 45° (Specular Rim)",
                                    valueText = "${(featurePrefs.specularRimIntensity * 100).roundToInt()}%",
                                    value = featurePrefs.specularRimIntensity.coerceIn(0f, 1.0f),
                                    valueRange = 0f..1.0f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(specularRimIntensity = v) } },
                                    testTag = "slider_specular_rim"
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Bề mặt Kính Tối (Dark Glass)", style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            "Áp dụng nền kính sẫm sang trọng cho chủ đề tùy chỉnh",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = featurePrefs.customThemeDarkSurface,
                                        onCheckedChange = { dark ->
                                            viewModel.updateGboardFeaturePrefs { it.copy(customThemeDarkSurface = dark) }
                                            viewModel.updateSettings { it.copy(themeMode = ThemeMode.CUSTOM.name) }
                                        }
                                    )
                                }
                            }
                        }

                        // Curated Liquid Glass Presets
                        Text(
                            text = "Bộ sưu tập Kính Lỏng Tuyển chọn",
                            style = MaterialTheme.typography.titleMedium,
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
                                                customThemeDarkSurface = preset.darkSurface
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

                        // Save Personal Preset Card
                        LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                StudioHeader(Icons.Rounded.Save, "Lưu bộ phối vào tài khoản cá nhân")
                                OutlinedTextField(
                                    value = newThemeName,
                                    onValueChange = { if (it.length <= 40) newThemeName = it },
                                    label = { Text("Tên chủ đề cá nhân") },
                                    placeholder = { Text("Ví dụ: Kính Ngọc Biển Đêm") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("custom_theme_name_input")
                                )
                                Button(
                                    onClick = {
                                        val name = newThemeName.trim().ifEmpty { "Kính Lỏng Cá Nhân" }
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
                                    Text("Lưu chủ đề lên đám mây")
                                }
                            }
                        }

                        // Saved Personal Themes
                        val savedThemes = (themesState as? DataUiState.Success)?.data.orEmpty()
                        if (savedThemes.isNotEmpty()) {
                            Text(
                                text = "Chủ đề cá nhân đã lưu (${savedThemes.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            savedThemes.forEach { custom ->
                                val swatch = parseHexColor(custom.accentHex, MaterialTheme.colorScheme.primary)
                                LiquidGlassCard(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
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
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(swatch)
                                            )
                                            Column {
                                                Text(custom.name, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    text = "${custom.accentHex} • Độ đục ${(custom.glassOpacity * 100).roundToInt()}%",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        IconButton(onClick = { viewModel.deleteCustomTheme(custom.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Xóa chủ đề cá nhân",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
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

                    StudioSubTab.WALLPAPER -> {
                        LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                StudioHeader(Icons.Rounded.Wallpaper, "Ảnh nền & Lớp phủ Quang học")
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

                                // User-selected image thumbnail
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

                                Text("Ảnh nền nghệ thuật cài sẵn", style = MaterialTheme.typography.titleSmall)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CURATED_WALLPAPER_PRESETS.forEach { wp ->
                                        val isSelected = featurePrefs.wallpaperPresetId == wp.id && featurePrefs.wallpaperImagePath.isBlank()
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(80.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .border(
                                                    width = if (isSelected) 2.5.dp else 1.dp,
                                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                                    shape = RoundedCornerShape(14.dp)
                                                )
                                                .clickable {
                                                    viewModel.updateGboardFeaturePrefs {
                                                        it.copy(
                                                            visualStyle = KeyboardVisualStyle.CUSTOM_WALLPAPER.name,
                                                            wallpaperImagePath = "",
                                                            wallpaperPresetId = wp.id
                                                        )
                                                    }
                                                }
                                                .testTag("wallpaper_preset_${wp.id}")
                                        ) {
                                            Image(
                                                painter = painterResource(id = wp.drawableRes),
                                                contentDescription = wp.label,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                                                        )
                                                    )
                                            )
                                            Text(
                                                text = wp.label,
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
                                    label = "Làm mờ ảnh nền (Wallpaper Blur)",
                                    valueText = "${featurePrefs.wallpaperBlurDp.roundToInt()} dp",
                                    value = featurePrefs.wallpaperBlurDp.coerceIn(0f, 24f),
                                    valueRange = 0f..24f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(wallpaperBlurDp = v) } }
                                )
                                StudioSliderRow(
                                    label = "Độ tối phủ ảnh nền (Dim)",
                                    valueText = "${(featurePrefs.wallpaperDimAlpha * 100).roundToInt()}%",
                                    value = featurePrefs.wallpaperDimAlpha.coerceIn(0f, 0.85f),
                                    valueRange = 0f..0.85f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(wallpaperDimAlpha = v) } }
                                )
                                StudioSliderRow(
                                    label = "Thu phóng ảnh (Zoom)",
                                    valueText = "%.2fx".format(featurePrefs.wallpaperZoom),
                                    value = featurePrefs.wallpaperZoom.coerceIn(1.0f, 1.8f),
                                    valueRange = 1.0f..1.8f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(wallpaperZoom = v) } }
                                )
                                StudioSliderRow(
                                    label = "Căn chỉnh dọc ảnh nền",
                                    valueText = "${(featurePrefs.wallpaperOffsetY * 100).roundToInt()}%",
                                    value = featurePrefs.wallpaperOffsetY.coerceIn(-1f, 1f),
                                    valueRange = -1f..1f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(wallpaperOffsetY = v) } }
                                )
                            }
                        }
                    }

                    StudioSubTab.FONTS -> {
                        val currentFont = KeyFontStyle.fromRaw(featurePrefs.keyFontStyle)
                        LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                StudioHeader(Icons.Rounded.FontDownload, "6 Bộ Font Tiếng Việt Tích hợp Sẵn")
                                Text(
                                    text = "Tất cả font đã đóng gói cục bộ trong máy — sắc nét dấu Tiếng Việt, không cần mạng.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                KeyFontStyle.entries.forEach { font ->
                                    val isSelected = currentFont == font
                                    val tf = resolveKeyFontFamily(font.name)
                                    Surface(
                                        onClick = {
                                            viewModel.updateGboardFeaturePrefs { it.copy(keyFontStyle = font.name) }
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                        },
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("studio_font_${font.name.lowercase()}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = font.label,
                                                    fontFamily = tf,
                                                    fontWeight = resolveKeyFontWeight(featurePrefs.keyFontWeightLevel),
                                                    fontSize = 16.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "Tiếng Việt — Ă Â Đ Ê Ô Ơ Ư · 12345",
                                                    fontFamily = tf,
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (isSelected) {
                                                Icon(Icons.Rounded.Check, contentDescription = "Đang dùng", tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                Text("Độ đậm nét chữ phím", style = MaterialTheme.typography.titleSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0 to "Mảnh", 1 to "Thường", 2 to "Vừa", 3 to "Đậm").forEach { (lvl, label) ->
                                        FilterChip(
                                            selected = featurePrefs.keyFontWeightLevel == lvl,
                                            onClick = { viewModel.updateGboardFeaturePrefs { it.copy(keyFontWeightLevel = lvl) } },
                                            label = { Text(label) }
                                        )
                                    }
                                }

                                StudioSliderRow(
                                    label = "Cỡ chữ trên phím",
                                    valueText = "${(featurePrefs.keyFontScale * 100).roundToInt()}%",
                                    value = featurePrefs.keyFontScale.coerceIn(0.85f, 1.30f),
                                    valueRange = 0.85f..1.30f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(keyFontScale = v) } }
                                )
                            }
                        }
                    }

                    StudioSubTab.KEYS -> {
                        val currentShape = KeyShapeStyle.fromRaw(featurePrefs.keyShapeStyle)
                        val currentMaterial = KeyMaterialStyle.fromRaw(featurePrefs.keyMaterialStyle)

                        // Key Shape & Material
                        LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                StudioHeader(Icons.Rounded.Keyboard, "Hình dáng, Chất liệu & Hình học Nút phím")

                                Text("Hình dạng phím", style = MaterialTheme.typography.titleSmall)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    KeyShapeStyle.entries.forEach { shape ->
                                        FilterChip(
                                            selected = currentShape == shape,
                                            onClick = { viewModel.updateGboardFeaturePrefs { it.copy(keyShapeStyle = shape.name) } },
                                            label = { Text(shape.label) },
                                            modifier = Modifier.testTag("key_shape_${shape.name.lowercase()}")
                                        )
                                    }
                                }

                                Text("Chất liệu bề mặt nút phím", style = MaterialTheme.typography.titleSmall)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    KeyMaterialStyle.entries.forEach { mat ->
                                        FilterChip(
                                            selected = currentMaterial == mat,
                                            onClick = { viewModel.updateGboardFeaturePrefs { it.copy(keyMaterialStyle = mat.name) } },
                                            label = { Text(mat.label) },
                                            modifier = Modifier.testTag("key_material_${mat.name.lowercase()}")
                                        )
                                    }
                                }

                                StudioSliderRow(
                                    label = "Bo góc từng nút phím",
                                    valueText = "${settings.keyCornerRadiusDp.roundToInt()} dp",
                                    value = settings.keyCornerRadiusDp.toFloat().coerceIn(4f, 24f),
                                    valueRange = 4f..24f,
                                    onValueChange = { v -> viewModel.updateSettings { it.copy(keyCornerRadiusDp = v.toDouble()) } },
                                    testTag = "slider_key_radius"
                                )
                                StudioSliderRow(
                                    label = "Bo góc khung ngoài bàn phím",
                                    valueText = "${featurePrefs.keyboardCornerRadiusDp.roundToInt()} dp",
                                    value = featurePrefs.keyboardCornerRadiusDp.coerceIn(0f, 28f),
                                    valueRange = 0f..28f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(keyboardCornerRadiusDp = v) } }
                                )
                                StudioSliderRow(
                                    label = "Khoảng hở giữa các phím (Key Gap)",
                                    valueText = "%.1f dp".format(featurePrefs.keyGapDp),
                                    value = featurePrefs.keyGapDp.coerceIn(2f, 8f),
                                    valueRange = 2f..8f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(keyGapDp = v) } }
                                )
                                StudioSliderRow(
                                    label = "Chiều cao bàn phím",
                                    valueText = "${(settings.keyboardHeightScale * 100).roundToInt()}%",
                                    value = settings.keyboardHeightScale.toFloat().coerceIn(0.8f, 1.3f),
                                    valueRange = 0.8f..1.3f,
                                    onValueChange = { v -> viewModel.updateSettings { it.copy(keyboardHeightScale = v.toDouble()) } },
                                    testTag = "slider_keyboard_height"
                                )
                                StudioSliderRow(
                                    label = "Lề 2 bên bàn phím (Side Margin)",
                                    valueText = "${featurePrefs.sideMarginDp} dp",
                                    value = featurePrefs.sideMarginDp.toFloat().coerceIn(0f, 20f),
                                    valueRange = 0f..20f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(sideMarginDp = v.roundToInt()) } }
                                )
                                StudioSliderRow(
                                    label = "Kích thước lưới Emoji",
                                    valueText = "${(featurePrefs.emojiSizeScale * 100).roundToInt()}%",
                                    value = featurePrefs.emojiSizeScale.coerceIn(0.85f, 1.35f),
                                    valueRange = 0.85f..1.35f,
                                    onValueChange = { v -> viewModel.updateGboardFeaturePrefs { it.copy(emojiSizeScale = v) } }
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Hiển thị viền phím (Key Borders)", style = MaterialTheme.typography.bodyMedium)
                                    Switch(
                                        checked = featurePrefs.showKeyBorders,
                                        onCheckedChange = { checked ->
                                            viewModel.updateGboardFeaturePrefs { it.copy(showKeyBorders = checked) }
                                        }
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Hiển thị hàng phím số (1–0)", style = MaterialTheme.typography.bodyMedium)
                                    Switch(
                                        checked = settings.showNumberRow,
                                        onCheckedChange = { checked ->
                                            viewModel.updateSettings { it.copy(showNumberRow = checked) }
                                        }
                                    )
                                }

                                Text("Chế độ gõ một tay", style = MaterialTheme.typography.titleSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OneHandedMode.entries.forEach { mode ->
                                        FilterChip(
                                            selected = oneHanded == mode,
                                            onClick = { viewModel.setOneHandedMode(mode) },
                                            label = { Text(mode.displayLabel) }
                                        )
                                    }
                                }
                            }
                        }

                        // Deep Custom Colors
                        LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StudioHeader(Icons.Rounded.Palette, "Phối màu Chuyên sâu")
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.updateGboardFeaturePrefs {
                                                it.copy(
                                                    customKeyFillHex = "",
                                                    customActionKeyHex = "",
                                                    customKeyTextHex = "",
                                                    customGlideTrailHex = ""
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Mặc định", style = MaterialTheme.typography.labelSmall)
                                    }
                                }

                                Text("Màu nhấn chính (Enter / Space / Accent)", style = MaterialTheme.typography.labelLarge)
                                SwatchRow(
                                    swatches = ACCENT_SWATCHES.map { it to it },
                                    selectedHex = settings.customAccentHex,
                                    onPick = { hex ->
                                        viewModel.updateSettings {
                                            it.copy(themeMode = ThemeMode.CUSTOM.name, customAccentHex = hex)
                                        }
                                    }
                                )

                                Text("Màu nền phím chữ", style = MaterialTheme.typography.labelLarge)
                                SwatchRow(
                                    swatches = KEY_FILL_SWATCHES,
                                    selectedHex = featurePrefs.customKeyFillHex,
                                    onPick = { hex ->
                                        viewModel.updateGboardFeaturePrefs { it.copy(customKeyFillHex = hex) }
                                    }
                                )

                                Text("Màu chữ ký tự trên phím", style = MaterialTheme.typography.labelLarge)
                                SwatchRow(
                                    swatches = KEY_TEXT_SWATCHES,
                                    selectedHex = featurePrefs.customKeyTextHex,
                                    onPick = { hex ->
                                        viewModel.updateGboardFeaturePrefs { it.copy(customKeyTextHex = hex) }
                                    }
                                )

                                Text("Màu vệt lướt phím (Glide Trail)", style = MaterialTheme.typography.labelLarge)
                                SwatchRow(
                                    swatches = listOf("" to "Tự động") + ACCENT_SWATCHES.map { it to it },
                                    selectedHex = featurePrefs.customGlideTrailHex,
                                    onPick = { hex ->
                                        viewModel.updateGboardFeaturePrefs { it.copy(customGlideTrailHex = hex) }
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showPublishDialog) {
        PublishCommunityThemeDialog(
            onDismiss = { showPublishDialog = false },
            onPublish = { title, desc, cat ->
                viewModel.publishCurrentThemeToCommunity(title, desc, cat)
                showPublishDialog = false
            }
        )
    }
}

@Composable
private fun StudioHeader(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun StudioSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String? = null
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier
        )
    }
}

@Composable
private fun SwatchRow(
    swatches: List<Pair<String, String>>,
    selectedHex: String,
    onPick: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        swatches.forEach { (hex, label) ->
            val isSelected = selectedHex.equals(hex, ignoreCase = true)
            if (hex.isBlank()) {
                FilterChip(
                    selected = isSelected,
                    onClick = { onPick("") },
                    label = { Text(label) }
                )
            } else {
                val color = parseHexColor(hex, MaterialTheme.colorScheme.primary)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (isSelected) 3.dp else 1.5.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.onBackground else Color.White.copy(alpha = 0.7f),
                            shape = CircleShape
                        )
                        .clickable { onPick(hex) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        val isLightColor = (color.red * 0.299f + color.green * 0.587f + color.blue * 0.114f) > 0.65f
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Đã chọn $label",
                            tint = if (isLightColor) Color.Black else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
