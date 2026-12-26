package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.KeyboardFieldType
import com.example.ui.theme.LocalLumina
import kotlin.math.roundToInt

/**
 * Active floating key popup / slide-to-select tray state.
 */
internal data class KeyPopupOverlayState(
    val primaryLabel: String,
    val options: List<String> = emptyList(),
    val selectedOptionIndex: Int = 0,
    val isTrayExpanded: Boolean = false,
    val centerXInRoot: Float = 0f,
    val topYInRoot: Float = 0f,
    val ownerId: Any? = null
)

/** Chỉ đóng khung xem trước nếu chính phím đang giữ quyền sở hữu yêu cầu đóng. */
internal fun dismissPopupIfOwner(
    current: KeyPopupOverlayState?,
    ownerId: Any
): KeyPopupOverlayState? = if (current?.ownerId === ownerId) null else current

/**
 * Shared exact tray layout geometry so the touch tracker and rendered overlay
 * agree 1:1 on every pixel (including left/right screen-edge clamping).
 */
internal data class PopupTrayMetrics(
    val localX: Float,
    val widthPx: Float,
    val itemWidthPx: Float,
    val renderedItemWidthPx: Float,
    val horizontalPaddingPx: Float,
    val defaultIndex: Int
)

internal fun computePopupTrayMetricsPx(
    options: List<String>,
    centerXInRoot: Float,
    containerLeftInRoot: Float,
    containerWidthPx: Float,
    desiredItemWidthPx: Float,
    gapPx: Float,
    hPadPx: Float,
    marginPx: Float
): PopupTrayMetrics {
    if (options.isEmpty()) {
        return PopupTrayMetrics(0f, 0f, 1f, 1f, 0f, 0)
    }
    val availableTotalWidth = (containerWidthPx - marginPx * 2f).coerceAtLeast(64f)
    val fixedOverhead = ((options.size - 1) * gapPx) + (hPadPx * 2f)
    val maxPerItemPx = ((availableTotalWidth - fixedOverhead) / options.size).coerceAtLeast(18f)
    val clampedItemPx = minOf(desiredItemWidthPx, maxPerItemPx)

    val totalWidthPx = (options.size * clampedItemPx) + fixedOverhead
    val maxX = (containerWidthPx - totalWidthPx - marginPx).coerceAtLeast(marginPx)
    val desiredX = centerXInRoot - containerLeftInRoot - totalWidthPx / 2f
    val clampedX = desiredX.coerceIn(marginPx, maxX)

    val relativeKeyX = (centerXInRoot - containerLeftInRoot) - clampedX - hPadPx
    val stride = (clampedItemPx + gapPx).coerceAtLeast(1f)
    val defaultIdx = (relativeKeyX / stride).toInt().coerceIn(0, options.lastIndex)

    return PopupTrayMetrics(
        localX = clampedX,
        widthPx = totalWidthPx,
        itemWidthPx = stride,
        renderedItemWidthPx = clampedItemPx,
        horizontalPaddingPx = hPadPx,
        defaultIndex = defaultIdx
    )
}

internal fun computePopupTrayMetrics(
    options: List<String>,
    centerXInRoot: Float,
    containerLeftInRoot: Float,
    containerWidthPx: Float,
    density: Density
): PopupTrayMetrics {
    if (options.isEmpty()) {
        return PopupTrayMetrics(0f, 0f, 1f, 1f, 0f, 0)
    }
    val hasWide = options.any { it.length > 2 }
    val itemWidthDp = if (hasWide) 52.dp else 36.dp
    return computePopupTrayMetricsPx(
        options = options,
        centerXInRoot = centerXInRoot,
        containerLeftInRoot = containerLeftInRoot,
        containerWidthPx = containerWidthPx,
        desiredItemWidthPx = with(density) { itemWidthDp.toPx() },
        gapPx = with(density) { 2.dp.toPx() },
        hPadPx = with(density) { 6.dp.toPx() },
        marginPx = with(density) { 4.dp.toPx() }
    )
}

internal fun resolveTrayOptionIndex(
    metrics: PopupTrayMetrics,
    optionCount: Int,
    fingerXInRoot: Float,
    containerLeftInRoot: Float
): Int {
    if (optionCount <= 1) return 0
    val relX = (fingerXInRoot - containerLeftInRoot) - metrics.localX - metrics.horizontalPaddingPx
    return (relX / metrics.itemWidthPx).toInt().coerceIn(0, optionCount - 1)
}

/**
 * long-press character, Vietnamese vowel, number fraction/math, and domain trays.
 */
internal object PopupTrays {

    private val LETTER_TRAYS: Map<String, List<String>> = mapOf(
        "a" to listOf("ă", "â", "á", "à", "ả", "ã", "ạ"),
        "e" to listOf("ê", "é", "è", "ẻ", "ẽ", "ẹ"),
        "o" to listOf("ô", "ơ", "ó", "ò", "ỏ", "õ", "ọ"),
        "u" to listOf("ư", "ú", "ù", "ủ", "ũ", "ụ"),
        "i" to listOf("í", "ì", "ỉ", "ĩ", "ị"),
        "y" to listOf("ý", "ỳ", "ỷ", "ỹ", "ỵ"),
        "d" to listOf("đ", "ð"),
        "c" to listOf("ç", "ć", "č"),
        "n" to listOf("ñ", "ń"),
        "s" to listOf("ß", "ś", "š"),
        "z" to listOf("ž", "ź"),
        "0" to listOf("°", "∅", "⁰"),
        "1" to listOf("¹", "½", "⅓", "¼", "⅛"),
        "2" to listOf("²", "⅔"),
        "3" to listOf("³", "¾", "⅜"),
        "4" to listOf("⁴"),
        "5" to listOf("⁵", "⅝"),
        "6" to listOf("⁶"),
        "7" to listOf("⁷", "⅞"),
        "8" to listOf("⁸", "∞"),
        "9" to listOf("⁹"),
        "+" to listOf("±"),
        "=" to listOf("≠", "≈", "≤", "≥"),
        "%" to listOf("‰"),
        "-" to listOf("–", "—", "_"),
        "₫" to listOf("$", "€", "£", "¥", "₩")
    )

    private val PUNCT_TRAY = listOf("!", "?", ",", ";", ":", "...", "'", "\"", "@", "#", "/", "-")
    private val DOMAIN_TRAY = listOf(".com", ".vn", ".com.vn", ".net", ".org", ".edu.vn")

    fun optionsFor(
        rawKey: String,
        secondaryHint: String?,
        isShifted: Boolean,
        fieldType: KeyboardFieldType
    ): List<String> {
        if (rawKey == ".") {
            return when (fieldType) {
                KeyboardFieldType.EMAIL, KeyboardFieldType.URI -> DOMAIN_TRAY
                else -> PUNCT_TRAY
            }
        }
        val lower = rawKey.lowercase()
        val extras = LETTER_TRAYS[lower]
        return buildList {
            if (!secondaryHint.isNullOrBlank()) {
                add(secondaryHint)
            }
            if (extras != null) {
                extras.forEach { opt ->
                    val mapped = if (isShifted && opt.length == 1 && opt[0].isLetter()) {
                        opt.uppercase()
                    } else {
                        opt
                    }
                    if (mapped !in this) add(mapped)
                }
            }
        }
    }
}

@Composable
internal fun KeyPopupOverlay(
    state: KeyPopupOverlayState,
    containerLeftInRoot: Float,
    containerTopInRoot: Float,
    containerWidthPx: Float,
    scale: Float = 1f
) {
    val density = LocalDensity.current
    val colors = MaterialTheme.colorScheme
    val tokens = LocalLumina.current

    if (!state.isTrayExpanded || state.options.isEmpty()) {
        // Crisp single-key press preview pill
        val pillWidthPx = with(density) { 48.dp.toPx() } * scale
        val keyTop = state.topYInRoot - containerTopInRoot
        // Hàng trên cùng không đủ chỗ cho ô 54 dp: ô thấp lại chứ không chui ra ngoài cửa sổ.
        val pillHeightPx = with(density) { (keyTop - 4.dp.toPx()).coerceIn(40.dp.toPx(), 54.dp.toPx() * scale.coerceAtLeast(0.75f)) }
        val localX = (state.centerXInRoot - containerLeftInRoot - pillWidthPx / 2f)
            .coerceIn(4f, (containerWidthPx - pillWidthPx - 4f).coerceAtLeast(4f))
        val localY = (keyTop - pillHeightPx - with(density) { 4.dp.toPx() }).coerceAtLeast(0f)

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.surface,
            shadowElevation = if (tokens.lite) 1.dp else 4.dp,
            modifier = Modifier
                .zIndex(80f)
                .offset { IntOffset(localX.roundToInt(), localY.roundToInt()) }
                .widthIn(min = 48.dp * scale)
                .height(with(density) { pillHeightPx.toDp() })
                .testTag("key_popup")
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = state.primaryLabel,
                    fontSize = (26f * scale).coerceAtMost(with(density) { pillHeightPx.toDp().value } * 0.62f).sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurface
                )
            }
        }
    } else {
        // Authentic 1:1 finger-tracked horizontal slide-to-select tray
        val metrics = computePopupTrayMetrics(
            options = state.options,
            centerXInRoot = state.centerXInRoot,
            containerLeftInRoot = containerLeftInRoot,
            containerWidthPx = containerWidthPx,
            density = density
        )
        val itemWidthDp = with(density) { metrics.renderedItemWidthPx.toDp() }
        val isCompactItem = itemWidthDp < 30.dp
        val trayHeightPx = with(density) { 48.dp.toPx() }
        val localY = (state.topYInRoot - containerTopInRoot - trayHeightPx - with(density) { 8.dp.toPx() })
            .coerceAtLeast(0f)

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.surface,
            shadowElevation = if (tokens.lite) 1.dp else 4.dp,
            modifier = Modifier
                .zIndex(90f)
                .offset { IntOffset(metrics.localX.roundToInt(), localY.roundToInt()) }
                .height(48.dp)
                .testTag("key_popup")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                state.options.forEachIndexed { idx, option ->
                    val selected = idx == state.selectedOptionIndex
                    Box(
                        modifier = Modifier
                            .width(itemWidthDp)
                            .height(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) colors.primary else colors.surface.copy(alpha = 0f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option,
                            fontSize = when {
                                option.length > 2 -> if (isCompactItem) 11.sp else 13.sp
                                isCompactItem -> 15.sp
                                else -> 19.sp
                            },
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) colors.onPrimary else colors.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
