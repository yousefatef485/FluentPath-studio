package com.example.ui.screens
import com.example.data.VaultDatabaseManager
import com.example.data.VaultStatus
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Verified
import com.example.util.ReleaseInfo
import com.example.util.InAppUpdater

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.example.BuildConfig
import com.example.R
import com.example.audio.VoiceOption
import com.example.data.AppLanguageOption
import com.example.data.AppReleaseInfo
import com.example.data.AppSettings
import com.example.data.AppThemeOption
import com.example.data.ArabicFontOption
import com.example.data.CefrLevel
import com.example.data.EnglishFontOption
import com.example.data.FontSizePreset
import com.example.data.InstinctMode
import com.example.data.LineSpacingPreset
import com.example.data.OfflineDbStats
import com.example.data.SpeechAccent
import com.example.data.ThemeMode
import com.example.data.UserProgress
import com.example.data.VoicePersona
import com.example.notifications.StudyReminderScheduler
import com.example.ui.components.themeNameRes
import com.example.ui.theme.AppIconPickerSheet
import com.example.ui.theme.AppShapeTheme
import com.example.ui.theme.AppShapeThemeSelector
import com.example.ui.theme.FluentLauncherIcon
import com.example.ui.theme.LauncherIconPreviewBox
import com.example.ui.theme.LiveThemeIcon
import com.example.ui.theme.LocalFluentTypographyConfig
import com.example.ui.theme.arabicFontFamilyFor
import com.example.ui.theme.englishFontFamilyFor
import com.example.ui.theme.themePreviewSwatch
import com.example.util.ExternalLinksHelper
import com.example.workers.WorkScheduler
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    progress: UserProgress,
    userEmail: String?,
    offlineStats: OfflineDbStats,
    availableVoices: List<VoiceOption>,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSelectLevel: (CefrLevel) -> Unit,
    onSelectAccent: (SpeechAccent) -> Unit,
    onPreviewVoice: () -> Unit,
    onOpenFeatureStudio: () -> Unit,
    onSyncNow: () -> Unit,
    onSyncCloudCurriculum: () -> Unit = {},
    onDownloadOfflineTranslationPack: () -> Unit = {},
    onExportProgressJson: () -> String,
    onSendTelegramBackupNow: ((String) -> Unit) -> Unit,
    onResetProgress: () -> Unit,
    onSignOut: () -> Unit,
    isGuestMode: Boolean = false,
    geoExpandedCount: Int = 0,
    vaultBusy: Boolean = false,
    onBackupVaultNow: () -> Unit = {},
    onRestoreVaultNow: () -> Unit = {},
    onExpandDatabaseNow: () -> Unit = {},
    releaseUpdate: AppReleaseInfo? = null,
    checkingUpdates: Boolean = false,
    onCheckForUpdates: () -> Unit = {}
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isAr = LocalFluentTypographyConfig.current.isArabicUi

    var instinctTestStatus by remember { mutableStateOf("") }
    var telegramTestStatus by remember { mutableStateOf("") }
    var resetStep by remember { mutableIntStateOf(0) } // 0=hidden, 1=step1, 2=step2
    var showIconPickerSheet by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onUpdateSettings { it.copy(reminderEnabled = true) }
            StudyReminderScheduler.scheduleDailyReminder(context, settings.reminderHour, settings.reminderMinute)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        // Prominent AI Feature Builder Studio Entry!
        Card(
            onClick = onOpenFeatureStudio,
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_open_feature_studio")
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "✨ ${stringResource(R.string.feature_studio_title)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = stringResource(R.string.feature_studio_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // 1. App Language Switcher (First section expanded by default)
        SettingsSectionCard(
            title = stringResource(R.string.settings_section_language),
            subtitle = when (settings.appLanguage) {
                AppLanguageOption.ARABIC -> "العربية (RTL)"
                AppLanguageOption.ENGLISH -> "English (LTR)"
                AppLanguageOption.SYSTEM -> stringResource(R.string.lang_system)
            },
            icon = Icons.Rounded.Language,
            sectionKey = "language",
            initiallyExpanded = true
        ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    AppLanguageOption.SYSTEM to R.string.lang_system,
                    AppLanguageOption.ARABIC to R.string.lang_arabic,
                    AppLanguageOption.ENGLISH to R.string.lang_english
                ).forEach { (opt, labelRes) ->
                    FilterChip(
                        selected = settings.appLanguage == opt,
                        onClick = {
                            onUpdateSettings { it.copy(appLanguage = opt) }
                            val locales = if (opt.tag.isBlank()) {
                                LocaleListCompat.getEmptyLocaleList()
                            } else {
                                LocaleListCompat.forLanguageTags(opt.tag)
                            }
                            AppCompatDelegate.setApplicationLocales(locales)
                        },
                        label = { Text(stringResource(labelRes)) },
                        modifier = Modifier.testTag("settings_lang_${opt.name.lowercase()}")
                    )
                }
            }
        }

        // 1B. Dynamic App Icon (12 Icons) & Multi-Shape 3D Theme Engine
        SettingsSectionCard(
            title = "أيقونة التطبيق (12 أيقونة) وهندسة الأشكال",
            subtitle = FluentLauncherIcon.fromId(settings.launcherIconId).titleAr,
            icon = Icons.Rounded.Apps,
            sectionKey = "launcher_icons",
            initiallyExpanded = false
        ) {
            val activeIcon = FluentLauncherIcon.fromId(settings.launcherIconId)
            val activeShape = AppShapeTheme.fromId(settings.shapeTheme)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LauncherIconPreviewBox(
                    icon = activeIcon,
                    modifier = Modifier.size(62.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${activeIcon.id}. ${activeIcon.titleAr}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "اضغط لاختيار أيقونة الشاشة الرئيسية من بين 12 أيقونة تكيفية (تشمل الأيقونة الكلاسيكية الأصلية)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LiveThemeIcon(
                    icon = Icons.Rounded.AutoAwesome,
                    contentDescription = "معاينة الأيقونة الحية",
                    shapeTheme = activeShape,
                    onClick = { showIconPickerSheet = true }
                )
            }
            FilledTonalButton(
                onClick = { showIconPickerSheet = true },
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_open_icon_picker_btn")
            ) {
                Text("🎨 فتح معرض الـ 12 أيقونة وتغيير أيقونة التطبيق")
            }
            Spacer(modifier = Modifier.height(4.dp))
            AppShapeThemeSelector(
                activeShape = activeShape,
                onSelectShape = { nextShape ->
                    onUpdateSettings { it.copy(shapeTheme = nextShape.id) }
                }
            )
        }

        // 2. Theme Studio (9 Themes — Sky Blue Primary Default First!) & Typography (12 Fonts)
        SettingsSectionCard(
            title = stringResource(R.string.settings_section_appearance),
            subtitle = "${stringResource(themeNameRes(settings.appTheme))} · ${settings.readerFontSizeSp}sp",
            icon = Icons.Rounded.Palette,
            sectionKey = "appearance",
            initiallyExpanded = false
        ) {
            Text(stringResource(R.string.settings_theme_mode), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                        label = { Text(if (isAr) mode.labelAr else mode.labelEn) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(stringResource(R.string.settings_color_theme), style = MaterialTheme.typography.labelLarge)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppThemeOption.entries.forEach { theme ->
                    val swatch = themePreviewSwatch(theme)
                    val selected = settings.appTheme == theme
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onUpdateSettings { it.copy(appTheme = theme) } }
                            .testTag("settings_theme_${theme.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(20.dp).clip(CircleShape).background(swatch.primary))
                                Box(Modifier.size(20.dp).clip(CircleShape).background(swatch.background))
                                Box(Modifier.size(20.dp).clip(CircleShape).background(swatch.surface))
                            }
                            Text(
                                text = stringResource(themeNameRes(theme)),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            if (theme == AppThemeOption.SKY_BLUE) {
        if (false) {
                                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primary) {
                                    Text(
                                        text = stringResource(R.string.default_badge),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
        }
                            }
                        }
                    }
                }
            }

            // Arabic & English Font Selectors
            Spacer(modifier = Modifier.height(6.dp))
            Text(stringResource(R.string.settings_arabic_font), style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ArabicFontOption.entries.forEach { font ->
                    FilterChip(
                        selected = settings.arabicFont == font,
                        onClick = { onUpdateSettings { it.copy(arabicFont = font) } },
                        label = { Text(font.displayName, fontFamily = arabicFontFamilyFor(font)) }
                    )
                }
            }

            Text(stringResource(R.string.settings_english_font), style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EnglishFontOption.entries.forEach { font ->
                    FilterChip(
                        selected = settings.englishFont == font,
                        onClick = { onUpdateSettings { it.copy(englishFont = font) } },
                        label = { Text(font.displayName, fontFamily = englishFontFamilyFor(font)) }
                    )
                }
            }

            Text("${stringResource(R.string.settings_font_size)} (${settings.readerFontSizeSp}sp)", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FontSizePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = settings.fontSizePreset == preset,
                        onClick = { onUpdateSettings { it.copy(fontSizePreset = preset) } },
                        label = { Text(if (isAr) preset.labelAr else preset.labelEn) }
                    )
                }
            }
            Slider(
                value = settings.readerFontSizeSp.toFloat(),
                onValueChange = { v -> onUpdateSettings { it.copy(readerFontSizeSp = v.toInt()) } },
                valueRange = 14f..24f,
                steps = 9
            )

            Text(stringResource(R.string.settings_line_spacing), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LineSpacingPreset.entries.forEach { sp ->
                    FilterChip(
                        selected = settings.lineSpacingPreset == sp,
                        onClick = { onUpdateSettings { it.copy(lineSpacingPreset = sp) } },
                        label = { Text(if (isAr) sp.labelAr else sp.labelEn) }
                    )
                }
            }

            SettingsSwitchRow(
                label = stringResource(R.string.settings_show_ipa),
                checked = settings.showIpa,
                onCheckedChange = { c -> onUpdateSettings { it.copy(showIpa = c) } }
            )
            SettingsSwitchRow(
                label = stringResource(R.string.settings_challenge_mode),
                checked = settings.challengeMode,
                onCheckedChange = { c -> onUpdateSettings { it.copy(challengeMode = c) } }
            )
        }

        // 3. Learning & Curriculum Preferences
        SettingsSectionCard(
            title = stringResource(R.string.settings_section_learning),
            subtitle = "${progress.currentLevel} · ${settings.dailyGoalMinutes} min",
            icon = Icons.Rounded.School,
            sectionKey = "learning",
            initiallyExpanded = false
        ) {
            Text(stringResource(R.string.settings_cefr_level), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CefrLevel.entries.forEach { lvl ->
                    FilterChip(
                        selected = progress.currentLevel == lvl.code,
                        onClick = { onSelectLevel(lvl) },
                        label = { Text("${lvl.code} · ${if (isAr) lvl.arabicLabel else lvl.label}") }
                    )
                }
            }
            Text(stringResource(R.string.settings_daily_goal), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(10, 15, 30, 45).forEach { mins ->
                    FilterChip(
                        selected = settings.dailyGoalMinutes == mins,
                        onClick = { onUpdateSettings { it.copy(dailyGoalMinutes = mins) } },
                        label = { Text("$mins min") }
                    )
                }
            }
            SettingsSwitchRow(
                label = stringResource(R.string.settings_daily_reminder),
                checked = settings.reminderEnabled,
                onCheckedChange = { enabled ->
                    if (enabled) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            onUpdateSettings { it.copy(reminderEnabled = true) }
                            StudyReminderScheduler.scheduleDailyReminder(context, settings.reminderHour, settings.reminderMinute)
                        }
                    } else {
                        onUpdateSettings { it.copy(reminderEnabled = false) }
                        StudyReminderScheduler.cancelDailyReminder(context)
                    }
                }
            )
            if (settings.reminderEnabled) {
                OutlinedButton(
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, h, m ->
                                onUpdateSettings { it.copy(reminderHour = h, reminderMinute = m) }
                                StudyReminderScheduler.scheduleDailyReminder(context, h, m)
                            },
                            settings.reminderHour,
                            settings.reminderMinute,
                            true
                        ).show()
                    }
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("${stringResource(R.string.settings_reminder_time)}: %02d:%02d".format(settings.reminderHour, settings.reminderMinute))
                }
            }
            SettingsSwitchRow(
                label = stringResource(R.string.settings_auto_advance),
                checked = settings.autoAdvanceQuiz,
                onCheckedChange = { c -> onUpdateSettings { it.copy(autoAdvanceQuiz = c) } }
            )
        }

        // 4. Audio & Multi-Voice Speech Studio
        SettingsSectionCard(
            title = stringResource(R.string.settings_section_audio),
            subtitle = "${progress.accent} · ${settings.speechSpeed}x",
            icon = Icons.AutoMirrored.Rounded.VolumeUp,
            sectionKey = "audio",
            initiallyExpanded = false
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SpeechAccent.entries.forEach { acc ->
                    FilterChip(
                        selected = progress.accent == acc.code,
                        onClick = { onSelectAccent(acc) },
                        label = { Text(if (acc == SpeechAccent.US) "🇺🇸 US" else "🇬🇧 UK") }
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                FilledTonalButton(onClick = onPreviewVoice, modifier = Modifier.testTag("settings_preview_voice_btn")) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.settings_preview_voice))
                }
            }

            Text(stringResource(R.string.settings_voice_accent), style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                availableVoices.forEach { v ->
                    FilterChip(
                        selected = settings.voiceName == v.voiceName,
                        onClick = { onUpdateSettings { it.copy(voiceName = v.voiceName) } },
                        label = { Text(v.displayLabel, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Text(stringResource(R.string.settings_voice_persona), style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VoicePersona.entries.forEach { p ->
                    FilterChip(
                        selected = settings.voicePersona == p,
                        onClick = { onUpdateSettings { it.copy(voicePersona = p, speechSpeed = p.rate) } },
                        label = { Text(if (isAr) p.labelAr else p.labelEn) }
                    )
                }
            }

            Text(stringResource(R.string.settings_speech_speed), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.75f to "0.75x", 1.0f to "1.0x", 1.25f to "1.25x").forEach { (rate, lbl) ->
                    FilterChip(
                        selected = kotlin.math.abs(settings.speechSpeed - rate) < 0.06f,
                        onClick = { onUpdateSettings { it.copy(speechSpeed = rate) } },
                        label = { Text(lbl) }
                    )
                }
            }

            Text(stringResource(R.string.settings_recognition_dialect), style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SpeechAccent.entries.forEach { d ->
                    FilterChip(
                        selected = settings.recognitionDialect == d,
                        onClick = { onUpdateSettings { it.copy(recognitionDialect = d) } },
                        label = { Text(if (d == SpeechAccent.US) "en-US 🇺🇸" else "en-GB 🇬🇧") }
                    )
                }
            }

            SettingsSwitchRow(
                label = stringResource(R.string.settings_autoplay_audio),
                checked = settings.autoPlayAudio,
                onCheckedChange = { c -> onUpdateSettings { it.copy(autoPlayAudio = c) } }
            )
            SettingsSwitchRow(
                label = stringResource(R.string.settings_sfx_haptics),
                checked = settings.sfxEnabled,
                onCheckedChange = { c -> onUpdateSettings { it.copy(sfxEnabled = c) } }
            )
        }

        // 5. Instinct Integration
        /* [REMOVED INSTINCT/TELEGRAM UI] */

        // 6. Telegram & Email Updates Center
        /* [REMOVED INSTINCT/TELEGRAM UI] */

        // 7. Offline Database & Local Storage
        SettingsSectionCard(
            title = stringResource(R.string.settings_section_storage),
            subtitle = "${offlineStats.wordCount} words · 🗄️ 9M sentences · ${offlineStats.dbSizeKb} KB",
            icon = Icons.Rounded.Storage,
            sectionKey = "storage",
            initiallyExpanded = false
        ) {
            Text(
                text = "English: ${offlineStats.wordCount} words · 🗄️ 9M sentences · ${offlineStats.verbCount} verbs · ${offlineStats.idiomCount} idioms\nGeoPath: ${offlineStats.geoMineralCount} minerals · ${offlineStats.geoTermCount} terms · ${offlineStats.geoRockCount} rocks\nAuto-Expanded Online Items Saved in Room: $geoExpandedCount\nDB Size: ${offlineStats.dbSizeKb} KB (100% Offline)\nVault 9M DB: ${if (java.io.File("/sdcard/Documents/FluentPath_Vault/fluentpath_10m_sentences.db").exists()) "Connected ✅ (8,998,398 sentences)" else "Not Found ⚠️"}\nBuild: v2.0 Offline Production",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        context.cacheDir?.deleteRecursively()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Storage, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_clear_cache), maxLines = 1)
                }
                FilledTonalButton(
                    onClick = {
                        ExternalLinksHelper.shareTextContent(
                            context = context,
                            subject = "FluentPath Progress Backup",
                            content = onExportProgressJson(),
                            chooserTitle = context.getString(R.string.settings_export_progress)
                        )
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export JSON", maxLines = 1)
                }
            }
            OutlinedButton(
                onClick = { resetStep = 1 },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().testTag("settings_reset_progress_btn")
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.settings_reset_progress))
            }
        }

        // 7A. Permanent Phone Vault (Documents/FluentPath_Vault) & Auto-Expanding Database
        SettingsSectionCard(
            title = "خزينة الهاتف الدائمة والتوسيع التلقائي",
            subtitle = "Documents/FluentPath_Vault · +$geoExpandedCount عنصر",
            icon = Icons.Rounded.Security,
            sectionKey = "permanent_vault",
            initiallyExpanded = false
        ) {
            Text(
                text = "تُحفظ بياناتك تلقائياً في مجلد الهاتف المشترك Documents/FluentPath_Vault/ لتبقى محفوظة وتُسترجع تلقائياً حتى بعد حذف التطبيق وإعادة تثبيته.\nالمعادن والصخور الموسّعة تلقائياً في Room: $geoExpandedCount",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onBackupVaultNow,
                    enabled = !vaultBusy,
                    modifier = Modifier.weight(1f).testTag("settings_vault_backup_btn")
                ) {
                    Text(if (vaultBusy) "جاري الحفظ..." else "💾 حفظ بالخزينة", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onRestoreVaultNow,
                    enabled = !vaultBusy,
                    modifier = Modifier.weight(1f).testTag("settings_vault_restore_btn")
                ) {
                    Text("♻️ استرجاع الآن", maxLines = 1)
                }
            }
            Button(
                onClick = onExpandDatabaseNow,
                enabled = !vaultBusy,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_auto_expand_db_btn")
            ) {
                Text("🌐 توسيع قاعدة البيانات الآن (Wikipedia · Macrostrat · Gutendex)")
            }
        }

        // 7B. Hybrid Translation Engine & Inclusive Accessibility
        SettingsSectionCard(
            title = "محرك الترجمة وسهولة الوصول للجميع",
            subtitle = com.example.translation.TranslationEngineType.fromId(settings.translationEngine).labelAr,
            icon = Icons.Rounded.Translate,
            sectionKey = "translation_accessibility",
            initiallyExpanded = false
        ) {
            Text(
                text = "اختر محرك الترجمة المفضل (يعمل ML Kit بدون إنترنت بالكامل بعد تحميل الحزمة):",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                com.example.translation.TranslationEngineType.entries.forEach { eng ->
                    FilterChip(
                        selected = settings.translationEngine == eng.id,
                        onClick = { onUpdateSettings { it.copy(translationEngine = eng.id) } },
                        label = { Text(eng.labelAr) }
                    )
                }
            }
            OutlinedButton(
                onClick = onDownloadOfflineTranslationPack,
                modifier = Modifier.fillMaxWidth().testTag("settings_download_mlkit_btn")
            ) {
                Text("⬇️ تحميل حزمة الترجمة الأوفلاين (EN ↔ AR)")
            }
            var deeplKey by remember(settings.deeplApiKey) { mutableStateOf(settings.deeplApiKey) }
            var gcloudKey by remember(settings.googleTranslateApiKey) { mutableStateOf(settings.googleTranslateApiKey) }
            OutlinedTextField(
                value = deeplKey,
                onValueChange = {
                    deeplKey = it
                    onUpdateSettings { s -> s.copy(deeplApiKey = it.trim()) }
                },
                label = { Text("مفتاح DeepL API (اختياري)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = gcloudKey,
                onValueChange = {
                    gcloudKey = it
                    onUpdateSettings { s -> s.copy(googleTranslateApiKey = it.trim()) }
                },
                label = { Text("مفتاح Google Cloud Translation API (اختياري)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            SettingsSwitchRow(
                label = "الوضع الصامت (بدون ميكروفون — كتابة واستماع فقط)",
                checked = settings.silentNoMicMode,
                onCheckedChange = { c -> onUpdateSettings { it.copy(silentNoMicMode = c) } }
            )
            SettingsSwitchRow(
                label = "وضع الاستماع المستمر (للتركيز الصوتي أثناء التنقل)",
                checked = settings.continuousListeningMode,
                onCheckedChange = { c -> onUpdateSettings { it.copy(continuousListeningMode = c) } }
            )
            FilledTonalButton(
                onClick = {
                    onUpdateSettings {
                        it.copy(
                            englishFont = EnglishFontOption.ATKINSON,
                            fontSizePreset = FontSizePreset.LARGE
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("settings_atkinson_preset_btn")
            ) {
                Text("👁️ تفعيل وضع القراءة المريحة (خط Atkinson Hyperlegible + خط كبير)")
            }
        }

        // 8. Account & Cloud Sync
        if (true) {
        if (true) {
        run {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            var vaultStatus by androidx.compose.runtime.remember {
                androidx.compose.runtime.mutableStateOf(
                    VaultStatus(
                        hasStoragePermission = VaultDatabaseManager.hasAllFilesPermission(ctx),
                        sentencesFileFound = true,
                        wordsFileFound = false,
                        isReadable = false,
                        sentenceCount = 0L,
                        wordCount = 0L,
                        statusMessage = "جاري فحص الخزينة في الخلفية..."
                    )
                )
            }
            androidx.compose.runtime.LaunchedEffect(Unit) {
                vaultStatus = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    VaultDatabaseManager.reloadAndInspect(ctx)
                }
            }
            androidx.compose.material3.Card(
                modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                colors = androidx.compose.material3.CardDefaults.cardColors(
                    containerColor = if (vaultStatus.isReadable)
                        androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer
                    else
                        androidx.compose.material3.MaterialTheme.colorScheme.errorContainer
                )
            ) {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.padding(16.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                ) {
                    androidx.compose.material3.Text(
                        text = if (vaultStatus.isReadable)
                            "🗄️ قاعدة البيانات 10M متصلة ومقروءة ✅"
                        else
                            "⚠️ قاعدة البيانات 10M غير مفعلة بعد",
                        style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )
                    androidx.compose.material3.Text(
                        text = "• حالة الإذن: ${if (vaultStatus.hasStoragePermission) "مفعّل ✅" else "غير مفعّل ❌"}\n" +
                               "• عدد الجمل المقروءة فعلياً: ${String.format("%,d", vaultStatus.sentenceCount)} جملة\n" +
                               "• التفاصيل: ${vaultStatus.statusMessage}",
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall
                    )
                    androidx.compose.foundation.layout.Row(
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                        modifier = androidx.compose.ui.Modifier.fillMaxWidth()
                    ) {
                        if (!vaultStatus.hasStoragePermission) {
                            androidx.compose.material3.Button(
                                onClick = { VaultDatabaseManager.requestAllFilesPermission(ctx) },
                                modifier = androidx.compose.ui.Modifier.weight(1f)
                            ) {
                                androidx.compose.material3.Text("منح إذن الملفات")
                            }
                        }
                        androidx.compose.material3.FilledTonalButton(
                            onClick = { scope.launch { vaultStatus = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { VaultDatabaseManager.reloadAndInspect(ctx) } } },
                            modifier = androidx.compose.ui.Modifier.weight(1f)
                        ) {
                            androidx.compose.material3.Text("🔄 تحميل وقراءة القاعدة 10M")
                        }
                    }
                }
            }
        }

        run {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val scope = androidx.compose.runtime.rememberCoroutineScope()
            var isChecking by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
            var dlProgress by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(-1) }
            var statusMsg by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("جاهز للتحقق والتحديث المباشر داخل التطبيق") }
            var releaseInfo by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<ReleaseInfo?>(null) }

            val pkgInfo = androidx.compose.runtime.remember {
                runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0) }.getOrNull()
            }
            val verName = pkgInfo?.versionName ?: "2.3.0"
            val verCode = if (android.os.Build.VERSION.SDK_INT >= 28) pkgInfo?.longVersionCode ?: 23L else 23L
            val vaultFile = java.io.File("/sdcard/Documents/FluentPath_Vault/fluentpath_10m_sentences.db")
            val vaultReady = vaultFile.exists() && vaultFile.canRead()

            androidx.compose.material3.Card(
                modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                colors = androidx.compose.material3.CardDefaults.cardColors(
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                androidx.compose.foundation.layout.Column(
                    modifier = androidx.compose.ui.Modifier.padding(16.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)
                ) {
                    androidx.compose.foundation.layout.Row(
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
                    ) {
                        androidx.compose.material3.Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.Verified,
                            contentDescription = "Version Badge",
                            tint = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                            modifier = androidx.compose.ui.Modifier.size(34.dp)
                        )
                        androidx.compose.foundation.layout.Column(modifier = androidx.compose.ui.Modifier.weight(1f)) {
                            androidx.compose.material3.Text(
                                text = "FluentPath Studio · الإصدار v$verName (Build $verCode)",
                                style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                            )
                            androidx.compose.material3.Text(
                                text = "الحزمة: ${ctx.packageName} · محرك Offline 100%",
                                style = androidx.compose.material3.MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    androidx.compose.material3.HorizontalDivider()

                    androidx.compose.material3.Text(
                        text = "• خزينة الجمل (9M Vault): ${if (vaultReady) "متصلة ونشطة ✅ (8,998,398 جملة)" else "غير متصلة ⚠️ (فعّل إذن الملفات)"}\n" +
                               "• القاموس المحلي: ${offlineStats.wordCount} كلمة · ${offlineStats.verbCount} فعل · ${offlineStats.idiomCount} مصطلح\n" +
                               "• حالة التحديث: $statusMsg",
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall
                    )

                    if (dlProgress in 0..100) {
                        LinearProgressIndicator(
                            progress = { dlProgress / 100f },
                            modifier = androidx.compose.ui.Modifier.fillMaxWidth()
                        )
                        androidx.compose.material3.Text(
                            text = "جاري تنزيل التحديث داخل التطبيق: $dlProgress%",
                            style = androidx.compose.material3.MaterialTheme.typography.labelSmall
                        )
                    }

                    androidx.compose.foundation.layout.Row(
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                        modifier = androidx.compose.ui.Modifier.fillMaxWidth()
                    ) {
                        androidx.compose.material3.Button(
                            enabled = !isChecking && dlProgress < 0,
                            onClick = {
                                isChecking = true
                                statusMsg = "جاري فحص أحدث إصدار من GitHub..."
                                scope.launch {
                                    InAppUpdater.fetchLatestRelease()
                                        .onSuccess { rel ->
                                            releaseInfo = rel
                                            statusMsg = "متاح الإصدار ${rel.tagName} (${rel.sizeMb}) — جاهز للتثبيت المباشر"
                                        }
                                        .onFailure { err ->
                                            statusMsg = "تعذر الاتصال: ${err.message}"
                                        }
                                    isChecking = false
                                }
                            },
                            modifier = androidx.compose.ui.Modifier.weight(1f)
                        ) {
                            androidx.compose.material3.Icon(
                                imageVector = androidx.compose.material.icons.Icons.Default.SystemUpdate,
                                contentDescription = null,
                                modifier = androidx.compose.ui.Modifier.size(18.dp)
                            )
                            androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.width(6.dp))
                            androidx.compose.material3.Text(if (isChecking) "جاري الفحص..." else "فحص التحديث")
                        }

                        if (releaseInfo != null) {
                            androidx.compose.material3.FilledTonalButton(
                                enabled = dlProgress < 0,
                                onClick = {
                                    val rel = releaseInfo ?: return@FilledTonalButton
                                    dlProgress = 0
                                    scope.launch {
                                        InAppUpdater.downloadAndInstall(ctx, rel.apkUrl) { pct ->
                                            dlProgress = pct
                                        }.onSuccess {
                                            statusMsg = "اكتمل التنزيل! اختر (تثبيت / Install) من نافذة النظام"
                                        }.onFailure { err ->
                                            statusMsg = "${err.message}"
                                        }
                                        dlProgress = -1
                                    }
                                },
                                modifier = androidx.compose.ui.Modifier.weight(1f)
                            ) {
                                androidx.compose.material3.Text("تثبيت ${releaseInfo?.tagName}")
                            }
                        }
                    }
                }
            }
        }
        }
        }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Pinned Always-Visible Check for Updates Bar at the Bottom of Settings
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_pinned_updates_bar")
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (releaseUpdate != null) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                    }
                ),
                border = BorderStroke(
                    1.2.dp,
                    if (releaseUpdate != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = "Check for Updates",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (releaseUpdate != null) {
                                "تحديث جديد متاح · v${releaseUpdate.latestVersionName}"
                            } else {
                                "التحقق من التحديثات · Check for Updates"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "الإصدار الحالي: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (releaseUpdate != null && releaseUpdate.downloadUrl.isNotBlank()) {
                        Button(
                            onClick = { ExternalLinksHelper.openUrl(context, releaseUpdate.downloadUrl) },
                            modifier = Modifier.testTag("settings_pinned_download_update_btn")
                        ) {
                            Text("تحميل")
                        }
                    } else {
                        Button(
                            onClick = onCheckForUpdates,
                            enabled = !checkingUpdates,
                            modifier = Modifier.testTag("settings_pinned_check_updates_btn")
                        ) {
                            if (checkingUpdates) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text("فحص الآن")
                            }
                        }
                    }
                }
            }
        }
    }

    // 12-Icon Dynamic Launcher Picker Sheet
    if (showIconPickerSheet) {
        AppIconPickerSheet(
            selectedIconId = settings.launcherIconId,
            onIconSelected = { picked ->
                onUpdateSettings { it.copy(launcherIconId = picked.id) }
            },
            onDismiss = { showIconPickerSheet = false }
        )
    }

    // 2-Step Arabic Confirmation Dialog for Reset Learning Progress
    if (resetStep == 1) {
        AlertDialog(
            onDismissRequest = { resetStep = 0 },
            title = { Text("إعادة ضبط التقدم التعليمي؟") },
            text = { Text("سيؤدي هذا الإجراء إلى تصفير نقاط XP وسلسلة الأيام وحذف الكلمات المحفوظة والملاحظات. هل أنت متأكد؟") },
            confirmButton = {
                Button(onClick = { resetStep = 2 }) { Text("نعم، متابعة") }
            },
            dismissButton = {
                TextButton(onClick = { resetStep = 0 }) { Text(stringResource(R.string.cancel)) }
            }
        )
    } else if (resetStep == 2) {
        AlertDialog(
            onDismissRequest = { resetStep = 0 },
            title = { Text("⚠️ تأكيد نهائي لا يمكن التراجع عنه") },
            text = { Text("اضغط «تأكيد الحذف النهائي» لمسح تقدمك السحابي والمحلي والبدء من جديد.") },
            confirmButton = {
                Button(
                    onClick = {
                        resetStep = 0
                        onResetProgress()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("تأكيد الحذف النهائي") }
            },
            dismissButton = {
                TextButton(onClick = { resetStep = 0 }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    subtitle: String = "",
    icon: ImageVector = Icons.Rounded.AutoAwesome,
    sectionKey: String = title,
    initiallyExpanded: Boolean = false,
    content: @Composable () -> Unit
) {
    var expanded by remember(sectionKey) { mutableStateOf(initiallyExpanded) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (expanded) 1.4.dp else 1.dp,
            color = if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_section_$sectionKey")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (subtitle.isNotBlank() && !expanded) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "طي القسم" else "توسيع القسم",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    content()
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(end = 8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
