package com.example.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.BottomKey
import com.example.ui.theme.LocalLumina

/** Phím phụ người dùng thêm vào hàng cuối. */
@Composable
internal fun ExtraBottomKey(
    key: BottomKey,
    slotHeight: Dp,
    corner: Dp,
    horizPad: Dp,
    vertPad: Dp,
    listening: Boolean,
    onPressFeedback: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    rolloverController: KeyRolloverController? = null
) {
    val tokens = LocalLumina.current
    FastActionKey(
        slotHeight = slotHeight, corner = corner, horizPad = horizPad, vertPad = vertPad, background = tokens.fnKey,
        rolloverController = rolloverController,
        onPressFeedback = onPressFeedback, onClick = onClick, modifier = modifier.testTag("key_${key.name.lowercase()}")
    ) {
        val icon = when (key) {
            BottomKey.MIC -> if (listening) Icons.Outlined.Stop else Icons.Outlined.Mic
            BottomKey.CLIPBOARD -> Icons.Outlined.ContentPaste
            BottomKey.LEFT -> Icons.AutoMirrored.Outlined.KeyboardArrowLeft
            else -> Icons.AutoMirrored.Outlined.KeyboardArrowRight
        }
        Icon(icon, contentDescription = key.label, tint = tokens.fnInk, modifier = Modifier.size(22.dp))
    }
}

/** Hai dải ở mép trái và phải nuốt cú chạm của lòng bàn tay trước khi tới phím. */
@Composable
internal fun PalmGuard(marginDp: Int, modifier: Modifier = Modifier) {
    if (marginDp <= 0) return
    Row(modifier, horizontalArrangement = Arrangement.SpaceBetween) {
        repeat(2) {
            Box(
                Modifier.width(marginDp.dp).fillMaxHeight().testTag("palm_guard").pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false).consume()
                    }
                }
            )
        }
    }
}
