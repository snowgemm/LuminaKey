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
import androidx.compose.material.icons.outlined.ArrowDropDown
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

private enum class ExpressionTab(val label: String) {
    EMOJI("Emoji"),
    GIFS("GIF"),
    STICKERS("Sticker"),
    KAOMOJI("Kaomoji"),
    SYMBOLS("Ký hiệu")
}

/**
 * Hệ Biểu cảm 5 tab gọn gàng:
 * - Emoji + Emoji Kitchen CDN thật
 * - GIF động ImageDecoder
 * - Sticker 4 cột trong suốt (chọn nhóm ngay thanh đáy)
 * - Kaomoji 14 nhóm không viền (chọn nhóm ngay thanh đáy)
 * - Ký hiệu 8 nhóm + 23 kiểu chữ Unicode trực tiếp khi gõ (chọn nhóm & kiểu chữ ngay thanh đáy qua ImeOverlayMenu)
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
    activeUnicodeStyle: TextTransformTools.UnicodeStyle? = null,
    onSelectUnicodeStyle: (TextTransformTools.UnicodeStyle?) -> Unit = {},
    onToggleKitchenFavorite: (String) -> Unit = {},
    onSetGlobalSkinTone: (String) -> Unit = {},
    onEmojiSelected: (String) -> Unit,
    onTextSymbolSelected: (String) -> Unit = onEmojiSelected,
    onSendMedia: ((file: File, mimeType: String, label: String) -> Unit)?,
    onBackspace: () -> Unit,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    val overlayMenu = LocalImeOverlayMenuController.current

    var activeTab by remember { mutableStateOf(ExpressionTab.EMOJI) }
    var selectedCategoryId by remember { mutableStateOf("recent") }
    var selectedStickerSubTab by remember { mutableStateOf(StickerSubTab.KITCHEN) }
    var selectedKaomojiCat by remember { mutableStateOf(RichKaomojiCatalog.groups.first().id) }
    var selectedSymbolCat by remember { mutableStateOf(RichSymbolsCatalog.groups.first().id) }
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
    LaunchedEffect(selectedStickerSubTab) { stickerGridState.scrollToItem(0) }
    LaunchedEffect(selectedKaomojiCat) { kaomojiGridState.scrollToItem(0) }
    LaunchedEffect(selectedSymbolCat) { symbolGridState.scrollToItem(0) }

    val displayedEmojis = remember(selectedCategoryId, activeFilterQuery, recentEmojis) {
        when {
            activeFilterQuery.isNotBlank() -> EmojiCatalog.search(activeFilterQuery)
            selectedCategoryId == "recent" -> {
                val cleaned = EmojiCatalog.sanitizeRecentEmojis(
                    recentEmojis,
                    EmojiCatalog.MAX_RECENT_EMOJIS
                )
                cleaned.ifEmpty { DEFAULT_RECENT_EMOJIS }.take(EmojiCatalog.MAX_RECENT_EMOJIS)
            }
            else -> EmojiCatalog.categories.firstOrNull { it.id == selectedCategoryId }
                ?.items?.map { it.symbol }
                .orEmpty()
        }
    }

    val openSymbolCategoryMenu = {
        overlayMenu?.show(
            ImeOverlayMenuRequest(
                title = "Nhóm ký hiệu",
                items = RichSymbolsCatalog.groups.map { group ->
                    ImeOverlayMenuItem(
                        label = group.label,
                        subtitle = group.items.take(6).joinToString(" "),
                        selected = selectedSymbolCat == group.id
                    ) {
                        selectedSymbolCat = group.id
                    }
                }
            )
        )
    }

    val openUnicodeStyleMenu = {
        overlayMenu?.show(
            ImeOverlayMenuRequest(
                title = "Kiểu chữ khi gõ",
                items = buildList {
                    add(
                        ImeOverlayMenuItem(
                            label = "Chữ thường (Tắt)",
                            subtitle = "Gõ tiếng Việt bình thường",
                            selected = activeUnicodeStyle == null
                        ) {
                            onSelectUnicodeStyle(null)
                        }
                    )
                    TextTransformTools.UnicodeStyle.entries.forEach { style ->
                        add(
                            ImeOverlayMenuItem(
                                label = style.sample,
                                subtitle = style.label,
                                selected = activeUnicodeStyle == style
                            ) {
                                onSelectUnicodeStyle(style)
                            }
                        )
                    }
                }
            )
        )
    }

    val openKaomojiCategoryMenu = {
        overlayMenu?.show(
            ImeOverlayMenuRequest(
                title = "Nhóm Kaomoji",
                items = buildList {
                    if (recentKaomoji.isNotEmpty()) {
                        add(
                            ImeOverlayMenuItem(
                                label = "Gần đây",
                                subtitle = recentKaomoji.take(3).joinToString("  "),
                                selected = selectedKaomojiCat == "recent"
                            ) {
                                selectedKaomojiCat = "recent"
                            }
                        )
                    }
                    RichKaomojiCatalog.groups.forEach { group ->
                        add(
                            ImeOverlayMenuItem(
                                label = group.label,
                                subtitle = group.items.take(2).joinToString("  "),
                                selected = selectedKaomojiCat == group.id
                            ) {
                                selectedKaomojiCat = group.id
                            }
                        )
                    }
                }
            )
        )
    }

    val openStickerCategoryMenu = {
        overlayMenu?.show(
            ImeOverlayMenuRequest(
                title = "Nhóm Sticker",
                items = StickerSubTab.entries.map { tab ->
                    ImeOverlayMenuItem(
                        label = tab.label,
                        selected = selectedStickerSubTab == tab
                    ) {
                        selectedStickerSubTab = tab
                    }
                }
            )
        )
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

        // Live Emoji Kitchen Strip (Emoji tab only)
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

        // 2. Main Expression Content Area (100% full-height grids — no cluttered horizontal chip bars!)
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
                        subTab = selectedStickerSubTab,
                        gridState = stickerGridState,
                        sendingMediaId = sendingMediaId,
                        allowNetwork = allowNetwork,
                        onSetSendingMediaId = { sendingMediaId = it },
                        onSendMedia = onSendMedia,
                        onFallbackEmoji = onEmojiSelected
                    )
                }

                ExpressionTab.KAOMOJI -> {
                    val items = remember(selectedKaomojiCat, recentKaomoji.size) {
                        if (selectedKaomojiCat == "recent") {
                            recentKaomoji.toList()
                        } else {
                            RichKaomojiCatalog.groups.firstOrNull { it.id == selectedKaomojiCat }?.items.orEmpty()
                        }
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        state = kaomojiGridState,
                        modifier = Modifier
                            .fillMaxSize()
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
                                        onTextSymbolSelected(kao)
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

                ExpressionTab.SYMBOLS -> {
                    val items = remember(selectedSymbolCat) {
                        RichSymbolsCatalog.groups.firstOrNull { it.id == selectedSymbolCat }?.items.orEmpty()
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(6),
                        state = symbolGridState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("expr_symbols_grid"),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(items) { sym ->
                            Box(
                                modifier = Modifier
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.Transparent)
                                    .clickable { onTextSymbolSelected(sym) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = sym, fontSize = 20.sp, color = colors.onSurface)
                            }
                        }
                    }
                }
            }
        }

        // 3. Bottom Navigation Bar (48dp touch height): [ABC] [Tap-to-Pick Selectors / Emoji Cats] [⌫]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TouchTarget(
                onClick = onClose,
                modifier = Modifier.testTag("expr_abc_return"),
                visual = Modifier
                    .height(38.dp)
                    .background(tokens.fnKey, RoundedCornerShape(19.dp))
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

            when (activeTab) {
                ExpressionTab.EMOJI -> {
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
                }

                ExpressionTab.SYMBOLS -> {
                    val activeSymbolGroupLabel = remember(selectedSymbolCat) {
                        RichSymbolsCatalog.groups.firstOrNull { it.id == selectedSymbolCat }?.label
                            ?: RichSymbolsCatalog.groups.first().label
                    }
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BottomPickerPill(
                            label = activeSymbolGroupLabel,
                            highlighted = false,
                            onClick = { openSymbolCategoryMenu() },
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .testTag("expr_symbol_category_picker")
                        )
                        BottomPickerPill(
                            label = activeUnicodeStyle?.sample ?: "Kiểu chữ",
                            highlighted = activeUnicodeStyle != null,
                            onClick = { openUnicodeStyleMenu() },
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .testTag("expr_unicode_style_picker")
                        )
                    }
                }

                ExpressionTab.KAOMOJI -> {
                    val activeKaomojiLabel = remember(selectedKaomojiCat) {
                        if (selectedKaomojiCat == "recent") "Gần đây"
                        else RichKaomojiCatalog.groups.firstOrNull { it.id == selectedKaomojiCat }?.label
                            ?: RichKaomojiCatalog.groups.first().label
                    }
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        BottomPickerPill(
                            label = activeKaomojiLabel,
                            highlighted = false,
                            onClick = { openKaomojiCategoryMenu() },
                            modifier = Modifier.testTag("expr_kaomoji_category_picker")
                        )
                    }
                }

                ExpressionTab.STICKERS -> {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        BottomPickerPill(
                            label = selectedStickerSubTab.label,
                            highlighted = false,
                            onClick = { openStickerCategoryMenu() },
                            modifier = Modifier.testTag("expr_sticker_category_picker")
                        )
                    }
                }

                ExpressionTab.GIFS -> {
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "Chạm để gửi GIF động",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.weight(1f))
                }
            }

            val currentBackspace by rememberUpdatedState(onBackspace)
            var isExprBackspacePressed by remember { mutableStateOf(false) }
            LaunchedEffect(touchResetEpoch) { isExprBackspacePressed = false }
            Box(
                modifier = Modifier
                    .size(48.dp)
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
private fun BottomPickerPill(
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    TouchTarget(
        onClick = onClick,
        modifier = modifier,
        visual = Modifier
            .height(36.dp)
            .background(
                color = if (highlighted) colors.primaryContainer else tokens.key,
                shape = RoundedCornerShape(18.dp)
            )
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                color = if (highlighted) colors.onPrimaryContainer else tokens.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Outlined.ArrowDropDown,
                contentDescription = "Chọn $label",
                tint = if (highlighted) colors.onPrimaryContainer else tokens.ink2,
                modifier = Modifier.size(18.dp)
            )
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
    TouchTarget(
        onClick = onClick,
        visual = Modifier
            .size(38.dp)
            .background(if (selected) colors.primaryContainer else Color.Transparent, CircleShape)
    ) {
        Text(text = icon, fontSize = 18.sp)
    }
}
