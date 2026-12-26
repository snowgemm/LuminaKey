package com.example.ui.theme

import android.content.Context
import androidx.core.content.res.ResourcesCompat
import java.util.concurrent.ConcurrentHashMap
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CustomFontStore
import com.example.data.KeyFontStyle

/** Mọi font trong res/font đều đủ 134 chữ có dấu. Font chỉ nạp khi được dùng. */
val BeVietnamProFontFamily by lazy {
    FontFamily(
        Font(R.font.be_vietnam_pro_regular, FontWeight.Normal),
        Font(R.font.be_vietnam_pro_medium, FontWeight.Medium),
        Font(R.font.be_vietnam_pro_semibold, FontWeight.SemiBold),
        Font(R.font.be_vietnam_pro_bold, FontWeight.Bold)
    )
}
/** Tệp font của từng kiểu: nét thường, rồi nét đậm nếu có. Rỗng là font máy hoặc font riêng. */
internal fun KeyFontStyle.files(): IntArray = when (this) {
    KeyFontStyle.BE_VIETNAM -> intArrayOf(R.font.be_vietnam_pro_regular, R.font.be_vietnam_pro_semibold)
    KeyFontStyle.ROBOTO, KeyFontStyle.CUSTOM_UPLOADED -> intArrayOf()
    KeyFontStyle.LEXEND -> intArrayOf(R.font.lexend_regular, R.font.lexend_semibold)
    KeyFontStyle.INTER -> intArrayOf(R.font.inter_regular, R.font.inter_semibold)
    KeyFontStyle.PLUS_JAKARTA_SANS -> intArrayOf(R.font.plus_jakarta_sans_regular, R.font.plus_jakarta_sans_semibold)
    KeyFontStyle.MANROPE -> intArrayOf(R.font.manrope_regular, R.font.manrope_semibold)
    KeyFontStyle.BARLOW -> intArrayOf(R.font.barlow_regular, R.font.barlow_semibold)
    KeyFontStyle.SIGNIKA -> intArrayOf(R.font.signika_regular, R.font.signika_semibold)
    KeyFontStyle.NUNITO -> intArrayOf(R.font.nunito_regular, R.font.nunito_semibold)
    KeyFontStyle.QUICKSAND -> intArrayOf(R.font.quicksand_regular, R.font.quicksand_semibold)
    KeyFontStyle.COMFORTAA -> intArrayOf(R.font.comfortaa_regular, R.font.comfortaa_semibold)
    KeyFontStyle.BALOO_2 -> intArrayOf(R.font.baloo_2_regular, R.font.baloo_2_semibold)
    KeyFontStyle.MONTSERRAT -> intArrayOf(R.font.montserrat_regular, R.font.montserrat_semibold)
    KeyFontStyle.RALEWAY -> intArrayOf(R.font.raleway_regular, R.font.raleway_semibold)
    KeyFontStyle.JOSEFIN_SANS -> intArrayOf(R.font.josefin_sans_regular, R.font.josefin_sans_semibold)
    KeyFontStyle.EXO_2 -> intArrayOf(R.font.exo_2_regular, R.font.exo_2_semibold)
    KeyFontStyle.SPACE_GROTESK -> intArrayOf(R.font.space_grotesk_regular, R.font.space_grotesk_semibold)
    KeyFontStyle.OSWALD -> intArrayOf(R.font.oswald_regular, R.font.oswald_semibold)
    KeyFontStyle.LORA -> intArrayOf(R.font.lora_regular, R.font.lora_semibold)
    KeyFontStyle.BITTER -> intArrayOf(R.font.bitter_regular, R.font.bitter_semibold)
    KeyFontStyle.PLAYFAIR_DISPLAY -> intArrayOf(R.font.playfair_display_regular, R.font.playfair_display_semibold)
    KeyFontStyle.ROBOTO_SLAB -> intArrayOf(R.font.roboto_slab_regular, R.font.roboto_slab_semibold)
    KeyFontStyle.DANCING_SCRIPT -> intArrayOf(R.font.dancing_script_regular, R.font.dancing_script_semibold)
    KeyFontStyle.MALI -> intArrayOf(R.font.mali_regular, R.font.mali_semibold)
    KeyFontStyle.JETBRAINS_MONO -> intArrayOf(R.font.jetbrains_mono_regular, R.font.jetbrains_mono_semibold)
    KeyFontStyle.PACIFICO -> intArrayOf(R.font.pacifico_regular)
    KeyFontStyle.PATRICK_HAND -> intArrayOf(R.font.patrick_hand_regular)
    KeyFontStyle.VT323 -> intArrayOf(R.font.vt323_regular)
    KeyFontStyle.BUNGEE -> intArrayOf(R.font.bungee_regular)
    KeyFontStyle.ITIM -> intArrayOf(R.font.itim_regular)
    KeyFontStyle.DELA_GOTHIC_ONE -> intArrayOf(R.font.dela_gothic_one_regular)
    KeyFontStyle.LOBSTER -> intArrayOf(R.font.lobster_regular)
}

private val families = ConcurrentHashMap<KeyFontStyle, FontFamily>()

fun resolveKeyFontFamily(styleRaw: String, customFontPath: String = ""): FontFamily = runCatching {
    if (customFontPath.isNotBlank()) {
        CustomFontStore.loadFontFamily(customFontPath)?.let { return@runCatching it }
    }
    when (val style = KeyFontStyle.fromRaw(styleRaw)) {
        KeyFontStyle.BE_VIETNAM, KeyFontStyle.CUSTOM_UPLOADED -> BeVietnamProFontFamily
        KeyFontStyle.ROBOTO -> FontFamily.Default
        else -> families.getOrPut(style) {
            val files = style.files()
            if (files.isEmpty()) FontFamily.Default
            else FontFamily(files.mapIndexed { i, file -> Font(file, if (i == 0) FontWeight.Normal else FontWeight.SemiBold) })
        }
    }
}.getOrDefault(FontFamily.Default)

/** Đọc tệp font trước, ngoài luồng chính, để lúc vẽ chữ hiện ra ngay. */
fun warmKeyFont(context: Context, styleRaw: String, customFontPath: String = "") {
    if (customFontPath.isNotBlank() && CustomFontStore.loadFontFamily(customFontPath) != null) return
    KeyFontStyle.fromRaw(styleRaw).files().forEach { file -> runCatching { ResourcesCompat.getFont(context, file) } }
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
