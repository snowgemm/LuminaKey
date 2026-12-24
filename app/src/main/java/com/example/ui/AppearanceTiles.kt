package com.example.ui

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material3.Icon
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

/** Một ô chủ đề. [tokens] null là ô thêm ảnh. */
internal data class ThemeTileData(
    val key: String,
    val name: String,
    val tokens: LuminaTokens?,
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
private fun ThemeTile(tile: ThemeTileData, modifier: Modifier = Modifier) {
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
            if (tile.tokens == null) {
                Box(
                    Modifier.fillMaxSize().background(app.key, shape).border(1.dp, app.hairline, shape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, tint = app.ink2, modifier = Modifier.size(26.dp))
                }
            } else {
                MiniKeyboard(tile.tokens, Modifier.fillMaxSize().clip(shape).background(tile.tokens.bed).border(1.dp, app.hairline, shape))
            }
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

/** Ba phím, một phím và phím Enter sáng: đủ để nhận ra chủ đề. */
@Composable
private fun MiniKeyboard(tokens: LuminaTokens, modifier: Modifier = Modifier) {
    val corner = RoundedCornerShape(4.dp)
    Column(modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(3) { Box(Modifier.weight(1f).fillMaxSize().background(tokens.key, corner)) }
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(Modifier.weight(1f).fillMaxSize().background(tokens.key, corner))
            Box(Modifier.weight(2.2f).fillMaxSize().background(tokens.accent, corner))
        }
    }
}
