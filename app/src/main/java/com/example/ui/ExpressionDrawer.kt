package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.EmojiCatalog
import com.example.engine.RichKaomojiCatalog
import com.example.engine.RichSymbolsCatalog
import com.example.engine.TextTransformTools
import com.example.ui.theme.LocalLumina
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

private val DEFAULT_RECENT_EMOJIS = listOf(
    "😂", "❤️", "👍", "🙏", "😍", "🔥", "🎉", "😭",
    "🥰", "👌", "😊", "👏", "💯", "✨", "🥺", "😎"
)

private val QUICK_UNICODE_PHRASES = listOf("Hello", "Chao ban", "Cam on", "Okela", "Love", "VIP")

private enum class ExpressionTab(val label: String) {
    EMOJI("Emoji"),
    GIFS("GIF"),
    STICKERS("Sticker"),
    KAOMOJI("Kaomoji"),
    SYMBOLS("Ký hiệu")
}

/**
 * Hệ Biểu cảm 5 tab (Emoji + Emoji Kitchen CDN thật | GIF động ImageDecoder | Sticker 4 cột trong suốt |
 * Kaomoji 14 nhóm không viền | Ký hiệu 8 nhóm + Chữ kiểu Unicode).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ExpressionDrawer(
    recentEmojis: List<String>,
    customStickers: List<String>,
    customGifs: List<String>,
    litePerformanceMode: Boolean,
    allowNetwork: Boolean = true,
    lastCommittedWord: String = "",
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
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current

    var activeTab by remember { mutableStateOf(ExpressionTab.EMOJI) }
    var selectedCategoryId by remember { mutableStateOf("recent") }
    var selectedKaomojiCat by remember { mutableStateOf(RichKaomojiCatalog.groups.first().id) }
    var selectedSymbolCat by remember { mutableStateOf(RichSymbolsCatalog.groups.first().id) }
    var activeUnicodeStyle by remember { mutableStateOf<TextTransformTools.UnicodeStyle?>(null) }
    var activeFilterQuery by remember { mutableStateOf("") }
    var showQuickSearchChips by remember { mutableStateOf(false) }
    var skinToneTargetEmoji by remember { mutableStateOf<String?>(null) }
    var kitchenBaseEmoji by remember { mutableStateOf<String?>(null) }
    var sendingMediaId by remember { mutableStateOf<String?>(null) }
    val recentKaomoji = remember { mutableStateListOf<String>() }

    val emojiGridState = rememberLazyGridState()
    val gifGridState = rememberLazyGridState()
    val stickerGridState = rememberLazyGridState()
    val kaomojiGridState = rememberLazyGridState()
    val symbolGridState = rememberLazyGridState()
    val touchResetEpoch = LocalTouchResetEpoch.current

    val supportsQuickSearch = activeTab == ExpressionTab.EMOJI ||
        activeTab == ExpressionTab.GIFS ||
        activeTab == ExpressionTab.STICKERS

    LaunchedEffect(selectedCategoryId, activeFilterQuery) { emojiGridState.scrollToItem(0) }
    LaunchedEffect(selectedKaomojiCat) { kaomojiGridState.scrollToItem(0) }
    LaunchedEffect(selectedSymbolCat) { symbolGridState.scrollToItem(0) }

    val displayedEmojis = remember(selectedCategoryId, activeFilterQuery, recentEmojis) {
        when {
            activeFilterQuery.isNotBlank() -> EmojiCatalog.search(activeFilterQuery)
            selectedCategoryId == "recent" ->
                (recentEmojis.ifEmpty { DEFAULT_RECENT_EMOJIS } + EmojiCatalog.categories.first().items.map { it.symbol }).distinct()
            else -> EmojiCatalog.categories.firstOrNull { it.id == selectedCategoryId }
                ?.items?.map { it.symbol }
                .orEmpty()
        }
    }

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
                .heightIn(min = 44.dp)
                .padding(horizontal = 6.dp),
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
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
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

        // Quick Search Filter Chips (zero-focus IME safe)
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

        // Skin-Tone Popup Bar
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

        // Live Emoji Kitchen Strip (always visible on Emoji tab when media sending supported!)
        if (activeTab == ExpressionTab.EMOJI && onSendMedia != null && !litePerformanceMode) {
            LiveEmojiKitchenStrip(
                kitchenBaseEmoji = kitchenBaseEmoji,
                lastCommittedWord = lastCommittedWord,
                emojiKitchenFavorites = emojiKitchenFavorites,
                sendingMediaId = sendingMediaId,
                allowNetwork = allowNetwork,
                onSetSendingMediaId = { sendingMediaId = it },
                onToggleKitchenFavorite = onToggleKitchenFavorite,
                onSendMedia = onSendMedia
            )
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

                ExpressionTab.GIFS -> {
                    ExpressionGifTab(
                        query = activeFilterQuery,
                        customGifs = customGifs,
                        gridState = gifGridState,
                        sendingMediaId = sendingMediaId,
                        allowNetwork = allowNetwork,
                        onSetSendingMediaId = { sendingMediaId = it },
                        onSendMedia = onSendMedia,
                        onFallbackEmoji = onEmojiSelected
                    )
                }

                ExpressionTab.STICKERS -> {
                    ExpressionStickerTab(
                        query = activeFilterQuery,
                        customStickers = customStickers,
                        lastCommittedWord = lastCommittedWord,
                        gridState = stickerGridState,
                        sendingMediaId = sendingMediaId,
                        allowNetwork = allowNetwork,
                        onSetSendingMediaId = { sendingMediaId = it },
                        onSendMedia = onSendMedia,
                        onFallbackEmoji = onEmojiSelected
                    )
                }

                ExpressionTab.KAOMOJI -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (recentKaomoji.isNotEmpty()) {
                                val sel = selectedKaomojiCat == "recent"
                                Surface(
                                    onClick = { selectedKaomojiCat = "recent" },
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (sel) colors.primaryContainer else tokens.key.copy(alpha = 0.55f)
                                ) {
                                    Text(
                                        text = "Gần đây",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sel) colors.onPrimaryContainer else colors.onSurface,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                            RichKaomojiCatalog.groups.forEach { cat ->
                                val sel = selectedKaomojiCat == cat.id
                                Surface(
                                    onClick = { selectedKaomojiCat = cat.id },
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (sel) colors.primaryContainer else tokens.key.copy(alpha = 0.55f)
                                ) {
                                    Text(
                                        text = cat.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sel) colors.onPrimaryContainer else colors.onSurface,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                        val items = remember(selectedKaomojiCat, recentKaomoji.size) {
                            if (selectedKaomojiCat == "recent") {
                                recentKaomoji.toList()
                            } else {
                                RichKaomojiCatalog.groups.firstOrNull { it.id == selectedKaomojiCat }?.items.orEmpty()
                            }
                        }
                        // Borderless 4-column transparent grid over wallpaper!
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            state = kaomojiGridState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("expr_kaomoji_grid"),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            items(items) { kao ->
                                Box(
                                    modifier = Modifier
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.Transparent)
                                        .clickable {
                                            recentKaomoji.remove(kao)
                                            recentKaomoji.add(0, kao)
                                            if (recentKaomoji.size > 24) recentKaomoji.removeAt(recentKaomoji.lastIndex)
                                            onEmojiSelected(kao)
                                        }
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

                ExpressionTab.SYMBOLS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        // Unicode Text Styler Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextTransformTools.UnicodeStyle.entries.forEach { style ->
                                val selected = activeUnicodeStyle == style
                                Surface(
                                    onClick = { activeUnicodeStyle = if (selected) null else style },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) colors.secondaryContainer else tokens.key.copy(alpha = 0.55f)
                                ) {
                                    Text(
                                        text = style.sample,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) colors.onSecondaryContainer else colors.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        if (activeUnicodeStyle != null) {
                            val chosenStyle = activeUnicodeStyle!!
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                QUICK_UNICODE_PHRASES.forEach { phrase ->
                                    val styled = remember(phrase, chosenStyle) {
                                        TextTransformTools.styleUnicode(phrase, chosenStyle)
                                    }
                                    Surface(
                                        onClick = { onEmojiSelected(styled) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = colors.primaryContainer.copy(alpha = 0.72f)
                                    ) {
                                        Text(
                                            text = styled,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            RichSymbolsCatalog.groups.forEach { cat ->
                                val sel = selectedSymbolCat == cat.id
                                Surface(
                                    onClick = { selectedSymbolCat = cat.id },
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (sel) colors.primaryContainer else tokens.key.copy(alpha = 0.55f)
                                ) {
                                    Text(
                                        text = cat.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (sel) colors.onPrimaryContainer else colors.onSurface,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                        val items = remember(selectedSymbolCat) {
                            RichSymbolsCatalog.groups.firstOrNull { it.id == selectedSymbolCat }?.items.orEmpty()
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(6),
                            state = symbolGridState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(items) { sym ->
                                Box(
                                    modifier = Modifier
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.Transparent)
                                        .clickable { onEmojiSelected(sym) },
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

        // 3. Bottom Navigation Bar: [ABC] [Category Icons...] [⌫]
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
                Text(
                    text = when (activeTab) {
                        ExpressionTab.GIFS -> "Chạm để gửi GIF động"
                        ExpressionTab.STICKERS -> "Chạm để gửi sticker trong suốt"
                        ExpressionTab.KAOMOJI -> "Chạm để chèn kaomoji"
                        ExpressionTab.SYMBOLS -> "Chạm để chèn ký hiệu"
                        ExpressionTab.EMOJI -> ""
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
                Spacer(modifier = Modifier.weight(1f))
            }

            val currentBackspace by rememberUpdatedState(onBackspace)
            var isExprBackspacePressed by remember { mutableStateOf(false) }
            LaunchedEffect(touchResetEpoch) { isExprBackspacePressed = false }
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
