package com.example.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.EmojiCatalog
import com.example.engine.ExpressionAssetStore
import com.example.engine.ExpressionMediaCache
import com.example.engine.RichKaomojiCatalog
import com.example.engine.RichSymbolsCatalog
import com.example.engine.RichMediaGenerator
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LocalReduceMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val FALLBACK_SEARCH_PREVIEW_EMOJIS = listOf(
    "😂", "❤️", "👍", "🙏", "😍", "🔥", "🎉", "😭",
    "🥰", "👌", "😊", "👏", "💯", "✨", "🥺", "😎",
    "🥳", "🥁", "🌈", "🐱", "☕", "🧋", "🌸", "⭐"
)

private fun inlineSearchPlaceholder(tab: ExpressionTab): String = when (tab) {
    ExpressionTab.EMOJI -> "Tìm biểu tượng cảm xúc"
    ExpressionTab.GIFS -> "Tìm ảnh động GIF"
    ExpressionTab.STICKERS -> "Tìm sticker"
    ExpressionTab.KAOMOJI -> "Tìm biểu cảm ký tự"
    ExpressionTab.SYMBOLS -> "Tìm ký hiệu"
}

/**
 * Gboard-style Inline Expression Search panel shown directly above the QWERTY keyboard:
 * - Top: Rounded translucent 2-row horizontally scrollable matching results tray (1-row in landscape).
 * - Bottom: `[←] | query với con trỏ nhấp nháy [×]` bar driven by internal Telex/VNI typing (zero focus theft).
 */
@Composable
internal fun ExpressionInlineSearchBar(
    activeTab: ExpressionTab,
    query: String,
    recentEmojis: List<String>,
    globalEmojiSkinTone: String,
    allowNetwork: Boolean,
    compact: Boolean,
    onEmojiSelected: (String) -> Unit,
    onTextSymbolSelected: (String) -> Unit,
    onSendMedia: ((File, String, String) -> Unit)?,
    onClearQuery: () -> Unit,
    onCloseSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    val reduce = LocalReduceMotion.current

    val assetRev = ExpressionAssetStore.revision + ExpressionMediaCache.catalogRevision
    val trayColor = remember(tokens.isDark, colors.surfaceContainerHigh) {
        if (tokens.isDark) colors.surfaceContainerHigh.copy(alpha = 0.84f)
        else colors.surfaceContainerHigh.copy(alpha = 0.92f)
    }

    val emojiResults = remember(activeTab, query, recentEmojis, assetRev) {
        if (activeTab != ExpressionTab.EMOJI) emptyList()
        else if (query.isBlank()) {
            EmojiCatalog.sanitizeRecentEmojis(recentEmojis, EmojiCatalog.MAX_RECENT_EMOJIS)
                .ifEmpty { FALLBACK_SEARCH_PREVIEW_EMOJIS }
        } else {
            EmojiCatalog.search(query).distinct()
        }
    }
    val gifResults = remember(activeTab, query, assetRev) {
        if (activeTab != ExpressionTab.GIFS) emptyList()
        else ExpressionMediaCache.searchAnimatedGifs(query).take(32)
    }
    val stickerResults = remember(activeTab, query, assetRev) {
        if (activeTab != ExpressionTab.STICKERS) emptyList()
        else EmojiCatalog.searchStickers(query).take(32)
    }
    val kaomojiResults = remember(activeTab, query, assetRev) {
        if (activeTab != ExpressionTab.KAOMOJI) emptyList()
        else if (query.isBlank()) RichKaomojiCatalog.groups.flatMap { it.items }.distinct().take(32)
        else RichKaomojiCatalog.search(query).distinct().take(32)
    }
    val symbolResults = remember(activeTab, query, assetRev) {
        if (activeTab != ExpressionTab.SYMBOLS) emptyList()
        else if (query.isBlank()) RichSymbolsCatalog.groups.flatMap { it.items }.distinct().take(40)
        else RichSymbolsCatalog.search(query).distinct().take(40)
    }

    val cursorAlpha = if (reduce || tokens.lite) {
        1f
    } else {
        val transition = rememberInfiniteTransition(label = "expr_search_cursor")
        val anim by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 520),
                repeatMode = RepeatMode.Reverse
            ),
            label = "expr_cursor_blink"
        )
        anim
    }

    val rows = if (compact) 1 else 2
    val trayHeight = if (compact) 48.dp else 94.dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("expr_inline_search_container"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 1. TOP: 2-row translucent horizontally scrollable result tray
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = trayColor,
            border = BorderStroke(1.dp, tokens.hairline),
            modifier = Modifier
                .fillMaxWidth()
                .height(trayHeight)
                .testTag("expr_inline_search_tray")
        ) {
            when (activeTab) {
                ExpressionTab.EMOJI -> {
                    if (emojiResults.isEmpty()) {
                        EmptyInlineTrayNotice("Không tìm thấy biểu tượng phù hợp")
                    } else {
                        LazyHorizontalGrid(
                            rows = GridCells.Fixed(rows),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            itemsIndexed(emojiResults, key = { idx, sym -> "is_e:$idx:$sym" }) { _, symbol ->
                                val rendered = remember(symbol, globalEmojiSkinTone) {
                                    if (globalEmojiSkinTone.isNotEmpty() && EmojiCatalog.supportsSkinTone(symbol)) {
                                        symbol + globalEmojiSkinTone
                                    } else {
                                        symbol
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .clickable { onEmojiSelected(rendered) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = rendered, fontSize = 25.sp)
                                }
                            }
                        }
                    }
                }

                ExpressionTab.GIFS -> {
                    if (gifResults.isEmpty()) {
                        EmptyInlineTrayNotice("Không tìm thấy GIF phù hợp")
                    } else {
                        LazyHorizontalGrid(
                            rows = GridCells.Fixed(rows),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            itemsIndexed(gifResults, key = { idx, g -> "is_g:$idx:${g.id}" }) { _, gif ->
                                Surface(
                                    onClick = {
                                        if (onSendMedia == null) {
                                            onEmojiSelected(gif.emoji)
                                        } else {
                                            scope.launch {
                                                val file = ExpressionMediaCache.getOrFetchAnimatedGif(
                                                    context,
                                                    gif,
                                                    allowNetwork = allowNetwork
                                                ) ?: withContext(Dispatchers.IO) {
                                                    RichMediaGenerator.renderAnimatedReactionGif(
                                                        context,
                                                        EmojiCatalog.gifTemplates.first()
                                                    )
                                                }
                                                onSendMedia(file, "image/gif", gif.label)
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.surface.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, tokens.hairline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(text = gif.emoji, fontSize = 20.sp)
                                        Text(
                                            text = gif.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ExpressionTab.STICKERS -> {
                    if (stickerResults.isEmpty()) {
                        EmptyInlineTrayNotice("Không tìm thấy sticker phù hợp")
                    } else {
                        LazyHorizontalGrid(
                            rows = GridCells.Fixed(rows),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            itemsIndexed(stickerResults, key = { idx, s -> "is_s:$idx:${s.id}" }) { _, tpl ->
                                Surface(
                                    onClick = {
                                        if (onSendMedia == null) {
                                            onEmojiSelected("${tpl.emoji} ${tpl.caption}")
                                        } else {
                                            scope.launch {
                                                val png = withContext(Dispatchers.IO) {
                                                    ExpressionMediaCache.renderTransparentMemeStickerPng(
                                                        context,
                                                        tpl.emoji,
                                                        tpl.caption
                                                    )
                                                }
                                                onSendMedia(png, "image/png", tpl.caption)
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.surface.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, tokens.hairline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(text = tpl.emoji, fontSize = 20.sp)
                                        Text(
                                            text = tpl.caption,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ExpressionTab.KAOMOJI -> {
                    if (kaomojiResults.isEmpty()) {
                        EmptyInlineTrayNotice("Không tìm thấy biểu cảm ký tự phù hợp")
                    } else {
                        LazyHorizontalGrid(
                            rows = GridCells.Fixed(rows),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            itemsIndexed(kaomojiResults, key = { idx, k -> "is_k:$idx:$k" }) { _, kao ->
                                Surface(
                                    onClick = { onTextSymbolSelected(kao) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.surface.copy(alpha = 0.72f)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = kao,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ExpressionTab.SYMBOLS -> {
                    if (symbolResults.isEmpty()) {
                        EmptyInlineTrayNotice("Không tìm thấy ký hiệu phù hợp")
                    } else {
                        LazyHorizontalGrid(
                            rows = GridCells.Fixed(rows),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            itemsIndexed(symbolResults, key = { idx, sym -> "is_sym:$idx:$sym" }) { _, sym ->
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .clickable { onTextSymbolSelected(sym) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = sym,
                                        fontSize = 20.sp,
                                        color = colors.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. MIDDLE: Active Search Input Pill `[←] | query [×]`
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = trayColor,
            border = BorderStroke(1.dp, tokens.hairline),
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .testTag("expr_inline_search_bar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TouchTarget(
                    onClick = onCloseSearch,
                    modifier = Modifier.testTag("expr_search_back"),
                    visual = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Quay lại bảng biểu cảm",
                        tint = colors.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (query.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(18.dp)
                                .alpha(cursorAlpha)
                                .background(colors.primary, RoundedCornerShape(1.dp))
                        )
                        Text(
                            text = inlineSearchPlaceholder(activeTab),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 2.dp)
                        )
                    } else {
                        Text(
                            text = query,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .padding(start = 1.dp)
                                .width(2.dp)
                                .height(18.dp)
                                .alpha(cursorAlpha)
                                .background(colors.primary, RoundedCornerShape(1.dp))
                        )
                    }
                }

                if (query.isNotEmpty()) {
                    TouchTarget(
                        onClick = onClearQuery,
                        modifier = Modifier.testTag("expr_search_clear"),
                        visual = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Xóa từ tìm kiếm",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyInlineTrayNotice(message: String) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
