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
import androidx.compose.ui.platform.LocalWindowInfo

/**
 * Nền bàn phím: ảnh, hoặc một màu phẳng. [keysHeightPx] là phần dưới cùng chỉ có phím;
 * phía trên là thanh gợi ý và hàng số, chữ nằm thẳng trên ảnh. [panel]: phần trên là một bảng nhiều chữ nhỏ.
 */
@Composable
fun KeyboardBed(modifier: Modifier = Modifier, keysHeightPx: Float = 0f, panel: Boolean = false) {
    val widthPx = LocalWindowInfo.current.containerSize.width
    Box(modifier.clipToBounds().graphicsLayer {}.background(LocalLumina.current.bed)) {
        Crossfade(LocalLumina.current, Modifier.matchParentSize(), tween(240), label = "bed") { tokens ->
            Box(Modifier.fillMaxSize().background(tokens.bed)) {
                tokens.photo?.let { photo ->
                    PhotoLayer(photo, tokens, widthPx, Modifier.fillMaxSize()) { size -> keyboardBands(tokens, size, keysHeightPx, panel) }
                }
            }
        }
    }
}

fun keyboardBands(tokens: LuminaTokens, size: Size, keysHeightPx: Float, panel: Boolean): List<TextBand> {
    val keysTop = if (tokens.keyBackground) (1f - keysHeightPx / size.height.coerceAtLeast(1f)).coerceIn(0f, 1f) else 1f
    val above = if (panel) {
        TextBand(0f, keysTop, tokens.ink2, listOf(Color.Transparent, tokens.key, tokens.fnKey))
    } else {
        TextBand(0f, keysTop, tokens.ink, listOf(Color.Transparent))
    }
    return listOf(above, TextBand(keysTop, 1f, tokens.ink, listOf(tokens.key, tokens.fnKey)))
}
