package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.SoundHapticsManager
import com.example.data.AppSettings
import com.example.data.DictationWordDiff
import com.example.data.IpaSoundItem
import com.example.data.LinguisticLabsData
import com.example.data.MistakeCategory
import com.example.data.OfflineWordRow
import com.example.data.SyntaxSegment
import com.example.data.WordDiffStatus
import com.example.ui.components.ArabicTextBlock
import com.example.ui.components.EnglishLtrBlock
import com.example.ui.components.EnglishText
import com.example.ui.components.syntaxRoleColor
import com.example.ui.theme.PhoneticTextStyle
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveLabsView(
    settings: AppSettings,
    dictWordsPool: List<OfflineWordRow>,
    syntaxSegments: List<SyntaxSegment>,
    syntaxLoading: Boolean,
    soundHaptics: SoundHapticsManager,
    onSpeak: (String) -> Unit,
    onAnalyzeSyntax: (String) -> Unit,
    onUpdateWordBlitzHighScore: (Int) -> Unit,
    onAwardLabXp: (Long) -> Unit,
    onLogMistake: (MistakeCategory) -> Unit
) {
    var selectedLab by remember { mutableIntStateOf(0) }
    val labTitles = listOf(
        "🎧 Dictation",
        "🎨 Syntax",
        "⚡ 60s Blitz",
        "🗣️ 44 IPA",
        "⚖️ Confusables"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            labTitles.forEachIndexed { idx, title ->
                FilterChip(
                    selected = selectedLab == idx,
                    onClick = { selectedLab = idx },
                    label = { Text(title) },
                    modifier = Modifier.testTag("lab_chip_$idx")
                )
            }
        }

        when (selectedLab) {
            0 -> ListeningDictationLab(
                sfxEnabled = settings.sfxEnabled,
                soundHaptics = soundHaptics,
                onSpeak = onSpeak,
                onAwardXp = onAwardLabXp,
                onLogMistake = onLogMistake
            )
            1 -> VisualSentenceAnalyzerLab(
                segments = syntaxSegments,
                loading = syntaxLoading,
                onAnalyze = onAnalyzeSyntax,
                onSpeak = onSpeak
            )
            2 -> WordBlitzArcadeLab(
                pool = dictWordsPool,
                highScore = settings.wordBlitzHighScore,
                sfxEnabled = settings.sfxEnabled,
                soundHaptics = soundHaptics,
                onFinishScore = onUpdateWordBlitzHighScore
            )
            3 -> IpaPhoneticChartLab(onSpeak = onSpeak)
            4 -> ConfusableWordsLab(
                sfxEnabled = settings.sfxEnabled,
                soundHaptics = soundHaptics,
                onSpeak = onSpeak,
                onAwardXp = onAwardLabXp,
                onLogMistake = onLogMistake
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ListeningDictationLab(
    sfxEnabled: Boolean,
    soundHaptics: SoundHapticsManager,
    onSpeak: (String) -> Unit,
    onAwardXp: (Long) -> Unit,
    onLogMistake: (MistakeCategory) -> Unit
) {
    val view = LocalView.current
    var idx by remember { mutableIntStateOf(0) }
    val item = LinguisticLabsData.dictationSentences[idx % LinguisticLabsData.dictationSentences.size]
    var typed by remember(item.id) { mutableStateOf("") }
    var result by remember(item.id) { mutableStateOf<Pair<Int, List<DictationWordDiff>>?>(null) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("🎧 ${stringResource(R.string.lab_dictation_title)} (${item.level.code})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            ArabicTextBlock("تلميح المعنى: ${item.arabicHint}", color = MaterialTheme.colorScheme.onSurfaceVariant)

            FilledTonalButton(
                onClick = { onSpeak(item.sentence) },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Listen to Sentence")
            }

            OutlinedTextField(
                value = typed,
                onValueChange = { typed = it },
                label = { Text("Type exactly what you hear…") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val ev = LinguisticLabsData.evaluateDictation(item.sentence, typed)
                        result = ev
                        if (ev.first >= 80) {
                            soundHaptics.playCorrect(sfxEnabled, view)
                            onAwardXp(15L)
                        } else {
                            soundHaptics.playError(sfxEnabled, view)
                            onLogMistake(MistakeCategory.SPELLING)
                        }
                    },
                    enabled = typed.isNotBlank(),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text(stringResource(R.string.check_answer)) }

                OutlinedButton(
                    onClick = { idx++ },
                    modifier = Modifier.height(48.dp)
                ) { Text(stringResource(R.string.next)) }
            }

            result?.let { (score, diffs) ->
                Text("Accuracy: $score%", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                EnglishLtrBlock(modifier = Modifier.fillMaxWidth()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        diffs.forEach { d ->
                            val col = when (d.status) {
                                WordDiffStatus.EXACT -> Color(0xFF059669)
                                WordDiffStatus.TYPO -> Color(0xFFD97706)
                                WordDiffStatus.MISSING -> Color(0xFFDC2626)
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = col.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, col)
                            ) {
                                Text(
                                    text = if (d.status == WordDiffStatus.TYPO) "${d.typed} → ${d.expected}" else d.expected,
                                    color = col,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VisualSentenceAnalyzerLab(
    segments: List<SyntaxSegment>,
    loading: Boolean,
    onAnalyze: (String) -> Unit,
    onSpeak: (String) -> Unit
) {
    var input by remember { mutableStateOf("Seismic reflection surveys accurately map deep hydrocarbon reservoirs beneath the desert.") }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("🎨 ${stringResource(R.string.lab_analyzer_title)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("Enter any English sentence…") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onAnalyze(input) },
                    enabled = input.isNotBlank(),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    if (loading) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                    else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Analyze Structure")
                    }
                }
                FilledTonalButton(onClick = { onSpeak(input) }, modifier = Modifier.height(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                }
            }

            if (segments.isNotEmpty()) {
                EnglishLtrBlock(modifier = Modifier.fillMaxWidth()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        segments.forEach { seg ->
                            val col = syntaxRoleColor(seg.role)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = col.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, col)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Text(seg.text, fontWeight = FontWeight.Bold, color = col)
                                    Text("${seg.role.labelEn} · ${seg.role.labelAr}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                segments.forEach { seg ->
                    ArabicTextBlock("• ${seg.text}: ${seg.explanationArabic}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun WordBlitzArcadeLab(
    pool: List<OfflineWordRow>,
    highScore: Int,
    sfxEnabled: Boolean,
    soundHaptics: SoundHapticsManager,
    onFinishScore: (Int) -> Unit
) {
    val view = LocalView.current
    var running by remember { mutableStateOf(false) }
    var timeLeft by remember { mutableIntStateOf(60) }
    var score by remember { mutableIntStateOf(0) }
    var roundKey by remember { mutableIntStateOf(0) }

    val activePool = remember(pool) {
        pool.filter { it.word.isNotBlank() && it.arabic.isNotBlank() }.ifEmpty {
            listOf(
                OfflineWordRow(1, "analyze", "", "verb", "B1", "يحلل", "", ""),
                OfflineWordRow(2, "resilient", "", "adj", "B2", "مرن وقادر على التكيف", "", ""),
                OfflineWordRow(3, "strategy", "", "noun", "B1", "استراتيجية", "", ""),
                OfflineWordRow(4, "achieve", "", "verb", "A2", "يحقق / ينجز", "", "")
            )
        }
    }

    val currentTarget = remember(roundKey, activePool) { activePool.random() }
    val options = remember(roundKey, currentTarget) {
        (activePool.filter { it.word != currentTarget.word }.shuffled().take(3) + currentTarget).shuffled()
    }

    LaunchedEffect(running) {
        if (running) {
            while (timeLeft > 0 && running) {
                delay(1000)
                timeLeft--
            }
            if (timeLeft == 0) {
                running = false
                soundHaptics.playCelebration(sfxEnabled, view)
                onFinishScore(score)
            }
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("⚡ ${stringResource(R.string.lab_blitz_title)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("🏆 ${stringResource(R.string.high_score_label)}: $highScore", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }

            if (!running) {
                Text(
                    text = if (score > 0) "Last Score: $score points! Ready to beat it?" else stringResource(R.string.lab_blitz_desc),
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = {
                        score = 0
                        timeLeft = 60
                        roundKey++
                        running = true
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Start 60-Second Blitz")
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("⏱️ ${timeLeft}s", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    Text("Score: $score", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                EnglishText(currentTarget.word, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                options.forEach { opt ->
                    OutlinedButton(
                        onClick = {
                            if (opt.word == currentTarget.word) {
                                score += 10
                                soundHaptics.playCorrect(sfxEnabled, view)
                            } else {
                                score = (score - 3).coerceAtLeast(0)
                                soundHaptics.playError(sfxEnabled, view)
                            }
                            roundKey++
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(opt.arabic)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IpaPhoneticChartLab(
    onSpeak: (String) -> Unit
) {
    var selectedCat by remember { mutableStateOf("Monophthongs") }
    var selectedSound by remember { mutableStateOf<IpaSoundItem>(LinguisticLabsData.ipaSounds44.first()) }
    val filtered = remember(selectedCat) {
        LinguisticLabsData.ipaSounds44.filter { it.category == selectedCat }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("🗣️ ${stringResource(R.string.lab_ipa_title)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Monophthongs", "Diphthongs", "Consonants").forEach { cat ->
                    FilterChip(
                        selected = selectedCat == cat,
                        onClick = {
                            selectedCat = cat
                            LinguisticLabsData.ipaSounds44.firstOrNull { it.category == cat }?.let { selectedSound = it }
                        },
                        label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            EnglishLtrBlock(modifier = Modifier.fillMaxWidth()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    filtered.forEach { sound ->
                        val active = selectedSound.symbol == sound.symbol
                        Surface(
                            onClick = {
                                selectedSound = sound
                                onSpeak(sound.speakCue)
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        ) {
                            Text(
                                text = sound.symbol,
                                style = PhoneticTextStyle,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EnglishLtrBlock {
                        Text(selectedSound.symbol, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    ArabicTextBlock(selectedSound.arabicGuide)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        selectedSound.examples.forEach { word ->
                            FilledTonalButton(onClick = { onSpeak(word) }) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(word)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfusableWordsLab(
    sfxEnabled: Boolean,
    soundHaptics: SoundHapticsManager,
    onSpeak: (String) -> Unit,
    onAwardXp: (Long) -> Unit,
    onLogMistake: (MistakeCategory) -> Unit
) {
    val view = LocalView.current
    var answeredMap by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LinguisticLabsData.confusableWords.forEach { item ->
            val chosen = answeredMap[item.id]
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EnglishText(item.titleEn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    ArabicTextBlock(item.titleAr, color = MaterialTheme.colorScheme.primary)
                    ArabicTextBlock(item.ruleAr, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    item.examples.forEach { (en, ar) ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                EnglishText(en, style = MaterialTheme.typography.bodyMedium)
                                ArabicTextBlock(ar, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            FilledTonalButton(onClick = { onSpeak(en) }) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    EnglishText("Mini-Quiz: ${item.quizQuestion}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        item.quizOptions.forEachIndexed { idx, opt ->
                            val prefix = when {
                                chosen == null -> ""
                                idx == item.answerIndex -> "✅ "
                                chosen == idx -> "❌ "
                                else -> ""
                            }
                            OutlinedButton(
                                onClick = {
                                    if (chosen == null) {
                                        answeredMap = answeredMap + (item.id to idx)
                                        if (idx == item.answerIndex) {
                                            soundHaptics.playCorrect(sfxEnabled, view)
                                            onAwardXp(10L)
                                        } else {
                                            soundHaptics.playError(sfxEnabled, view)
                                            onLogMistake(MistakeCategory.PREPOSITIONS)
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("$prefix$opt", maxLines = 1) }
                        }
                    }
                    if (chosen != null) {
                        ArabicTextBlock("💡 ${item.quizTipAr}", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
