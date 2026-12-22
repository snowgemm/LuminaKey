package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CuratedPresets
import com.example.data.OneHandedMode
import com.example.data.ThemeMode
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.parseHexColor
import com.example.viewmodel.DataUiState
import com.example.viewmodel.LuminaViewModel
import kotlin.math.roundToInt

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

@Composable
fun ThemesTab(
    viewModel: LuminaViewModel,
    headerContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.activeSettings.collectAsStateWithLifecycle()
    val themesState by viewModel.themesState.collectAsStateWithLifecycle()
    val hasMoreThemes by viewModel.hasMoreThemes.collectAsStateWithLifecycle()
    val isLoadingMoreThemes by viewModel.isLoadingMoreThemes.collectAsStateWithLifecycle()
    val currentMode = ThemeMode.fromRaw(settings.themeMode)
    val oneHanded = OneHandedMode.fromRaw(settings.oneHandedMode)

    var newThemeName by remember { mutableStateOf("") }
    var darkCustomToggle by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            headerContent?.invoke()

            Column {
                Text(
                    text = "Giao Diện & Kích Thước",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Phong cách Liquid Glass thích ứng theo sở thích cá nhân",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Live Mini Liquid Glass Key Preview
            MiniKeyboardPreview(
                heightScale = settings.keyboardHeightScale.toFloat(),
                cornerRadiusDp = settings.keyCornerRadiusDp.toFloat(),
                showNumberRow = settings.showNumberRow
            )

            // 1. System Dynamic Adaptive Mode (Default)
            LiquidGlassCard(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.updateSettings { it.copy(themeMode = ThemeMode.SYSTEM_DYNAMIC.name) }
                        }
                        .padding(16.dp)
                        .testTag("theme_system_dynamic_card"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "Tự động theo hệ thống Android",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Tự động đổi màu Material You và Sáng/Tối theo hình nền máy",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (currentMode == ThemeMode.SYSTEM_DYNAMIC) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Đang chọn",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // 2. Curated Liquid Glass Presets
            Text(
                text = "Bộ sưu tập Kính Lỏng",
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
                                    glassOpacity = preset.glassOpacity
                                )
                            }
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = tintColor.copy(alpha = 0.92f),
                        border = BorderStroke(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) accentColor else accentColor.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .width(156.dp)
                            .testTag("theme_preset_${preset.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(accentColor)
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Đang dùng",
                                        tint = accentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (preset.darkSurface) Color.White else Color(0xFF0F172A)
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

            // 3. Keyboard Size & Geometry Sliders
            LiquidGlassCard(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Kích thước & Hình thái Kính",
                        style = MaterialTheme.typography.titleMedium
                    )

                    // Keyboard Height Slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Chiều cao bàn phím", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${(settings.keyboardHeightScale * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = settings.keyboardHeightScale.toFloat().coerceIn(0.8f, 1.3f),
                            onValueChange = { v ->
                                viewModel.updateSettings { it.copy(keyboardHeightScale = v.toDouble()) }
                            },
                            valueRange = 0.8f..1.3f,
                            modifier = Modifier.testTag("slider_keyboard_height")
                        )
                    }

                    // Key Corner Radius Slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Độ bo góc phím", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${settings.keyCornerRadiusDp.roundToInt()} dp",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = settings.keyCornerRadiusDp.toFloat().coerceIn(4f, 24f),
                            onValueChange = { v ->
                                viewModel.updateSettings { it.copy(keyCornerRadiusDp = v.toDouble()) }
                            },
                            valueRange = 4f..24f,
                            modifier = Modifier.testTag("slider_key_radius")
                        )
                    }

                    // Glass Opacity Slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Độ trong mờ Liquid Glass", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${(settings.glassOpacity * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = settings.glassOpacity.toFloat().coerceIn(0.25f, 0.95f),
                            onValueChange = { v ->
                                viewModel.updateSettings { it.copy(glassOpacity = v.toDouble()) }
                            },
                            valueRange = 0.25f..0.95f,
                            modifier = Modifier.testTag("slider_glass_opacity")
                        )
                    }

                    // Show Number Row toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hiển thị hàng phím số (1–0)", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Tiện lợi đặc biệt khi dùng kiểu gõ VNI",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.showNumberRow,
                            onCheckedChange = { checked ->
                                viewModel.updateSettings { it.copy(showNumberRow = checked) }
                            }
                        )
                    }

                    // One-Handed Mode Selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Chế độ gõ một tay mặc định", style = MaterialTheme.typography.bodyMedium)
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
            }

            // 4. Custom Color Designer & Cloud Save
            LiquidGlassCard(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Tự phối màu cá nhân",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ACCENT_SWATCHES.forEach { hex ->
                            val swatchColor = parseHexColor(hex, MaterialTheme.colorScheme.primary)
                            val isSelected = currentMode == ThemeMode.CUSTOM &&
                                settings.customAccentHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (isSelected) 3.dp else 1.5.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.onBackground else Color.White.copy(alpha = 0.7f),
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        viewModel.updateSettings {
                                            it.copy(
                                                themeMode = ThemeMode.CUSTOM.name,
                                                customAccentHex = hex
                                            )
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Màu đang chọn",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = newThemeName,
                        onValueChange = { if (it.length <= 40) newThemeName = it },
                        label = { Text("Tên chủ đề để lưu lên đám mây") },
                        placeholder = { Text("Ví dụ: Kính Ngọc Biển") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_theme_name_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Nền kính tối cho chủ đề này", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = darkCustomToggle,
                            onCheckedChange = { darkCustomToggle = it }
                        )
                    }

                    Button(
                        onClick = {
                            val name = newThemeName.trim().ifEmpty { "Kính Lỏng Cá Nhân" }
                            viewModel.updateGboardFeaturePrefs { it.copy(customThemeDarkSurface = darkCustomToggle) }
                            viewModel.saveCustomTheme(
                                name = name,
                                accentHex = settings.customAccentHex,
                                tintHex = if (darkCustomToggle) "#0F172A" else "#F0F9FF",
                                glassOpacity = settings.glassOpacity,
                                darkSurface = darkCustomToggle
                            )
                            newThemeName = ""
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_custom_theme_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Lưu chủ đề tùy chỉnh")
                    }
                }
            }

            // 5. User Saved Custom Themes
            val savedThemes = (themesState as? DataUiState.Success)?.data.orEmpty()
            if (savedThemes.isNotEmpty()) {
                Text(
                    text = "Chủ đề cá nhân đã lưu",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                savedThemes.forEach { custom ->
                    val swatch = parseHexColor(custom.accentHex, MaterialTheme.colorScheme.primary)
                    LiquidGlassCard(
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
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
                                        text = "${custom.accentHex} • Độ mờ ${(custom.glassOpacity * 100).roundToInt()}%",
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
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Đang tải thêm chủ đề...")
                        } else {
                            Text("Tải thêm chủ đề")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun MiniKeyboardPreview(
    heightScale: Float,
    cornerRadiusDp: Float,
    showNumberRow: Boolean
) {
    val glass = LocalLiquidGlass.current
    val shape = RoundedCornerShape(cornerRadiusDp.dp)
    val keyH = (32f * heightScale.coerceIn(0.8f, 1.3f)).dp

    LiquidGlassCard(
        shape = RoundedCornerShape(24.dp),
        elevated = true,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Xem trước bề mặt phím Liquid Glass",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            if (showNumberRow) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("1", "2", "3", "4", "5", "6", "7", "8").forEach { n ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height((keyH.value * 0.78f).dp)
                                .clip(shape)
                                .background(glass.keyActionSurface)
                                .border(1.dp, glass.specularBorderTop, shape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(n, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Q", "W", "E", "R", "T", "Y", "U", "I").forEach { k ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(keyH)
                            .clip(shape)
                            .background(
                                Brush.verticalGradient(
                                    listOf(glass.keySurface, glass.keySurface.copy(alpha = 0.85f))
                                )
                            )
                            .border(1.dp, glass.specularBorderTop, shape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(k, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
