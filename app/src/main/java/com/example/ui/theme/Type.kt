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

private fun singleWeightFamily(resId: Int): FontFamily = FontFamily(
    Font(resId, FontWeight.Light),
    Font(resId, FontWeight.Normal),
    Font(resId, FontWeight.Medium),
    Font(resId, FontWeight.SemiBold),
    Font(resId, FontWeight.Bold)
)

/**
 * Lazy-loaded 24 bundled Vietnamese Google Fonts.
 * Only the active font is loaded into RAM at IME startup, minimizing memory
 * usage on low-RAM Android devices.
 */
val BeVietnamProFontFamily by lazy { singleWeightFamily(R.font.be_vietnam_pro) }
val RobotoFontFamily by lazy { singleWeightFamily(R.font.roboto) }
val InterFontFamily by lazy { singleWeightFamily(R.font.inter) }
val PlusJakartaSansFontFamily by lazy { singleWeightFamily(R.font.plus_jakarta_sans) }
val NotoSansFontFamily by lazy { singleWeightFamily(R.font.noto_sans) }
val OpenSansFontFamily by lazy { singleWeightFamily(R.font.open_sans) }
val SourceSans3FontFamily by lazy { singleWeightFamily(R.font.source_sans_3) }
val IbmPlexSansFontFamily by lazy { singleWeightFamily(R.font.ibm_plex_sans) }

val NunitoFontFamily by lazy { singleWeightFamily(R.font.nunito) }
val QuicksandFontFamily by lazy { singleWeightFamily(R.font.quicksand) }
val OutfitFontFamily by lazy { singleWeightFamily(R.font.outfit) }
val LexendFontFamily by lazy { singleWeightFamily(R.font.lexend) }
val Baloo2FontFamily by lazy { singleWeightFamily(R.font.baloo_2) }
val FredokaFontFamily by lazy { singleWeightFamily(R.font.fredoka) }

val ManropeFontFamily by lazy { singleWeightFamily(R.font.manrope) }
val MontserratFontFamily by lazy { singleWeightFamily(R.font.montserrat) }
val SpaceGroteskFontFamily by lazy { singleWeightFamily(R.font.space_grotesk) }
val JosefinSansFontFamily by lazy { singleWeightFamily(R.font.josefin_sans) }
val ComfortaaFontFamily by lazy { singleWeightFamily(R.font.comfortaa) }

val PlayfairDisplayFontFamily by lazy { singleWeightFamily(R.font.playfair_display) }
val MerriweatherFontFamily by lazy { singleWeightFamily(R.font.merriweather) }
val LoraFontFamily by lazy { singleWeightFamily(R.font.lora) }

val JetBrainsMonoFontFamily by lazy { singleWeightFamily(R.font.jetbrains_mono) }
val FiraCodeFontFamily by lazy { singleWeightFamily(R.font.fira_code) }

fun resolveKeyFontFamily(styleRaw: String, customFontPath: String = ""): FontFamily {
    if (customFontPath.isNotBlank()) {
        CustomFontStore.loadFontFamily(customFontPath)?.let { return it }
    }
    return when (KeyFontStyle.fromRaw(styleRaw)) {
        KeyFontStyle.BE_VIETNAM -> BeVietnamProFontFamily
        KeyFontStyle.ROBOTO -> RobotoFontFamily
        KeyFontStyle.INTER -> InterFontFamily
        KeyFontStyle.PLUS_JAKARTA -> PlusJakartaSansFontFamily
        KeyFontStyle.NOTO_SANS -> NotoSansFontFamily
        KeyFontStyle.OPEN_SANS -> OpenSansFontFamily
        KeyFontStyle.SOURCE_SANS_3 -> SourceSans3FontFamily
        KeyFontStyle.IBM_PLEX_SANS -> IbmPlexSansFontFamily
        KeyFontStyle.NUNITO -> NunitoFontFamily
        KeyFontStyle.QUICKSAND -> QuicksandFontFamily
        KeyFontStyle.OUTFIT -> OutfitFontFamily
        KeyFontStyle.LEXEND -> LexendFontFamily
        KeyFontStyle.BALOO_2 -> Baloo2FontFamily
        KeyFontStyle.FREDOKA -> FredokaFontFamily
        KeyFontStyle.MANROPE -> ManropeFontFamily
        KeyFontStyle.MONTSERRAT -> MontserratFontFamily
        KeyFontStyle.SPACE_GROTESK -> SpaceGroteskFontFamily
        KeyFontStyle.JOSEFIN_SANS -> JosefinSansFontFamily
        KeyFontStyle.COMFORTAA -> ComfortaaFontFamily
        KeyFontStyle.PLAYFAIR -> PlayfairDisplayFontFamily
        KeyFontStyle.MERRIWEATHER -> MerriweatherFontFamily
        KeyFontStyle.LORA -> LoraFontFamily
        KeyFontStyle.JETBRAINS_MONO -> JetBrainsMonoFontFamily
        KeyFontStyle.FIRA_CODE -> FiraCodeFontFamily
        KeyFontStyle.CUSTOM_UPLOADED -> BeVietnamProFontFamily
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
