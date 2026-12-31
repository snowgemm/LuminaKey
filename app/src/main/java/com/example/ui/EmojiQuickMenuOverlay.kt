package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.SentimentSatisfiedAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StayCurrentPortrait
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LocalReduceMotion
import kotlin.math.roundToInt

/** Quick utility choices shown when pressing and holding the Emoji key. */
internal enum class EmojiQuickAction(
    val label: String,
    val icon: ImageVector
) {
    ONE_HANDED("Một tay", Icons.Outlined.StayCurrentPortrait),
    EMOJI("Emoji", Icons.Outlined.SentimentSatisfiedAlt),
    CLIPBOARD("Bảng nhớ", Icons.Outlined.ContentPaste),
    SETTINGS("Cài đặt", Icons.Outlined.Settings)
}

@Immutable
internal data class EmojiQuickMenuState(
    val anchorCenterXInRoot: Float,
    val anchorTopYInRoot: Float,
    val actions: List<EmojiQuickAction> = EmojiQuickMenuLayout.LETTERS_COMMA_ACTIONS,
    val defaultIndex: Int = 1,
    val selectedIndex: Int = defaultIndex
) {
    val selectedAction: EmojiQuickAction
        get() {
            val list = actions.ifEmpty { EmojiQuickMenuLayout.LETTERS_COMMA_ACTIONS }
            return list[selectedIndex.coerceIn(0, list.lastIndex)]
        }
}

internal object EmojiQuickMenuLayout {
    const val ITEM_SLOT_DP = 52f
    const val HORIZ_PAD_DP = 8f
    const val PILL_HEIGHT_DP = 64f

    /** Thanh nổi 3 nút trên phím dấu phẩy ở lớp chữ: Một tay | Emoji (mặc định) | Cài đặt. */
    val LETTERS_COMMA_ACTIONS: List<EmojiQuickAction> = listOf(
        EmojiQuickAction.ONE_HANDED,
        EmojiQuickAction.EMOJI,
        EmojiQuickAction.SETTINGS
    )

    /** Thanh nổi 2 nút trên phím dấu phẩy ở trang ký hiệu 1: Cài đặt (mặc định) | Một tay. */
    val SYMBOLS_COMMA_ACTIONS: List<EmojiQuickAction> = listOf(
        EmojiQuickAction.SETTINGS,
        EmojiQuickAction.ONE_HANDED
    )

    /** Thanh nổi đầy đủ khi người dùng chọn thêm nút Emoji riêng ở hàng dưới. */
    val FULL_EMOJI_KEY_ACTIONS: List<EmojiQuickAction> = listOf(
        EmojiQuickAction.ONE_HANDED,
        EmojiQuickAction.EMOJI,
        EmojiQuickAction.CLIPBOARD,
        EmojiQuickAction.SETTINGS
    )

    fun pillWidthDp(actionCount: Int): Float =
        ITEM_SLOT_DP * actionCount.coerceAtLeast(1) + HORIZ_PAD_DP * 2

    fun selectedIndexForDragDelta(
        initialIndex: Int,
        dragDeltaXPx: Float,
        slotWidthPx: Float,
        itemCount: Int = LETTERS_COMMA_ACTIONS.size
    ): Int {
        if (itemCount <= 1 || slotWidthPx <= 1f) return initialIndex.coerceIn(0, (itemCount - 1).coerceAtLeast(0))
        val step = (dragDeltaXPx / slotWidthPx).roundToInt()
        return (initialIndex + step).coerceIn(0, itemCount - 1)
    }
}

/**
 * In-IME floating pill above the Comma or Emoji key (zero Popup/Dialog so Android never steals IME focus).
 * Action circles sit symmetrically inside the rounded capsule, anchored over the pressed key
 * and clamped strictly inside keyboard bounds.
 */
@Composable
internal fun EmojiQuickMenuOverlay(
    state: EmojiQuickMenuState?,
    containerLeftInRoot: Float,
    containerTopInRoot: Float,
    containerWidthPx: Float,
    modifier: Modifier = Modifier
) {
    val tokens = LocalLumina.current
    val reduce = LocalReduceMotion.current
    val density = LocalDensity.current

    AnimatedVisibility(
        visible = state != null,
        enter = if (reduce) fadeIn(tween(1)) else fadeIn(tween(80)) + scaleIn(
            initialScale = 0.90f,
            transformOrigin = TransformOrigin(0.5f, 1f),
            animationSpec = tween(100)
        ),
        exit = if (reduce) fadeOut(tween(1)) else fadeOut(tween(65)) + scaleOut(
            targetScale = 0.94f,
            transformOrigin = TransformOrigin(0.5f, 1f),
            animationSpec = tween(65)
        ),
        modifier = modifier.zIndex(92f)
    ) {
        val active = state ?: return@AnimatedVisibility
        val actions = active.actions.ifEmpty { EmojiQuickMenuLayout.LETTERS_COMMA_ACTIONS }
        val pillWidthPx = with(density) { EmojiQuickMenuLayout.pillWidthDp(actions.size).dp.toPx() }
        val pillHeightPx = with(density) { EmojiQuickMenuLayout.PILL_HEIGHT_DP.dp.toPx() }
        val edgeMarginPx = with(density) { 8.dp.toPx() }
        val verticalGapPx = with(density) { 8.dp.toPx() }

        val localAnchorX = active.anchorCenterXInRoot - containerLeftInRoot
        val anchorSlotIdx = active.defaultIndex.coerceIn(0, actions.lastIndex)
        val anchorSlotCenterOffsetPx = with(density) {
            (EmojiQuickMenuLayout.HORIZ_PAD_DP + EmojiQuickMenuLayout.ITEM_SLOT_DP * (anchorSlotIdx + 0.5f)).dp.toPx()
        }
        val maxLeft = (containerWidthPx - pillWidthPx - edgeMarginPx).coerceAtLeast(edgeMarginPx)
        val xPx = (localAnchorX - anchorSlotCenterOffsetPx).coerceIn(edgeMarginPx, maxLeft)
        val yPx = (active.anchorTopYInRoot - containerTopInRoot - pillHeightPx - verticalGapPx)
            .coerceAtLeast(with(density) { 4.dp.toPx() })

        val pillBg = if (tokens.isDark) Color(0xFF232730) else Color(0xFF1F242D)
        val pillBorder = Color.White.copy(alpha = 0.14f)

        Surface(
            shape = RoundedCornerShape(32.dp),
            color = pillBg,
            border = BorderStroke(1.dp, pillBorder),
            shadowElevation = if (tokens.lite) 0.dp else 8.dp,
            modifier = Modifier
                .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                .testTag("emoji_quick_menu_overlay")
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = EmojiQuickMenuLayout.HORIZ_PAD_DP.dp,
                    vertical = 6.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                actions.forEachIndexed { idx, action ->
                    val selected = idx == active.selectedIndex
                    Column(
                        modifier = Modifier
                            .size(width = EmojiQuickMenuLayout.ITEM_SLOT_DP.dp, height = 52.dp)
                            .testTag("emoji_quick_item_${action.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (selected) tokens.accent else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = action.label,
                                tint = if (selected) tokens.onAccent else Color.White.copy(alpha = 0.86f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = action.label,
                            fontSize = 9.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
