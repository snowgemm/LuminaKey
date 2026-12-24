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
    1 -> FontWeight.Medium
    2 -> FontWeight.SemiBold
    else -> FontWeight.Bold
}

private fun style(family: FontFamily, weight: FontWeight, size: Float, line: Float) =
    TextStyle(fontFamily = family, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

/** Dòng cao từ 1,4 lần cỡ chữ vì tiếng Việt có dấu chồng. */
fun buildLuminaTypography(family: FontFamily = BeVietnamProFontFamily): Typography = Typography(
    displaySmall = style(family, FontWeight.Bold, 34f, 48f).copy(letterSpacing = (-1).sp),
    headlineMedium = style(family, FontWeight.Bold, 28f, 40f).copy(letterSpacing = (-0.6).sp),
    headlineSmall = style(family, FontWeight.Bold, 22f, 32f),
    titleLarge = style(family, FontWeight.SemiBold, 17f, 25f),
    titleMedium = style(family, FontWeight.Medium, 16f, 23f),
    titleSmall = style(family, FontWeight.Medium, 15f, 21f),
    bodyLarge = style(family, FontWeight.Normal, 16f, 24f),
    bodyMedium = style(family, FontWeight.Normal, 15f, 22f),
    bodySmall = style(family, FontWeight.Normal, 13.5f, 19f),
    labelLarge = style(family, FontWeight.Medium, 14.5f, 21f),
    labelMedium = style(family, FontWeight.Medium, 13.5f, 19f),
    labelSmall = style(family, FontWeight.Medium, 12.5f, 18f)
)
