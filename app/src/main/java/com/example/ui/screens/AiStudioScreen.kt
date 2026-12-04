package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.audio.RichSpeechResult
import com.example.audio.VoiceRecognizerController
import com.example.audio.WordConfidence
import com.example.data.AppSettings
import com.example.data.CefrLevel
import com.example.data.GeoCurriculumData
import com.example.data.RoleplayMessage
import com.example.data.WritingEntry
import com.example.data.WritingEvaluation
import com.example.ui.components.AiErrorState
import com.example.ui.components.ArabicTextBlock
import com.example.ui.components.AudioSpeakButton
import com.example.ui.components.EnglishLtrBlock
import com.example.ui.components.EnglishText
import com.example.ui.components.FahhemniChipButton
import com.example.ui.components.OfflineArabicBanner
import com.example.util.ExternalLinksHelper
import com.example.viewmodel.VoiceDialogueTurn

@Composable
fun AiStudioScreen(
    level: CefrLevel,
    settings: AppSettings,
    isOnline: Boolean,
    // Voice Coach
    voiceScenario: String,
    voiceTurns: List<VoiceDialogueTurn>,
    voiceLoading: Boolean,
    voiceError: String?,
    shadowingTarget: String?,
    onSelectVoiceScenario: (String) -> Unit,
    onSubmitVoiceUtterance: (RichSpeechResult, Boolean, (() -> Unit)?) -> Unit,
    onStartShadowing: (String, Int) -> Unit,
    onCancelShadowing: () -> Unit,
    // Roleplay Chat
    roleplayScenario: String,
    roleplayMessages: List<RoleplayMessage>,
    roleplayLoading: Boolean,
    roleplayError: String?,
    onSelectRoleplayScenario: (String) -> Unit,
    onSendRoleplayMessage: (String) -> Unit,
    // Writing Lab
    writingLoading: Boolean,
    writingError: String?,
    latestWritingEval: WritingEvaluation?,
    writingHistory: List<WritingEntry>,
    onEvaluateWriting: (String) -> Unit,
    onDeleteWriting: (String) -> Unit,
    // Shared
    onSpeak: (String) -> Unit,
    onOpenFahhemni: (String, String) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = activeTab) {
            Tab(
                selected = activeTab == 0,
                onClick = { activeTab = 0 },
                text = { Text("🎙️ ${stringResource(R.string.ai_tab_voice)}", maxLines = 1) },
                modifier = Modifier.testTag("ai_tab_voice")
            )
            Tab(
                selected = activeTab == 1,
                onClick = { activeTab = 1 },
                text = { Text(stringResource(R.string.ai_tab_roleplay), maxLines = 1) },
                modifier = Modifier.testTag("ai_tab_roleplay")
            )
            Tab(
                selected = activeTab == 2,
                onClick = { activeTab = 2 },
                text = { Text(stringResource(R.string.ai_tab_writing), maxLines = 1) },
                modifier = Modifier.testTag("ai_tab_writing")
            )
        }

        when (activeTab) {
            0 -> VoiceConversationCoachTab(
                level = level,
                settings = settings,
                isOnline = isOnline,
                scenario = voiceScenario,
                turns = voiceTurns,
                loading = voiceLoading,
                error = voiceError,
                shadowingTarget = shadowingTarget,
                onSelectScenario = onSelectVoiceScenario,
                onSubmitUtterance = onSubmitVoiceUtterance,
                onStartShadowing = onStartShadowing,
                onCancelShadowing = onCancelShadowing,
                onSpeak = onSpeak,
                onOpenFahhemni = onOpenFahhemni
            )
            1 -> RoleplayChatTab(
                level = level,
                settings = settings,
                isOnline = isOnline,
                scenario = roleplayScenario,
                messages = roleplayMessages,
                loading = roleplayLoading,
                error = roleplayError,
                onSelectScenario = onSelectRoleplayScenario,
                onSendMessage = onSendRoleplayMessage,
                onSpeak = onSpeak,
                onOpenFahhemni = onOpenFahhemni
            )
            2 -> WritingLabTab(
                isOnline = isOnline,
                loading = writingLoading,
                error = writingError,
                latestEval = latestWritingEval,
                history = writingHistory,
                onEvaluate = onEvaluateWriting,
                onDelete = onDeleteWriting,
                onSpeak = onSpeak
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VoiceConversationCoachTab(
    level: CefrLevel,
    settings: AppSettings,
    isOnline: Boolean,
    scenario: String,
    turns: List<VoiceDialogueTurn>,
    loading: Boolean,
    error: String?,
    shadowingTarget: String?,
    onSelectScenario: (String) -> Unit,
    onSubmitUtterance: (RichSpeechResult, Boolean, (() -> Unit)?) -> Unit,
    onStartShadowing: (String, Int) -> Unit,
    onCancelShadowing: () -> Unit,
    onSpeak: (String) -> Unit,
    onOpenFahhemni: (String, String) -> Unit
) {
    val context = LocalContext.current
    val recognizer = remember { VoiceRecognizerController(context) }
    DisposableEffect(Unit) { onDispose { recognizer.stopListening() } }

    var autoReplyHandsFree by remember { mutableStateOf(true) }
    var isListening by remember { mutableStateOf(false) }
    var partialTranscript by remember { mutableStateOf("") }
    var micError by remember { mutableStateOf<String?>(null) }
    var wordDrillTarget by remember { mutableStateOf<WordConfidence?>(null) }

    val scenarios = remember {
        listOf(
            "Free Talk",
            "Job Interview",
            "Restaurant & Café",
            "Airport & Hotel",
            "Doctor Visit",
            "Tech & Business",
            "Daily Life"
        ) + GeoCurriculumData.geoVoiceRoleplayScenarios
    }

    fun startVoiceCapture() {
        micError = null
        partialTranscript = ""
        recognizer.startListening(
            accent = settings.recognitionDialect,
            onPartialResult = { partialTranscript = it },
            onFinalResult = { },
            onRichResult = { rich ->
                partialTranscript = ""
                onSubmitUtterance(rich, autoReplyHandsFree) {
                    if (autoReplyHandsFree && ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                        startVoiceCapture()
                    }
                }
            },
            onError = { micError = it },
            onListeningChanged = { isListening = it }
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoiceCapture() else micError = "Microphone permission is required for Voice Conversation."
    }

    val pulse = rememberInfiniteTransition(label = "micPulse").animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.14f else 1f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "scale"
    )

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OfflineArabicBanner(isOnline = isOnline)

        // Scenario Chips (6 General + Free Talk + 4 Geo-Technical)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            scenarios.forEach { sc ->
                FilterChip(
                    selected = scenario == sc,
                    onClick = { onSelectScenario(sc) },
                    label = { Text(sc, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        // Auto-Reply Hands-Free Toggle
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("🔊 ${stringResource(R.string.voice_auto_reply)}", style = MaterialTheme.typography.labelLarge)
                Switch(checked = autoReplyHandsFree, onCheckedChange = { autoReplyHandsFree = it })
            }
        }

        if (shadowingTarget != null) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("🎯 ${stringResource(R.string.voice_shadow_mode_banner)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        TextButton(onClick = onCancelShadowing) { Text(stringResource(R.string.cancel)) }
                    }
                    EnglishText(shadowingTarget, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Conversation Feed
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (turns.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("🎙️ ${stringResource(R.string.voice_coach_title)} (${level.code})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            ArabicTextBlock("اختر سيناريو بالأعلى واضغط على الميكروفون للتحدث بالإنجليزية. سيقيّم النظام نطقك كلمة بكلمة ويعرض لك التصحيح الصوتي والنحوي فوراً.")
                        }
                    }
                }
            }

            items(turns, key = { it.id }) { turn ->
                if (turn.fromUser) {
                    val rich = turn.richSpeech
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("You", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                if (rich != null) {
                                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primary) {
                                        Text(
                                            text = "${stringResource(R.string.voice_pronunciation_score)}: ${rich.overallScore}%",
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            if (rich != null && rich.words.isNotEmpty()) {
                                EnglishLtrBlock(modifier = Modifier.fillMaxWidth()) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        rich.words.forEach { wc ->
                                            val chipColor = when {
                                                wc.confidencePercent >= 80 -> Color(0xFF059669)
                                                wc.confidencePercent >= 55 -> Color(0xFFD97706)
                                                else -> Color(0xFFDC2626)
                                            }
                                            Surface(
                                                onClick = {
                                                    onSpeak(wc.word)
                                                    wordDrillTarget = wc
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                color = chipColor.copy(alpha = 0.16f),
                                                border = BorderStroke(1.dp, chipColor)
                                            ) {
                                                Text(
                                                    text = "${wc.word} (${wc.confidencePercent}%)",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = chipColor,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                EnglishText(turn.text, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                } else {
                    val eval = turn.evaluation
                    var expandedFeedback by remember(turn.id) { mutableStateOf(eval?.hasMistakes == true) }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                EnglishText(turn.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                AudioSpeakButton(speaking = false, onClick = { onSpeak(turn.text) })
                            }
                            if (eval != null && (eval.hasMistakes || eval.explanationArabic.isNotBlank() || eval.phoneticTipArabic.isNotBlank())) {
                                Surface(
                                    onClick = { expandedFeedback = !expandedFeedback },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("💡 ${stringResource(R.string.voice_correction_title)}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                            Icon(if (expandedFeedback) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null)
                                        }
                                        if (expandedFeedback) {
                                            if (eval.correctedSentence.isNotBlank()) {
                                                EnglishText("✅ ${eval.correctedSentence}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            }
                                            if (eval.explanationArabic.isNotBlank()) {
                                                ArabicTextBlock(eval.explanationArabic)
                                            }
                                            if (eval.phoneticTipArabic.isNotBlank()) {
                                                ArabicTextBlock("🗣️ ${stringResource(R.string.voice_phonetic_tip)}: ${eval.phoneticTipArabic}", color = MaterialTheme.colorScheme.primary)
                                            }
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                FilledTonalButton(onClick = { onSpeak(eval.correctedSentence) }) {
                                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(stringResource(R.string.voice_listen_corrected), style = MaterialTheme.typography.labelSmall)
                                                }
                                                FilledTonalButton(onClick = { onStartShadowing(eval.correctedSentence, 72) }) {
                                                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(stringResource(R.string.voice_shadow_retry), style = MaterialTheme.typography.labelSmall)
                                                }
                                                FahhemniChipButton(onClick = { onOpenFahhemni(eval.correctedSentence, eval.explanationArabic) })
                                                OutlinedButton(onClick = {
                                                    ExternalLinksHelper.askInstinct(context, settings, eval.correctedSentence, eval.explanationArabic, level.code)
                                                }) {
                                                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Text("Instinct", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (partialTranscript.isNotBlank()) {
            EnglishText("… $partialTranscript", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
        (micError ?: error)?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        // Large Animated Tap-to-Speak Microphone Button
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Button(
                onClick = {
                    if (isListening) {
                        recognizer.stopListening()
                        isListening = false
                    } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                        startVoiceCapture()
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                enabled = !loading,
                shape = CircleShape,
                modifier = Modifier
                    .scale(pulse.value)
                    .height(58.dp)
                    .testTag("voice_coach_mic_button")
            ) {
                if (loading) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic, contentDescription = stringResource(R.string.cd_start_speaking))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isListening) stringResource(R.string.voice_listening) else stringResource(R.string.voice_tap_to_speak))
                }
            }
        }
    }

    // Focused Single-Word Pronunciation Mini-Drill Dialog
    wordDrillTarget?.let { wc ->
        AlertDialog(
            onDismissRequest = { wordDrillTarget = null },
            title = { Text("🗣️ ${stringResource(R.string.voice_word_drill_title)}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    EnglishText(wc.word, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Confidence: ${wc.confidencePercent}%", color = MaterialTheme.colorScheme.primary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { onSpeak(wc.word) }) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Listen Slowly")
                        }
                        OutlinedButton(onClick = {
                            val w = wc.word
                            wordDrillTarget = null
                            onOpenFahhemni(w, "Word pronunciation drill")
                        }) { Text("💡 فهمني") }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val targetWord = wc.word
                    val baseScore = wc.confidencePercent
                    wordDrillTarget = null
                    onStartShadowing(targetWord, baseScore)
                }) { Text(stringResource(R.string.voice_practice_word)) }
            },
            dismissButton = {
                TextButton(onClick = { wordDrillTarget = null }) { Text(stringResource(R.string.close)) }
            }
        )
    }
}

@Composable
private fun RoleplayChatTab(
    level: CefrLevel,
    settings: AppSettings,
    isOnline: Boolean,
    scenario: String,
    messages: List<RoleplayMessage>,
    loading: Boolean,
    error: String?,
    onSelectScenario: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onSpeak: (String) -> Unit,
    onOpenFahhemni: (String, String) -> Unit
) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    val scenarios = listOf("Job Interview", "Restaurant", "Airport & Travel", "Business Meeting", "Geophysics Interview")

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OfflineArabicBanner(isOnline = isOnline)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            scenarios.forEach { sc ->
                FilterChip(selected = scenario == sc, onClick = { onSelectScenario(sc) }, label = { Text(sc) })
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(messages, key = { it.id }) { msg ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (msg.fromUser) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            EnglishText(msg.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            if (!msg.fromUser) AudioSpeakButton(speaking = false, onClick = { onSpeak(msg.text) })
                        }
                        if (!msg.correction.isNullOrBlank()) {
                            EnglishText("✨ Better phrasing: ${msg.correction}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        if (!msg.arabicTip.isNullOrBlank()) {
                            ArabicTextBlock("💡 ${msg.arabicTip}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (!msg.fromUser) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FahhemniChipButton(onClick = { onOpenFahhemni(msg.text, msg.arabicTip.orEmpty()) })
                                OutlinedButton(onClick = {
                                    ExternalLinksHelper.askInstinct(context, settings, msg.text, scenario, level.code)
                                }) { Text("⚡ Instinct", style = MaterialTheme.typography.labelSmall) }
                            }
                        }
                    }
                }
            }
        }

        error?.let { errMsg ->
            val lastUserMsg = messages.lastOrNull { it.fromUser }?.text.orEmpty()
            AiErrorState(
                message = errMsg,
                onRetry = {
                    val toRetry = lastUserMsg.ifBlank { input }
                    if (toRetry.isNotBlank()) onSendMessage(toRetry)
                }
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Type your English reply…") },
                modifier = Modifier.weight(1f).testTag("roleplay_input")
            )
            Button(
                onClick = {
                    onSendMessage(input)
                    input = ""
                },
                enabled = !loading && input.isNotBlank() && isOnline,
                modifier = Modifier.height(52.dp).testTag("roleplay_send_btn")
            ) {
                if (loading) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                else Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = stringResource(R.string.cd_send_message))
            }
        }
    }
}

@Composable
private fun WritingLabTab(
    isOnline: Boolean,
    loading: Boolean,
    error: String?,
    latestEval: WritingEvaluation?,
    history: List<WritingEntry>,
    onEvaluate: (String) -> Unit,
    onDelete: (String) -> Unit,
    onSpeak: (String) -> Unit
) {
    var draft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OfflineArabicBanner(isOnline = isOnline)
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            label = { Text("Write a short English paragraph for AI scoring & correction…") },
            minLines = 4,
            maxLines = 8,
            modifier = Modifier.fillMaxWidth().testTag("writing_lab_input")
        )
        Button(
            onClick = { onEvaluate(draft) },
            enabled = !loading && draft.isNotBlank() && isOnline,
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("writing_lab_submit_btn")
        ) {
            if (loading) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
            else {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Evaluate Writing")
            }
        }
        error?.let { errMsg ->
            AiErrorState(
                message = errMsg,
                onRetry = { if (draft.isNotBlank()) onEvaluate(draft) }
            )
        }

        latestEval?.let { ev ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Score: ${ev.score} / 100", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        EnglishText(ev.correctedText, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        AudioSpeakButton(speaking = false, onClick = { onSpeak(ev.correctedText) })
                    }
                    ArabicTextBlock(ev.feedbackArabic)
                }
            }
        }

        if (history.isNotEmpty()) {
            Text("History (${history.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            history.forEach { item ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${item.level} · Score ${item.score}/100", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            IconButton(onClick = { onDelete(item.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.cd_delete_entry))
                            }
                        }
                        EnglishText(item.correctedText, style = MaterialTheme.typography.bodySmall)
                        ArabicTextBlock(item.feedbackArabic, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
