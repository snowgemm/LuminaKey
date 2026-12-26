package com.example.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GifBox
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ClipboardImageStore
import com.example.engine.EmojiCatalog
import com.example.engine.RichMediaGenerator
import com.example.ui.theme.LocalLumina
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val DEFAULT_RECENT_EMOJIS = listOf(
    "😂", "❤️", "👍", "🙏", "😍", "🔥", "🎉", "😭",
    "🥰", "👌", "😊", "👏", "💯", "✨", "🥺", "😎"
)

private enum class ExpressionTab(val label: String) {
    EMOJI("Emoji"),
    GIF("GIF"),
    STICKERS("Sticker"),
    KAOMOJI("Kaomoji"),
    SYMBOLS("Ký hiệu")
}

/**
 * Full 5-Tab Expression Drawer:
 * - Emoji (1,000+ across 9 categories + Recent + 6 Skin Tones on long-press + Emoji Kitchen mashups)
 * - GIF (Built-in animated GIF89a reactions + user custom GIFs)
 * - Hình dán (Vietnamese reaction PNG stickers + user custom photo stickers)
 * - Kaomoji & Ký hiệu
 * - bottom category bar with `ABC` on bottom-left and `Backspace` on bottom-right.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ExpressionDrawer(
    recentEmojis: List<String>,
    customStickers: List<String>,
    customGifs: List<String>,
    litePerformanceMode: Boolean,
    globalEmojiSkinTone: String = "",
    emojiSizeScale: Float = 1.0f,
    emojiKitchenFavorites: List<String> = emptyList(),
    onToggleKitchenFavorite: (String) -> Unit = {},
    onSetGlobalSkinTone: (String) -> Unit = {},
    onEmojiSelected: (String) -> Unit,
    onSendMedia: ((file: File, mimeType: String, label: String) -> Unit)?,
    onBackspace: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current

    var activeTab by remember { mutableStateOf(ExpressionTab.EMOJI) }
    var selectedCategoryId by remember { mutableStateOf("recent") }
    var selectedKaomojiCat by remember { mutableStateOf(EmojiCatalog.kaomojiCategories.first().id) }
    var selectedSymbolCat by remember { mutableStateOf(EmojiCatalog.specialSymbolCategories.first().id) }
    var activeFilterQuery by remember { mutableStateOf("") }
    var showQuickSearchChips by remember { mutableStateOf(false) }
    var skinToneTargetEmoji by remember { mutableStateOf<String?>(null) }
    var kitchenBaseEmoji by remember { mutableStateOf<String?>(null) }
    var sendingMediaId by remember { mutableStateOf<String?>(null) }

    val emojiGridState = rememberLazyGridState()
    val gifGridState = rememberLazyGridState()
    val stickerGridState = rememberLazyGridState()
    val kaomojiGridState = rememberLazyGridState()
    val symbolGridState = rememberLazyGridState()
    val touchResetEpoch = LocalTouchResetEpoch.current
    val supportsQuickSearch = activeTab == ExpressionTab.EMOJI ||
        activeTab == ExpressionTab.GIF ||
        activeTab == ExpressionTab.STICKERS

    LaunchedEffect(selectedCategoryId, activeFilterQuery) {
        emojiGridState.scrollToItem(0)
    }
    LaunchedEffect(selectedKaomojiCat) {
        kaomojiGridState.scrollToItem(0)
    }
    LaunchedEffect(selectedSymbolCat) {
        symbolGridState.scrollToItem(0)
    }

    val displayedEmojis = remember(selectedCategoryId, activeFilterQuery, recentEmojis) {
        when {
            activeFilterQuery.isNotBlank() -> EmojiCatalog.search(activeFilterQuery)
            // Nối tiếp nhóm đầu để bảng không trống khi mới có vài emoji gần đây.
            selectedCategoryId == "recent" ->
                (recentEmojis.ifEmpty { DEFAULT_RECENT_EMOJIS } + EmojiCatalog.categories.first().items.map { it.symbol }).distinct()
            else -> EmojiCatalog.categories.firstOrNull { it.id == selectedCategoryId }
                ?.items?.map { it.symbol }
                .orEmpty()
        }
    }

    val filteredGifs = remember(activeFilterQuery) { EmojiCatalog.searchGifs(activeFilterQuery) }
    val filteredStickers = remember(activeFilterQuery) { EmojiCatalog.searchStickers(activeFilterQuery) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(horizontal = 4.dp)
            .testTag("gboard_expression_drawer"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // 1. Top 5-Tab Bar + Quick Search Toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpressionTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Surface(
                        onClick = {
                            activeTab = tab
                            skinToneTargetEmoji = null
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = if (selected) colors.primaryContainer else Color.Transparent,
                        modifier = Modifier.testTag("expr_tab_${tab.name.lowercase()}")
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            if (supportsQuickSearch) {
                IconButton(
                    onClick = {
                        showQuickSearchChips = !showQuickSearchChips
                        if (!showQuickSearchChips) activeFilterQuery = ""
                    },
                    modifier = Modifier.testTag("expr_search_toggle")
                ) {
                    Icon(
                        imageVector = if (showQuickSearchChips) Icons.Outlined.Close else Icons.Outlined.Search,
                        contentDescription = "Lọc nhanh biểu cảm",
                        tint = if (activeFilterQuery.isNotBlank()) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        // Quick Search Filter Chips (zero-focus IME safe search!)
        if (showQuickSearchChips && supportsQuickSearch) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("expr_quick_search_chips"),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (activeFilterQuery.isNotBlank()) {
                    Surface(
                        onClick = { activeFilterQuery = "" },
                        shape = RoundedCornerShape(20.dp),
                        color = colors.errorContainer
                    ) {
                        Text(
                            text = "Bỏ lọc",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                EmojiCatalog.quickSearchChips.forEach { (label, query) ->
                    val isSelected = activeFilterQuery == query
                    Surface(
                        onClick = { activeFilterQuery = if (isSelected) "" else query },
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) colors.primaryContainer else tokens.key,
                        border = BorderStroke(1.dp, tokens.hairline)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Skin-Tone Popup Bar (when user long-presses an eligible emoji)
        skinToneTargetEmoji?.let { base ->
            val variants = remember(base) { EmojiCatalog.skinToneVariants(base) }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surfaceContainerHigh,
                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    variants.forEachIndexed { idx, variant ->
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable {
                                    // Save chosen skin tone modifier globally (idx 0 = default yellow -> "")
                                    val modifierStr = if (idx == 0) "" else variant.removePrefix(base)
                                    onSetGlobalSkinTone(modifierStr)
                                    onEmojiSelected(variant)
                                    skinToneTargetEmoji = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = variant, fontSize = 23.sp)
                        }
                    }
                    IconButton(onClick = { skinToneTargetEmoji = null }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Đóng chọn màu da",
                            tint = colors.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Emoji Kitchen Mashup Strip (Favorites + Live Mashups)
        if (activeTab == ExpressionTab.EMOJI && onSendMedia != null &&
            (kitchenBaseEmoji != null || emojiKitchenFavorites.isNotEmpty())
        ) {
            val base = kitchenBaseEmoji
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(start = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (base != null) "Ghép emoji" else "★ Ghép emoji",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Pinned Favorite Emoji Kitchen combos first
                emojiKitchenFavorites.forEach { favKey ->
                    val parts = favKey.split("|")
                    if (parts.size == 2) {
                        val fBase = parts[0]
                        val fPartner = parts[1]
                        val sendId = "kfav:$favKey"
                        val isSending = sendingMediaId == sendId
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.secondaryContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .combinedClickable(
                                    onClick = {
                                        if (sendingMediaId != null) return@combinedClickable
                                        sendingMediaId = sendId
                                        scope.launch {
                                            try {
                                                val file = withContext(Dispatchers.IO) {
                                                    RichMediaGenerator.renderEmojiKitchenPng(context, fBase, fPartner)
                                                }
                                                onSendMedia(file, "image/png", "$fBase+$fPartner")
                                            } finally {
                                                sendingMediaId = null
                                            }
                                        }
                                    },
                                    onLongClick = { onToggleKitchenFavorite(favKey) }
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (isSending) {
                                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Star,
                                        contentDescription = "Yêu thích (nhấn giữ để bỏ)",
                                        tint = colors.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(text = fBase, fontSize = 17.sp)
                                    Text(text = fPartner, fontSize = 15.sp)
                                }
                            }
                        }
                    }
                }

                if (base != null) {
                    EmojiCatalog.emojiKitchenPartners.forEach { partner ->
                        if (partner != base) {
                            val pairKey = "$base|$partner"
                            val isFav = pairKey in emojiKitchenFavorites
                            val kitchenKey = "k:$base:$partner"
                            val isSending = sendingMediaId == kitchenKey
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = colors.primaryContainer.copy(alpha = 0.52f),
                                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .combinedClickable(
                                        onClick = {
                                            if (sendingMediaId != null) return@combinedClickable
                                            sendingMediaId = kitchenKey
                                            scope.launch {
                                                try {
                                                    val file = withContext(Dispatchers.IO) {
                                                        RichMediaGenerator.renderEmojiKitchenPng(context, base, partner)
                                                    }
                                                    onSendMedia(file, "image/png", "$base+$partner")
                                                } finally {
                                                    sendingMediaId = null
                                                }
                                            }
                                        },
                                        onLongClick = { onToggleKitchenFavorite(pairKey) }
                                    )
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSending) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = colors.primary
                                        )
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(text = base, fontSize = 18.sp)
                                            Text(
                                                text = "+",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.primary
                                            )
                                            Text(text = partner, fontSize = 16.sp)
                                            Icon(
                                                imageVector = if (isFav) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                                                contentDescription = "Lưu yêu thích",
                                                tint = if (isFav) colors.primary else colors.onSurfaceVariant,
                                                modifier = Modifier
                                                    .size(13.dp)
                                                    .clickable { onToggleKitchenFavorite(pairKey) }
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

        // 2. Main Expression Content Area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when (activeTab) {
                ExpressionTab.EMOJI -> {
                    if (displayedEmojis.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "Không tìm thấy emoji phù hợp",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(8),
                            state = emojiGridState,
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(displayedEmojis) { symbol ->
                                val rendered = remember(symbol, globalEmojiSkinTone) {
                                    if (globalEmojiSkinTone.isNotEmpty() && EmojiCatalog.supportsSkinTone(symbol)) {
                                        symbol + globalEmojiSkinTone
                                    } else {
                                        symbol
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .combinedClickable(
                                            onClick = {
                                                skinToneTargetEmoji = null
                                                kitchenBaseEmoji = symbol
                                                onEmojiSelected(rendered)
                                            },
                                            onLongClick = {
                                                if (EmojiCatalog.supportsSkinTone(symbol)) {
                                                    skinToneTargetEmoji = symbol
                                                } else {
                                                    kitchenBaseEmoji = symbol
                                                    onEmojiSelected(rendered)
                                                }
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val scaledSp = (23f * emojiSizeScale.coerceIn(0.85f, 1.35f)).sp
                                    Text(text = rendered, fontSize = scaledSp)
                                }
                            }
                        }
                    }
                }

                ExpressionTab.GIF -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        state = gifGridState,
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // User imported custom GIFs first
                        items(customGifs) { gifPath ->
                            val bmp by produceState<android.graphics.Bitmap?>(initialValue = null, key1 = gifPath) {
                                value = withContext(Dispatchers.IO) {
                                    ClipboardImageStore.decodeThumbnail(gifPath, 220)
                                }
                            }
                            Surface(
                                onClick = {
                                    onSendMedia?.invoke(File(gifPath), "image/gif", "GIF của bạn")
                                },
                                shape = RoundedCornerShape(20.dp),
                                color = tokens.key,
                                border = BorderStroke(1.dp, tokens.hairline),
                                modifier = Modifier.height(78.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    val picture = bmp
                                    if (picture != null && !picture.isRecycled) {
                                        Image(
                                            bitmap = picture.asImageBitmap(),
                                            contentDescription = "GIF của bạn",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color.Black.copy(alpha = 0.65f),
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(4.dp)
                                    ) {
                                        Text(
                                            text = "GIF",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Built-in animated GIF89a reaction cards
                        items(filteredGifs, key = { it.id }) { tpl ->
                            val isSending = sendingMediaId == "gif:${tpl.id}"
                            GifReactionCard(
                                emoji = tpl.emoji,
                                accentEmoji = tpl.accentEmoji,
                                caption = tpl.caption,
                                bgColor = Color(tpl.bgColorHex),
                                accentColor = Color(tpl.accentColorHex),
                                animate = !litePerformanceMode,
                                isSending = isSending,
                                onClick = {
                                    if (sendingMediaId != null) return@GifReactionCard
                                    if (onSendMedia != null) {
                                        sendingMediaId = "gif:${tpl.id}"
                                        scope.launch {
                                            try {
                                                val gifFile = withContext(Dispatchers.IO) {
                                                    RichMediaGenerator.renderAnimatedReactionGif(context, tpl)
                                                }
                                                onSendMedia(gifFile, "image/gif", tpl.caption)
                                            } finally {
                                                sendingMediaId = null
                                            }
                                        }
                                    } else {
                                        onEmojiSelected("${tpl.emoji} ${tpl.caption}")
                                    }
                                }
                            )
                        }
                    }
                }

                ExpressionTab.STICKERS -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        state = stickerGridState,
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // User custom photo stickers
                        items(customStickers) { path ->
                            val bmp by produceState<android.graphics.Bitmap?>(initialValue = null, key1 = path) {
                                value = withContext(Dispatchers.IO) {
                                    ClipboardImageStore.decodeThumbnail(path, 220)
                                }
                            }
                            Surface(
                                onClick = {
                                    onSendMedia?.invoke(File(path), "image/png", "Sticker ảnh")
                                },
                                shape = RoundedCornerShape(20.dp),
                                color = tokens.key,
                                border = BorderStroke(1.dp, tokens.hairline),
                                modifier = Modifier.height(74.dp)
                            ) {
                                val picture = bmp
                                    if (picture != null && !picture.isRecycled) {
                                    Image(
                                        bitmap = picture.asImageBitmap(),
                                        contentDescription = "Sticker của bạn",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }

                        // Built-in Vietnamese reaction stickers
                        items(filteredStickers, key = { it.id }) { tpl ->
                            val isSending = sendingMediaId == "stk:${tpl.id}"
                            Surface(
                                onClick = {
                                    if (sendingMediaId != null) return@Surface
                                    if (onSendMedia != null) {
                                        sendingMediaId = "stk:${tpl.id}"
                                        scope.launch {
                                            try {
                                                val pngFile = withContext(Dispatchers.IO) {
                                                    RichMediaGenerator.renderStickerPng(context, tpl)
                                                }
                                                onSendMedia(pngFile, "image/png", tpl.caption)
                                            } finally {
                                                sendingMediaId = null
                                            }
                                        }
                                    } else {
                                        onEmojiSelected("${tpl.emoji} ${tpl.caption}")
                                    }
                                },
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.height(74.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(tpl.startColorHex))
                                        .padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(text = tpl.emoji, fontSize = 28.sp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tpl.caption,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(tpl.textColorHex),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = tpl.pack,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.78f),
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                                if (isSending) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.35f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = Color.White
                                        )
                                    }
                                }
                                }
                            }
                        }
                    }
                }

                ExpressionTab.KAOMOJI -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            EmojiCatalog.kaomojiCategories.forEach { cat ->
                                Surface(
                                    onClick = { selectedKaomojiCat = cat.id },
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (selectedKaomojiCat == cat.id) colors.primaryContainer else tokens.key
                                ) {
                                    Text(
                                        text = cat.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selectedKaomojiCat == cat.id) colors.onPrimaryContainer else colors.onSurface,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                        val items = remember(selectedKaomojiCat) {
                            EmojiCatalog.kaomojiCategories.firstOrNull { it.id == selectedKaomojiCat }?.items.orEmpty()
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            state = kaomojiGridState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            items(items) { kao ->
                                Surface(
                                    onClick = { onEmojiSelected(kao) },
                                    shape = RoundedCornerShape(20.dp),
                                    color = tokens.key,
                                    border = BorderStroke(1.dp, tokens.hairline)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .height(42.dp)
                                            .padding(horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = kao,
                                            style = MaterialTheme.typography.labelMedium,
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

                ExpressionTab.SYMBOLS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            EmojiCatalog.specialSymbolCategories.forEach { cat ->
                                Surface(
                                    onClick = { selectedSymbolCat = cat.id },
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (selectedSymbolCat == cat.id) colors.primaryContainer else tokens.key
                                ) {
                                    Text(
                                        text = cat.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selectedSymbolCat == cat.id) colors.onPrimaryContainer else colors.onSurface,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                        val items = remember(selectedSymbolCat) {
                            EmojiCatalog.specialSymbolCategories.firstOrNull { it.id == selectedSymbolCat }?.items.orEmpty()
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(6),
                            state = symbolGridState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            items(items) { sym ->
                                Surface(
                                    onClick = { onEmojiSelected(sym) },
                                    shape = RoundedCornerShape(20.dp),
                                    color = tokens.key,
                                    border = BorderStroke(1.dp, tokens.hairline)
                                ) {
                                    Box(
                                        modifier = Modifier.height(42.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(text = sym, fontSize = 20.sp, color = colors.onSurface)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Bottom Navigation Bar: [ABC]  [Category Icons...]  [⌫]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                onClick = onClose,
                shape = RoundedCornerShape(20.dp),
                color = tokens.fnKey,
                modifier = Modifier
                    .height(40.dp)
                    .testTag("expr_abc_return")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "ABC",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.ink
                    )
                }
            }

            if (activeTab == ExpressionTab.EMOJI) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EmojiBottomCatIcon(
                        icon = "🕒",
                        selected = selectedCategoryId == "recent" && activeFilterQuery.isBlank(),
                        onClick = {
                            activeFilterQuery = ""
                            selectedCategoryId = "recent"
                        }
                    )
                    EmojiCatalog.categories.forEach { cat ->
                        EmojiBottomCatIcon(
                            icon = cat.icon,
                            selected = selectedCategoryId == cat.id && activeFilterQuery.isBlank(),
                            onClick = {
                                activeFilterQuery = ""
                                selectedCategoryId = cat.id
                            }
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
                if (activeTab == ExpressionTab.GIF) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.GifBox,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Chạm để gửi GIF",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                } else if (activeTab == ExpressionTab.STICKERS) {
                    Text(
                        text = "Chạm để gửi sticker",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
            }

            val currentBackspace by rememberUpdatedState(onBackspace)
            var isExprBackspacePressed by remember { mutableStateOf(false) }
            LaunchedEffect(touchResetEpoch) {
                isExprBackspacePressed = false
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isExprBackspacePressed) colors.primary.copy(alpha = 0.22f) else Color.Transparent)
                    .testTag("expr_backspace_button")
                    .pointerInput(touchResetEpoch) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            isExprBackspacePressed = true
                            currentBackspace()
                            val repeatJob = scope.launch {
                                delay(310L)
                                var ticks = 0
                                while (isActive && isExprBackspacePressed) {
                                    currentBackspace()
                                    ticks++
                                    delay(if (ticks > 8) 34L else 68L)
                                }
                            }
                            try {
                                waitForUpOrCancellation()
                            } finally {
                                repeatJob.cancel()
                                isExprBackspacePressed = false
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                    contentDescription = "Xóa",
                    tint = colors.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun EmojiBottomCatIcon(
    icon: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (selected) colors.primaryContainer else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text = icon, fontSize = 18.sp)
    }
}

@Composable
private fun GifReactionCard(
    emoji: String,
    accentEmoji: String,
    caption: String,
    bgColor: Color,
    accentColor: Color,
    animate: Boolean,
    isSending: Boolean = false,
    onClick: () -> Unit
) {
    val scale = if (animate) {
        val transition = rememberInfiniteTransition(label = "gif_pulse")
        val anim by transition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.09f,
            animationSpec = infiniteRepeatable(
                animation = tween(720),
                repeatMode = RepeatMode.Reverse
            ),
            label = "gif_scale"
        )
        anim
    } else {
        1f
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
        modifier = Modifier.height(78.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = emoji,
                    fontSize = 30.sp,
                    modifier = Modifier.scale(scale)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$accentEmoji ảnh GIF",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor.copy(alpha = 0.8f),
                        fontSize = 10.sp
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = accentColor,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
            ) {
                Text(
                    text = "GIF",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
            if (isSending) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                }
            }
        }
    }
}
