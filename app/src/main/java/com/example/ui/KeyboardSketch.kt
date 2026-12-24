package com.example.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.ui.theme.AdaptiveKeyboardMetricsCalculator
import com.example.ui.theme.LuminaTokens
import com.example.ui.theme.resolveKeyCorner
import com.example.ui.theme.resolveKeyFontFamily
import com.example.ui.theme.resolveKeyFontWeight

private class SketchKey(val label: String, val row: Int, val start: Float, val weight: Float, val fill: Color, val ink: Color)

/** Hình vẽ các phím cho thẻ chưa được chọn: cùng kích thước với bàn phím thật nhưng chỉ là một lần vẽ. */
@Composable
internal fun KeyboardSketch(settings: KeyboardSettings, prefs: GboardFeaturePrefs, tokens: LuminaTokens, modifier: Modifier = Modifier) {
    val numberRow = settings.showNumberRow
    val keyHeight = 47f * settings.keyboardHeightScale.toFloat().coerceIn(0.8f, 1.3f)
    val padX = prefs.keyGapDp.coerceIn(1.5f, 8f) * 11f / 18f
    val padY = prefs.keyVerticalGapDp.coerceIn(2f, 10f) * 7f / 11f
    val slot = keyHeight + padY * 2
    val numberSlot = if (numberRow) keyHeight * AdaptiveKeyboardMetricsCalculator.NUMBER_ROW_RATIO + padY * 2 else 0f
    val corner = resolveKeyCorner(settings, prefs)
    val style = TextStyle(
        fontFamily = remember(prefs.keyFontStyle, prefs.customFontPath) { resolveKeyFontFamily(prefs.keyFontStyle, prefs.customFontPath) },
        fontWeight = resolveKeyFontWeight(prefs.keyFontWeightLevel),
        fontSize = (21f * prefs.keyFontScale.coerceIn(0.85f, 1.30f)).sp
    )
    val measurer = rememberTextMeasurer(cacheSize = 48)
    val keys = remember(tokens, numberRow, prefs.hideCommaPeriod, prefs.showGlobeKey) { sketchKeys(tokens, prefs) }
    Spacer(
        modifier.fillMaxWidth().height((54f + numberSlot + slot * 4 + 8f).dp).drawWithCache {
            val unit = size.width / 10f
            val texts = keys.filter { it.label.isNotEmpty() }.map { it to measurer.measure(it.label, if (it.label.length > 1) style.copy(fontSize = 14.sp) else style) }
            val numbers = if (numberRow) ROW_NUMBERS.map { measurer.measure(it, style.copy(fontSize = 17.sp)) } else emptyList()
            val words = listOf("trường", "trưa", "trước").map { measurer.measure(it, style.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium)) }
            val rowsTop = (54f + numberSlot).dp.toPx()
            fun top(row: Int) = rowsTop + slot.dp.toPx() * row
            onDrawBehind {
                words.forEachIndexed { i, text ->
                    drawText(text, tokens.ink, Offset(size.width * (i * 0.29f + 0.21f) - text.size.width / 2f, 27.dp.toPx() - text.size.height / 2f))
                }
                numbers.forEachIndexed { i, text ->
                    drawText(text, tokens.ink, Offset(unit * (i + 0.5f) - text.size.width / 2f, 54.dp.toPx() + (numberSlot.dp.toPx() - text.size.height) / 2f))
                }
                keys.forEach { key ->
                    if (tokens.keyBackground || key.fill == tokens.accent) {
                        drawRoundRect(
                            key.fill,
                            Offset(unit * key.start + padX.dp.toPx(), top(key.row) + padY.dp.toPx()),
                            Size(unit * key.weight - padX.dp.toPx() * 2, keyHeight.dp.toPx()),
                            CornerRadius(if (key.fill == tokens.accent) keyHeight.dp.toPx() / 2 else corner.toPx())
                        )
                    }
                }
                texts.forEach { (key, text) ->
                    drawText(
                        text, key.ink,
                        Offset(unit * (key.start + key.weight / 2) - text.size.width / 2f, top(key.row) + (slot.dp.toPx() - text.size.height) / 2f)
                    )
                }
            }
        }
    )
}

private fun sketchKeys(tokens: LuminaTokens, prefs: GboardFeaturePrefs): List<SketchKey> = buildList {
    fun letters(text: String, row: Int, from: Float) =
        text.forEachIndexed { i, c -> add(SketchKey(c.toString(), row, from + i, 1f, tokens.key, tokens.ink)) }
    letters("qwertyuiop", 0, 0f)
    letters("asdfghjkl", 1, 0.5f)
    add(SketchKey("", 2, 0f, EDGE_KEY_WEIGHT, tokens.fnKey, tokens.ink))
    letters("zxcvbnm", 2, EDGE_KEY_WEIGHT)
    add(SketchKey("", 2, 8.5f, EDGE_KEY_WEIGHT, tokens.fnKey, tokens.ink))

    var x = 0f
    fun bottom(label: String, weight: Float, fill: Color) {
        add(SketchKey(label, 3, x, weight, fill, tokens.ink))
        x += weight
    }
    val punctuation = !prefs.hideCommaPeriod
    bottom("123", EDGE_KEY_WEIGHT, tokens.fnKey)
    bottom("", 1f, tokens.fnKey)
    if (prefs.showGlobeKey) bottom("", 1f, tokens.fnKey)
    if (punctuation) bottom(",", 1f, tokens.fnKey)
    bottom("Tiếng Việt", spaceBarWeight(punctuation, prefs.showGlobeKey), tokens.key)
    if (punctuation) bottom(".", 1f, tokens.fnKey)
    bottom("", EDGE_KEY_WEIGHT, tokens.accent)
}
