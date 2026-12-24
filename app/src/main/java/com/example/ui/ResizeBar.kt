package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.ChoiceChip
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SliderRow
import kotlin.math.abs
import kotlin.math.roundToInt

/** Thanh chỉnh chiều cao ngay trên hàng phím, để thấy phím đổi theo tay. */
@Composable
internal fun InlineResizeBar(
    currentScale: Float,
    bottomLiftDp: Int = 0,
    onScaleChange: (Float) -> Unit,
    onBottomLiftChange: (Int) -> Unit = {},
    onDone: () -> Unit,
    showBottomLift: Boolean = true
) {
    val lift = bottomLiftDp.coerceIn(0, 56)
    Column(Modifier.fillMaxWidth().testTag("gboard_inline_resize_bar")) {
        SliderRow(
            title = "Chiều cao phím",
            value = currentScale.coerceIn(0.8f, 1.3f),
            range = 0.8f..1.3f,
            valueLabel = "${(currentScale * 100).roundToInt()}%",
            onValueChange = onScaleChange
        )
        if (showBottomLift) {
            SliderRow(
                title = "Nâng đáy",
                value = lift.toFloat(),
                range = 0f..56f,
                valueLabel = "$lift",
                onValueChange = { onBottomLiftChange(it.roundToInt()) }
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Thấp" to 0.85f, "Vừa" to 1.0f, "Cao" to 1.2f).forEach { (title, preset) ->
                ChoiceChip(title, abs(currentScale - preset) < 0.04f, { onScaleChange(preset) })
            }
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            PrimaryButton("Xong", onDone)
        }
    }
}
