package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppSettings
import com.example.data.AppThemeOption
import com.example.data.ArabicFontOption
import com.example.data.EnglishFontOption
import com.example.data.LineSpacingPreset
import com.example.ui.theme.LocalFluentTypographyConfig
import com.example.ui.theme.arabicFontFamilyFor
import com.example.ui.theme.englishFontFamilyFor

fun themeNameRes(option: AppThemeOption): Int = when (option) {
    AppThemeOption.SKY_BLUE -> R.string.theme_sky_blue
    AppThemeOption.CLASSIC_LIGHT -> R.string.theme_classic_light
    AppThemeOption.MIDNIGHT_OLED -> R.string.theme_midnight_oled
    AppThemeOption.WARM_SEPIA -> R.string.theme_warm_sepia
    AppThemeOption.ROYAL_INDIGO -> R.string.theme_royal_indigo
    AppThemeOption.EMERALD_ACADEMY -> R.string.theme_emerald_academy
    AppThemeOption.OCEAN_BREEZE -> R.string.theme_ocean_breeze
    AppThemeOption.SUNSET_AMBER -> R.string.theme_sunset_amber
    AppThemeOption.CYBER_NEON -> R.string.theme_cyber_neon
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderTypographySheet(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isAr = LocalFluentTypographyConfig.current.isArabicUi

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Aa · ${stringResource(R.string.settings_section_appearance)}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // Quick Theme Palette Row
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppThemeOption.entries.forEach { theme ->
                    FilterChip(
                        selected = settings.appTheme == theme,
                        onClick = { onUpdateSettings { it.copy(appTheme = theme) } },
                        label = { Text(stringResource(themeNameRes(theme)), style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            // Font Size Slider (14sp - 24sp)
            Text(
                text = "${stringResource(R.string.settings_font_size)}: ${settings.readerFontSizeSp}sp",
                style = MaterialTheme.typography.labelLarge
            )
            Slider(
                value = settings.readerFontSizeSp.toFloat(),
                onValueChange = { v -> onUpdateSettings { it.copy(readerFontSizeSp = v.toInt().coerceIn(14, 24)) } },
                valueRange = 14f..24f,
                steps = 9,
                modifier = Modifier.testTag("reader_font_size_slider")
            )

            // Line Spacing Presets
            Text(stringResource(R.string.settings_line_spacing), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LineSpacingPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = settings.lineSpacingPreset == preset,
                        onClick = { onUpdateSettings { it.copy(lineSpacingPreset = preset) } },
                        label = { Text(if (isAr) preset.labelAr else preset.labelEn) }
                    )
                }
            }

            // Arabic Font Picker
            Text(stringResource(R.string.settings_arabic_font), style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ArabicFontOption.entries.forEach { font ->
                    FilterChip(
                        selected = settings.arabicFont == font,
                        onClick = { onUpdateSettings { it.copy(arabicFont = font) } },
                        label = { Text(font.displayName, fontFamily = arabicFontFamilyFor(font)) }
                    )
                }
            }

            // English Font Picker
            Text(stringResource(R.string.settings_english_font), style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EnglishFontOption.entries.forEach { font ->
                    FilterChip(
                        selected = settings.englishFont == font,
                        onClick = { onUpdateSettings { it.copy(englishFont = font) } },
                        label = { Text(font.displayName, fontFamily = englishFontFamilyFor(font)) }
                    )
                }
            }

            // Challenge Mode & IPA Toggles
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.settings_show_ipa), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(checked = settings.showIpa, onCheckedChange = { c -> onUpdateSettings { it.copy(showIpa = c) } })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.settings_challenge_mode), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Switch(checked = settings.challengeMode, onCheckedChange = { c -> onUpdateSettings { it.copy(challengeMode = c) } })
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
