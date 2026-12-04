package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.example.data.AppThemeOption

// 1. Sky Blue (Primary Default Theme — Light & Dark variants)
val SkyLightColorScheme = lightColorScheme(
    primary = Color(0xFF0284C7),           // Sky 600
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0F2FE),  // Sky 100
    onPrimaryContainer = Color(0xFF0C4A6E),// Sky 900
    secondary = Color(0xFF0EA5E9),         // Sky 500
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFBAE6FD),
    onSecondaryContainer = Color(0xFF075985),
    tertiary = Color(0xFF0284C7),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    background = Color(0xFFF0F9FF),        // Soft Sky 50 tint
    onBackground = Color(0xFF0C2D48),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0C2D48),
    surfaceVariant = Color(0xFFE0F2FE),
    onSurfaceVariant = Color(0xFF335C7A),
    outline = Color(0xFF7DD3FC),
    outlineVariant = Color(0xFFBAE6FD),    // Sky 200 subtle borders
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

val SkyDarkColorScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),           // Sky 400
    onPrimary = Color(0xFF042235),
    primaryContainer = Color(0xFF075985),  // Sky 800
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF0EA5E9),
    onSecondary = Color(0xFF031926),
    secondaryContainer = Color(0xFF0C4A6E),
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF3A2400),
    tertiaryContainer = Color(0xFF451A03),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF06131E),        // Deep Sky Night
    onBackground = Color(0xFFE6F4FE),
    surface = Color(0xFF0B1F30),           // Dark Sky Cards
    onSurface = Color(0xFFE6F4FE),
    surfaceVariant = Color(0xFF122C42),
    onSurfaceVariant = Color(0xFF93C5FD),
    outline = Color(0xFF1E4E6E),
    outlineVariant = Color(0xFF163A54),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

// 2. Classic Light (Clean white & indigo)
val ClassicLightScheme = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = Color(0xFF0F766E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF134E4A),
    tertiary = Color(0xFFD97706),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFF94A3B8),
    outlineVariant = Color(0xFFE2E8F0)
)

// 3. Midnight OLED Dark (Pure black #000000 battery-saver)
val MidnightOledScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF001E2E),
    primaryContainer = Color(0xFF0C2D48),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFFA78BFA),
    onSecondary = Color(0xFF1E1042),
    secondaryContainer = Color(0xFF2E1065),
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = Color(0xFFD1FAE5),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF0A0A0A),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF141414),
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0xFF27272A),
    outlineVariant = Color(0xFF1F1F23)
)

// 4. Warm Sepia (Comfortable long reading)
val WarmSepiaScheme = lightColorScheme(
    primary = Color(0xFF9A3412),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFED7AA),
    onPrimaryContainer = Color(0xFF431407),
    secondary = Color(0xFF78716C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE7E5E4),
    onSecondaryContainer = Color(0xFF292524),
    tertiary = Color(0xFFB45309),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF451A03),
    background = Color(0xFFF7F1E5),
    onBackground = Color(0xFF3B281B),
    surface = Color(0xFFFDF8EE),
    onSurface = Color(0xFF3B281B),
    surfaceVariant = Color(0xFFEDE4D3),
    onSurfaceVariant = Color(0xFF6B5342),
    outline = Color(0xFFC2B29C),
    outlineVariant = Color(0xFFDFD3BE)
)

// 5. Royal Indigo (Deep navy & electric violet)
val RoyalIndigoScheme = darkColorScheme(
    primary = Color(0xFF8B5CF6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF3B1D8F),
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF0B1F3A),
    secondaryContainer = Color(0xFF1E3A8A),
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = Color(0xFFF472B6),
    onTertiary = Color(0xFF4A044E),
    tertiaryContainer = Color(0xFF701A75),
    onTertiaryContainer = Color(0xFFFCE7F3),
    background = Color(0xFF0B1026),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF131B3A),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E2952),
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF475569),
    outlineVariant = Color(0xFF2B386B)
)

// 6. Emerald Academy (Forest green & mint)
val EmeraldAcademyScheme = lightColorScheme(
    primary = Color(0xFF059669),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFF0D9488),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF134E4A),
    tertiary = Color(0xFFD97706),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    background = Color(0xFFF0FDF4),
    onBackground = Color(0xFF062C1E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF062C1E),
    surfaceVariant = Color(0xFFDCFCE7),
    onSurfaceVariant = Color(0xFF166534),
    outline = Color(0xFF6EE7B7),
    outlineVariant = Color(0xFFBBF7D0)
)

// 7. Ocean Breeze (Sky blue & teal)
val OceanBreezeScheme = lightColorScheme(
    primary = Color(0xFF0891B2),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCFFAFE),
    onPrimaryContainer = Color(0xFF164E63),
    secondary = Color(0xFF0284C7),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFF0D9488),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCCFBF1),
    onTertiaryContainer = Color(0xFF115E59),
    background = Color(0xFFECFEFF),
    onBackground = Color(0xFF083344),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF083344),
    surfaceVariant = Color(0xFFCFFAFE),
    onSurfaceVariant = Color(0xFF155E75),
    outline = Color(0xFF67E8F9),
    outlineVariant = Color(0xFFA5F3FC)
)

// 8. Sunset Amber (Warm charcoal & golden amber)
val SunsetAmberScheme = darkColorScheme(
    primary = Color(0xFFF59E0B),
    onPrimary = Color(0xFF2E1A00),
    primaryContainer = Color(0xFF78350F),
    onPrimaryContainer = Color(0xFFFEF3C7),
    secondary = Color(0xFFFB923C),
    onSecondary = Color(0xFF331400),
    secondaryContainer = Color(0xFF7C2D12),
    onSecondaryContainer = Color(0xFFFFEDD5),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF082F49),
    tertiaryContainer = Color(0xFF0C4A6E),
    onTertiaryContainer = Color(0xFFE0F2FE),
    background = Color(0xFF171412),
    onBackground = Color(0xFFFAF5F0),
    surface = Color(0xFF241F1B),
    onSurface = Color(0xFFFAF5F0),
    surfaceVariant = Color(0xFF322B26),
    onSurfaceVariant = Color(0xFFD6CFC7),
    outline = Color(0xFF57534E),
    outlineVariant = Color(0xFF3D3630)
)

// 9. Cyber Neon (High-contrast slate & cyan/magenta)
val CyberNeonScheme = darkColorScheme(
    primary = Color(0xFF06B6D4),
    onPrimary = Color(0xFF021F26),
    primaryContainer = Color(0xFF164E63),
    onPrimaryContainer = Color(0xFFCFFAFE),
    secondary = Color(0xFFEC4899),
    onSecondary = Color(0xFF3B0721),
    secondaryContainer = Color(0xFF831843),
    onSecondaryContainer = Color(0xFFFCE7F3),
    tertiary = Color(0xFFA3E635),
    onTertiary = Color(0xFF1A2E05),
    tertiaryContainer = Color(0xFF365314),
    onTertiaryContainer = Color(0xFFECFCCB),
    background = Color(0xFF090D16),
    onBackground = Color(0xFFF0FDFA),
    surface = Color(0xFF111827),
    onSurface = Color(0xFFF0FDFA),
    surfaceVariant = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF22D3EE),
    outlineVariant = Color(0xFF1F364D)
)

// Semantic Helper Colors (Syntax Color-Coder, Pronunciation Chips, GeoPath Badges)
val SuccessGreen = Color(0xFF16A34A)
val SuccessGreenBg = Color(0xFFDCFCE7)
val WarningAmber = Color(0xFFD97706)
val WarningAmberBg = Color(0xFFFEF3C7)
val DangerRed = Color(0xFFDC2626)
val DangerRedBg = Color(0xFFFEE2E2)

val SyntaxSubjectColor = Color(0xFF0284C7)
val SyntaxVerbColor = Color(0xFFDC2626)
val SyntaxObjectColor = Color(0xFF16A34A)
val SyntaxPrepColor = Color(0xFF7C3AED)
val SyntaxClauseColor = Color(0xFFD97706)
val SyntaxModifierColor = Color(0xFF0D9488)

data class ThemePreviewSwatch(
    val primary: Color,
    val background: Color,
    val surface: Color
)

fun themePreviewSwatch(option: AppThemeOption): ThemePreviewSwatch = when (option) {
    AppThemeOption.SKY_BLUE -> ThemePreviewSwatch(Color(0xFF0284C7), Color(0xFFF0F9FF), Color(0xFFE0F2FE))
    AppThemeOption.CLASSIC_LIGHT -> ThemePreviewSwatch(Color(0xFF4F46E5), Color(0xFFF8FAFC), Color(0xFFE0E7FF))
    AppThemeOption.MIDNIGHT_OLED -> ThemePreviewSwatch(Color(0xFF38BDF8), Color(0xFF000000), Color(0xFF141414))
    AppThemeOption.WARM_SEPIA -> ThemePreviewSwatch(Color(0xFF9A3412), Color(0xFFF7F1E5), Color(0xFFFDF8EE))
    AppThemeOption.ROYAL_INDIGO -> ThemePreviewSwatch(Color(0xFF8B5CF6), Color(0xFF0B1026), Color(0xFF131B3A))
    AppThemeOption.EMERALD_ACADEMY -> ThemePreviewSwatch(Color(0xFF059669), Color(0xFFF0FDF4), Color(0xFFD1FAE5))
    AppThemeOption.OCEAN_BREEZE -> ThemePreviewSwatch(Color(0xFF0891B2), Color(0xFFECFEFF), Color(0xFFCFFAFE))
    AppThemeOption.SUNSET_AMBER -> ThemePreviewSwatch(Color(0xFFF59E0B), Color(0xFF171412), Color(0xFF241F1B))
    AppThemeOption.CYBER_NEON -> ThemePreviewSwatch(Color(0xFF06B6D4), Color(0xFF090D16), Color(0xFFEC4899))
}

fun resolveColorScheme(option: AppThemeOption, darkModeActive: Boolean): Pair<ColorScheme, Boolean> {
    return when (option) {
        AppThemeOption.SKY_BLUE -> if (darkModeActive) SkyDarkColorScheme to true else SkyLightColorScheme to false
        AppThemeOption.CLASSIC_LIGHT -> if (darkModeActive) SkyDarkColorScheme to true else ClassicLightScheme to false
        AppThemeOption.MIDNIGHT_OLED -> MidnightOledScheme to true
        AppThemeOption.WARM_SEPIA -> WarmSepiaScheme to false
        AppThemeOption.ROYAL_INDIGO -> RoyalIndigoScheme to true
        AppThemeOption.EMERALD_ACADEMY -> EmeraldAcademyScheme to false
        AppThemeOption.OCEAN_BREEZE -> OceanBreezeScheme to false
        AppThemeOption.SUNSET_AMBER -> SunsetAmberScheme to true
        AppThemeOption.CYBER_NEON -> CyberNeonScheme to true
    }
}
