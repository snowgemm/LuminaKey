package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.EmojiCatalog
import com.example.engine.ExpressionAssetStore
import com.example.engine.ExpressionMediaCache
import com.example.engine.RichKaomojiCatalog
import com.example.engine.RichSymbolsCatalog
import com.example.engine.TextTransformTools
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LocalReduceMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val DEFAULT_RECENT_EMOJIS = listOf(
    "😂", "❤️", "👍", "🙏", "😍", "🔥", "🎉", "😭",
    "🥰", "👌", "😊", "👏", "💯", "✨", "🥺", "😎"
)

@Immutable
private data class StringGridSection(
    val id: String,
    val title: String,
    val items: List<String>
)

private fun friendlyEmojiSectionTitle(id: String, fallback: String): String = when (id) {
    "smileys" -> "Mặt cười và biểu tượng cảm xúc"
    "people" -> "Người"
    "animals" -> "Động vật và thiên nhiên"
    else -> fallback
}

/**
 * Hệ Biểu cảm 5 tab dạng cuộn dọc liên tục:
 * - Thanh trên cùng luôn hiện nút tìm kiếm và tự đổi danh mục theo tab đang chọn ở thanh dưới.
 * - Nội dung Emoji, Sticker, Kaomoji và Ký hiệu cuộn dọc liên tục qua mọi nhóm kèm tiêu đề nội tuyến.
 * - Thanh điều hướng 5 tab ở đáy tự trượt ẩn khi kéo lên để mở rộng không gian và hiện lại khi kéo xuống.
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    val reduce = LocalReduceMotion.current
    val overlayMenu = LocalImeOverlayMenuController.current

    var assetRev by remember { mutableIntStateOf(ExpressionAssetStore.revision + ExpressionMediaCache.catalogRevision) }
    var shuffleSeed by remember { mutableIntStateOf(0) }

    LaunchedEffect(allowNetwork) {
        withContext(Dispatchers.IO) {
            ExpressionAssetStore.ensureLoaded(context)
        }
        assetRev = ExpressionAssetStore.revision + ExpressionMediaCache.catalogRevision
        if (allowNetwork) {
            ExpressionMediaCache.syncNotoCatalogIfNeeded(context, allowNetwork = true)
            assetRev = ExpressionAssetStore.revision + ExpressionMediaCache.catalogRevision
        }
    }

    var activeTab by remember { mutableStateOf(ExpressionTab.EMOJI) }
    var selectedGifCat by remember { mutableStateOf("all") }
    var activeFilterQuery by remember { mutableStateOf("") }
    var showQuickSearchChips by remember { mutableStateOf(false) }
    var skinToneTargetEmoji by remember { mutableStateOf<String?>(null) }
    var kitchenBaseEmoji by remember { mutableStateOf<String?>(null) }
    var sendingMediaId by remember { mutableStateOf<String?>(null) }
    val recentKaomoji = remember { mutableStateListOf<String>() }

    // Programmatic scroll override so tapping a top category highlights immediately without flicker.
    var programmaticTargetCat by remember { mutableStateOf<String?>(null) }
    var programmaticScrollJob by remember { mutableStateOf<Job?>(null) }

    val emojiGridState = rememberLazyGridState()
    val gifGridState = rememberLazyGridState()
    val stickerGridState = rememberLazyGridState()
    val kaomojiGridState = rememberLazyGridState()
    val symbolGridState = rememberLazyGridState()
    val touchResetEpoch = LocalTouchResetEpoch.current
    val bottomBarScrollState = rememberExpressionBottomBarScrollState()

    // Stabilize displayed Recent emojis while scrolled deep down so tapping an emoji never jolts the scroll position.
    var displayedRecentEmojis by remember {
        mutableStateOf(
            EmojiCatalog.sanitizeRecentEmojis(recentEmojis, EmojiCatalog.MAX_RECENT_EMOJIS)
                .ifEmpty { DEFAULT_RECENT_EMOJIS }
                .take(EmojiCatalog.MAX_RECENT_EMOJIS)
        )
    }
    LaunchedEffect(recentEmojis) {
        if (emojiGridState.firstVisibleItemIndex < 10) {
            displayedRecentEmojis = EmojiCatalog.sanitizeRecentEmojis(recentEmojis, EmojiCatalog.MAX_RECENT_EMOJIS)
                .ifEmpty { DEFAULT_RECENT_EMOJIS }
                .take(EmojiCatalog.MAX_RECENT_EMOJIS)
        }
    }

    val showEmojiKitchenHeader = activeFilterQuery.isBlank() &&
        onSendMedia != null &&
        !litePerformanceMode &&
        (kitchenBaseEmoji != null || lastCommittedWord.isNotBlank() || emojiKitchenFavorites.isNotEmpty())

    // Build continuous sections for Emoji, Sticker, Kaomoji, and Symbols
    val emojiSections = remember(displayedRecentEmojis, assetRev, shuffleSeed) {
        buildList {
            add(StringGridSection("recent", "Biểu tượng cảm xúc gần đây", displayedRecentEmojis.distinct()))
            add(StringGridSection("trending", "Xu hướng", EmojiCatalog.trendingEmojis(shuffleSeed = shuffleSeed, limit = 24).distinct()))
            EmojiCatalog.categories.forEach { cat ->
                val list = cat.items.map { it.symbol }.distinct()
                if (list.isNotEmpty()) {
                    add(StringGridSection(cat.id, friendlyEmojiSectionTitle(cat.id, cat.title), list))
                }
            }
        }
    }
    val emojiAnchors = remember(emojiSections, showEmojiKitchenHeader) {
        ExpressionSectionIndex.buildAnchors(
            prefixItemCount = if (showEmojiKitchenHeader) 1 else 0,
            sections = emojiSections.map { Triple(it.id, it.title, it.items.size) }
        )
    }
    val filteredEmojis = remember(activeFilterQuery, assetRev) {
        if (activeFilterQuery.isBlank()) emptyList() else EmojiCatalog.search(activeFilterQuery).distinct()
    }

    val stickerData = remember(activeFilterQuery, lastCommittedWord, customStickers, assetRev, shuffleSeed, onSendMedia != null) {
        buildStickerContinuousData(
            query = activeFilterQuery,
            lastCommittedWord = lastCommittedWord,
            customStickers = customStickers.distinct(),
            shuffleSeed = shuffleSeed,
            canSendMedia = onSendMedia != null
        )
    }

    val kaomojiSections = remember(recentKaomoji.size, assetRev, shuffleSeed) {
        buildList {
            if (recentKaomoji.isNotEmpty()) {
                add(StringGridSection("recent", "Gần đây", recentKaomoji.distinct()))
            }
            add(StringGridSection("trending", "Xu hướng", RichKaomojiCatalog.trending(shuffleSeed, 20).distinct()))
            RichKaomojiCatalog.groups.forEach { group ->
                val items = group.items.distinct()
                if (items.isNotEmpty()) {
                    add(StringGridSection(group.id, group.label, items))
                }
            }
        }
    }
    val kaomojiAnchors = remember(kaomojiSections) {
        ExpressionSectionIndex.buildAnchors(0, kaomojiSections.map { Triple(it.id, it.title, it.items.size) })
    }
    val filteredKaomoji = remember(activeFilterQuery, assetRev) {
        if (activeFilterQuery.isBlank()) emptyList() else RichKaomojiCatalog.search(activeFilterQuery).distinct()
    }

    val symbolSections = remember(assetRev, shuffleSeed) {
        buildList {
            add(StringGridSection("trending", "Xu hướng", RichSymbolsCatalog.trending(shuffleSeed, 24).distinct()))
            RichSymbolsCatalog.groups.forEach { group ->
                val items = group.items.distinct()
                if (items.isNotEmpty()) {
                    add(StringGridSection(group.id, group.label, items))
                }
            }
        }
    }
    val symbolAnchors = remember(symbolSections) {
        ExpressionSectionIndex.buildAnchors(0, symbolSections.map { Triple(it.id, it.title, it.items.size) })
    }
    val filteredSymbols = remember(activeFilterQuery, assetRev) {
        if (activeFilterQuery.isBlank()) emptyList() else RichSymbolsCatalog.search(activeFilterQuery).distinct()
    }

    val activeGridState = when (activeTab) {
        ExpressionTab.EMOJI -> emojiGridState
        ExpressionTab.GIFS -> gifGridState
        ExpressionTab.STICKERS -> stickerGridState
        ExpressionTab.KAOMOJI -> kaomojiGridState
        ExpressionTab.SYMBOLS -> symbolGridState
    }

    val topCategories = remember(activeTab, emojiSections, kaomojiSections, symbolSections) {
        when (activeTab) {
            ExpressionTab.EMOJI -> emojiSections.map {
                TopCategoryChipItem(it.id, it.title, emojiCategoryIcon(it.id))
            }
            ExpressionTab.GIFS -> GIF_CATEGORY_ITEMS
            ExpressionTab.STICKERS -> STICKER_CATEGORY_ITEMS
            ExpressionTab.KAOMOJI -> kaomojiSections.map { TopCategoryChipItem(it.id, it.title) }
            ExpressionTab.SYMBOLS -> symbolSections.map { TopCategoryChipItem(it.id, it.title) }
        }
    }

    val scrollSyncedCategoryId by remember(activeTab, emojiAnchors, stickerData.anchors, kaomojiAnchors, symbolAnchors, selectedGifCat) {
        derivedStateOf {
            when (activeTab) {
                ExpressionTab.EMOJI -> ExpressionSectionIndex.activeSectionId(emojiAnchors, emojiGridState.firstVisibleItemIndex)
                ExpressionTab.GIFS -> selectedGifCat
                ExpressionTab.STICKERS -> ExpressionSectionIndex.activeSectionId(stickerData.anchors, stickerGridState.firstVisibleItemIndex)
                ExpressionTab.KAOMOJI -> ExpressionSectionIndex.activeSectionId(kaomojiAnchors, kaomojiGridState.firstVisibleItemIndex)
                ExpressionTab.SYMBOLS -> ExpressionSectionIndex.activeSectionId(symbolAnchors, symbolGridState.firstVisibleItemIndex)
            }
        }
    }
    val highlightedTopCategoryId = programmaticTargetCat ?: scrollSyncedCategoryId

    // Always restore bottom bar on tab switch, search toggle, or filter reset
    LaunchedEffect(activeTab, showQuickSearchChips, activeFilterQuery) {
        bottomBarScrollState.show()
        programmaticTargetCat = null
    }
    LaunchedEffect(selectedGifCat, activeFilterQuery, shuffleSeed) {
        if (activeTab == ExpressionTab.GIFS) gifGridState.scrollToItem(0)
    }

    val nestedScrollConnection = remember(activeTab, bottomBarScrollState) {
        bottomBarScrollState.createNestedScrollConnection(
            isAtTop = {
                activeGridState.firstVisibleItemIndex == 0 && activeGridState.firstVisibleItemScrollOffset == 0
            }
        )
    }

    val openUnicodeStyleMenu = {
        overlayMenu?.show(
            ImeOverlayMenuRequest(
                title = "Kiểu chữ khi gõ",
                items = buildList {
                    add(
                        ImeOverlayMenuItem(
                            label = "Chữ thường",
                            subtitle = "Gõ tiếng Việt bình thường",
                            selected = activeUnicodeStyle == null
                        ) { onSelectUnicodeStyle(null) }
                    )
                    TextTransformTools.UnicodeStyle.entries.forEach { style ->
                        add(
                            ImeOverlayMenuItem(
                                label = style.sample,
                                subtitle = style.label,
                                selected = activeUnicodeStyle == style
                            ) { onSelectUnicodeStyle(style) }
                        )
                    }
                }
            )
        )
    }

    fun jumpToCategory(categoryId: String) {
        bottomBarScrollState.show()
        skinToneTargetEmoji = null
        if (activeTab == ExpressionTab.GIFS) {
            selectedGifCat = categoryId
            return
        }
        activeFilterQuery = ""
        val anchors = when (activeTab) {
            ExpressionTab.EMOJI -> emojiAnchors
            ExpressionTab.STICKERS -> stickerData.anchors
            ExpressionTab.KAOMOJI -> kaomojiAnchors
            ExpressionTab.SYMBOLS -> symbolAnchors
            ExpressionTab.GIFS -> emptyList()
        }
        val targetIndex = ExpressionSectionIndex.headerIndexFor(anchors, categoryId)
        programmaticScrollJob?.cancel()
        programmaticTargetCat = categoryId
        programmaticScrollJob = scope.launch {
            try {
                if (reduce || tokens.lite) {
                    activeGridState.scrollToItem(targetIndex)
                } else {
                    activeGridState.animateScrollToItem(targetIndex)
                }
            } finally {
                programmaticTargetCat = null
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .testTag("gboard_expression_drawer")
    ) {
        val emojiCols = when {
            maxWidth >= 600.dp -> 12
            maxWidth >= 460.dp -> 10
            else -> 8
        }
        val gifCols = if (maxWidth >= 520.dp) 3 else 2
        val stickerCols = if (maxWidth >= 520.dp) 6 else 4
        val kaomojiCols = if (maxWidth >= 520.dp) 6 else 4
        val symbolCols = if (maxWidth >= 520.dp) 8 else 6
        val bottomGridPadding = EXPRESSION_BOTTOM_BAR_HEIGHT + 4.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // 1. Adaptive Top Bar (always visible, changes with active bottom tab)
            ExpressionTopBar(
                activeTab = activeTab,
                categories = topCategories,
                activeCategoryId = highlightedTopCategoryId,
                searchExpanded = showQuickSearchChips,
                activeFilterQuery = activeFilterQuery,
                activeUnicodeStyle = activeUnicodeStyle,
                onToggleSearch = {
                    showQuickSearchChips = !showQuickSearchChips
                    if (!showQuickSearchChips) activeFilterQuery = ""
                    bottomBarScrollState.show()
                },
                onSelectFilterQuery = { query ->
                    activeFilterQuery = query
                    bottomBarScrollState.show()
                },
                onSelectCategory = ::jumpToCategory,
                onShuffle = { shuffleSeed++ },
                onOpenUnicodeStyleMenu = { openUnicodeStyleMenu() }
            )

            // Inline Skin-Tone Picker (zero Popup/Dialog so IME focus is preserved)
            skinToneTargetEmoji?.let { base ->
                SkinToneSelectorBar(
                    baseEmoji = base,
                    onSelectVariant = { variant, modifierStr ->
                        onSetGlobalSkinTone(modifierStr)
                        onEmojiSelected(variant)
                        skinToneTargetEmoji = null
                    },
                    onDismiss = { skinToneTargetEmoji = null }
                )
            }

            // 2. Continuous Vertical Grid Content Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .nestedScroll(nestedScrollConnection)
            ) {
                when (activeTab) {
                    ExpressionTab.EMOJI -> {
                        if (activeFilterQuery.isNotBlank() && filteredEmojis.isEmpty()) {
                            EmptySearchNotice("Không tìm thấy biểu tượng cảm xúc phù hợp")
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(emojiCols),
                                state = emojiGridState,
                                contentPadding = PaddingValues(bottom = bottomGridPadding),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("expr_emoji_grid"),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (activeFilterQuery.isNotBlank()) {
                                    itemsIndexed(filteredEmojis, key = { idx, sym -> "ef:$idx:$sym" }) { _, symbol ->
                                        EmojiGridCell(
                                            symbol = symbol,
                                            globalEmojiSkinTone = globalEmojiSkinTone,
                                            emojiSizeScale = emojiSizeScale,
                                            onClick = { rendered ->
                                                skinToneTargetEmoji = null
                                                kitchenBaseEmoji = symbol
                                                onEmojiSelected(rendered)
                                            },
                                            onLongClick = { rendered ->
                                                if (EmojiCatalog.supportsSkinTone(symbol)) {
                                                    skinToneTargetEmoji = symbol
                                                } else {
                                                    kitchenBaseEmoji = symbol
                                                    onEmojiSelected(rendered)
                                                }
                                            }
                                        )
                                    }
                                } else {
                                    if (showEmojiKitchenHeader) {
                                        onSendMedia?.let { sendMedia ->
                                            item(span = { GridItemSpan(maxLineSpan) }, key = "emoji_kitchen_hdr") {
                                                LiveEmojiKitchenStrip(
                                                    kitchenBaseEmoji = kitchenBaseEmoji,
                                                    lastCommittedWord = lastCommittedWord,
                                                    emojiKitchenFavorites = emojiKitchenFavorites,
                                                    sendingMediaId = sendingMediaId,
                                                    allowNetwork = allowNetwork,
                                                    onSetSendingMediaId = { sendingMediaId = it },
                                                    onToggleKitchenFavorite = onToggleKitchenFavorite,
                                                    onSendMedia = sendMedia
                                                )
                                            }
                                        }
                                    }
                                    emojiSections.forEach { section ->
                                        item(
                                            span = { GridItemSpan(maxLineSpan) },
                                            key = "ehdr:${section.id}"
                                        ) {
                                            ExpressionSectionHeader(section.title)
                                        }
                                        itemsIndexed(
                                            items = section.items,
                                            key = { idx, sym -> "e:${section.id}:$idx:$sym" }
                                        ) { _, symbol ->
                                            EmojiGridCell(
                                                symbol = symbol,
                                                globalEmojiSkinTone = globalEmojiSkinTone,
                                                emojiSizeScale = emojiSizeScale,
                                                onClick = { rendered ->
                                                    skinToneTargetEmoji = null
                                                    kitchenBaseEmoji = symbol
                                                    onEmojiSelected(rendered)
                                                },
                                                onLongClick = { rendered ->
                                                    if (EmojiCatalog.supportsSkinTone(symbol)) {
                                                        skinToneTargetEmoji = symbol
                                                    } else {
                                                        kitchenBaseEmoji = symbol
                                                        onEmojiSelected(rendered)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ExpressionTab.GIFS -> {
                        ExpressionGifTab(
                            query = activeFilterQuery,
                            selectedCat = selectedGifCat,
                            lastCommittedWord = lastCommittedWord,
                            customGifs = customGifs,
                            catalogRev = assetRev,
                            shuffleSeed = shuffleSeed,
                            columns = gifCols,
                            bottomPadding = EXPRESSION_BOTTOM_BAR_HEIGHT,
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
                            data = stickerData,
                            columns = stickerCols,
                            bottomPadding = EXPRESSION_BOTTOM_BAR_HEIGHT,
                            gridState = stickerGridState,
                            sendingMediaId = sendingMediaId,
                            allowNetwork = allowNetwork,
                            onSetSendingMediaId = { sendingMediaId = it },
                            onSendMedia = onSendMedia,
                            onFallbackEmoji = onEmojiSelected
                        )
                    }

                    ExpressionTab.KAOMOJI -> {
                        if (activeFilterQuery.isNotBlank() && filteredKaomoji.isEmpty()) {
                            EmptySearchNotice("Không tìm thấy biểu cảm ký tự phù hợp")
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(kaomojiCols),
                                state = kaomojiGridState,
                                contentPadding = PaddingValues(bottom = bottomGridPadding),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("expr_kaomoji_grid"),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (activeFilterQuery.isNotBlank()) {
                                    itemsIndexed(filteredKaomoji, key = { idx, kao -> "kf:$idx:$kao" }) { _, kao ->
                                        KaomojiGridCell(kao) {
                                            recentKaomoji.remove(kao)
                                            recentKaomoji.add(0, kao)
                                            if (recentKaomoji.size > 24) recentKaomoji.removeAt(recentKaomoji.lastIndex)
                                            onTextSymbolSelected(kao)
                                        }
                                    }
                                } else {
                                    kaomojiSections.forEach { section ->
                                        item(
                                            span = { GridItemSpan(maxLineSpan) },
                                            key = "khdr:${section.id}"
                                        ) {
                                            ExpressionSectionHeader(section.title)
                                        }
                                        itemsIndexed(
                                            items = section.items,
                                            key = { idx, kao -> "k:${section.id}:$idx:$kao" }
                                        ) { _, kao ->
                                            KaomojiGridCell(kao) {
                                                recentKaomoji.remove(kao)
                                                recentKaomoji.add(0, kao)
                                                if (recentKaomoji.size > 24) recentKaomoji.removeAt(recentKaomoji.lastIndex)
                                                onTextSymbolSelected(kao)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    ExpressionTab.SYMBOLS -> {
                        if (activeFilterQuery.isNotBlank() && filteredSymbols.isEmpty()) {
                            EmptySearchNotice("Không tìm thấy ký hiệu phù hợp")
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(symbolCols),
                                state = symbolGridState,
                                contentPadding = PaddingValues(bottom = bottomGridPadding),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("expr_symbols_grid"),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (activeFilterQuery.isNotBlank()) {
                                    itemsIndexed(filteredSymbols, key = { idx, sym -> "sf:$idx:$sym" }) { _, sym ->
                                        SymbolGridCell(sym) { onTextSymbolSelected(sym) }
                                    }
                                } else {
                                    symbolSections.forEach { section ->
                                        item(
                                            span = { GridItemSpan(maxLineSpan) },
                                            key = "shdr:${section.id}"
                                        ) {
                                            ExpressionSectionHeader(section.title)
                                        }
                                        itemsIndexed(
                                            items = section.items,
                                            key = { idx, sym -> "s:${section.id}:$idx:$sym" }
                                        ) { _, sym ->
                                            SymbolGridCell(sym) { onTextSymbolSelected(sym) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Auto-Hiding Bottom Navigation Bar (5 compact tabs + ABC + repeat Backspace)
        ExpressionBottomBar(
            visible = bottomBarScrollState.isVisible,
            activeTab = activeTab,
            touchResetEpoch = touchResetEpoch,
            onSelectTab = { tab ->
                activeTab = tab
                skinToneTargetEmoji = null
                bottomBarScrollState.show()
            },
            onBackspace = onBackspace,
            onClose = onClose,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun EmptySearchNotice(message: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EmojiGridCell(
    symbol: String,
    globalEmojiSkinTone: String,
    emojiSizeScale: Float,
    onClick: (String) -> Unit,
    onLongClick: (String) -> Unit
) {
    val rendered = remember(symbol, globalEmojiSkinTone) {
        if (globalEmojiSkinTone.isNotEmpty() && EmojiCatalog.supportsSkinTone(symbol)) {
            symbol + globalEmojiSkinTone
        } else {
            symbol
        }
    }
    Box(
        modifier = Modifier
            .height(42.dp)
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = { onClick(rendered) },
                onLongClick = { onLongClick(rendered) }
            ),
        contentAlignment = Alignment.Center
    ) {
        val scaledSp = (23f * emojiSizeScale.coerceIn(0.85f, 1.35f)).sp
        Text(text = rendered, fontSize = scaledSp)
    }
}

@Composable
private fun KaomojiGridCell(kao: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = kao,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SymbolGridCell(sym: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text = sym, fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun SkinToneSelectorBar(
    baseEmoji: String,
    onSelectVariant: (variant: String, modifierStr: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val variants = remember(baseEmoji) { EmojiCatalog.skinToneVariants(baseEmoji) }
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
                        .minimumInteractiveComponentSize()
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable {
                            val modifierStr = if (idx == 0) "" else variant.removePrefix(baseEmoji)
                            onSelectVariant(variant, modifierStr)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = variant, fontSize = 23.sp)
                }
            }
            IconButton(onClick = onDismiss) {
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
