package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.EmojiFoodBeverage
import androidx.compose.material.icons.outlined.EmojiSymbols
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.OutlinedFlag
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SentimentSatisfiedAlt
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.EmojiCatalog
import com.example.engine.TextTransformTools
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LocalReduceMotion

@Immutable
internal data class TopCategoryChipItem(
    val id: String,
    val label: String,
    val icon: ImageVector? = null
)

internal fun emojiCategoryIcon(categoryId: String): ImageVector = when (categoryId) {
    "recent" -> Icons.Outlined.Schedule
    "trending" -> Icons.Outlined.LocalFireDepartment
    "smileys" -> Icons.Outlined.SentimentSatisfiedAlt
    "people" -> Icons.Outlined.AccessibilityNew
    "animals" -> Icons.Outlined.Pets
    "food" -> Icons.Outlined.EmojiFoodBeverage
    "travel" -> Icons.Outlined.DirectionsCar
    "activities" -> Icons.Outlined.EmojiEvents
    "objects" -> Icons.Outlined.Lightbulb
    "symbols" -> Icons.Outlined.EmojiSymbols
    "flags" -> Icons.Outlined.OutlinedFlag
    else -> Icons.Outlined.SentimentSatisfiedAlt
}

private fun searchPlaceholderFor(tab: ExpressionTab): String = when (tab) {
    ExpressionTab.EMOJI -> "Tìm biểu tượng cảm xúc"
    ExpressionTab.GIFS -> "Tìm ảnh động GIF"
    ExpressionTab.STICKERS -> "Tìm sticker"
    ExpressionTab.KAOMOJI -> "Tìm biểu cảm ký tự"
    ExpressionTab.SYMBOLS -> "Tìm ký hiệu"
}

/**
 * Adaptive top bar for the Expression Drawer:
 * - Default state: circular Search button + contextual category strip driven by [activeTab].
 * - Emoji tab renders crisp vector category icons inside a rounded translucent pill (Gboard style).
 * - GIF, Sticker, Kaomoji, and Symbols render horizontally scrollable contextual category pills
 *   (plus Shuffle on GIF/Sticker and Unicode Font Style picker on Symbols).
 * - Search state: expands into a search capsule + quick Vietnamese/English keyword filter chips.
 */
@Composable
internal fun ExpressionTopBar(
    activeTab: ExpressionTab,
    categories: List<TopCategoryChipItem>,
    activeCategoryId: String,
    searchExpanded: Boolean,
    activeFilterQuery: String,
    activeUnicodeStyle: TextTransformTools.UnicodeStyle?,
    onToggleSearch: () -> Unit,
    onSelectFilterQuery: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onShuffle: () -> Unit,
    onOpenUnicodeStyleMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    val reduce = LocalReduceMotion.current

    val pillContainerColor = remember(tokens.isDark, colors.surfaceContainerHigh) {
        if (tokens.isDark) colors.surfaceContainerHigh.copy(alpha = 0.86f)
        else colors.surfaceContainerHigh.copy(alpha = 0.92f)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (searchExpanded) {
            // Search capsule header + close button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = pillContainerColor,
                    border = BorderStroke(1.dp, tokens.hairline),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = if (activeFilterQuery.isNotBlank()) colors.primary else colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = activeFilterQuery.ifBlank { searchPlaceholderFor(activeTab) },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (activeFilterQuery.isNotBlank()) colors.onSurface else colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (activeFilterQuery.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable { onSelectFilterQuery("") },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Xóa từ lọc",
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                TouchTarget(
                    onClick = onToggleSearch,
                    modifier = Modifier.testTag("expr_search_toggle"),
                    visual = Modifier
                        .size(38.dp)
                        .background(pillContainerColor, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Đóng tìm kiếm",
                        tint = colors.onSurface,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // Quick Search Filter Chips (zero-focus IME safe)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 2.dp)
                    .testTag("expr_quick_search_chips"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (activeFilterQuery.isNotBlank()) {
                    Surface(
                        onClick = { onSelectFilterQuery("") },
                        shape = RoundedCornerShape(18.dp),
                        color = colors.errorContainer
                    ) {
                        Text(
                            text = "Bỏ lọc",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                EmojiCatalog.quickSearchChips.forEach { (label, query) ->
                    val isSelected = activeFilterQuery == query
                    Surface(
                        onClick = { onSelectFilterQuery(if (isSelected) "" else query) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) colors.primaryContainer else pillContainerColor,
                        border = BorderStroke(1.dp, tokens.hairline)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        } else {
            // Default Gboard-style top bar: [Search Circle] + [Adaptive Category Pill] + optional action
            val stripState = rememberLazyListState()
            val activeIndex = remember(categories, activeCategoryId) {
                categories.indexOfFirst { it.id == activeCategoryId }.coerceAtLeast(0)
            }
            LaunchedEffect(activeTab, activeIndex) {
                if (categories.isNotEmpty()) {
                    val visibleItems = stripState.layoutInfo.visibleItemsInfo
                    val alreadyVisible = visibleItems.any { it.index == activeIndex }
                    if (!alreadyVisible) {
                        if (reduce || tokens.lite) {
                            stripState.scrollToItem((activeIndex - 1).coerceAtLeast(0))
                        } else {
                            stripState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Search trigger circle
                TouchTarget(
                    onClick = onToggleSearch,
                    modifier = Modifier.testTag("expr_search_toggle"),
                    visual = Modifier
                        .size(38.dp)
                        .background(
                            color = if (activeFilterQuery.isNotBlank()) colors.primaryContainer else pillContainerColor,
                            shape = CircleShape
                        )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Lọc nhanh biểu cảm",
                        tint = if (activeFilterQuery.isNotBlank()) colors.onPrimaryContainer else colors.onSurface,
                        modifier = Modifier.size(19.dp)
                    )
                }

                // Adaptive Category Strip Pill
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = pillContainerColor,
                    border = BorderStroke(1.dp, tokens.hairline),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .testTag("expr_top_category_strip")
                ) {
                    val isIconStrip = activeTab == ExpressionTab.EMOJI
                    LazyRow(
                        state = stripState,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(if (isIconStrip) 2.dp else 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        itemsIndexed(categories, key = { _, item -> "${activeTab.name}:${item.id}" }) { _, item ->
                            val selected = item.id == activeCategoryId && activeFilterQuery.isBlank()
                            if (isIconStrip && item.icon != null) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) colors.primaryContainer else Color.Transparent)
                                        .clickable { onSelectCategory(item.id) }
                                        .testTag("expr_cat_${item.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.label,
                                        tint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .height(30.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (selected) colors.primaryContainer else Color.Transparent)
                                        .clickable { onSelectCategory(item.id) }
                                        .padding(horizontal = 10.dp)
                                        .testTag("expr_cat_${item.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Contextual right action: Shuffle on GIF/Sticker, Unicode Font Style on Symbols
                when (activeTab) {
                    ExpressionTab.GIFS, ExpressionTab.STICKERS -> {
                        TouchTarget(
                            onClick = onShuffle,
                            modifier = Modifier.testTag("expr_refresh_button"),
                            visual = Modifier
                                .size(38.dp)
                                .background(pillContainerColor, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Làm mới biểu cảm",
                                tint = colors.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    ExpressionTab.SYMBOLS -> {
                        val highlighted = activeUnicodeStyle != null
                        TouchTarget(
                            onClick = onOpenUnicodeStyleMenu,
                            modifier = Modifier.testTag("expr_unicode_style_picker"),
                            visual = Modifier
                                .height(38.dp)
                                .background(
                                    color = if (highlighted) colors.primaryContainer else pillContainerColor,
                                    shape = RoundedCornerShape(19.dp)
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.TextFields,
                                    contentDescription = "Kiểu chữ khi gõ",
                                    tint = if (highlighted) colors.onPrimaryContainer else colors.onSurface,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = activeUnicodeStyle?.sample?.take(6) ?: "Kiểu chữ",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (highlighted) colors.onPrimaryContainer else colors.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    else -> Unit
                }
            }
        }
    }
}
