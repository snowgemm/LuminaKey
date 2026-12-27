package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.GboardFeaturePrefs
import com.example.data.KeyboardSettings
import com.example.data.LuminaCrashGuard
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LocalReduceMotion
import com.example.ui.theme.LuminaMotion
import com.example.ui.theme.LuminaTokens
import com.example.ui.theme.PhotoLayer
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

private const val KEYBOARD_WIDTH_DP = 360
private const val NEIGHBOUR_SCALE = 0.86f
private val CardWidth = 258.dp

/** Một thẻ trong dãy giao diện. [name] là tên hiện dưới thẻ, [spoken] phân biệt các ảnh cùng màu. */
@Immutable
internal data class LookCard(val key: String, val name: String, val spoken: String, val look: KeyboardLook, val tokens: LuminaTokens)

/** Dãy thẻ cao, vuốt ngang để đổi. Mỗi thẻ dùng hình vẽ GPU chuẩn tỷ lệ nên vuốt 60/120fps không khựng. */
@Composable
internal fun LookPager(
    cards: List<LookCard>,
    state: PagerState,
    settings: KeyboardSettings,
    prefs: GboardFeaturePrefs,
    modifier: Modifier = Modifier
) {
    // Trên nền sáng, thẻ mờ đi trông bạc màu nên chỉ thu nhỏ.
    val dim = if (LocalLumina.current.isDark) 0.3f else 0f
    val density = LocalDensity.current
    val containerHeightDp = with(density) { LocalWindowInfo.current.containerSize.height.toDp().value }.takeIf { it > 0f } ?: 720f
    val cardHeight = (containerHeightDp * 0.5f).coerceIn(300f, 392f).dp
    BoxWithConstraints(modifier.fillMaxWidth()) {
        HorizontalPager(
            state = state,
            beyondViewportPageCount = 1,
            contentPadding = PaddingValues(horizontal = ((maxWidth - CardWidth) / 2).coerceAtLeast(0.dp)),
            key = { cards.getOrNull(it)?.key ?: it },
            modifier = Modifier.fillMaxWidth().height(cardHeight)
        ) { page ->
            val card = cards.getOrNull(page) ?: return@HorizontalPager
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val away = ((state.currentPage - page) + state.currentPageOffsetFraction).absoluteValue.coerceAtMost(1f)
                        val scale = 1f - (1f - NEIGHBOUR_SCALE) * away
                        scaleX = scale
                        scaleY = scale
                        alpha = 1f - dim * away
                    }
                    .clip(RoundedCornerShape(30.dp))
                    .background(card.tokens.bed)
                    .clearAndSetSemantics { contentDescription = "Xem thử ${card.spoken}" }
            ) { LookCardBody(card, settings, prefs) }
        }
    }
}

@Composable
private fun LookCardBody(card: LookCard, settings: KeyboardSettings, prefs: GboardFeaturePrefs) {
    val density = LocalDensity.current
    val crashState by LuminaCrashGuard.state.collectAsStateWithLifecycle()
    val safeMode = crashState.safeModeEnabled
    val tokens = card.tokens
    if (!safeMode) {
        tokens.photo?.let { photo ->
            PhotoLayer(photo, tokens, with(density) { CardWidth.roundToPx() }, Modifier.fillMaxSize()) { emptyList() }
        }
    }
    val shownSettings = remember(settings, card.look) { card.look.applyTo(settings).docked() }
    val shownPrefs = remember(prefs, card.look) { card.look.applyTo(prefs).docked() }
    val hasPhotoBed = tokens.photo != null && !safeMode
    val sketchTokens = remember(tokens, safeMode) { if (safeMode) tokens.copy(photo = null, lite = true) else tokens }
    CompositionLocalProvider(LocalDensity provides Density(density.density, 1f)) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Box(
                Modifier
                    .shrinkToFit()
                    .clip(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .background(if (hasPhotoBed) tokens.bed.copy(alpha = 0.58f) else tokens.bed)
                    .testTag("appearance_sketch")
            ) {
                KeyboardSketch(shownSettings, shownPrefs, sketchTokens)
            }
        }
    }
}

/** Đo bàn phím ở bề ngang điện thoại rồi thu nhỏ cho vừa thẻ. */
private fun Modifier.shrinkToFit() = layout { measurable, constraints ->
    val full = KEYBOARD_WIDTH_DP.dp.roundToPx().coerceAtLeast(1)
    val targetWidth = if (constraints.hasBoundedWidth && constraints.maxWidth > 0) constraints.maxWidth else full
    val placeable = measurable.measure(Constraints(minWidth = full, maxWidth = full))
    val scale = (targetWidth / full.toFloat()).coerceIn(0.05f, 2f)
    val scaledHeight = (placeable.height * scale).roundToInt().coerceAtLeast(0)
    val finalHeight = if (constraints.hasBoundedHeight) scaledHeight.coerceAtMost(constraints.maxHeight) else scaledHeight
    layout(targetWidth, finalHeight) {
        placeable.placeWithLayer(0, 0) {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}

/** Các ảnh tròn nhỏ để nhảy nhanh tới một thẻ, cuối hàng là nút thêm ảnh riêng. */
@Composable
internal fun LookThumbs(cards: List<LookCard>, selected: Int, onSelect: (Int) -> Unit, onAddPhoto: () -> Unit, modifier: Modifier = Modifier) {
    val app = LocalLumina.current
    val reduce = LocalReduceMotion.current
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val thumbSizePx = remember(density) { with(density) { 46.dp.roundToPx() } }
    Row(modifier.fillMaxWidth().padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        BoxWithConstraints(Modifier.weight(1f)) {
            val halfPx = with(density) { (maxWidth / 2 - 28.dp).roundToPx() }.coerceAtLeast(0)
            LaunchedEffect(selected, cards.size) {
                if (selected in cards.indices) {
                    if (reduce) listState.scrollToItem(selected, -halfPx)
                    else listState.animateScrollToItem(selected, -halfPx)
                }
            }
            LazyRow(
                state = listState,
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(cards, key = { _, item -> item.key }) { index, card ->
                    val isSelected = index == selected
                    val ringColor by animateColorAsState(
                        targetValue = if (isSelected) app.ink else Color.Transparent,
                        animationSpec = LuminaMotion.colorSpec(reduce),
                        label = "thumb_ring"
                    )
                    Box(
                        Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .selectable(isSelected, role = Role.RadioButton) { onSelect(index) }
                            .semantics { contentDescription = card.spoken }
                            .border(2.5.dp, ringColor, CircleShape)
                            .padding(5.dp)
                            .clip(CircleShape)
                            .background(card.tokens.bed),
                        contentAlignment = Alignment.Center
                    ) {
                        val photo = card.tokens.photo
                        if (photo != null) {
                            PhotoLayer(
                                photo.copy(scrimTop = 0f, scrimBottom = 0f), card.tokens, thumbSizePx, Modifier.fillMaxSize()
                            ) { emptyList() }
                        } else {
                            Box(Modifier.size(18.dp).background(card.tokens.accent, CircleShape))
                        }
                    }
                }
            }
        }
        Box(Modifier.size(56.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onAddPhoto), contentAlignment = Alignment.Center) {
            Box(Modifier.size(46.dp).background(app.fnKey, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = "Ảnh riêng", tint = app.ink, modifier = Modifier.size(22.dp))
            }
        }
    }
}
