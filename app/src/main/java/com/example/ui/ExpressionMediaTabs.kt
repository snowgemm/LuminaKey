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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ClipboardImageStore
import com.example.engine.AnimatedNotoGif
import com.example.engine.EmojiCatalog
import com.example.engine.ExpressionAssetStore
import com.example.engine.ExpressionMediaCache
import com.example.engine.GifReactionTemplate
import com.example.engine.KitchenMashupPair
import com.example.engine.RichMediaGenerator
import com.example.engine.StickerTemplate
import com.example.ui.theme.LocalLumina
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

internal enum class StickerSubTab(val id: String, val label: String) {
    KITCHEN("kitchen", "Ghép emoji"),
    ANIMATED("animated", "Động"),
    MEME("meme", "Meme chữ"),
    MY_PHOTOS("my_photos", "Ảnh tôi")
}

internal val GIF_CATEGORY_ITEMS: List<TopCategoryChipItem> = listOf(
    TopCategoryChipItem("all", "Tất cả"),
    TopCategoryChipItem("context", "Theo ngữ cảnh"),
    TopCategoryChipItem("laugh", "Vui nhộn"),
    TopCategoryChipItem("love", "Yêu thương"),
    TopCategoryChipItem("animal", "Mèo và thú"),
    TopCategoryChipItem("party", "Chúc mừng"),
    TopCategoryChipItem("greet", "Chào hỏi"),
    TopCategoryChipItem("mine", "Của bạn")
)

internal val STICKER_CATEGORY_ITEMS: List<TopCategoryChipItem> =
    StickerSubTab.entries.map { TopCategoryChipItem(it.id, it.label) }

@Immutable
internal data class StickerContinuousData(
    val kitchenPairs: List<KitchenMashupPair>,
    val animatedStickers: List<AnimatedNotoGif>,
    val customCaption: String,
    val showCustomCaptionCard: Boolean,
    val memeTemplates: List<StickerTemplate>,
    val customStickers: List<String>,
    val anchors: List<ExpressionSectionAnchor>
)

internal fun buildStickerContinuousData(
    query: String,
    lastCommittedWord: String,
    customStickers: List<String>,
    shuffleSeed: Int,
    canSendMedia: Boolean,
    mixerBaseEmoji: String? = null
): StickerContinuousData {
    val kitchenPairs = if (!mixerBaseEmoji.isNullOrEmpty()) {
        ExpressionAssetStore.verifiedPairsForBaseEmoji(mixerBaseEmoji, limit = 80, shuffleSeed = shuffleSeed)
            .ifEmpty { ExpressionMediaCache.moodPairsForWord(lastCommittedWord, shuffleSeed = shuffleSeed, limit = 80) }
            .distinctBy { it.pairKey }
    } else {
        ExpressionMediaCache.moodPairsForWord(lastCommittedWord, shuffleSeed = shuffleSeed, limit = 80)
            .distinctBy { it.pairKey }
    }
    val animatedStickers = ExpressionMediaCache.searchAnimatedGifs(query, shuffleSeed = shuffleSeed)
        .distinctBy { it.id }
        .take(160)
    val memeTemplates = EmojiCatalog.searchStickers(query).distinctBy { it.id }
    val uniqueCustomStickers = customStickers.distinct()
    val customCaption = query.trim().ifEmpty { lastCommittedWord.trim() }.take(20)
    val showCustomCaptionCard = customCaption.length >= 2 && canSendMedia
    val memeCount = memeTemplates.size + if (showCustomCaptionCard) 1 else 0
    val myPhotosCount = uniqueCustomStickers.size.coerceAtLeast(1) // 1 empty-state card when empty

    val sections = listOf(
        Triple(StickerSubTab.KITCHEN.id, StickerSubTab.KITCHEN.label, kitchenPairs.size + 1),
        Triple(StickerSubTab.ANIMATED.id, StickerSubTab.ANIMATED.label, animatedStickers.size),
        Triple(StickerSubTab.MEME.id, StickerSubTab.MEME.label, memeCount),
        Triple(StickerSubTab.MY_PHOTOS.id, StickerSubTab.MY_PHOTOS.label, myPhotosCount)
    )
    return StickerContinuousData(
        kitchenPairs = kitchenPairs,
        animatedStickers = animatedStickers,
        customCaption = customCaption,
        showCustomCaptionCard = showCustomCaptionCard,
        memeTemplates = memeTemplates,
        customStickers = uniqueCustomStickers,
        anchors = ExpressionSectionIndex.buildAnchors(prefixItemCount = 0, sections = sections)
    )
}

@Composable
internal fun ExpressionSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Medium,
        color = colors.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 2.dp)
    )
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

    val pairs = remember(kitchenBaseEmoji, lastCommittedWord, emojiKitchenFavorites, ExpressionAssetStore.revision) {
        val list = mutableListOf<Pair<KitchenMashupPair, Boolean>>()
        emojiKitchenFavorites.forEach { fav ->
            val parts = fav.split("|")
            if (parts.size == 2) {
                list.add(KitchenMashupPair(parts[0], parts[1]) to true)
            }
        }
        if (kitchenBaseEmoji != null) {
            val verifiedForBase = ExpressionAssetStore.verifiedPairsForBaseEmoji(kitchenBaseEmoji, limit = 28)
            if (verifiedForBase.isNotEmpty()) {
                verifiedForBase.forEach { p ->
                    val key = "${p.left}|${p.right}"
                    if (key !in emojiKitchenFavorites) list.add(p to false)
                }
            } else {
                EmojiCatalog.emojiKitchenPartners
                    .filter { it != kitchenBaseEmoji }
                    .take(24)
                    .forEach { partner ->
                        val key = "$kitchenBaseEmoji|$partner"
                        if (key !in emojiKitchenFavorites) {
                            list.add(KitchenMashupPair(kitchenBaseEmoji, partner) to false)
                        }
                    }
            }
        } else {
            ExpressionMediaCache.moodPairsForWord(lastCommittedWord, limit = 28)
                .take(28)
                .forEach { pair ->
                    val key = "${pair.left}|${pair.right}"
                    if (key !in emojiKitchenFavorites) {
                        list.add(pair to false)
                    }
                }
        }
        list.distinctBy { "${it.first.left}|${it.first.right}" }.take(28)
    }

    if (pairs.isEmpty()) return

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
 * Tab GIF phản ứng thích ứng với danh mục trên thanh trên cùng.
 */
@Composable
internal fun ExpressionGifTab(
    query: String,
    selectedCat: String,
    lastCommittedWord: String = "",
    customGifs: List<String>,
    catalogRev: Int = 0,
    shuffleSeed: Int = 0,
    columns: Int = 2,
    bottomPadding: Dp = EXPRESSION_BOTTOM_BAR_HEIGHT,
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

    val isMineOnly = selectedCat == "mine"
    val items = remember(query, selectedCat, lastCommittedWord, catalogRev, shuffleSeed) {
        if (isMineOnly) emptyList()
        else ExpressionMediaCache.searchAnimatedGifs(
            query = query,
            categoryFilter = selectedCat,
            shuffleSeed = shuffleSeed,
            contextWord = lastCommittedWord
        ).distinctBy { it.id }
    }
    val vnReactionGifs = remember(query, selectedCat, lastCommittedWord, isMineOnly) {
        if (isMineOnly) {
            emptyList()
        } else if (selectedCat == "context" && query.isBlank() && lastCommittedWord.isNotBlank()) {
            val matched = EmojiCatalog.searchGifs(lastCommittedWord)
            (matched + EmojiCatalog.gifTemplates).distinctBy { it.id }
        } else {
            EmojiCatalog.searchGifs(query).distinctBy { it.id }
        }
    }
    val uniqueCustomGifs = remember(customGifs) { customGifs.distinct() }
    val customPromptText = remember(query, lastCommittedWord) {
        query.trim().ifEmpty { lastCommittedWord.trim() }.take(22)
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        state = gridState,
        contentPadding = PaddingValues(start = 2.dp, end = 2.dp, top = 2.dp, bottom = bottomPadding + 6.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("expr_gif_grid"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!isMineOnly && customPromptText.length >= 2 && onSendMedia != null) {
            item(key = "custom_txt_gif:$customPromptText:$shuffleSeed") {
                val sendId = "cgif:$customPromptText"
                Surface(
                    onClick = {
                        if (sendingMediaId != null) return@Surface
                        onSetSendingMediaId(sendId)
                        scope.launch {
                            try {
                                val file = withContext(Dispatchers.IO) {
                                    RichMediaGenerator.renderCustomTextGif(context, customPromptText, shuffleSeed)
                                }
                                onSendMedia(file, "image/gif", customPromptText)
                            } finally {
                                onSetSendingMediaId(null)
                            }
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = colors.primaryContainer.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.height(106.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Tạo GIF chữ",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Text(
                            text = customPromptText,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimaryContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        if (isMineOnly && uniqueCustomGifs.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "gif_mine_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Chưa có GIF cá nhân",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }

        items(uniqueCustomGifs, key = { "cg:$it" }) { path ->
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

        items(vnReactionGifs, key = { "vnr:${it.id}" }) { tpl: GifReactionTemplate ->
            val sendId = "vnr:${tpl.id}"
            Surface(
                onClick = {
                    if (sendingMediaId != null) return@Surface
                    if (onSendMedia == null) {
                        onFallbackEmoji("${tpl.emoji} ${tpl.caption}")
                        return@Surface
                    }
                    onSetSendingMediaId(sendId)
                    scope.launch {
                        try {
                            val file = withContext(Dispatchers.IO) {
                                RichMediaGenerator.renderAnimatedReactionGif(context, tpl)
                            }
                            onSendMedia(file, "image/gif", tpl.caption)
                        } finally {
                            onSetSendingMediaId(null)
                        }
                    }
                },
                shape = RoundedCornerShape(18.dp),
                color = tokens.key.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, tokens.hairline),
                modifier = Modifier.height(106.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = tpl.emoji, fontSize = 32.sp)
                        Text(
                            text = tpl.caption,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (sendingMediaId == sendId) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    }
                }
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
 * Tab Sticker cuộn dọc liên tục xuyên suốt 4 bộ sưu tập: Ghép emoji -> Động -> Meme chữ -> Ảnh tôi.
 */
@Composable
internal fun ExpressionStickerTab(
    data: StickerContinuousData,
    columns: Int = 4,
    bottomPadding: Dp = EXPRESSION_BOTTOM_BAR_HEIGHT,
    gridState: LazyGridState,
    sendingMediaId: String?,
    allowNetwork: Boolean = true,
    mixerBaseEmoji: String? = null,
    onSelectMixerBase: (String) -> Unit = {},
    onSetSendingMediaId: (String?) -> Unit,
    onSendMedia: ((File, String, String) -> Unit)?,
    onFallbackEmoji: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val mixerBases = remember(ExpressionAssetStore.revision) { ExpressionAssetStore.kitchenBaseEmojis(limit = 32) }

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        state = gridState,
        contentPadding = PaddingValues(start = 2.dp, end = 2.dp, top = 2.dp, bottom = bottomPadding + 6.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("expr_sticker_tab"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (data.kitchenPairs.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "hdr_sticker_kitchen") {
                ExpressionSectionHeader(StickerSubTab.KITCHEN.label)
            }
            item(span = { GridItemSpan(maxLineSpan) }, key = "kitchen_mixer_bases") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 2.dp, vertical = 2.dp)
                        .testTag("kitchen_mixer_strip"),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    mixerBases.forEach { base ->
                        val selected = mixerBaseEmoji == base
                        Surface(
                            onClick = { onSelectMixerBase(base) },
                            shape = CircleShape,
                            color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh.copy(alpha = 0.72f),
                            border = if (selected) BorderStroke(1.dp, colors.primary) else null
                        ) {
                            Box(
                                modifier = Modifier.size(38.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = base, fontSize = 18.sp)
                            }
                        }
                    }
                }
            }
            items(data.kitchenPairs, key = { "sk:${it.pairKey}" }) { pair ->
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

        if (data.animatedStickers.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "hdr_sticker_animated") {
                ExpressionSectionHeader(StickerSubTab.ANIMATED.label)
            }
            items(data.animatedStickers, key = { "as:${it.id}" }) { item ->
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

        if (data.showCustomCaptionCard || data.memeTemplates.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "hdr_sticker_meme") {
                ExpressionSectionHeader(StickerSubTab.MEME.label)
            }
            if (data.showCustomCaptionCard && onSendMedia != null) {
                item(key = "mm_custom:${data.customCaption}") {
                    val sendId = "mm_custom:${data.customCaption}"
                    TransparentStickerCell(
                        isSending = sendingMediaId == sendId,
                        onClick = {
                            if (sendingMediaId != null) return@TransparentStickerCell
                            onSetSendingMediaId(sendId)
                            scope.launch {
                                try {
                                    val png = withContext(Dispatchers.IO) {
                                        ExpressionMediaCache.renderTransparentMemeStickerPng(
                                            context,
                                            "✨",
                                            data.customCaption
                                        )
                                    }
                                    onSendMedia(png, "image/png", data.customCaption)
                                } finally {
                                    onSetSendingMediaId(null)
                                }
                            }
                        }
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "✨", fontSize = 24.sp)
                            Text(
                                text = data.customCaption,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
            items(data.memeTemplates, key = { "mm:${it.id}" }) { tpl ->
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

        item(span = { GridItemSpan(maxLineSpan) }, key = "hdr_sticker_my_photos") {
            ExpressionSectionHeader(StickerSubTab.MY_PHOTOS.label)
        }
        if (data.customStickers.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "cs_empty") {
                Box(
                    modifier = Modifier
                        .height(64.dp)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Chưa có ảnh sticker",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        } else {
            items(data.customStickers, key = { "cs:$it" }) { path ->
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
