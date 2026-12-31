package com.example.ui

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.EmojiFoodBeverage
import androidx.compose.material.icons.outlined.EmojiSymbols
import androidx.compose.material.icons.outlined.Lightbulb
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
 * Gboard-style top bar for the Expression Drawer:
 * - Row 1: Wide clickable search pill (`🔍 Tìm biểu tượng cảm xúc`) that enters Inline Search Mode
 *   with real QWERTY typing underneath, plus a contextual quick action on the right (`🕐` Recent on Emoji,
 *   Shuffle on GIF/Sticker, Unicode Font Style picker on Symbols).
 * - Row 2: Clean horizontal category strip (vector icons for Emoji, labeled pills for other tabs).
 */
@Composable
internal fun ExpressionTopBar(
    activeTab: ExpressionTab,
    categories: List<TopCategoryChipItem>,
    activeCategoryId: String,
    activeUnicodeStyle: TextTransformTools.UnicodeStyle?,
    onOpenInlineSearch: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onShuffle: () -> Unit,
    onOpenUnicodeStyleMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    val reduce = LocalReduceMotion.current

    val pillContainerColor = remember(tokens.isDark, colors.surfaceContainerHigh) {
        if (tokens.isDark) colors.surfaceContainerHigh.copy(alpha = 0.84f)
        else colors.surfaceContainerHigh.copy(alpha = 0.92f)
    }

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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Row 1: Wide tappable Search Pill + Right Contextual Action
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = onOpenInlineSearch,
                shape = RoundedCornerShape(22.dp),
                color = pillContainerColor,
                border = BorderStroke(1.dp, tokens.hairline),
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .testTag("expr_search_pill")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Tìm biểu cảm",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = searchPlaceholderFor(activeTab),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            when (activeTab) {
                ExpressionTab.EMOJI -> {
                    val onRecent = activeCategoryId == "recent"
                    TouchTarget(
                        onClick = { onSelectCategory("recent") },
                        modifier = Modifier.testTag("expr_recent_jump"),
                        visual = Modifier
                            .size(40.dp)
                            .background(
                                color = if (onRecent) colors.primaryContainer else pillContainerColor,
                                shape = CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = "Biểu tượng cảm xúc gần đây",
                            tint = if (onRecent) colors.onPrimaryContainer else colors.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                ExpressionTab.GIFS, ExpressionTab.STICKERS -> {
                    TouchTarget(
                        onClick = onShuffle,
                        modifier = Modifier.testTag("expr_refresh_button"),
                        visual = Modifier
                            .size(40.dp)
                            .background(pillContainerColor, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Làm mới biểu cảm",
                            tint = colors.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                ExpressionTab.SYMBOLS -> {
                    val highlighted = activeUnicodeStyle != null
                    TouchTarget(
                        onClick = onOpenUnicodeStyleMenu,
                        modifier = Modifier.testTag("expr_unicode_style_picker"),
                        visual = Modifier
                            .height(40.dp)
                            .background(
                                color = if (highlighted) colors.primaryContainer else pillContainerColor,
                                shape = RoundedCornerShape(20.dp)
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

        // Row 2: Compact Category Jump Strip
        val isIconStrip = activeTab == ExpressionTab.EMOJI
        LazyRow(
            state = stripState,
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .testTag("expr_top_category_strip"),
            contentPadding = PaddingValues(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(if (isIconStrip) 4.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(categories, key = { _, item -> "${activeTab.name}:${item.id}" }) { _, item ->
                val selected = item.id == activeCategoryId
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
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(30.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(if (selected) colors.primaryContainer else pillContainerColor.copy(alpha = 0.65f))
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
}
