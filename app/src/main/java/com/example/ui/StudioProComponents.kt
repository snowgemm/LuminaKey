package com.example.ui

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.data.ThemeMode
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.parseHexColor
import org.json.JSONObject
import kotlin.math.roundToInt

/**
 * Pure Kotlin JSON encoder/decoder for sharing and importing Pro Theme Studio configs.
 */
object ThemeJsonCodec {
    private val HEX_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

    fun encode(settings: KeyboardSettings, prefs: GboardFeaturePrefs): String {
        val root = JSONObject()
        root.put("schema", "luminakey_theme_v2")
        root.put("themeMode", settings.themeMode)
        root.put("customAccentHex", settings.customAccentHex)
        root.put("glassOpacity", settings.glassOpacity)
        root.put("keyCornerRadiusDp", settings.keyCornerRadiusDp)
        root.put("keyboardHeightScale", settings.keyboardHeightScale)

        root.put("visualStyle", prefs.visualStyle)
        root.put("customThemeDarkSurface", prefs.customThemeDarkSurface)
        root.put("glassBlurDp", prefs.glassBlurDp.toDouble())
        root.put("specularRimIntensity", prefs.specularRimIntensity.toDouble())
        root.put("keyShapeStyle", prefs.keyShapeStyle)
        root.put("keyMaterialStyle", prefs.keyMaterialStyle)
        root.put("keyFontStyle", prefs.keyFontStyle)
        root.put("keyFontWeightLevel", prefs.keyFontWeightLevel)
        root.put("keyFontScale", prefs.keyFontScale.toDouble())
        root.put("keyLetterSpacingSp", prefs.keyLetterSpacingSp.toDouble())
        root.put("customKeyFillHex", prefs.customKeyFillHex)
        root.put("customKeyTextHex", prefs.customKeyTextHex)
        root.put("customKeyBorderHex", prefs.customKeyBorderHex)
        root.put("customKeyBorderWidthDp", prefs.customKeyBorderWidthDp.toDouble())
        root.put("customToolbarHex", prefs.customToolbarHex)
        root.put("customSecondaryTextHex", prefs.customSecondaryTextHex)
        root.put("customGlideTrailHex", prefs.customGlideTrailHex)
        root.put("wallpaperTintHex", prefs.wallpaperTintHex)
        root.put("wallpaperTintAlpha", prefs.wallpaperTintAlpha.toDouble())
        root.put("wallpaperPresetId", prefs.wallpaperPresetId)
        root.put("wallpaperBlurDp", prefs.wallpaperBlurDp.toDouble())
        root.put("wallpaperDimAlpha", prefs.wallpaperDimAlpha.toDouble())
        root.put("wallpaperSaturation", prefs.wallpaperSaturation.toDouble())
        root.put("wallpaperTopFade", prefs.wallpaperTopFade)
        root.put("gradientEnabled", prefs.gradientEnabled)
        root.put("gradientStartHex", prefs.gradientStartHex)
        root.put("gradientEndHex", prefs.gradientEndHex)
        root.put("gradientAngleDeg", prefs.gradientAngleDeg.toDouble())
        root.put("keyGapDp", prefs.keyGapDp.toDouble())
        root.put("keyVerticalGapDp", prefs.keyVerticalGapDp.toDouble())
        root.put("actionKeyCornerRadiusDp", prefs.actionKeyCornerRadiusDp.toDouble())
        root.put("keyShadowElevationDp", prefs.keyShadowElevationDp.toDouble())
        root.put("keyPressFxStyle", prefs.keyPressFxStyle)
        root.put("topStripStyle", prefs.topStripStyle)
        root.put("glideTrailThicknessDp", prefs.glideTrailThicknessDp.toDouble())
        root.put("glideTrailRainbow", prefs.glideTrailRainbow)
        root.put("secondaryHintScale", prefs.secondaryHintScale.toDouble())
        root.put("secondaryHintAlpha", prefs.secondaryHintAlpha.toDouble())
        return root.toString(2)
    }

    fun decode(
        rawJson: String,
        baseSettings: KeyboardSettings,
        basePrefs: GboardFeaturePrefs
    ): Pair<KeyboardSettings, GboardFeaturePrefs>? {
        return try {
            val root = JSONObject(rawJson.trim())
            if (!root.has("customAccentHex") && !root.has("visualStyle") && !root.has("keyFontStyle")) {
                return null
            }
            fun safeHex(key: String, fallback: String): String {
                val v = root.optString(key, fallback).trim()
                return if (v.isEmpty() || HEX_REGEX.matches(v)) v else fallback
            }

            val nextSettings = baseSettings.copy(
                themeMode = root.optString("themeMode", ThemeMode.CUSTOM.name),
                customAccentHex = safeHex("customAccentHex", baseSettings.customAccentHex)
                    .ifBlank { baseSettings.customAccentHex },
                glassOpacity = root.optDouble("glassOpacity", baseSettings.glassOpacity).coerceIn(0.15, 0.95),
                keyCornerRadiusDp = root.optDouble("keyCornerRadiusDp", baseSettings.keyCornerRadiusDp).coerceIn(4.0, 24.0),
                keyboardHeightScale = root.optDouble("keyboardHeightScale", baseSettings.keyboardHeightScale).coerceIn(0.8, 1.3)
            )
            val nextPrefs = basePrefs.copy(
                visualStyle = root.optString("visualStyle", basePrefs.visualStyle),
                customThemeDarkSurface = root.optBoolean("customThemeDarkSurface", basePrefs.customThemeDarkSurface),
                glassBlurDp = root.optDouble("glassBlurDp", basePrefs.glassBlurDp.toDouble()).toFloat().coerceIn(0f, 28f),
                specularRimIntensity = root.optDouble("specularRimIntensity", basePrefs.specularRimIntensity.toDouble()).toFloat().coerceIn(0f, 1f),
                keyShapeStyle = root.optString("keyShapeStyle", basePrefs.keyShapeStyle),
                keyMaterialStyle = root.optString("keyMaterialStyle", basePrefs.keyMaterialStyle),
                keyFontStyle = root.optString("keyFontStyle", basePrefs.keyFontStyle),
                keyFontWeightLevel = root.optInt("keyFontWeightLevel", basePrefs.keyFontWeightLevel).coerceIn(0, 3),
                keyFontScale = root.optDouble("keyFontScale", basePrefs.keyFontScale.toDouble()).toFloat().coerceIn(0.82f, 1.30f),
                keyLetterSpacingSp = root.optDouble("keyLetterSpacingSp", basePrefs.keyLetterSpacingSp.toDouble()).toFloat().coerceIn(-0.5f, 2.0f),
                customKeyFillHex = safeHex("customKeyFillHex", basePrefs.customKeyFillHex),
                customKeyTextHex = safeHex("customKeyTextHex", basePrefs.customKeyTextHex),
                customKeyBorderHex = safeHex("customKeyBorderHex", basePrefs.customKeyBorderHex),
                customKeyBorderWidthDp = root.optDouble("customKeyBorderWidthDp", basePrefs.customKeyBorderWidthDp.toDouble()).toFloat().coerceIn(0f, 2.5f),
                customToolbarHex = safeHex("customToolbarHex", basePrefs.customToolbarHex),
                customSecondaryTextHex = safeHex("customSecondaryTextHex", basePrefs.customSecondaryTextHex),
                customGlideTrailHex = safeHex("customGlideTrailHex", basePrefs.customGlideTrailHex),
                wallpaperTintHex = safeHex("wallpaperTintHex", basePrefs.wallpaperTintHex),
                wallpaperTintAlpha = root.optDouble("wallpaperTintAlpha", basePrefs.wallpaperTintAlpha.toDouble()).toFloat().coerceIn(0f, 0.75f),
                wallpaperPresetId = root.optString("wallpaperPresetId", basePrefs.wallpaperPresetId),
                wallpaperBlurDp = root.optDouble("wallpaperBlurDp", basePrefs.wallpaperBlurDp.toDouble()).toFloat().coerceIn(0f, 24f),
                wallpaperDimAlpha = root.optDouble("wallpaperDimAlpha", basePrefs.wallpaperDimAlpha.toDouble()).toFloat().coerceIn(0f, 0.75f),
                wallpaperSaturation = root.optDouble("wallpaperSaturation", basePrefs.wallpaperSaturation.toDouble()).toFloat().coerceIn(0f, 2f),
                wallpaperTopFade = root.optBoolean("wallpaperTopFade", basePrefs.wallpaperTopFade),
                gradientEnabled = root.optBoolean("gradientEnabled", basePrefs.gradientEnabled),
                gradientStartHex = safeHex("gradientStartHex", basePrefs.gradientStartHex).ifBlank { "#0E7490" },
                gradientEndHex = safeHex("gradientEndHex", basePrefs.gradientEndHex).ifBlank { "#6366F1" },
                gradientAngleDeg = root.optDouble("gradientAngleDeg", basePrefs.gradientAngleDeg.toDouble()).toFloat().coerceIn(0f, 360f),
                keyGapDp = root.optDouble("keyGapDp", basePrefs.keyGapDp.toDouble()).toFloat().coerceIn(2f, 8f),
                keyVerticalGapDp = root.optDouble("keyVerticalGapDp", basePrefs.keyVerticalGapDp.toDouble()).toFloat().coerceIn(3f, 10f),
                actionKeyCornerRadiusDp = root.optDouble("actionKeyCornerRadiusDp", basePrefs.actionKeyCornerRadiusDp.toDouble()).toFloat().coerceIn(4f, 24f),
                keyShadowElevationDp = root.optDouble("keyShadowElevationDp", basePrefs.keyShadowElevationDp.toDouble()).toFloat().coerceIn(0f, 8f),
                keyPressFxStyle = root.optString("keyPressFxStyle", basePrefs.keyPressFxStyle),
                topStripStyle = root.optString("topStripStyle", basePrefs.topStripStyle),
                glideTrailThicknessDp = root.optDouble("glideTrailThicknessDp", basePrefs.glideTrailThicknessDp.toDouble()).toFloat().coerceIn(2f, 9f),
                glideTrailRainbow = root.optBoolean("glideTrailRainbow", basePrefs.glideTrailRainbow),
                secondaryHintScale = root.optDouble("secondaryHintScale", basePrefs.secondaryHintScale.toDouble()).toFloat().coerceIn(0.75f, 1.35f),
                secondaryHintAlpha = root.optDouble("secondaryHintAlpha", basePrefs.secondaryHintAlpha.toDouble()).toFloat().coerceIn(0.30f, 1.0f),
                activeCommunityThemeId = ""
            )
            nextSettings to nextPrefs
        } catch (_: Exception) {
            null
        }
    }
}

internal enum class ColorSlotTarget(val label: String, val allowAuto: Boolean) {
    ACCENT("Màu nhấn", false),
    TINT("Nền kính", true),
    KEY_FILL("Nền phím", true),
    KEY_TEXT("Chữ phím", true),
    KEY_BORDER("Viền phím", true),
    TOOLBAR("Thanh trên", true),
    HINT_TEXT("Ký hiệu phụ", true),
    GLIDE_TRAIL("Vệt lướt", true)
}

internal data class ProGradientPreset(
    val name: String,
    val startHex: String,
    val endHex: String,
    val angleDeg: Float,
    val darkSurface: Boolean
)

internal val PRO_GRADIENT_PRESETS = listOf(
    ProGradientPreset("Cực quang", "#0E7490", "#6366F1", 135f, true),
    ProGradientPreset("Hoàng hôn", "#FB7185", "#F59E0B", 120f, false),
    ProGradientPreset("Đêm tím", "#1E1B4B", "#7C3AED", 145f, true),
    ProGradientPreset("Ngọc đại dương", "#064E3B", "#0284C7", 135f, true),
    ProGradientPreset("Thạch anh", "#FBCFE8", "#C7D2FE", 135f, false),
    ProGradientPreset("Vàng hắc diện", "#18181B", "#B45309", 150f, true)
)

private val QUICK_COLOR_SWATCHES = listOf(
    "#0E7490", "#2563EB", "#6366F1", "#7C3AED", "#DB2777", "#E11D48",
    "#EA580C", "#D97706", "#059669", "#0D9488", "#FFFFFF", "#F1F5F9",
    "#1E293B", "#0F172A", "#000000"
)

private fun colorToHex(color: Color): String {
    val rgb = color.toArgb() and 0x00FFFFFF
    return String.format("#%06X", rgb)
}

private fun hsvToHex(h: Float, s: Float, v: Float): String {
    val argb = AndroidColor.HSVToColor(floatArrayOf(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), v.coerceIn(0f, 1f)))
    return String.format("#%06X", argb and 0x00FFFFFF)
}

private fun hexToHsv(hex: String, fallback: Color): FloatArray {
    val c = parseHexColor(hex, fallback)
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(c.toArgb(), hsv)
    return hsv
}

/**
 * Interactive HSV + Hex + Swatches + Auto Palette Harmony Mixer for all 8 keyboard color channels.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StudioColorMixerCard(
    settings: KeyboardSettings,
    featurePrefs: GboardFeaturePrefs,
    onUpdateAccent: (String) -> Unit,
    onUpdatePrefColor: (ColorSlotTarget, String) -> Unit,
    onApplyHarmonyPalette: (accentHex: String, tintHex: String, keyFillHex: String, keyTextHex: String, dark: Boolean) -> Unit
) {
    var selectedTargetIdx by remember { mutableIntStateOf(0) }
    val target = ColorSlotTarget.entries[selectedTargetIdx]

    val currentHex = when (target) {
        ColorSlotTarget.ACCENT -> settings.customAccentHex
        ColorSlotTarget.TINT -> featurePrefs.wallpaperTintHex
        ColorSlotTarget.KEY_FILL -> featurePrefs.customKeyFillHex
        ColorSlotTarget.KEY_TEXT -> featurePrefs.customKeyTextHex
        ColorSlotTarget.KEY_BORDER -> featurePrefs.customKeyBorderHex
        ColorSlotTarget.TOOLBAR -> featurePrefs.customToolbarHex
        ColorSlotTarget.HINT_TEXT -> featurePrefs.customSecondaryTextHex
        ColorSlotTarget.GLIDE_TRAIL -> featurePrefs.customGlideTrailHex
    }

    val fallbackColor = MaterialTheme.colorScheme.primary
    var hue by remember { mutableFloatStateOf(200f) }
    var sat by remember { mutableFloatStateOf(0.75f) }
    var value by remember { mutableFloatStateOf(0.75f) }
    var hexDraft by remember { mutableStateOf(currentHex) }

    LaunchedEffect(target, currentHex) {
        hexDraft = currentHex
        val hsv = hexToHsv(currentHex.ifBlank { settings.customAccentHex }, fallbackColor)
        hue = hsv[0]
        sat = hsv[1]
        value = hsv[2]
    }

    fun commitHex(hex: String) {
        hexDraft = hex
        if (target == ColorSlotTarget.ACCENT) {
            if (hex.isNotBlank()) onUpdateAccent(hex)
        } else {
            onUpdatePrefColor(target, hex)
        }
    }

    LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Text("Bộ phối màu Pro (HSV & Hex)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }

            // Target selector pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ColorSlotTarget.entries.forEachIndexed { idx, slot ->
                    FilterChip(
                        selected = selectedTargetIdx == idx,
                        onClick = { selectedTargetIdx = idx },
                        label = { Text(slot.label) },
                        modifier = Modifier.testTag("color_slot_${slot.name.lowercase()}")
                    )
                }
            }

            // Active color preview + Hex input + Auto button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val previewColor = parseHexColor(currentHex, if (currentHex.isBlank()) MaterialTheme.colorScheme.surfaceVariant else fallbackColor)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(previewColor)
                        .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (currentHex.isBlank()) {
                        Text("Auto", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                OutlinedTextField(
                    value = hexDraft,
                    onValueChange = { raw ->
                        val clean = raw.uppercase().take(7)
                        hexDraft = clean
                        if (Regex("^#[0-9A-F]{6}$").matches(clean)) {
                            commitHex(clean)
                        }
                    },
                    label = { Text("Mã Hex (#RRGGBB)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_hex_input")
                )
                if (target.allowAuto) {
                    OutlinedButton(
                        onClick = { commitHex("") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Tự động")
                    }
                }
            }

            // Rainbow Hue Bar + Slider
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Tông màu (Hue)", style = MaterialTheme.typography.bodySmall)
                    Text("${hue.roundToInt()}°", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Red, Color.Yellow, Color.Green,
                                    Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                                )
                            )
                        )
                )
                Slider(
                    value = hue,
                    onValueChange = { h ->
                        hue = h
                        commitHex(hsvToHex(hue, sat, value))
                    },
                    valueRange = 0f..360f
                )
            }

            // Saturation & Brightness Sliders
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Độ rực (${(sat * 100).roundToInt()}%)", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = sat,
                        onValueChange = { s ->
                            sat = s
                            commitHex(hsvToHex(hue, sat, value))
                        },
                        valueRange = 0f..1f
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Độ sáng (${(value * 100).roundToInt()}%)", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = value,
                        onValueChange = { v ->
                            value = v
                            commitHex(hsvToHex(hue, sat, value))
                        },
                        valueRange = 0.05f..1f
                    )
                }
            }

            // Quick Swatches
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QUICK_COLOR_SWATCHES.forEach { swatchHex ->
                    val isSelected = currentHex.equals(swatchHex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(swatchHex, Color.Gray))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape
                            )
                            .clickable { commitHex(swatchHex) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            val checkTint = if (swatchHex == "#FFFFFF" || swatchHex == "#F1F5F9") Color.Black else Color.White
                            Icon(Icons.Rounded.Check, contentDescription = "Đang chọn", tint = checkTint, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            // Auto Palette Harmony Generator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Text("Tự phối bảng màu hài hòa từ màu nhấn", style = MaterialTheme.typography.labelLarge)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val baseHsv = remember(settings.customAccentHex) {
                    hexToHsv(settings.customAccentHex, fallbackColor)
                }
                OutlinedButton(
                    onClick = {
                        val dark = featurePrefs.customThemeDarkSurface
                        val h = baseHsv[0]
                        val tint = if (dark) hsvToHex((h + 24f) % 360f, 0.35f, 0.14f) else hsvToHex((h + 18f) % 360f, 0.14f, 0.96f)
                        val fill = if (dark) hsvToHex((h + 12f) % 360f, 0.28f, 0.22f) else "#FFFFFF"
                        val text = if (dark) "#F8FAFC" else "#0F172A"
                        onApplyHarmonyPalette(settings.customAccentHex, tint, fill, text, dark)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Tương đồng", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        val dark = featurePrefs.customThemeDarkSurface
                        val compH = (baseHsv[0] + 180f) % 360f
                        val tint = if (dark) hsvToHex(compH, 0.32f, 0.13f) else hsvToHex(compH, 0.12f, 0.96f)
                        val fill = if (dark) hsvToHex(compH, 0.25f, 0.21f) else "#FFFFFF"
                        val text = if (dark) "#F8FAFC" else "#0F172A"
                        onApplyHarmonyPalette(settings.customAccentHex, tint, fill, text, dark)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Bổ túc", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        val dark = featurePrefs.customThemeDarkSurface
                        val h = baseHsv[0]
                        val tint = if (dark) hsvToHex(h, 0.25f, 0.10f) else hsvToHex(h, 0.10f, 0.97f)
                        val fill = if (dark) hsvToHex(h, 0.22f, 0.18f) else hsvToHex(h, 0.05f, 1.0f)
                        val text = if (dark) hsvToHex(h, 0.12f, 0.96f) else hsvToHex(h, 0.45f, 0.16f)
                        onApplyHarmonyPalette(settings.customAccentHex, tint, fill, text, dark)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Đơn sắc", maxLines = 1)
                }
            }
        }
    }
}

/**
 * Multi-stop Gradient Background Builder card for Pro Theme Studio.
 */
@Composable
internal fun StudioGradientBuilderCard(
    featurePrefs: GboardFeaturePrefs,
    onUpdateGradient: (enabled: Boolean, startHex: String, endHex: String, angleDeg: Float, dark: Boolean?) -> Unit
) {
    LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Gradient, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Nền chuyển sắc Gradient", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Chuyển màu mượt 2 cực, cực nhẹ cho máy yếu",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = featurePrefs.gradientEnabled,
                    onCheckedChange = { enabled ->
                        onUpdateGradient(
                            enabled,
                            featurePrefs.gradientStartHex,
                            featurePrefs.gradientEndHex,
                            featurePrefs.gradientAngleDeg,
                            null
                        )
                    },
                    modifier = Modifier.testTag("studio_gradient_toggle")
                )
            }

            if (featurePrefs.gradientEnabled) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PRO_GRADIENT_PRESETS.forEach { preset ->
                        val startC = parseHexColor(preset.startHex, Color.Cyan)
                        val endC = parseHexColor(preset.endHex, Color.Blue)
                        val selected = featurePrefs.gradientStartHex.equals(preset.startHex, true) &&
                            featurePrefs.gradientEndHex.equals(preset.endHex, true)
                        Surface(
                            onClick = {
                                onUpdateGradient(true, preset.startHex, preset.endHex, preset.angleDeg, preset.darkSurface)
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(96.dp)
                                    .height(44.dp)
                                    .background(Brush.linearGradient(listOf(startC, endC))),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (preset.darkSurface) Color.White else Color(0xFF0F172A)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Góc chuyển sắc", style = MaterialTheme.typography.bodySmall)
                    Text("${featurePrefs.gradientAngleDeg.roundToInt()}°", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = featurePrefs.gradientAngleDeg.coerceIn(0f, 360f),
                    onValueChange = { deg ->
                        onUpdateGradient(true, featurePrefs.gradientStartHex, featurePrefs.gradientEndHex, deg, null)
                    },
                    valueRange = 0f..360f
                )
            }
        }
    }
}

/**
 * Theme JSON Export & Import Card so power users can share or back up Studio designs.
 */
@Composable
internal fun StudioJsonShareCard(
    onExportJson: () -> Unit,
    onImportJson: (String) -> Boolean
) {
    var showImportDialog by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var importError by remember { mutableStateOf(false) }

    LiquidGlassCard(shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Column {
                    Text("Xuất / Nhập mã giao diện JSON", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Sao chép cấu hình Studio hiện tại hoặc dán mã JSON từ bạn bè",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onExportJson,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("studio_export_json_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sao chép JSON")
                }
                Button(
                    onClick = {
                        importText = ""
                        importError = false
                        showImportDialog = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("studio_import_json_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Nhập JSON")
                }
            }
        }
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Nhập cấu hình giao diện JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = importText,
                        onValueChange = {
                            importText = it
                            importError = false
                        },
                        placeholder = { Text("Dán chuỗi JSON từ LuminaKey Studio...") },
                        minLines = 4,
                        maxLines = 8,
                        isError = importError,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_import_json_input")
                    )
                    if (importError) {
                        Text(
                            text = "Mã JSON không hợp lệ hoặc bị thiếu trường.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (onImportJson(importText)) {
                            showImportDialog = false
                        } else {
                            importError = true
                        }
                    },
                    modifier = Modifier.testTag("studio_import_json_confirm")
                ) {
                    Text("Áp dụng")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Hủy")
                }
            }
        )
    }
}
