package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.outlined.KeyboardDoubleArrowRight
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalLumina

@Composable
internal fun KeyPopupOverlayHost(
    popupProvider: () -> KeyPopupOverlayState?,
    containerLeftInRoot: Float,
    containerTopInRoot: Float,
    containerWidthPx: Float,
    scale: Float = 1f
) {
    val popup = popupProvider() ?: return
    KeyPopupOverlay(
        state = popup,
        containerLeftInRoot = containerLeftInRoot,
        containerTopInRoot = containerTopInRoot,
        containerWidthPx = containerWidthPx,
        scale = scale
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
    val tokens = LocalLumina.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp)
            .testTag("laban_quick_accent_bar"),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LABAN_ACCENT_BAR_KEYS.forEach { (label, code) ->
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    onClick = { onDirectAccent(code) },
                    shape = CircleShape,
                    color = tokens.fnKey,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.fnInk,
                            maxLines = 1
                        )
                    }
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
    val tokens = LocalLumina.current
    val keys = remember {
        listOf("TAB", "ESC", "←", "↓", "↑", "→", "{", "}", "[", "]", "|", "~", "/", "\\")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp)
            .testTag("programmer_utility_bar"),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        keys.forEach { k ->
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    onClick = { onKey(k) },
                    shape = CircleShape,
                    color = tokens.fnKey,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = k,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.fnInk
                        )
                    }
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
                imageVector = Icons.Outlined.OpenInFull,
                contentDescription = "Mở rộng toàn màn hình",
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(onClick = onFlip) {
            Icon(
                imageVector = if (alignRight) Icons.Outlined.KeyboardDoubleArrowLeft else Icons.Outlined.KeyboardDoubleArrowRight,
                contentDescription = "Đổi bên bàn phím một tay",
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
