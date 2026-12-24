package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CustomFontStore
import com.example.data.KeyFontStyle

private fun twoWeightFamily(regular: Int, semibold: Int): FontFamily = FontFamily(
    Font(regular, FontWeight.Normal),
    Font(semibold, FontWeight.SemiBold)
)

/** Mọi font trong res/font đều đủ 134 chữ có dấu. Font chỉ nạp khi được dùng. */
val BeVietnamProFontFamily by lazy {
    FontFamily(
        Font(R.font.be_vietnam_pro_regular, FontWeight.Normal),
        Font(R.font.be_vietnam_pro_medium, FontWeight.Medium),
        Font(R.font.be_vietnam_pro_semibold, FontWeight.SemiBold),
        Font(R.font.be_vietnam_pro_bold, FontWeight.Bold)
    )
}
private val LexendFontFamily by lazy { twoWeightFamily(R.font.lexend_regular, R.font.lexend_semibold) }
private val MontserratFontFamily by lazy { twoWeightFamily(R.font.montserrat_regular, R.font.montserrat_semibold) }
private val NunitoFontFamily by lazy { twoWeightFamily(R.font.nunito_regular, R.font.nunito_semibold) }
private val Baloo2FontFamily by lazy { twoWeightFamily(R.font.baloo_2_regular, R.font.baloo_2_semibold) }
private val LoraFontFamily by lazy { twoWeightFamily(R.font.lora_regular, R.font.lora_semibold) }
private val JetBrainsMonoFontFamily by lazy { twoWeightFamily(R.font.jetbrains_mono_regular, R.font.jetbrains_mono_semibold) }

fun resolveKeyFontFamily(styleRaw: String, customFontPath: String = ""): FontFamily {
    if (customFontPath.isNotBlank()) {
        CustomFontStore.loadFontFamily(customFontPath)?.let { return it }
    }
    return when (KeyFontStyle.fromRaw(styleRaw)) {
        KeyFontStyle.BE_VIETNAM, KeyFontStyle.CUSTOM_UPLOADED -> BeVietnamProFontFamily
        KeyFontStyle.ROBOTO -> FontFamily.Default
        KeyFontStyle.LEXEND -> LexendFontFamily
        KeyFontStyle.MONTSERRAT -> MontserratFontFamily
        KeyFontStyle.NUNITO -> NunitoFontFamily
        KeyFontStyle.BALOO_2 -> Baloo2FontFamily
        KeyFontStyle.LORA -> LoraFontFamily
        KeyFontStyle.JETBRAINS_MONO -> JetBrainsMonoFontFamily
    }
}

fun resolveKeyFontWeight(level: Int): FontWeight = when (level.coerceIn(0, 3)) {
    0 -> FontWeight.Light
    1 -> FontWeight.Normal
    2 -> FontWeight.SemiBold
    else -> FontWeight.Bold
}

/**
 * Unified dynamic Material 3 Typography built from the active keyboard/app font.
 * Eliminates the legacy JetBrainsMono clash on labelSmall ("Công cụ nhanh", chips, badges).
 */
fun buildLuminaTypography(fontFamily: FontFamily = BeVietnamProFontFamily): Typography = Typography(
    displaySmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 23.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 26.sp
    ),
    titleLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

val LuminaTypography: Typography by lazy { buildLuminaTypography(BeVietnamProFontFamily) }
