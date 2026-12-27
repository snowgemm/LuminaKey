package com.example.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import com.example.ui.theme.BedPhoto
import com.example.ui.theme.LocalKeyboardTokens
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LuminaMotion
import com.example.ui.theme.LuminaTokens
import com.example.ui.theme.PhotoLayer
import com.example.ui.theme.TextBand

/** Phần trên của đầu trang có chữ nằm thẳng trên ảnh. */
private const val TITLE_PART = 0.55f

/** Đầu trang thấp hơn bàn phím nên lấy phần ảnh cao hơn một chút để vẫn thấy chủ thể. */
private const val HEADER_VERTICAL = 0.2f

@Immutable
private data class HeaderCrossfadeKey(
    val photo: BedPhoto?,
    val bed: Color,
    val ink: Color,
    val round: Color,
    val lite: Boolean
)

/**
 * Đầu trang là ảnh của chủ đề đang dùng, tan dần vào nền app. Chữ trong [title] mang màu mực của ảnh,
 * [content] nằm dưới và giữ màu của app.
 */
@Composable
internal fun PhotoHeader(minHeight: Dp, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val app = LocalLumina.current
    val reduce = LocalReduceMotion.current
    val keyboardTokens = LocalKeyboardTokens.current
    val key = remember(keyboardTokens.photo, keyboardTokens.bed, keyboardTokens.ink, keyboardTokens.round, keyboardTokens.lite) {
        HeaderCrossfadeKey(
            photo = keyboardTokens.photo,
            bed = keyboardTokens.bed,
            ink = keyboardTokens.ink,
            round = keyboardTokens.round,
            lite = keyboardTokens.lite
        )
    }
    val widthPx = LocalWindowInfo.current.containerSize.width
    Box(modifier.fillMaxWidth().heightIn(min = minHeight)) {
        Crossfade(
            targetState = key,
            modifier = Modifier.matchParentSize().clipToBounds().graphicsLayer {},
            animationSpec = if (reduce) tween(0) else tween(220, easing = LuminaMotion.StandardEasing),
            label = "header"
        ) { target ->
            Box(Modifier.fillMaxSize().background(target.bed)) {
                target.photo?.let { photo ->
                    val soft = photo.copy(
                        scrimTop = photo.scrimTop * 0.75f, scrimBottom = photo.scrimTop * 0.75f,
                        vertical = if (photo.res != 0) HEADER_VERTICAL else photo.vertical
                    )
                    PhotoLayer(soft, keyboardTokens, widthPx, Modifier.fillMaxSize()) {
                        listOf(TextBand(0f, TITLE_PART, target.ink, listOf(Color.Transparent, target.round)))
                    }
                }
            }
        }
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(0.42f to app.bed.copy(alpha = 0f), 0.98f to app.bed)))
        content()
    }
}

/** Màu chữ và nút cho phần nằm trên ảnh của [PhotoHeader]. */
@Composable
internal fun OnPhoto(content: @Composable () -> Unit) {
    val tokens: LuminaTokens = LocalKeyboardTokens.current
    CompositionLocalProvider(LocalLumina provides tokens, content = content)
}
