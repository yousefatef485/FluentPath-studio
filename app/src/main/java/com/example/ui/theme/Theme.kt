package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.AppLanguageOption
import com.example.data.AppSettings
import com.example.data.ThemeMode

val FluentPathShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FluentPathTheme(
    settings: AppSettings = AppSettings(),
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val (colorScheme, isSchemeDark) = resolveColorScheme(settings.appTheme, useDark)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isSchemeDark
                controller.isAppearanceLightNavigationBars = !isSchemeDark
            }
        }
    }

    val config = LocalConfiguration.current
    val currentLocale = config.locales[0]
    val isArabicUi = when (settings.appLanguage) {
        AppLanguageOption.ARABIC -> true
        AppLanguageOption.ENGLISH -> false
        AppLanguageOption.SYSTEM -> currentLocale?.language?.startsWith("ar", ignoreCase = true) == true
    }
    val layoutDirection = if (isArabicUi) LayoutDirection.Rtl else LayoutDirection.Ltr

    val arabicFamily = arabicFontFamilyFor(settings.arabicFont)
    val englishFamily = englishFontFamilyFor(settings.englishFont)
    val primaryUiFamily = if (isArabicUi) arabicFamily else englishFamily

    val typoConfig = FluentTypographyConfig(
        arabicFontFamily = arabicFamily,
        englishFontFamily = englishFamily,
        fontScale = settings.fontSizePreset.scale,
        readerFontSizeSp = settings.readerFontSizeSp,
        lineHeightMultiplier = settings.lineSpacingPreset.multiplier,
        showIpa = settings.showIpa,
        challengeMode = settings.challengeMode,
        isArabicUi = isArabicUi
    )

    val typography = buildFluentTypography(
        uiFamily = primaryUiFamily,
        scale = settings.fontSizePreset.scale,
        lineMult = settings.lineSpacingPreset.multiplier
    )

    val shapeTheme = AppShapeTheme.fromId(settings.shapeTheme)

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalFluentTypographyConfig provides typoConfig,
        LocalAppShapeTheme provides shapeTheme
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapeTheme.resolveShapes(),
            content = content
        )
    }
}
