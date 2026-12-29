package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ClipboardImageStore
import com.example.engine.AnimatedNotoGif
import com.example.engine.EmojiCatalog
import com.example.engine.ExpressionMediaCache
import com.example.engine.KitchenMashupPair
import com.example.engine.RichMediaGenerator
import com.example.ui.theme.LocalLumina
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private enum class StickerSubTab(val label: String) {
    KITCHEN("Ghép emoji"),
    ANIMATED("Động"),
    MEME("Meme chữ"),
    MY_PHOTOS("Ảnh tôi")
}

/**
 * Dải ghép Emoji Kitchen trực tiếp (nền trong suốt, tải PNG thật từ Google CDN + cầu nối tâm trạng).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LiveEmojiKitchenStrip(
    kitchenBaseEmoji: String?,
    lastCommittedWord: String,
    emojiKitchenFavorites: List<String>,
    sendingMediaId: String?,
    allowNetwork: Boolean = true,
    onSetSendingMediaId: (String?) -> Unit,
    onToggleKitchenFavorite: (String) -> Unit,
    onSendMedia: (File, String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme

    val pairs = remember(kitchenBaseEmoji, lastCommittedWord, emojiKitchenFavorites) {
        val list = mutableListOf<Pair<KitchenMashupPair, Boolean>>()
        emojiKitchenFavorites.forEach { fav ->
            val parts = fav.split("|")
            if (parts.size == 2) {
                list.add(KitchenMashupPair(parts[0], parts[1]) to true)
            }
        }
        if (kitchenBaseEmoji != null) {
            EmojiCatalog.emojiKitchenPartners
                .filter { it != kitchenBaseEmoji }
                .take(10)
                .forEach { partner ->
                    val key = "$kitchenBaseEmoji|$partner"
                    if (key !in emojiKitchenFavorites) {
                        list.add(KitchenMashupPair(kitchenBaseEmoji, partner) to false)
                    }
                }
        } else {
            ExpressionMediaCache.moodPairsForWord(lastCommittedWord)
                .take(10)
                .forEach { pair ->
                    val key = "${pair.left}|${pair.right}"
                    if (key !in emojiKitchenFavorites) {
                        list.add(pair to false)
                    }
                }
        }
        list.distinctBy { "${it.first.left}|${it.first.right}" }.take(12)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 4.dp)
            .testTag("expr_kitchen_strip"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.AutoAwesome,
            contentDescription = "Ghép biểu tượng cảm xúc",
            tint = colors.primary,
            modifier = Modifier
                .padding(start = 4.dp, end = 2.dp)
                .size(16.dp)
        )

        pairs.forEach { (pair, isFav) ->
            val pairKey = "${pair.left}|${pair.right}"
            val sendId = "k:$pairKey"
            val isSending = sendingMediaId == sendId
            val cachedPng by produceState<File?>(initialValue = null, key1 = pair.left, key2 = pair.right, key3 = allowNetwork) {
                value = ExpressionMediaCache.getOrFetchKitchenPng(
                    context = context,
                    left = pair.left,
                    right = pair.right,
                    preferredDate = pair.date,
                    allowNetwork = allowNetwork
                )
            }
            val bitmap by produceState<android.graphics.Bitmap?>(initialValue = null, key1 = cachedPng?.absolutePath) {
                val f = cachedPng ?: return@produceState
                value = withContext(Dispatchers.IO) {
                    ClipboardImageStore.decodeThumbnail(f.absolutePath, maxDimension = 192)
                }
            }

            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Transparent)
                    .combinedClickable(
                        onClick = {
                            if (sendingMediaId != null) return@combinedClickable
                            onSetSendingMediaId(sendId)
                            scope.launch {
                                try {
                                    val file = cachedPng ?: ExpressionMediaCache.getOrFetchKitchenPng(
                                        context = context,
                                        left = pair.left,
                                        right = pair.right,
                                        preferredDate = pair.date,
                                        allowNetwork = allowNetwork
                                    )
                                    onSendMedia(file, "image/png", "${pair.left}+${pair.right}")
                                } finally {
                                    onSetSendingMediaId(null)
                                }
                            }
                        },
                        onLongClick = { onToggleKitchenFavorite(pairKey) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                val bmp = bitmap
                if (bmp != null && !bmp.isRecycled) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Ghép ${pair.left} và ${pair.right}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(2.dp)
                    )
                } else {
                    Text(text = "${pair.left}${pair.right}", fontSize = 16.sp)
                }
                if (isFav) {
                    Icon(
                        imageVector = Icons.Outlined.Star,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(12.dp)
                    )
                }
                if (isSending) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = colors.primary
                    )
                }
            }
        }
    }
}

/**
 * Tab GIF 2 cột phát mượt bằng ImageDecoder gốc Android (từ kho Noto Animated Emoji 512px + GIF cá nhân).
 */
@Composable
internal fun ExpressionGifTab(
    query: String,
    customGifs: List<String>,
    gridState: LazyGridState,
    sendingMediaId: String?,
    allowNetwork: Boolean = true,
    onSetSendingMediaId: (String?) -> Unit,
    onSendMedia: ((File, String, String) -> Unit)?,
    onFallbackEmoji: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    val items = remember(query) { ExpressionMediaCache.searchAnimatedGifs(query) }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        state = gridState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("expr_gif_grid"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(customGifs, key = { "cg:$it" }) { path ->
            val file = remember(path) { File(path) }
            Surface(
                onClick = { onSendMedia?.invoke(file, "image/gif", "GIF cá nhân") },
                shape = RoundedCornerShape(18.dp),
                color = tokens.key.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, tokens.hairline),
                modifier = Modifier.height(106.dp)
            ) {
                AnimatedMediaFileView(
                    file = file,
                    fallbackEmoji = "🎞️",
                    contentDescription = "GIF cá nhân",
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        items(items, key = { it.id }) { gif ->
            AnimatedGifGridCard(
                gif = gif,
                isSending = sendingMediaId == "gif:${gif.id}",
                allowNetwork = allowNetwork,
                onClick = {
                    if (sendingMediaId != null) return@AnimatedGifGridCard
                    if (onSendMedia == null) {
                        onFallbackEmoji("${gif.emoji} ${gif.label}")
                        return@AnimatedGifGridCard
                    }
                    onSetSendingMediaId("gif:${gif.id}")
                    scope.launch {
                        try {
                            val fetched = ExpressionMediaCache.getOrFetchAnimatedGif(context, gif, allowNetwork = allowNetwork)
                            val toSend = fetched ?: withContext(Dispatchers.IO) {
                                RichMediaGenerator.renderAnimatedReactionGif(
                                    context,
                                    EmojiCatalog.gifTemplates.first()
                                )
                            }
                            onSendMedia(toSend, "image/gif", gif.label)
                        } finally {
                            onSetSendingMediaId(null)
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun AnimatedGifGridCard(
    gif: AnimatedNotoGif,
    isSending: Boolean,
    allowNetwork: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    val cachedFile by produceState<File?>(initialValue = null, key1 = gif.id, key2 = allowNetwork) {
        value = ExpressionMediaCache.getOrFetchAnimatedGif(context, gif, allowNetwork = allowNetwork)
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = tokens.key.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, tokens.hairline),
        modifier = Modifier.height(106.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedMediaFileView(
                file = cachedFile,
                fallbackEmoji = gif.emoji,
                contentDescription = gif.label,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 20.dp, top = 6.dp)
            )
            Text(
                text = gif.label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurface,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(colors.surface.copy(alpha = 0.62f))
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            )
            if (isSending) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.30f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                }
            }
        }
    }
}

/**
 * Tab Sticker 4 cột nền trong suốt (loại bỏ hoàn toàn ô chữ nhật tô màu thô cứng).
 */
@Composable
internal fun ExpressionStickerTab(
    query: String,
    customStickers: List<String>,
    lastCommittedWord: String,
    gridState: LazyGridState,
    sendingMediaId: String?,
    allowNetwork: Boolean = true,
    onSetSendingMediaId: (String?) -> Unit,
    onSendMedia: ((File, String, String) -> Unit)?,
    onFallbackEmoji: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    var subTab by remember { mutableStateOf(StickerSubTab.KITCHEN) }

    val kitchenPairs = remember(lastCommittedWord) {
        ExpressionMediaCache.moodPairsForWord(lastCommittedWord)
    }
    val animatedStickers = remember(query) { ExpressionMediaCache.searchAnimatedGifs(query) }
    val memeTemplates = remember(query) { EmojiCatalog.searchStickers(query) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("expr_sticker_tab"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StickerSubTab.entries.forEach { tab ->
                val selected = subTab == tab
                Surface(
                    onClick = { subTab = tab },
                    shape = RoundedCornerShape(18.dp),
                    color = if (selected) colors.primaryContainer else tokens.key.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) colors.onPrimaryContainer else colors.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            state = gridState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            when (subTab) {
                StickerSubTab.KITCHEN -> {
                    items(kitchenPairs, key = { "sk:${it.pairKey}" }) { pair ->
                        val sendId = "sk:${pair.pairKey}"
                        val cachedPng by produceState<File?>(initialValue = null, key1 = pair.pairKey, key2 = allowNetwork) {
                            value = ExpressionMediaCache.getOrFetchKitchenPng(
                                context = context,
                                left = pair.left,
                                right = pair.right,
                                preferredDate = pair.date,
                                allowNetwork = allowNetwork
                            )
                        }
                        val bmp by produceState<android.graphics.Bitmap?>(initialValue = null, key1 = cachedPng?.absolutePath) {
                            val f = cachedPng ?: return@produceState
                            value = withContext(Dispatchers.IO) {
                                ClipboardImageStore.decodeThumbnail(f.absolutePath, maxDimension = 192)
                            }
                        }
                        TransparentStickerCell(
                            isSending = sendingMediaId == sendId,
                            onClick = {
                                if (sendingMediaId != null) return@TransparentStickerCell
                                if (onSendMedia == null) {
                                    onFallbackEmoji("${pair.left}${pair.right}")
                                    return@TransparentStickerCell
                                }
                                onSetSendingMediaId(sendId)
                                scope.launch {
                                    try {
                                        val file = cachedPng ?: ExpressionMediaCache.getOrFetchKitchenPng(
                                            context = context,
                                            left = pair.left,
                                            right = pair.right,
                                            preferredDate = pair.date,
                                            allowNetwork = allowNetwork
                                        )
                                        onSendMedia(file, "image/png", "${pair.left}+${pair.right}")
                                    } finally {
                                        onSetSendingMediaId(null)
                                    }
                                }
                            }
                        ) {
                            val image = bmp
                            if (image != null && !image.isRecycled) {
                                Image(
                                    bitmap = image.asImageBitmap(),
                                    contentDescription = "Sticker ghép ${pair.left} ${pair.right}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().padding(4.dp)
                                )
                            } else {
                                Text(text = "${pair.left}${pair.right}", fontSize = 24.sp)
                            }
                        }
                    }
                }

                StickerSubTab.ANIMATED -> {
                    items(animatedStickers, key = { "as:${it.id}" }) { item ->
                        val sendId = "as:${item.id}"
                        val cachedGif by produceState<File?>(initialValue = null, key1 = item.id, key2 = allowNetwork) {
                            value = ExpressionMediaCache.getOrFetchAnimatedGif(context, item, allowNetwork = allowNetwork)
                        }
                        TransparentStickerCell(
                            isSending = sendingMediaId == sendId,
                            onClick = {
                                if (sendingMediaId != null) return@TransparentStickerCell
                                if (onSendMedia == null) {
                                    onFallbackEmoji(item.emoji)
                                    return@TransparentStickerCell
                                }
                                onSetSendingMediaId(sendId)
                                scope.launch {
                                    try {
                                        val file = cachedGif ?: ExpressionMediaCache.getOrFetchAnimatedGif(context, item, allowNetwork = allowNetwork)
                                        if (file != null) {
                                            onSendMedia(file, "image/gif", item.label)
                                        } else {
                                            onFallbackEmoji(item.emoji)
                                        }
                                    } finally {
                                        onSetSendingMediaId(null)
                                    }
                                }
                            }
                        ) {
                            AnimatedMediaFileView(
                                file = cachedGif,
                                fallbackEmoji = item.emoji,
                                contentDescription = item.label,
                                modifier = Modifier.fillMaxSize().padding(4.dp)
                            )
                        }
                    }
                }

                StickerSubTab.MEME -> {
                    items(memeTemplates, key = { "mm:${it.id}" }) { tpl ->
                        val sendId = "mm:${tpl.id}"
                        val memeFile by produceState<File?>(initialValue = null, key1 = tpl.id) {
                            value = withContext(Dispatchers.IO) {
                                ExpressionMediaCache.renderTransparentMemeStickerPng(context, tpl.emoji, tpl.caption)
                            }
                        }
                        val bmp by produceState<android.graphics.Bitmap?>(initialValue = null, key1 = memeFile?.absolutePath) {
                            val f = memeFile ?: return@produceState
                            value = withContext(Dispatchers.IO) {
                                ClipboardImageStore.decodeThumbnail(f.absolutePath, maxDimension = 192)
                            }
                        }
                        TransparentStickerCell(
                            isSending = sendingMediaId == sendId,
                            onClick = {
                                if (sendingMediaId != null) return@TransparentStickerCell
                                if (onSendMedia == null) {
                                    onFallbackEmoji("${tpl.emoji} ${tpl.caption}")
                                    return@TransparentStickerCell
                                }
                                onSetSendingMediaId(sendId)
                                scope.launch {
                                    try {
                                        val png = memeFile ?: withContext(Dispatchers.IO) {
                                            ExpressionMediaCache.renderTransparentMemeStickerPng(context, tpl.emoji, tpl.caption)
                                        }
                                        onSendMedia(png, "image/png", tpl.caption)
                                    } finally {
                                        onSetSendingMediaId(null)
                                    }
                                }
                            }
                        ) {
                            val image = bmp
                            if (image != null && !image.isRecycled) {
                                Image(
                                    bitmap = image.asImageBitmap(),
                                    contentDescription = tpl.caption,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().padding(2.dp)
                                )
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(text = tpl.emoji, fontSize = 26.sp)
                                    Text(
                                        text = tpl.caption,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 9.sp,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                StickerSubTab.MY_PHOTOS -> {
                    if (customStickers.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .height(74.dp)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Chưa có ảnh",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(customStickers, key = { "cs:$it" }) { path ->
                            val bmp by produceState<android.graphics.Bitmap?>(initialValue = null, key1 = path) {
                                value = withContext(Dispatchers.IO) {
                                    ClipboardImageStore.decodeThumbnail(path, 220)
                                }
                            }
                            TransparentStickerCell(
                                isSending = false,
                                onClick = {
                                    onSendMedia?.invoke(File(path), "image/png", "Sticker ảnh")
                                }
                            ) {
                                val picture = bmp
                                if (picture != null && !picture.isRecycled) {
                                    Image(
                                        bitmap = picture.asImageBitmap(),
                                        contentDescription = "Sticker của bạn",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransparentStickerCell(
    isSending: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        modifier = Modifier.height(76.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            content()
            if (isSending) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
