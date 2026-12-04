package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.audio.CommuteAudioItem
import com.example.audio.CommuteAudioService
import com.example.audio.PronunciationScorer
import com.example.audio.SoundHapticsManager
import com.example.audio.SpeakingEvaluationResult
import com.example.audio.VoiceRecognizerController
import com.example.data.AppSettings
import com.example.data.CefrLevel
import com.example.data.CurriculumData
import com.example.data.DictionaryEntry
import com.example.data.SpeechAccent
import com.example.data.UserProgress
import com.example.data.WordBookmark
import com.example.ui.components.ArabicTextBlock
import com.example.ui.components.AudioSpeakButton
import com.example.ui.components.DictionaryEntrySheet
import com.example.ui.components.EnglishLtrBlock
import com.example.ui.components.EnglishText
import com.example.ui.components.FahhemniChipButton
import com.example.ui.components.VoicePersonaBar
import com.example.ui.theme.PhoneticTextStyle
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun PracticeScreen(
    progress: UserProgress,
    settings: AppSettings,
    bookmarks: List<WordBookmark>,
    soundHaptics: SoundHapticsManager,
    onSpeak: (String) -> Unit,
    onToggleWordMastered: (String) -> Unit,
    onCompleteReading: (String) -> Unit,
    onCompleteSpeaking: (String) -> Unit,
    onToggleBookmark: (DictionaryEntry) -> Unit,
    onLookupWordOffline: suspend (String) -> DictionaryEntry?,
    onSelectVoicePersona: (com.example.data.VoicePersona) -> Unit,
    onOpenFahhemni: (String, String) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) }
    val activeLevel = CefrLevel.fromCode(progress.currentLevel)
    val accent = SpeechAccent.fromCode(progress.accent)

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = activeTab) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = { Text(stringResource(R.string.practice_flashcards)) },
                modifier = Modifier.testTag("practice_tab_flashcards")
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = { Text(stringResource(R.string.practice_reading)) },
                modifier = Modifier.testTag("practice_tab_reading")
            )
            Tab(
                selected = activeTab == 2,
                onClick = { activeTab = 2 },
                text = { Text(stringResource(R.string.practice_speaking)) },
                modifier = Modifier.testTag("practice_tab_speaking")
            )
        }

        when (activeTab) {
            0 -> SwipeFlashcardsTab(
                progress = progress,
                settings = settings,
                soundHaptics = soundHaptics,
                onSpeak = onSpeak,
                onToggleMastered = onToggleWordMastered,
                onToggleBookmark = onToggleBookmark,
                onSelectVoicePersona = onSelectVoicePersona,
                onOpenFahhemni = onOpenFahhemni
            )
            1 -> ReadingLookupTab(
                level = activeLevel,
                accent = accent,
                progress = progress,
                bookmarks = bookmarks,
                onSpeak = onSpeak,
                onCompleteReading = onCompleteReading,
                onToggleBookmark = onToggleBookmark,
                onLookupWordOffline = onLookupWordOffline,
                onOpenFahhemni = onOpenFahhemni
            )
            2 -> SpeakingDrillTab(
                level = activeLevel,
                settings = settings,
                progress = progress,
                onSpeak = onSpeak,
                onCompleteSpeaking = onCompleteSpeaking
            )
        }
    }
}

@Composable
private fun SwipeFlashcardsTab(
    progress: UserProgress,
    settings: AppSettings,
    soundHaptics: SoundHapticsManager,
    onSpeak: (String) -> Unit,
    onToggleMastered: (String) -> Unit,
    onToggleBookmark: (DictionaryEntry) -> Unit,
    onSelectVoicePersona: (com.example.data.VoicePersona) -> Unit,
    onOpenFahhemni: (String, String) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val commuteState by CommuteAudioService.state.collectAsState()

    var selectedDeckIdx by remember { mutableIntStateOf(0) }
    val deck = CurriculumData.vocabDecks[selectedDeckIdx]
    var cardIndex by remember(deck.id) { mutableIntStateOf(0) }
    var flipped by remember(deck.id, cardIndex) { mutableStateOf(false) }
    var dragOffsetX by remember(deck.id, cardIndex) { mutableFloatStateOf(0f) }

    val word = deck.words[cardIndex % deck.words.size]
    val isMastered = progress.masteredWordIds.contains(word.id)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Background Audio Commute Mode Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Headphones, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.commute_mode_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (commuteState.isRunning) "${commuteState.currentEnglish} — ${commuteState.currentArabic}"
                            else stringResource(R.string.commute_mode_subtitle),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!commuteState.isRunning) {
                        Button(
                            onClick = {
                                val items = deck.words.map { CommuteAudioItem(it.word, it.arabicMeaning, it.example) }
                                CommuteAudioService.start(context, items, progress.accent)
                            },
                            modifier = Modifier.testTag("start_commute_audio_btn")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.commute_mode_start))
                        }
                    } else {
                        FilledTonalButton(onClick = { CommuteAudioService.togglePause(context) }) {
                            Icon(if (commuteState.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(if (commuteState.isPaused) R.string.play else R.string.pause))
                        }
                        FilledTonalButton(onClick = { CommuteAudioService.skipNext(context) }) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = null)
                        }
                        OutlinedButton(onClick = { CommuteAudioService.stop(context) }) {
                            Icon(Icons.Rounded.Stop, contentDescription = null)
                        }
                    }
                }
            }
        }

        VoicePersonaBar(selectedPersona = settings.voicePersona, onSelectPersona = onSelectVoicePersona)

        // Deck Selector
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CurriculumData.vocabDecks.forEachIndexed { idx, d ->
                FilterChip(
                    selected = selectedDeckIdx == idx,
                    onClick = { selectedDeckIdx = idx },
                    label = { Text("${d.category} (${d.levelRange})") }
                )
            }
        }

        Text(
            text = stringResource(R.string.swipe_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Swipeable Flashcard
        Card(
            onClick = { flipped = !flipped },
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(
                width = if (dragOffsetX > 40f || dragOffsetX < -40f) 2.5.dp else 1.dp,
                color = when {
                    dragOffsetX > 40f -> MaterialTheme.colorScheme.primary
                    dragOffsetX < -40f -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
            ),
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(dragOffsetX.roundToInt(), 0) }
                .pointerInput(word.id) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (dragOffsetX > 130f) {
                                if (!isMastered) onToggleMastered(word.id)
                                soundHaptics.playCorrect(settings.sfxEnabled, view)
                                cardIndex = (cardIndex + 1) % deck.words.size
                            } else if (dragOffsetX < -130f) {
                                soundHaptics.playError(settings.sfxEnabled, view)
                                cardIndex = (cardIndex + 1) % deck.words.size
                            }
                            dragOffsetX = 0f
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            dragOffsetX = (dragOffsetX + dragAmount).coerceIn(-240f, 240f)
                        }
                    )
                }
                .testTag("swipeable_flashcard")
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${(cardIndex % deck.words.size) + 1} / ${deck.words.size}", style = MaterialTheme.typography.labelMedium)
                    if (isMastered) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Mastered", tint = MaterialTheme.colorScheme.primary)
                    }
                    AudioSpeakButton(speaking = false, onClick = { onSpeak(word.word) })
                }

                EnglishText(
                    text = word.word,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                if (settings.showIpa && word.phonetic.isNotBlank()) {
                    EnglishLtrBlock {
                        Text(word.phonetic, style = PhoneticTextStyle, color = MaterialTheme.colorScheme.primary)
                    }
                }

                if (flipped) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ArabicTextBlock(word.arabicMeaning, isTitle = true, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            EnglishText(word.example, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                } else {
                    Text(
                        text = "اضغط على البطاقة لإظهار المعنى والمثال",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            cardIndex = (cardIndex + 1) % deck.words.size
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Again")
                    }
                    Button(
                        onClick = {
                            if (!isMastered) onToggleMastered(word.id)
                            soundHaptics.playCorrect(settings.sfxEnabled, view)
                            cardIndex = (cardIndex + 1) % deck.words.size
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Easy / Master")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = {
                        onToggleBookmark(DictionaryEntry(word.word, word.phonetic, word.arabicMeaning, word.example, word.category))
                    }) {
                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.save))
                    }
                    FahhemniChipButton(onClick = { onOpenFahhemni(word.word, word.example) })
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReadingLookupTab(
    level: CefrLevel,
    accent: SpeechAccent,
    progress: UserProgress,
    bookmarks: List<WordBookmark>,
    onSpeak: (String) -> Unit,
    onCompleteReading: (String) -> Unit,
    onToggleBookmark: (DictionaryEntry) -> Unit,
    onLookupWordOffline: suspend (String) -> DictionaryEntry?,
    onOpenFahhemni: (String, String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val items = remember(level) {
        CurriculumData.readingItems.filter { it.level == level }.ifEmpty { CurriculumData.readingItems }
    }
    var idx by remember(level) { mutableIntStateOf(0) }
    val item = items[idx % items.size]
    var chosenAnswer by remember(item.id) { mutableStateOf<Int?>(null) }
    var activeLookup by remember { mutableStateOf<DictionaryEntry?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            EnglishText(item.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            AudioSpeakButton(speaking = false, onClick = { onSpeak(item.text) })
        }

        Text("اضغط على أي كلمة في النص لترجمتها فوراً من القاموس المحلي:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            EnglishLtrBlock(modifier = Modifier.padding(14.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.text.split(Regex("\\s+")).forEach { token ->
                        Surface(
                            onClick = {
                                scope.launch {
                                    val found = onLookupWordOffline(token) ?: DictionaryEntry(
                                        word = token.replace(Regex("[^A-Za-z'-]"), ""),
                                        phonetic = "",
                                        arabicMeaning = "اضغط «فهمني» لشرح الكلمة في السياق",
                                        example = item.text.take(140),
                                        category = "Reading"
                                    )
                                    activeLookup = found
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ) {
                            EnglishText(
                                text = token,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EnglishText(item.question, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                item.options.forEachIndexed { oIdx, opt ->
                    val prefix = when {
                        chosenAnswer == null -> ""
                        oIdx == item.answerIndex -> "✅ "
                        chosenAnswer == oIdx -> "❌ "
                        else -> ""
                    }
                    OutlinedButton(
                        onClick = {
                            if (chosenAnswer == null) {
                                chosenAnswer = oIdx
                                if (oIdx == item.answerIndex) onCompleteReading(item.id)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("$prefix$opt") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { idx = (idx + 1) % items.size }) {
                        Text(stringResource(R.string.next))
                    }
                    FahhemniChipButton(onClick = { onOpenFahhemni(item.title, item.text) })
                }
            }
        }
    }

    activeLookup?.let { entry ->
        val isSaved = bookmarks.any { it.word.equals(entry.word, ignoreCase = true) }
        DictionaryEntrySheet(
            entry = entry,
            bookmarked = isSaved,
            accent = accent,
            onDismiss = { activeLookup = null },
            onSpeak = onSpeak,
            onToggleBookmark = { onToggleBookmark(entry) },
            onOpenFahhemni = { onOpenFahhemni(entry.word, item.text) }
        )
    }
}

@Composable
private fun SpeakingDrillTab(
    level: CefrLevel,
    settings: AppSettings,
    progress: UserProgress,
    onSpeak: (String) -> Unit,
    onCompleteSpeaking: (String) -> Unit
) {
    val context = LocalContext.current
    val recognizer = remember { VoiceRecognizerController(context) }
    DisposableEffect(Unit) { onDispose { recognizer.stopListening() } }

    val prompts = remember(level) {
        CurriculumData.speakingPrompts.filter { it.level == level }.ifEmpty { CurriculumData.speakingPrompts }
    }
    var idx by remember(level) { mutableIntStateOf(0) }
    val prompt = prompts[idx % prompts.size]

    var listening by remember { mutableStateOf(false) }
    var partial by remember { mutableStateOf("") }
    var evalResult by remember(prompt.id) { mutableStateOf<SpeakingEvaluationResult?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun beginListening() {
        errorMsg = null
        recognizer.startListening(
            accent = settings.recognitionDialect,
            onPartialResult = { partial = it },
            onFinalResult = { spoken ->
                partial = spoken
                val ev = PronunciationScorer.evaluate(prompt.text, spoken)
                evalResult = ev
                if (ev.matchPercent >= 65) onCompleteSpeaking(prompt.id)
            },
            onError = { errorMsg = it },
            onListeningChanged = { listening = it }
        )
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) beginListening() else errorMsg = "Microphone permission is required."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("Dialect: ${if (settings.recognitionDialect == SpeechAccent.UK) "🇬🇧 en-GB" else "🇺🇸 en-US"}", style = MaterialTheme.typography.labelMedium)
                    AudioSpeakButton(speaking = false, onClick = { onSpeak(prompt.text) })
                }
                EnglishText(prompt.text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                ArabicTextBlock(prompt.arabicHint, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Button(
                    onClick = {
                        if (listening) {
                            recognizer.stopListening()
                            listening = false
                        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            beginListening()
                        } else {
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("speaking_drill_mic_btn")
                ) {
                    Icon(if (listening) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (listening) stringResource(R.string.voice_listening) else stringResource(R.string.voice_tap_to_speak))
                }

                if (partial.isNotBlank()) {
                    EnglishText("You said: $partial", style = MaterialTheme.typography.bodyMedium)
                }
                evalResult?.let { ev ->
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)) {
                        Text(
                            text = "🎯 Pronunciation Match: ${ev.matchPercent}%",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

                OutlinedButton(onClick = { idx = (idx + 1) % prompts.size }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.next))
                }
            }
        }
    }
}
