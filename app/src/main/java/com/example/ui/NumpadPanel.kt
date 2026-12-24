package com.example.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.outlined.KeyboardReturn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalLumina
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Symmetric 4-Column Gboard Numpad Panel (OCD Column-Aligned 1f : 1f : 1f : 1f):
 * Row 1: [ 1 ] [ 2 ] [ 3 ] [ - (+) ]
 * Row 2: [ 4 ] [ 5 ] [ 6 ] [  ␣   ]
 * Row 3: [ 7 ] [ 8 ] [ 9 ] [  ⌫   ]
 * Row 4: [ABC] [ 0 ] [.(,)] [  ↵   ]
 * Zero (`0`) sits dead-center under `2 - 5 - 8`; font matches active keyboard typography.
 */
@Composable
internal fun NumpadKeyboardPanel(
    keyHeight: Dp,
    cornerRadius: Dp,
    fontFamily: FontFamily = FontFamily.SansSerif,
    fontWeight: FontWeight = FontWeight.Medium,
    fontScale: Float = 1.0f,
    onSymbol: (String) -> Unit,
    onSpace: () -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    val numShape = RoundedCornerShape(cornerRadius)
    val rowHeight = (keyHeight.value * 1.08f).dp
    val scope = rememberCoroutineScope()
    val currentBackspace by rememberUpdatedState(onBackspace)
    var isBackspacePressed by remember { mutableStateOf(false) }
    var showMathMenu by remember { mutableStateOf(false) }
    var showPunctMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("gboard_numpad_panel"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Row 1: [ 1 ] [ 2 ] [ 3 ] [ - / + ]
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NumpadKey("1", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale) { onSymbol("1") }
            NumpadKey("2", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale) { onSymbol("2") }
            NumpadKey("3", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale) { onSymbol("3") }
            Box(modifier = Modifier.weight(1f)) {
                NumpadDualActionKey(
                    primary = "-",
                    secondaryHint = "+",
                    height = rowHeight,
                    shape = numShape,
                    fontFamily = fontFamily,
                    onClick = { onSymbol("-") },
                    onLongClick = { showMathMenu = true }
                )
                DropdownMenu(expanded = showMathMenu, onDismissRequest = { showMathMenu = false }) {
                    listOf("+" to "Cộng (+)", "-" to "Trừ (-)", "×" to "Nhân (×)", "÷" to "Chia (÷)", "=" to "Bằng (=)", "%" to "Phần trăm (%)").forEach { (sym, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                showMathMenu = false
                                onSymbol(sym)
                            }
                        )
                    }
                }
            }
        }
        // Row 2: [ 4 ] [ 5 ] [ 6 ] [ ␣ ]
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NumpadKey("4", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale) { onSymbol("4") }
            NumpadKey("5", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale) { onSymbol("5") }
            NumpadKey("6", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale) { onSymbol("6") }
            NumpadKey("␣", rowHeight, numShape, isNumber = false, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale) { onSpace() }
        }
        // Row 3: [ 7 ] [ 8 ] [ 9 ] [ ⌫ ]
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NumpadKey("7", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale) { onSymbol("7") }
            NumpadKey("8", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale) { onSymbol("8") }
            NumpadKey("9", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale) { onSymbol("9") }
            Surface(
                shape = numShape,
                color = if (isBackspacePressed) tokens.pressed(tokens.fnKey) else tokens.fnKey,
                modifier = Modifier
                    .weight(1f)
                    .height(rowHeight)
                    .testTag("numpad_backspace")
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            isBackspacePressed = true
                            currentBackspace()
                            val repeatJob = scope.launch {
                                delay(310L)
                                var ticks = 0
                                while (true) {
                                    currentBackspace()
                                    ticks++
                                    delay(if (ticks > 8) 34L else 68L)
                                }
                            }
                            try {
                                waitForUpOrCancellation()
                            } finally {
                                repeatJob.cancel()
                                isBackspacePressed = false
                            }
                        }
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Backspace,
                        contentDescription = "Xóa",
                        tint = tokens.ink,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        // Row 4: [ ABC ] [ 0 ] [ . (,) ] [ ↵ ] — 0 dead-center under 8!
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NumpadKey("ABC", rowHeight, numShape, isNumber = false, fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontScale = fontScale) { onClose() }
            NumpadKey("0", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale) { onSymbol("0") }
            Box(modifier = Modifier.weight(1f)) {
                NumpadDualActionKey(
                    primary = ".",
                    secondaryHint = ",",
                    height = rowHeight,
                    shape = numShape,
                    fontFamily = fontFamily,
                    onClick = { onSymbol(".") },
                    onLongClick = { showPunctMenu = true }
                )
                DropdownMenu(expanded = showPunctMenu, onDismissRequest = { showPunctMenu = false }) {
                    listOf("," to "Phẩy (,)", "." to "Chấm (.)", ":" to "Hai chấm (:)", "/" to "Gạch chéo (/)", "*" to "Sao (*)", "#" to "Thăng (#)").forEach { (sym, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                showPunctMenu = false
                                onSymbol(sym)
                            }
                        )
                    }
                }
            }
            Surface(
                onClick = onEnter,
                shape = numShape,
                color = tokens.accent,
                modifier = Modifier
                    .weight(1f)
                    .height(rowHeight)
                    .testTag("numpad_enter")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardReturn,
                        contentDescription = "Xác nhận",
                        tint = tokens.onAccent,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NumpadDualActionKey(
    primary: String,
    secondaryHint: String,
    height: Dp,
    shape: RoundedCornerShape,
    fontFamily: FontFamily,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val tokens = LocalLumina.current
    Surface(
        shape = shape,
        color = tokens.fnKey,
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Text(
                text = secondaryHint,
                fontFamily = fontFamily,
                fontSize = 10.sp,
                color = tokens.ink.copy(alpha = 0.55f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 8.dp)
            )
            Text(
                text = primary,
                fontFamily = fontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = tokens.ink,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
internal fun RowScope.NumpadKey(
    label: String,
    height: Dp,
    shape: RoundedCornerShape,
    isNumber: Boolean,
    isAccent: Boolean = false,
    weight: Float = 1f,
    fontFamily: FontFamily = FontFamily.SansSerif,
    fontWeight: FontWeight = FontWeight.Medium,
    fontScale: Float = 1.0f,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current
    Surface(
        onClick = onClick,
        shape = shape,
        color = when {
            isAccent -> tokens.accent
            isNumber -> tokens.key
            else -> tokens.fnKey
        },
        modifier = Modifier
            .weight(weight)
            .height(height)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = fontFamily,
                fontSize = if (isNumber) (22f * fontScale).sp else if (label.length > 2) (13f * fontScale).sp else (18f * fontScale).sp,
                fontWeight = if (isNumber) fontWeight else FontWeight.SemiBold,
                color = when {
                    isAccent -> tokens.onAccent
                    isNumber -> colors.onSurface
                    else -> tokens.ink
                }
            )
        }
    }
}
