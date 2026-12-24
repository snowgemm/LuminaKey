package com.example.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalLiquidGlass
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
    actionCornerRadius: Dp = 24.dp,
    fontFamily: FontFamily = FontFamily.SansSerif,
    fontWeight: FontWeight = FontWeight.Medium,
    fontScale: Float = 1.0f,
    customTextColor: Color? = null,
    onSymbol: (String) -> Unit,
    onSpace: () -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit,
    onClose: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    val numShape = RoundedCornerShape(cornerRadius)
    val actionShape = if (actionCornerRadius >= 24.dp) RoundedCornerShape(50) else RoundedCornerShape(actionCornerRadius)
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
            NumpadKey("1", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale, customTextColor = customTextColor) { onSymbol("1") }
            NumpadKey("2", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale, customTextColor = customTextColor) { onSymbol("2") }
            NumpadKey("3", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale, customTextColor = customTextColor) { onSymbol("3") }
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
            NumpadKey("4", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale, customTextColor = customTextColor) { onSymbol("4") }
            NumpadKey("5", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale, customTextColor = customTextColor) { onSymbol("5") }
            NumpadKey("6", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale, customTextColor = customTextColor) { onSymbol("6") }
            NumpadKey("␣", rowHeight, numShape, isNumber = false, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale) { onSpace() }
        }
        // Row 3: [ 7 ] [ 8 ] [ 9 ] [ ⌫ ]
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NumpadKey("7", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale, customTextColor = customTextColor) { onSymbol("7") }
            NumpadKey("8", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale, customTextColor = customTextColor) { onSymbol("8") }
            NumpadKey("9", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale, customTextColor = customTextColor) { onSymbol("9") }
            Surface(
                shape = numShape,
                color = if (isBackspacePressed) colors.primary.copy(alpha = 0.24f) else glass.keyActionSurface,
                border = BorderStroke(1.dp, glass.specularBorderTop),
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
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Xóa",
                        tint = glass.keyActionContent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        // Row 4: [ ABC ] [ 0 ] [ . (,) ] [ ↵ ] — 0 dead-center under 8!
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NumpadKey("ABC", rowHeight, actionShape, isNumber = false, fontFamily = fontFamily, fontWeight = FontWeight.SemiBold, fontScale = fontScale) { onClose() }
            NumpadKey("0", rowHeight, numShape, isNumber = true, fontFamily = fontFamily, fontWeight = fontWeight, fontScale = fontScale, customTextColor = customTextColor) { onSymbol("0") }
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
                shape = actionShape,
                color = colors.primary,
                modifier = Modifier
                    .weight(1f)
                    .height(rowHeight)
                    .testTag("numpad_enter")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardReturn,
                        contentDescription = "Xác nhận",
                        tint = colors.onPrimary,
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
    val glass = LocalLiquidGlass.current
    Surface(
        shape = shape,
        color = glass.keyActionSurface,
        border = BorderStroke(1.dp, glass.specularBorderTop),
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
                color = glass.keyActionContent.copy(alpha = 0.55f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 8.dp)
            )
            Text(
                text = primary,
                fontFamily = fontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = glass.keyActionContent,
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
    customTextColor: Color? = null,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val glass = LocalLiquidGlass.current
    Surface(
        onClick = onClick,
        shape = shape,
        color = when {
            isAccent -> colors.primary
            isNumber -> glass.keySurface
            else -> glass.keyActionSurface
        },
        border = BorderStroke(1.dp, glass.specularBorderTop),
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
                    isAccent -> colors.onPrimary
                    isNumber -> customTextColor ?: colors.onSurface
                    else -> glass.keyActionContent
                }
            )
        }
    }
}
