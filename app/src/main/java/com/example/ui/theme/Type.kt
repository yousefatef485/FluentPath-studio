package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ArabicFontOption
import com.example.data.EnglishFontOption

// 6 Bundled Offline Arabic Fonts
val CairoFamily = FontFamily(Font(R.font.cairo, FontWeight.Normal), Font(R.font.cairo, FontWeight.Bold))
val AmiriFamily = FontFamily(Font(R.font.amiri, FontWeight.Normal), Font(R.font.amiri, FontWeight.Bold))
val TajawalFamily = FontFamily(Font(R.font.tajawal, FontWeight.Normal), Font(R.font.tajawal, FontWeight.Bold))
val IbmPlexArabicFamily = FontFamily(Font(R.font.ibm_plex_sans_arabic, FontWeight.Normal), Font(R.font.ibm_plex_sans_arabic, FontWeight.Bold))
val NotoKufiFamily = FontFamily(Font(R.font.noto_kufi_arabic, FontWeight.Normal), Font(R.font.noto_kufi_arabic, FontWeight.Bold))
val ReadexProFamily = FontFamily(Font(R.font.readex_pro, FontWeight.Normal), Font(R.font.readex_pro, FontWeight.Bold))

// 6 Bundled Offline English Fonts
val InterFamily = FontFamily(Font(R.font.inter, FontWeight.Normal), Font(R.font.inter, FontWeight.Bold))
val MerriweatherFamily = FontFamily(Font(R.font.merriweather, FontWeight.Normal), Font(R.font.merriweather, FontWeight.Bold))
val LoraFamily = FontFamily(Font(R.font.lora, FontWeight.Normal), Font(R.font.lora, FontWeight.Bold))
val AtkinsonFamily = FontFamily(Font(R.font.atkinson_hyperlegible, FontWeight.Normal), Font(R.font.atkinson_hyperlegible, FontWeight.Bold))
val PlusJakartaFamily = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal), Font(R.font.plus_jakarta_sans, FontWeight.Bold))
val JetBrainsMonoFamily = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal), Font(R.font.jetbrains_mono, FontWeight.Bold))

fun arabicFontFamilyFor(option: ArabicFontOption): FontFamily = when (option) {
    ArabicFontOption.CAIRO -> CairoFamily
    ArabicFontOption.AMIRI -> AmiriFamily
    ArabicFontOption.TAJAWAL -> TajawalFamily
    ArabicFontOption.IBM_PLEX_ARABIC -> IbmPlexArabicFamily
    ArabicFontOption.NOTO_KUFI -> NotoKufiFamily
    ArabicFontOption.READEX_PRO -> ReadexProFamily
}

fun englishFontFamilyFor(option: EnglishFontOption): FontFamily = when (option) {
    EnglishFontOption.INTER -> InterFamily
    EnglishFontOption.MERRIWEATHER -> MerriweatherFamily
    EnglishFontOption.LORA -> LoraFamily
    EnglishFontOption.ATKINSON -> AtkinsonFamily
    EnglishFontOption.PLUS_JAKARTA -> PlusJakartaFamily
    EnglishFontOption.JETBRAINS_MONO -> JetBrainsMonoFamily
}

data class FluentTypographyConfig(
    val arabicFontFamily: FontFamily = CairoFamily,
    val englishFontFamily: FontFamily = PlusJakartaFamily,
    val fontScale: Float = 1.0f,
    val readerFontSizeSp: Int = 17,
    val lineHeightMultiplier: Float = 1.45f,
    val showIpa: Boolean = true,
    val challengeMode: Boolean = false,
    val isArabicUi: Boolean = false
)

val LocalFluentTypographyConfig = staticCompositionLocalOf { FluentTypographyConfig() }

fun buildFluentTypography(
    uiFamily: FontFamily,
    scale: Float,
    lineMult: Float
): Typography {
    fun s(base: Float) = (base * scale).sp
    fun lh(base: Float) = (base * scale * lineMult).sp
    return Typography(
        displaySmall = TextStyle(fontFamily = uiFamily, fontWeight = FontWeight.Bold, fontSize = s(30f), lineHeight = lh(30f)),
        headlineLarge = TextStyle(fontFamily = uiFamily, fontWeight = FontWeight.Bold, fontSize = s(26f), lineHeight = lh(26f)),
        headlineMedium = TextStyle(fontFamily = uiFamily, fontWeight = FontWeight.Bold, fontSize = s(22f), lineHeight = lh(22f)),
        headlineSmall = TextStyle(fontFamily = uiFamily, fontWeight = FontWeight.SemiBold, fontSize = s(19f), lineHeight = lh(19f)),
        titleLarge = TextStyle(fontFamily = uiFamily, fontWeight = FontWeight.Bold, fontSize = s(18f), lineHeight = lh(18f)),
        titleMedium = TextStyle(fontFamily = uiFamily, fontWeight = FontWeight.SemiBold, fontSize = s(16f), lineHeight = lh(16f)),
        titleSmall = TextStyle(fontFamily = uiFamily, fontWeight = FontWeight.SemiBold, fontSize = s(14f), lineHeight = lh(14f)),
        bodyLarge = TextStyle(fontFamily = uiFamily, fontWeight = FontWeight.Normal, fontSize = s(16f), lineHeight = lh(16f)),
        bodyMedium = TextStyle(fontFamily = uiFamily, fontWeight = FontWeight.Normal, fontSize = s(14f), lineHeight = lh(14f)),
        bodySmall = TextStyle(fontFamily = uiFamily, fontWeight = FontWeight.Normal, fontSize = s(12.5f), lineHeight = lh(12.5f)),
        labelLarge = TextStyle(fontFamily = uiFamily, fontWeight = FontWeight.SemiBold, fontSize = s(14f), lineHeight = s(20f)),
        labelMedium = TextStyle(fontFamily = uiFamily, fontWeight = FontWeight.SemiBold, fontSize = s(12f), lineHeight = s(16f)),
        labelSmall = TextStyle(fontFamily = uiFamily, fontWeight = FontWeight.Medium, fontSize = s(11f), lineHeight = s(14f))
    )
}

val ArabicTitleStyle = TextStyle(
    fontFamily = CairoFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 17.sp,
    lineHeight = 26.sp
)

val ArabicBodyStyle = TextStyle(
    fontFamily = CairoFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    lineHeight = 24.sp
)

val PhoneticTextStyle = TextStyle(
    fontFamily = JetBrainsMonoFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 13.sp,
    lineHeight = 18.sp
)
