package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowRight
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalLiquidGlass

@Composable
internal fun KeyPopupOverlayHost(
    popupProvider: () -> KeyPopupOverlayState?,
    containerLeftInRoot: Float,
    containerTopInRoot: Float,
    containerWidthPx: Float
) {
    val popup = popupProvider() ?: return
    KeyPopupOverlay(
        state = popup,
        containerLeftInRoot = containerLeftInRoot,
        containerTopInRoot = containerTopInRoot,
        containerWidthPx = containerWidthPx
    )
}

@Composable
internal fun GlideTrailOverlay(
    visible: Boolean,
    pointsProvider: () -> List<Offset>,
    trailColor: Color,
    strokeWidthDp: Float = 5.0f,
    modifier: Modifier = Modifier
) {
    if (!visible) return
    val points = pointsProvider()
    if (points.size < 2) return
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(points[0].x, points[0].y)
            for (i in 1 until points.size) {
                lineTo(points[i].x, points[i].y)
            }
        }
        val strokePx = strokeWidthDp.dp.toPx()
        drawPath(
            path = path,
            color = trailColor,
            style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Laban Key 1-Tap Quick Vietnamese Accent & Modifier Bar above QWERTY.
 */
@Composable
internal fun LabanQuickAccentBar(
    onDirectAccent: (Char) -> Unit
) {
    val glass = LocalLiquidGlass.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp)
            .testTag("laban_quick_accent_bar"),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LABAN_ACCENT_BAR_KEYS.forEach { (label, code) ->
            Surface(
                onClick = { onDirectAccent(code) },
                shape = RoundedCornerShape(10.dp),
                color = glass.keyActionSurface,
                border = BorderStroke(0.75.dp, glass.specularBorderTop),
                modifier = Modifier.height(28.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = glass.keyActionContent,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Per-App Programmer Utility Row (Termux, SSH, Code Editors, IDEs).
 */
@Composable
internal fun ProgrammerUtilityBar(
    onKey: (String) -> Unit
) {
    val glass = LocalLiquidGlass.current
    val keys = remember {
        listOf("TAB", "ESC", "←", "↓", "↑", "→", "{", "}", "[", "]", "|", "~", "/", "\\")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp)
            .testTag("programmer_utility_bar"),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        keys.forEach { k ->
            Surface(
                onClick = { onKey(k) },
                shape = RoundedCornerShape(9.dp),
                color = glass.keyActionSurface,
                border = BorderStroke(0.75.dp, glass.specularBorderTop),
                modifier = Modifier.height(28.dp)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = k,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = glass.keyActionContent
                    )
                }
            }
        }
    }
}

@Composable
internal fun OneHandedSideGutter(
    alignRight: Boolean,
    onExpand: () -> Unit,
    onFlip: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .width(52.dp)
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IconButton(onClick = onExpand) {
            Icon(
                imageVector = Icons.Rounded.OpenInFull,
                contentDescription = "Mở rộng toàn màn hình",
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(onClick = onFlip) {
            Icon(
                imageVector = if (alignRight) Icons.Rounded.KeyboardDoubleArrowLeft else Icons.Rounded.KeyboardDoubleArrowRight,
                contentDescription = "Đổi bên bàn phím một tay",
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
