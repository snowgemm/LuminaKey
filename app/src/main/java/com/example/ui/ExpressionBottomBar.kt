package com.example.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.outlined.SentimentSatisfiedAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalLumina
import com.example.ui.theme.LocalReduceMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

internal val EXPRESSION_BOTTOM_BAR_HEIGHT = 50.dp

/**
 * Floating 5-tab bottom bar for the Expression Drawer:
 * [ABC] | [Emoji] [GIF] [Sticker] [:-)] [Ω] | [⌫]
 * Smoothly slides & fades out when [visible] becomes false during upward scrolling,
 * giving the entire vertical area to the expression grid without resizing the IME window.
 */
@Composable
internal fun ExpressionBottomBar(
    visible: Boolean,
    activeTab: ExpressionTab,
    touchResetEpoch: Int,
    onSelectTab: (ExpressionTab) -> Unit,
    onBackspace: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    val reduce = LocalReduceMotion.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val slideDistancePx = with(density) { (EXPRESSION_BOTTOM_BAR_HEIGHT + 8.dp).toPx() }
    val showProgress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduce || tokens.lite) 1 else 180),
        label = "expr_bottom_bar_progress"
    )

    // When fully hidden, skip composition of interactive controls so touches pass through to the grid below.
    if (!visible && showProgress <= 0.01f) return

    val barBackdrop = if (tokens.isDark) {
        colors.surface.copy(alpha = 0.84f)
    } else {
        colors.surface.copy(alpha = 0.90f)
    }
    val inactivePillColor = if (tokens.isDark) {
        colors.surfaceContainerHigh.copy(alpha = 0.78f)
    } else {
        tokens.key.copy(alpha = 0.86f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(EXPRESSION_BOTTOM_BAR_HEIGHT)
            .graphicsLayer {
                translationY = (1f - showProgress) * slideDistancePx
                alpha = showProgress
            }
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, barBackdrop, barBackdrop)
                )
            )
            .padding(horizontal = 4.dp)
            .testTag("expr_bottom_nav_bar"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Left: ABC return button
            TouchTarget(
                onClick = onClose,
                modifier = Modifier.testTag("expr_abc_return"),
                visual = Modifier
                    .height(36.dp)
                    .background(inactivePillColor, RoundedCornerShape(18.dp))
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "ABC",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface
                    )
                }
            }

            // Center: 5 compact expression tabs
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpressionTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = { onSelectTab(tab) })
                            .testTag("expr_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) colors.primaryContainer else inactivePillColor,
                            border = if (selected) null else BorderStroke(0.5.dp, tokens.hairline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                val tint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
                                when (tab) {
                                    ExpressionTab.EMOJI -> Icon(
                                        imageVector = Icons.Outlined.SentimentSatisfiedAlt,
                                        contentDescription = tab.label,
                                        tint = tint,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    ExpressionTab.GIFS -> Text(
                                        text = "GIF",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = tint,
                                        maxLines = 1
                                    )
                                    ExpressionTab.STICKERS -> Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.StickyNote2,
                                        contentDescription = tab.label,
                                        tint = tint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    ExpressionTab.KAOMOJI -> Text(
                                        text = ":-)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tint,
                                        maxLines = 1
                                    )
                                    ExpressionTab.SYMBOLS -> Text(
                                        text = "Ω",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tint,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Right: Repeat Backspace button (48dp touch target)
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
