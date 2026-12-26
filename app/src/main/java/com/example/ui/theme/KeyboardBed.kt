package com.example.ui.theme

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo

import androidx.compose.runtime.Immutable

@Immutable
private data class BedCrossfadeKey(val photo: BedPhoto?, val bed: Color, val lite: Boolean)

/**
 * Nền bàn phím: ảnh, hoặc một màu phẳng. [keysHeightPx] là phần dưới cùng chỉ có phím;
 * phía trên là thanh gợi ý và hàng số, chữ nằm thẳng trên ảnh. [panel]: phần trên là một bảng nhiều chữ nhỏ.
 */
@Composable
fun KeyboardBed(modifier: Modifier = Modifier, keysHeightPx: Float = 0f, panel: Boolean = false) {
    val context = LocalContext.current
    val widthPx = LocalWindowInfo.current.containerSize.width.takeIf { it > 0 }
        ?: context.resources.displayMetrics.widthPixels.coerceAtLeast(360)
    val currentTokens = LocalLumina.current
    val bedKey = BedCrossfadeKey(currentTokens.photo, currentTokens.bed, currentTokens.lite)
    Box(modifier.clipToBounds().graphicsLayer {}.background(currentTokens.bed)) {
        if (currentTokens.lite) {
            Box(Modifier.fillMaxSize().background(currentTokens.bed)) {
                currentTokens.photo?.let { photo ->
                    PhotoLayer(photo, currentTokens, widthPx, Modifier.fillMaxSize()) { size ->
                        keyboardBands(currentTokens, size, keysHeightPx, panel)
                    }
                }
            }
        } else {
            Crossfade(bedKey, Modifier.matchParentSize(), tween(240), label = "bed") { state ->
                val tokens = currentTokens
                Box(Modifier.fillMaxSize().background(state.bed)) {
                    state.photo?.let { photo ->
                        PhotoLayer(photo, tokens, widthPx, Modifier.fillMaxSize()) { size ->
                            keyboardBands(tokens, size, keysHeightPx, panel)
                        }
                    }
                }
            }
        }
    }
}

fun keyboardBands(tokens: LuminaTokens, size: Size, keysHeightPx: Float, panel: Boolean): List<TextBand> {
    val keysTop = if (tokens.keyBackground) (1f - keysHeightPx / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f) else 1f
    val above = if (panel) {
        val shown = tokens.onBed()
        listOf(shown.ink, shown.ink2).distinct().map { TextBand(0f, keysTop, it, listOf(Color.Transparent, shown.key, shown.fnKey)) }
    } else {
        listOf(TextBand(0f, keysTop, tokens.bareInk, listOf(Color.Transparent)))
    }
    return above + listOf(TextBand(keysTop, 1f, tokens.ink, listOf(tokens.key)), TextBand(keysTop, 1f, tokens.fnInk, listOf(tokens.fnKey)))
}
