package com.example.ui

import com.example.ui.theme.show
import com.example.ui.theme.resolveKeyCorners
import com.example.ui.theme.keyPath
import com.example.data.bottomKeys
import com.example.data.BottomKey
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.Stroke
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

private enum class SketchRole { LETTER, FUNCTION, SPACE, ENTER }
private class SketchKey(val label: String, val row: Int, val start: Float, val weight: Float, val fill: Color, val ink: Color, val role: SketchRole)

/** Hình vẽ các phím cho thẻ chưa được chọn: cùng kích thước với bàn phím thật nhưng chỉ là một lần vẽ. */
@Composable
internal fun KeyboardSketch(settings: KeyboardSettings, prefs: GboardFeaturePrefs, tokens: LuminaTokens, modifier: Modifier = Modifier) {
    val numberRow = settings.showNumberRow
    val keyHeight = 47f * settings.keyboardHeightScale.toFloat().coerceIn(0.8f, 1.3f)
    val padX = prefs.keyGapDp.coerceIn(1.5f, 8f) * 11f / 18f
    val padY = prefs.keyVerticalGapDp.coerceIn(2f, 10f) * 7f / 11f
    val slot = keyHeight + padY * 2
    val numberSlot = if (numberRow) keyHeight * AdaptiveKeyboardMetricsCalculator.NUMBER_ROW_RATIO + padY * 2 else 0f
    val corners = resolveKeyCorners(settings, prefs)
    val strip = prefs.keys.stripHeightDp
    val style = TextStyle(
        fontFamily = remember(prefs.keyFontStyle, prefs.customFontPath) { resolveKeyFontFamily(prefs.keyFontStyle, prefs.customFontPath) },
        fontWeight = resolveKeyFontWeight(prefs.keyFontWeightLevel),
        fontSize = (21f * prefs.keyFontScale.coerceIn(0.85f, 1.30f)).sp
    )
    val measurer = rememberTextMeasurer(cacheSize = 48)
    val keys = remember(tokens, numberRow, prefs.bottomKeys()) { sketchKeys(tokens, prefs) }
    Spacer(
        modifier.fillMaxWidth().height((strip + numberSlot + slot * 4 + 8f).dp).drawWithCache {
            if (size.width < 1f || size.height < 1f) {
                return@drawWithCache onDrawBehind {}
            }
            val unit = size.width / 10f
            val texts = keys.filter { it.label.isNotEmpty() }.map { it to measurer.measure(it.label, if (it.label.length > 1) style.copy(fontSize = 14.sp) else style) }
            val numbers = if (numberRow) ROW_NUMBERS.map { measurer.measure(it, style.copy(fontSize = 17.sp)) } else emptyList()
            val words = listOf("trường", "trưa", "trước").map { measurer.measure(it, style.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium)) }
            val rowsTop = (strip + numberSlot).dp.toPx()
            fun top(row: Int) = rowsTop + slot.dp.toPx() * row
            onDrawBehind {
                words.forEachIndexed { i, text ->
                    drawText(text, tokens.stripInk, Offset(size.width * (i * 0.29f + 0.21f) - text.size.width / 2f, (strip / 2f).dp.toPx() - text.size.height / 2f))
                }
                numbers.forEachIndexed { i, text ->
                    drawText(text, tokens.bareInk, Offset(unit * (i + 0.5f) - text.size.width / 2f, strip.dp.toPx() + (numberSlot.dp.toPx() - text.size.height) / 2f))
                }
                keys.forEach { key ->
                    if (if (key.role == SketchRole.ENTER) tokens.style.enterBackground else tokens.keyBackground) {
                        val corner = when (key.role) {
                            SketchRole.LETTER -> corners.letter
                            SketchRole.FUNCTION -> corners.function
                            SketchRole.SPACE -> corners.space
                            SketchRole.ENTER -> corners.enter
                        }
                        val area = Size((unit * key.weight - padX.dp.toPx() * 2).coerceAtLeast(1f), keyHeight.dp.toPx().coerceAtLeast(1f))
                        val path = keyPath(tokens.style.outline, area, corner.toPx().coerceIn(0f, area.minDimension / 2f))
                        translate(unit * key.start + padX.dp.toPx(), top(key.row) + padY.dp.toPx()) {
                            drawPath(path, key.fill)
                            if (tokens.style.borderDp > 0f) drawPath(path, tokens.style.border, style = Stroke(tokens.style.borderDp.dp.toPx()))
                        }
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
    fun letters(text: String, row: Int, from: Float) = text.forEachIndexed { i, c ->
        add(SketchKey(tokens.style.labelCase.show(c.toString()), row, from + i, 1f, tokens.key, tokens.ink, SketchRole.LETTER))
    }
    letters("qwertyuiop", 0, 0f)
    letters("asdfghjkl", 1, 0.5f)
    add(SketchKey("", 2, 0f, EDGE_KEY_WEIGHT, tokens.fnKey, tokens.fnInk, SketchRole.FUNCTION))
    letters("zxcvbnm", 2, EDGE_KEY_WEIGHT)
    add(SketchKey("", 2, 8.5f, EDGE_KEY_WEIGHT, tokens.fnKey, tokens.fnInk, SketchRole.FUNCTION))

    var x = 0f
    val row = prefs.bottomKeys()
    row.forEach { key ->
        val weight = when (key) {
            BottomKey.SPACE -> spaceBarWeight(row)
            BottomKey.SYMBOLS, BottomKey.ENTER -> EDGE_KEY_WEIGHT
            else -> 1f
        }
        val label = when (key) {
            BottomKey.SYMBOLS -> "123"
            BottomKey.COMMA -> ","
            BottomKey.PERIOD -> "."
            BottomKey.SPACE -> "Tiếng Việt"
            else -> ""
        }
        val (fill, ink, role) = when (key) {
            BottomKey.SPACE -> Triple(tokens.key, tokens.ink, SketchRole.SPACE)
            BottomKey.ENTER -> Triple(tokens.accent, tokens.onAccent, SketchRole.ENTER)
            else -> Triple(tokens.fnKey, tokens.fnInk, SketchRole.FUNCTION)
        }
        add(SketchKey(label, 3, x, weight, fill, ink, role))
        x += weight
    }
}
