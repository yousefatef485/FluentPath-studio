package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundHapticsManager
import com.example.data.AppSettings
import com.example.data.CefrLevel
import com.example.data.CurriculumData
import com.example.data.CustomAiFeatureRow
import com.example.data.DictionaryEntry
import com.example.data.LessonItem
import com.example.data.MistakeCategory
import com.example.data.SpeechAccent
import com.example.data.UserProgress
import com.example.ui.components.AccentToggleChip
import com.example.ui.components.ArabicTextBlock
import com.example.ui.components.AudioSpeakButton
import com.example.ui.components.CefrBadge
import com.example.ui.components.DailyStatsBar
import com.example.ui.components.EnglishLtrBlock
import com.example.ui.components.EnglishText
import com.example.ui.components.FahhemniChipButton
import com.example.ui.components.InteractiveReadableText
import com.example.ui.components.LanguagePillButton
import com.example.ui.components.PersonalNotesCard
import com.example.ui.theme.LocalFluentTypographyConfig
import kotlinx.coroutines.delay

@Composable
fun LearnScreen(
    progress: UserProgress,
    settings: AppSettings,
    pinnedFeatures: List<CustomAiFeatureRow>,
    roomGrammarLessons: List<LessonItem> = emptyList(),
    dueSrsCount: Int = 0,
    soundHaptics: SoundHapticsManager,
    onSelectLevel: (CefrLevel) -> Unit,
    onToggleAccent: () -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGeoPath: () -> Unit,
    onOpenFeatureStudio: () -> Unit,
    onOpenSmartRequest: () -> Unit = {},
    onOpenCameraTranslator: () -> Unit = {},
    onOpenDocumentTranslator: () -> Unit = {},
    onOpenSrsReview: () -> Unit = {},
    onOpenShadowingStudio: () -> Unit = {},
    shadowingTrackCount: Int = 60,
    onLookupWordOffline: suspend (String) -> DictionaryEntry? = { null },
    onRunFeature: (CustomAiFeatureRow) -> Unit,
    onSpeak: (String) -> Unit,
    onCompleteLesson: (String, Long) -> Unit,
    onAwardDailyChallengeXp: (Long) -> Unit,
    onLogMistake: (MistakeCategory) -> Unit,
    onSaveStudyNote: (String, String) -> Unit,
    onOpenFahhemni: (String, String) -> Unit
) {
    val activeLevel = CefrLevel.fromCode(progress.currentLevel)
    val accent = SpeechAccent.fromCode(progress.accent)
    val isAr = LocalFluentTypographyConfig.current.isArabicUi
    var openLesson by remember { mutableStateOf<LessonItem?>(null) }
    var showDailyChallenge by remember { mutableStateOf(false) }

    if (openLesson != null) {
        LessonDetailView(
            lesson = openLesson!!,
            settings = settings,
            initialNote = settings.studyNotes["lesson_${openLesson!!.id}"].orEmpty(),
            isCompleted = progress.completedLessonIds.contains(openLesson!!.id),
            soundHaptics = soundHaptics,
            onBack = { openLesson = null },
            onSpeak = onSpeak,
            onComplete = { bonus ->
                onCompleteLesson(openLesson!!.id, bonus)
            },
            onLogMistake = onLogMistake,
            onSaveNote = onSaveStudyNote,
            onOpenFahhemni = onOpenFahhemni
        )
        return
    }

    val lessons = remember(activeLevel, roomGrammarLessons) {
        val base = CurriculumData.lessonsFor(activeLevel)
        val extra = roomGrammarLessons.filter { it.level == activeLevel }
        (base + extra).distinctBy { it.id }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top App Bar Row: Brand + Language Pill + Accent + Settings
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "🔥 ${progress.streakDays}d · ⭐ ${progress.xp} XP",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LanguagePillButton(onToggleLanguage = onToggleLanguage)
                    AccentToggleChip(accent = accent, onToggle = onToggleAccent)
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Animated Daily Stats Bar (Streak, XP, Mastered Words)
        item {
            DailyStatsBar(
                streak = progress.streakDays.toInt(),
                xp = progress.xp.toInt(),
                wordsMastered = progress.masteredWordIds.size
            )
        }

        // Prominent Shadowing Studio Card (60+ Tracks + Live Word Highlighting + SpeechRecognizer)
        item {
            Card(
                onClick = onOpenShadowingStudio,
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_shadowing_studio_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("🎙️", style = MaterialTheme.typography.headlineMedium)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "استوديو التظليل الصوتي · Shadowing Studio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "${shadowingTrackCount.coerceAtLeast(60)} مقطع مترجم (غموض · يومي · جيولوجيا) مع تظليل حي وتقييم نطق",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.88f)
                        )
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.secondary) {
                        Text(
                            text = "تدرّب الآن",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Interactive Daily Sentence Spotlight (Tap any word for instant Room/Offline meaning + audio)
        item {
            var tappedWord by remember { mutableStateOf<String?>(null) }
            var tappedEntry by remember { mutableStateOf<DictionaryEntry?>(null) }
            LaunchedEffect(tappedWord) {
                tappedEntry = tappedWord?.let { onLookupWordOffline(it) }
            }
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "✨ جملة اليوم التفاعلية (اضغط أي كلمة للترجمة الفورية)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    InteractiveReadableText(
                        text = "The ancient rock holds many mysteries waiting for curious explorers."
                    ) { word ->
                        tappedWord = word
                        onSpeak(word)
                    }
                    tappedWord?.let { w ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "🔊 $w: ${tappedEntry?.arabicMeaning ?: "اضغط «فهمني» أو استوديو التظليل لمزيد من الأمثلة"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Prominent GeoPath Academy Switcher Card
        item {
            Card(
                onClick = onOpenGeoPath,
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_geopath_switcher_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("🪨", style = MaterialTheme.typography.headlineMedium)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.geopath_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = stringResource(R.string.geopath_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primary) {
                        Text(
                            text = stringResource(R.string.geopath_open_button),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Prominent "✨ اطلب من التطبيق · Smart AI Studio" Card
        item {
            Card(
                onClick = onOpenSmartRequest,
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.78f)),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_smart_request_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("✨", style = MaterialTheme.typography.headlineMedium)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "اطلب من التطبيق · Smart AI Studio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = "بطاقات، اختبارات، قصص صوتية، خطط دراسة، أو أوامر فورية بصوتك أو نصك",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.88f)
                        )
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.tertiary) {
                        Text(
                            text = "اطلب الآن",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Quick Tools Launcher Row: Camera AR Translator, Document Translator, SM-2 SRS Review, Feature Studio
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onOpenSrsReview,
                    modifier = Modifier.testTag("home_open_srs_btn")
                ) {
                    Text("🧠 مراجعة SRS ($dueSrsCount)")
                }
                FilledTonalButton(
                    onClick = onOpenCameraTranslator,
                    modifier = Modifier.testTag("home_open_cam_trans_btn")
                ) {
                    Text("📷 مترجم الكاميرا AR")
                }
                FilledTonalButton(
                    onClick = onOpenDocumentTranslator,
                    modifier = Modifier.testTag("home_open_doc_trans_btn")
                ) {
                    Text("📄 مترجم الملفات")
                }
                FilledTonalButton(
                    onClick = onOpenFeatureStudio,
                    modifier = Modifier.testTag("home_add_ai_feature_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("✨ ${stringResource(R.string.feature_studio_title)}")
                }
                pinnedFeatures.forEach { feat ->
                    OutlinedButton(
                        onClick = { onRunFeature(feat) },
                        modifier = Modifier.testTag("home_pinned_feature_${feat.id}")
                    ) {
                        Text("${feat.iconEmoji} ${if (isAr) feat.titleAr else feat.titleEn}")
                    }
                }
            }
        }

        // 3-Minute Daily Challenge Card
        item {
            Card(
                onClick = { showDailyChallenge = true },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_daily_challenge_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "⚡ ${stringResource(R.string.daily_challenge_title)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.daily_challenge_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // CEFR Level Selector Strip
        item {
            Text(
                text = stringResource(R.string.learn_header_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CefrLevel.entries.forEach { lvl ->
                    FilterChip(
                        selected = lvl == activeLevel,
                        onClick = { onSelectLevel(lvl) },
                        label = { Text("${lvl.code} · ${if (isAr) lvl.arabicLabel else lvl.label}") },
                        modifier = Modifier.testTag("level_chip_${lvl.code}")
                    )
                }
            }
        }

        // Lessons for Active Level
        items(lessons, key = { it.id }) { lesson ->
            val completed = progress.completedLessonIds.contains(lesson.id)
            Card(
                onClick = { openLesson = lesson },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lesson_card_${lesson.id}")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CefrBadge(level = lesson.level)
                        if (completed) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = "Completed",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    EnglishText(
                        text = lesson.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    ArabicTextBlock(
                        text = lesson.arabicTitle,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showDailyChallenge) {
        DailyChallengeDialog(
            level = activeLevel,
            sfxEnabled = settings.sfxEnabled,
            soundHaptics = soundHaptics,
            onComplete = { xp ->
                onAwardDailyChallengeXp(xp)
                showDailyChallenge = false
            },
            onLogMistake = onLogMistake,
            onDismiss = { showDailyChallenge = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LessonDetailView(
    lesson: LessonItem,
    settings: AppSettings,
    initialNote: String,
    isCompleted: Boolean,
    soundHaptics: SoundHapticsManager,
    onBack: () -> Unit,
    onSpeak: (String) -> Unit,
    onComplete: (Long) -> Unit,
    onLogMistake: (MistakeCategory) -> Unit,
    onSaveNote: (String, String) -> Unit,
    onOpenFahhemni: (String, String) -> Unit
) {
    BackHandler { onBack() }
    val view = LocalView.current
    var showArabic by remember { mutableStateOf(!settings.challengeMode) }

    // Tap-to-Order Sentence Builder built from first lesson example
    val builderTarget = remember(lesson.id) { lesson.examples.firstOrNull()?.en.orEmpty() }
    val targetWords = remember(builderTarget) {
        builderTarget.split(Regex("\\s+")).filter { it.isNotBlank() }
    }
    val shuffledWords = remember(builderTarget) { targetWords.shuffled() }
    var chosenWordIndices by remember(lesson.id) { mutableStateOf<List<Int>>(emptyList()) }
    var builderResult by remember(lesson.id) { mutableStateOf<Boolean?>(null) }

    // Quiz with Combo & Auto-Advance
    var qIndex by remember(lesson.id) { mutableIntStateOf(0) }
    var selectedOpt by remember(lesson.id, qIndex) { mutableStateOf<Int?>(null) }
    var comboCount by remember(lesson.id) { mutableIntStateOf(0) }
    var quizFinished by remember(lesson.id) { mutableStateOf(false) }

    val currentQuestion = lesson.quiz.getOrNull(qIndex)

    LaunchedEffect(selectedOpt, qIndex) {
        if (selectedOpt != null && settings.autoAdvanceQuiz && currentQuestion != null) {
            delay(1300)
            if (qIndex + 1 < lesson.quiz.size) {
                qIndex++
                selectedOpt = null
            } else if (!quizFinished) {
                quizFinished = true
                soundHaptics.playCelebration(settings.sfxEnabled, view)
                onComplete(30L + (comboCount * 5L))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("lesson_back_btn")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            Column(modifier = Modifier.weight(1f)) {
                EnglishText(lesson.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                ArabicTextBlock(lesson.arabicTitle, color = MaterialTheme.colorScheme.primary)
            }
            FilledTonalButton(onClick = { showArabic = !showArabic }) {
                Text(stringResource(if (showArabic) R.string.hide_arabic_toggle else R.string.show_arabic_toggle))
            }
        }

        if (showArabic) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ArabicTextBlock(text = lesson.arabicExplanation)
                    FahhemniChipButton(onClick = { onOpenFahhemni(lesson.title, lesson.arabicExplanation) })
                }
            }
        }

        // Bilingual Examples
        lesson.examples.forEach { ex ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        EnglishText(ex.en, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        if (showArabic) {
                            ArabicTextBlock(ex.ar, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    AudioSpeakButton(speaking = false, onClick = { onSpeak(ex.en) })
                }
            }
        }

        // Tap-to-Order Sentence Builder
        if (targetWords.size >= 3) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("🧩 ${stringResource(R.string.sentence_builder_title)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.sentence_builder_hint), style = MaterialTheme.typography.bodySmall)

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val assembled = chosenWordIndices.joinToString(" ") { shuffledWords[it] }
                        EnglishText(
                            text = assembled.ifBlank { "..." },
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    EnglishLtrBlock(modifier = Modifier.fillMaxWidth()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            shuffledWords.forEachIndexed { idx, word ->
                                val used = idx in chosenWordIndices
                                FilterChip(
                                    selected = used,
                                    onClick = {
                                        chosenWordIndices = if (used) chosenWordIndices - idx else chosenWordIndices + idx
                                        builderResult = null
                                    },
                                    label = { Text(word) }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            chosenWordIndices = emptyList()
                            builderResult = null
                        }) { Text(stringResource(R.string.clear_words)) }
                        Button(
                            onClick = {
                                val built = chosenWordIndices.joinToString(" ") { shuffledWords[it] }
                                val ok = built.equals(targetWords.joinToString(" "), ignoreCase = true)
                                builderResult = ok
                                if (ok) soundHaptics.playCorrect(settings.sfxEnabled, view)
                                else {
                                    soundHaptics.playError(settings.sfxEnabled, view)
                                    onLogMistake(MistakeCategory.GRAMMAR_TENSES)
                                }
                            },
                            enabled = chosenWordIndices.isNotEmpty()
                        ) { Text(stringResource(R.string.check_answer)) }
                    }
                    builderResult?.let { ok ->
                        Text(
                            text = if (ok) "✅ ممتاز! ترتيب الجملة صحيح تماماً" else "❌ حاول مرة أخرى — الجملة الصحيحة: $builderTarget",
                            color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        // Interactive Lesson Quiz
        if (currentQuestion != null) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Quiz ${qIndex + 1} / ${lesson.quiz.size}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (comboCount > 0) {
                            Text("🔥 Combo x$comboCount", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    EnglishText(currentQuestion.question, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)

                    currentQuestion.options.forEachIndexed { idx, opt ->
                        val isCorrect = idx == currentQuestion.answerIndex
                        val prefix = when {
                            selectedOpt == null -> ""
                            isCorrect -> "✅ "
                            selectedOpt == idx -> "❌ "
                            else -> ""
                        }
                        OutlinedButton(
                            onClick = {
                                if (selectedOpt == null) {
                                    selectedOpt = idx
                                    if (isCorrect) {
                                        comboCount++
                                        soundHaptics.playCorrect(settings.sfxEnabled, view)
                                    } else {
                                        comboCount = 0
                                        soundHaptics.playError(settings.sfxEnabled, view)
                                        onLogMistake(MistakeCategory.GRAMMAR_TENSES)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text("$prefix$opt")
                        }
                    }

                    if (selectedOpt != null) {
                        ArabicTextBlock("💡 ${currentQuestion.arabicExplanation}", color = MaterialTheme.colorScheme.primary)
                        if (!settings.autoAdvanceQuiz) {
                            Button(
                                onClick = {
                                    if (qIndex + 1 < lesson.quiz.size) {
                                        qIndex++
                                        selectedOpt = null
                                    } else if (!quizFinished) {
                                        quizFinished = true
                                        soundHaptics.playCelebration(settings.sfxEnabled, view)
                                        onComplete(30L + (comboCount * 5L))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text(stringResource(R.string.next)) }
                        }
                    }
                    if (quizFinished || isCompleted) {
                        Text(
                            text = "🎉 أحسنت! اكتمل هذا الدرس وحصلت على نقاط XP.",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Personal Study Notes
        PersonalNotesCard(
            noteKey = "lesson_${lesson.id}",
            initialNote = initialNote,
            onSaveNote = onSaveNote
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun DailyChallengeDialog(
    level: CefrLevel,
    sfxEnabled: Boolean,
    soundHaptics: SoundHapticsManager,
    onComplete: (Long) -> Unit,
    onLogMistake: (MistakeCategory) -> Unit,
    onDismiss: () -> Unit
) {
    val view = LocalView.current
    val questions = remember(level) {
        val pool = CurriculumData.lessonsFor(level).flatMap { it.quiz } +
            CurriculumData.lessons.flatMap { it.quiz }
        pool.distinctBy { it.question }.shuffled().take(5)
    }
    var secondsLeft by remember { mutableIntStateOf(180) }
    var index by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    LaunchedEffect(finished) {
        while (!finished && secondsLeft > 0) {
            delay(1000)
            secondsLeft--
        }
        if (secondsLeft == 0) finished = true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("⚡ ${stringResource(R.string.daily_challenge_title)}", style = MaterialTheme.typography.titleMedium)
                Text("${secondsLeft / 60}:%02d".format(secondsLeft % 60), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        },
        text = {
            val q = questions.getOrNull(index)
            if (finished || q == null) {
                val earnedXp = (score * 12L + combo * 5L).coerceAtLeast(10L)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🎉 النتيجة: $score / ${questions.size}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("مكافأة التحدي: +$earnedXp XP", color = MaterialTheme.colorScheme.primary)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LinearProgressIndicator(
                        progress = { (index + 1f) / questions.size.coerceAtLeast(1) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("Combo x$combo · Q ${index + 1}/${questions.size}", style = MaterialTheme.typography.labelMedium)
                    }
                    EnglishText(q.question, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    q.options.forEachIndexed { optIdx, opt ->
                        OutlinedButton(
                            onClick = {
                                if (optIdx == q.answerIndex) {
                                    score++
                                    combo++
                                    soundHaptics.playCorrect(sfxEnabled, view)
                                } else {
                                    combo = 0
                                    soundHaptics.playError(sfxEnabled, view)
                                    onLogMistake(MistakeCategory.VOCABULARY)
                                }
                                if (index + 1 < questions.size) index++ else {
                                    finished = true
                                    soundHaptics.playCelebration(sfxEnabled, view)
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text(opt) }
                    }
                }
            }
        },
        confirmButton = {
            if (finished) {
                val earnedXp = (score * 12L + combo * 5L).coerceAtLeast(10L)
                Button(onClick = { onComplete(earnedXp) }) {
                    Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("+$earnedXp XP")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        }
    )
}
