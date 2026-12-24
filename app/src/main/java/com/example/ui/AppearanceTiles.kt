package com.example.ui

import com.example.ui.theme.keyPath
import com.example.ui.theme.PhotoLayer
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LuminaTokens
import com.example.ui.theme.keySp

/** Một ô giao diện. */
internal data class ThemeTileData(
    val key: String,
    val name: String,
    val tokens: LuminaTokens,
    val selected: Boolean,
    val onClick: () -> Unit
)

/** Lưới bốn cột, không tự cuộn vì cả phần trên đã cuộn. */
@Composable
internal fun ThemeTileGrid(tiles: List<ThemeTileData>, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(horizontal = 17.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        tiles.chunked(4).forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                line.forEach { ThemeTile(it, Modifier.weight(1f)) }
                repeat(4 - line.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
internal fun ThemeTile(tile: ThemeTileData, modifier: Modifier = Modifier) {
    val app = LocalLumina.current
    Column(
        modifier.selectable(
            selected = tile.selected, interactionSource = null, indication = null,
            role = Role.RadioButton, onClick = tile.onClick
        ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(64.dp)
                .border(2.dp, if (tile.selected) app.ink else Color.Transparent, RoundedCornerShape(15.dp))
                .padding(3.dp)
        ) {
            val shape = RoundedCornerShape(12.dp)
            MiniKeyboard(tile.tokens, Modifier.fillMaxSize().clip(shape).background(tile.tokens.bed).border(1.dp, app.hairline, shape))
        }
        Text(
            tile.name,
            style = MaterialTheme.typography.labelSmall,
            fontSize = keySp(12.5f),
            fontWeight = if (tile.selected) FontWeight.SemiBold else FontWeight.Medium,
            color = app.ink, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 3.dp, bottom = 4.dp)
        )
    }
}

/** Ba phím, một phím và phím Enter sáng: đủ để nhận ra chủ đề, kể cả khi phím chỉ có viền hoặc chỉ có chữ. */
@Composable
private fun MiniKeyboard(tokens: LuminaTokens, modifier: Modifier = Modifier) {
    Box(modifier) {
        tokens.photo?.let { photo -> PhotoLayer(photo, tokens, 160, Modifier.fillMaxSize()) { emptyList() } }
        Canvas(Modifier.fillMaxSize().padding(9.dp)) {
            val gap = 4.dp.toPx()
            val high = (size.height - gap) / 2f
            fun key(left: Float, top: Float, width: Float, fill: Color, ink: Color, filled: Boolean) {
                val path = keyPath(tokens.style.outline, Size(width, high), 4.dp.toPx())
                translate(left, top) {
                    if (filled) drawPath(path, fill)
                    if (filled && tokens.style.borderDp > 0f) drawPath(path, tokens.style.border, style = Stroke(1.dp.toPx()))
                    if (!filled) drawCircle(ink, 2.5.dp.toPx(), Offset(width / 2f, high / 2f))
                }
            }
            val small = (size.width - gap * 2) / 3f
            repeat(3) { key(it * (small + gap), 0f, small, tokens.key, tokens.ink, tokens.keyBackground) }
            val first = (size.width - gap) / 3.2f
            key(0f, high + gap, first, tokens.key, tokens.ink, tokens.keyBackground)
            key(first + gap, high + gap, size.width - first - gap, tokens.accent, tokens.bareInk, tokens.style.enterBackground)
        }
    }
}
