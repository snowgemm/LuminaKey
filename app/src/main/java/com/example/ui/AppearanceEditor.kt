package com.example.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.CustomFontEntry
import com.example.data.KeyFontStyle
import com.example.data.KeyShapeStyle
import com.example.ui.components.ChoiceChip
import com.example.ui.components.ColorDot
import com.example.ui.components.SettingsTile
import com.example.ui.components.SliderRow
import com.example.ui.components.SwitchRow
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LuminaTokens
import com.example.ui.theme.ThemeChoice
import com.example.ui.theme.resolveKeyFontFamily
import kotlin.math.roundToInt

private val BedColors = listOf(
    "Xám sáng" to Color(0xFFE3E7EA), "Trắng" to Color(0xFFF7F8F9), "Lam nhạt" to Color(0xFFDDE5F1), "Lục nhạt" to Color(0xFFDEE8DD),
    "Hồng nhạt" to Color(0xFFF2E1E8), "Kem" to Color(0xFFF1EADB), "Xám đậm" to Color(0xFF1A1F24), "Xanh đêm" to Color(0xFF14203A), "Đen" to Color(0xFF000000)
)
private val KeyColors = listOf(
    "Trắng" to Color(0xFFFFFFFF), "Kem" to Color(0xFFFFFBF0), "Lam nhạt" to Color(0xFFF0F5FF), "Hồng nhạt" to Color(0xFFFFF1F6),
    "Xám đậm" to Color(0xFF323A42), "Xanh đêm" to Color(0xFF24365C), "Lục đậm" to Color(0xFF203B2B), "Đen nhạt" to Color(0xFF1D1F22)
)
private val AccentColors = listOf(
    "Vàng" to Color(0xFFF6B81A), "Lam" to Color(0xFF2450B2), "Lục" to Color(0xFF2F7A3F), "Đỏ gạch" to Color(0xFFB3422A), "Hồng" to Color(0xFFB93A6B),
    "Tím" to Color(0xFF6B47B8), "Xanh ngọc" to Color(0xFF0E7490), "Mực" to Color(0xFF17202A), "Trắng" to Color(0xFFF2F4F5)
)

/** Chỉnh phím và chữ. Nằm phía trên bàn phím thật nên mỗi thay đổi thấy ngay ở dưới. */
@Composable
internal fun AppearanceEditor(
    look: KeyboardLook,
    tokens: LuminaTokens,
    cornerDp: Float,
    customFonts: List<CustomFontEntry>,
    onChange: (KeyboardLook) -> Unit,
    onImportFont: (Uri) -> Unit,
    onPickPhoto: () -> Unit
) {
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(onImportFont) }

    if (look.choice == ThemeChoice.Photo) {
        SettingsTile {
            SliderRow("Phóng to ảnh", look.photoZoom, 1f..2.2f, "${(look.photoZoom * 100).roundToInt()}%", { onChange(look.copy(photoZoom = it)) })
            SliderRow("Làm tối ảnh", look.photoDim, 0.05f..0.85f, "${(look.photoDim * 100).roundToInt()}%", { onChange(look.copy(photoDim = it)) })
            SliderRow("Làm mờ ảnh", look.photoBlur, 0f..24f, "${look.photoBlur.roundToInt()}", { onChange(look.copy(photoBlur = it)) })
        }
        ChipLine { ChoiceChip("Đổi ảnh khác", selected = false, onClick = onPickPhoto) }
    }

    Label("Kiểu chữ")
    ChipLine {
        KeyFontStyle.entries.filter { it != KeyFontStyle.CUSTOM_UPLOADED }.forEach { style ->
            ChoiceChip(
                style.label,
                selected = look.fontPath.isBlank() && KeyFontStyle.fromRaw(look.font) == style,
                onClick = { onChange(look.copy(font = style.name, fontPath = "", fontName = "")) },
                fontFamily = resolveKeyFontFamily(style.name)
            )
        }
        customFonts.forEach { font ->
            ChoiceChip(
                font.displayName,
                selected = look.fontPath == font.filePath,
                onClick = {
                    onChange(look.copy(font = KeyFontStyle.CUSTOM_UPLOADED.name, fontPath = font.filePath, fontName = font.displayName))
                },
                fontFamily = resolveKeyFontFamily(KeyFontStyle.CUSTOM_UPLOADED.name, font.filePath)
            )
        }
        ChoiceChip("Thêm tệp font", selected = false, onClick = { fontPicker.launch(arrayOf("font/*", "application/octet-stream", "application/x-font-ttf")) })
    }

    SettingsTile(Modifier.padding(top = 10.dp)) {
        SliderRow("Góc phím", cornerDp, 4f..20f, "${cornerDp.roundToInt()}", {
            onChange(look.copy(shape = KeyShapeStyle.ROUNDED.name, keyCornerDp = it.roundToInt().toDouble()))
        })
        SliderRow("Khe giữa phím", look.gapDp, 1.5f..8f, "${(look.gapDp * 11f / 9f).roundToInt()}", { onChange(look.copy(gapDp = it)) })
        SwitchRow(
            "Nền phím", "Tắt thì chữ nằm thẳng trên nền bàn phím", tokens.keyBackground,
            { onChange(look.withKeyBackground(it)) }
        )
    }

    if (look.choice != ThemeChoice.Photo) {
        if (tokens.photo != null) {
            Text(
                "Chọn màu riêng thì ảnh nền đổi thành màu phẳng.",
                style = MaterialTheme.typography.bodySmall, color = LocalLumina.current.ink2,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp)
            )
        }
        Swatches("Màu nền", BedColors, tokens.bed) { onChange(look.withColors(tokens, bed = it)) }
        Swatches("Màu phím", KeyColors, tokens.key) { onChange(look.withColors(tokens, key = it)) }
        Swatches("Màu nhấn", AccentColors, tokens.accent) { onChange(look.withColors(tokens, accent = it)) }
    }
}

@Composable
private fun Swatches(title: String, colors: List<Pair<String, Color>>, current: Color, onPick: (Color) -> Unit) {
    Label(title)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
        colors.forEach { (name, color) -> ColorDot(color, name, selected = color == current, onClick = { onPick(color) }) }
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text, style = MaterialTheme.typography.titleMedium, color = LocalLumina.current.ink,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp)
    )
}

@Composable
private fun ChipLine(content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) { content() }
}
