package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.audio.VoiceRecognizerController
import com.example.data.SpeechAccent
import com.example.data.room.SavedAiCreationEntity
import com.example.ui.components.ArabicTextBlock
import com.example.ui.components.EnglishText
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun SmartRequestScreen(
    loading: Boolean,
    error: String?,
    latestCreation: SavedAiCreationEntity?,
    savedCreations: List<SavedAiCreationEntity>,
    accent: SpeechAccent,
    onExecutePrompt: (String) -> Unit,
    onSelectCreation: (SavedAiCreationEntity) -> Unit,
    onTogglePlanTask: (SavedAiCreationEntity, String) -> Unit,
    onDeleteCreation: (String) -> Unit,
    onOpenBookById: (String) -> Unit,
    onOpenRoleplay: () -> Unit,
    onSpeak: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var promptText by remember { mutableStateOf("") }
    var isDictating by remember { mutableStateOf(false) }
    val voiceController = remember(context) { VoiceRecognizerController(context) }

    DisposableEffect(Unit) {
        onDispose { voiceController.stopListening() }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceController.startListening(
                accent = accent,
                onPartialResult = { promptText = it },
                onFinalResult = { promptText = it },
                onError = { isDictating = false },
                onListeningChanged = { isDictating = it }
            )
        }
    }

    val suggestions = remember {
        listOf(
            "أنشئ 8 بطاقات مفردات لمقابلة عمل تقنية",
            "اختبرني في الأزمنة الإنجليزية (5 أسئلة)",
            "اكتب قصة صوتية شيّقة عن الفضاء بمستوى B1",
            "صمّم خطة تعلم يومية لمدة أسبوع للـ IELTS",
            "تدرّب معي على محادثة حجز فندق في لندن",
            "فعّل الوضع الليلي وبطّئ سرعة النطق"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("smart_req_back_btn")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("✨ اطلب من التطبيق (Smart Studio)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("بطاقات · اختبارات · قصص صوتية · خطط دراسة · محادثات · تحكم بالتطبيق", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }

        // Prompt Input + Voice Dictation + Execute Button
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    label = { Text("اكتب أو أملِ طلبك بالعربية أو الإنجليزية...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("smart_req_input"),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (isDictating) {
                                    voiceController.stopListening()
                                    isDictating = false
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        voiceController.startListening(
                                            accent = accent,
                                            onPartialResult = { promptText = it },
                                            onFinalResult = { promptText = it },
                                            onError = { isDictating = false },
                                            onListeningChanged = { isDictating = it }
                                        )
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            modifier = Modifier.testTag("smart_req_mic_btn")
                        ) {
                            Icon(
                                imageVector = if (isDictating) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                contentDescription = "إملاء صوتي",
                                tint = if (isDictating) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )

                Button(
                    onClick = { onExecutePrompt(promptText) },
                    enabled = !loading && promptText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("smart_req_execute_btn")
                ) {
                    if (loading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("جاري التنفيذ وبناء المحتوى التفاعلي...")
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("نفّذ الطلب الآن")
                    }
                }

                if (!error.isNullOrBlank()) {
                    Text("⚠️ $error", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        // One-Tap Suggested Prompts
        Text("💡 اقتراحات سريعة بنقرة واحدة", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            suggestions.forEachIndexed { idx, chipText ->
                SuggestionChip(
                    onClick = {
                        promptText = chipText
                        onExecutePrompt(chipText)
                    },
                    label = { Text(chipText) },
                    modifier = Modifier.testTag("smart_req_chip_$idx")
                )
            }
        }

        // Active / Latest Generated Result Renderer
        val activeEntity = latestCreation ?: savedCreations.firstOrNull()
        if (activeEntity != null) {
            SmartCreationInteractiveCard(
                entity = activeEntity,
                onTogglePlanTask = { taskKey -> onTogglePlanTask(activeEntity, taskKey) },
                onOpenBookById = onOpenBookById,
                onOpenRoleplay = onOpenRoleplay,
                onSpeak = onSpeak
            )
        }

        // Saved AI Creations History (Room SQLite — Offline Re-use)
        if (savedCreations.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "🗂️ إبداعاتك المحفوظة في قاعدة البيانات (${savedCreations.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            savedCreations.forEach { item ->
                val badge = when (item.creationType) {
                    "CUSTOM_FLASHCARDS" -> "🃏 بطاقات"
                    "INTERACTIVE_QUIZ" -> "📝 اختبار"
                    "AUDIO_STORY" -> "🎧 قصة صوتية"
                    "STUDY_PLAN" -> "📅 خطة تعلم"
                    "ROLEPLAY_SCENARIO" -> "🎭 محادثة"
                    "APP_ACTION" -> "⚙️ أمر تطبيق"
                    else -> "✨ ذكي"
                }
                Card(
                    onClick = { onSelectCreation(item) },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        if (activeEntity?.id == item.id) 1.5.dp else 1.dp,
                        if (activeEntity?.id == item.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("saved_ai_item_${item.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("$badge · ${item.titleAr}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(item.prompt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                        IconButton(onClick = { onDeleteCreation(item.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartCreationInteractiveCard(
    entity: SavedAiCreationEntity,
    onTogglePlanTask: (String) -> Unit,
    onOpenBookById: (String) -> Unit,
    onOpenRoleplay: () -> Unit,
    onSpeak: (String) -> Unit
) {
    val payload = remember(entity.id, entity.payloadJson) {
        runCatching { JSONObject(entity.payloadJson) }.getOrDefault(JSONObject())
    }
    val progress = remember(entity.id, entity.progressJson) {
        runCatching { JSONObject(entity.progressJson) }.getOrDefault(JSONObject())
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(entity.titleAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (entity.titleEn.isNotBlank()) {
                        Text(entity.titleEn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            val summary = payload.optString("summaryAr")
            if (summary.isNotBlank()) {
                ArabicTextBlock(text = summary, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            when (entity.creationType) {
                "CUSTOM_FLASHCARDS" -> {
                    val cards = payload.optJSONArray("flashcards") ?: JSONArray()
                    for (i in 0 until cards.length()) {
                        val c = cards.optJSONObject(i) ?: continue
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${c.optString("word")} ${c.optString("phonetic")}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    ArabicTextBlock(text = c.optString("arabicMeaning"))
                                    val exSentence = c.optString("exampleEn")
                                    if (exSentence.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            EnglishText(exSentence, modifier = Modifier.weight(1f))
                                            IconButton(
                                                onClick = { onSpeak(exSentence) },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    Icons.AutoMirrored.Rounded.VolumeUp,
                                                    contentDescription = "استمع للجملة المثال",
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                IconButton(onClick = { onSpeak(c.optString("word")) }) {
                                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "نطق الكلمة")
                                }
                            }
                        }
                    }
                }

                "INTERACTIVE_QUIZ" -> {
                    val qs = payload.optJSONArray("quizQuestions") ?: JSONArray()
                    var answeredCount by remember(entity.id) { mutableIntStateOf(0) }
                    var score by remember(entity.id) { mutableIntStateOf(0) }
                    Text("النتيجة: $score / ${qs.length()}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    for (i in 0 until qs.length()) {
                        val q = qs.optJSONObject(i) ?: continue
                        val opts = q.optJSONArray("options") ?: JSONArray()
                        val ansIdx = q.optInt("answerIndex", 0)
                        var picked by remember(entity.id, i) { mutableStateOf<Int?>(null) }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${i + 1}. ${q.optString("question")}", fontWeight = FontWeight.SemiBold)
                                for (oIdx in 0 until opts.length()) {
                                    val optText = opts.optString(oIdx)
                                    val bg = when {
                                        picked == null -> MaterialTheme.colorScheme.surface
                                        oIdx == ansIdx -> Color(0xFF16A34A).copy(alpha = 0.22f)
                                        picked == oIdx -> MaterialTheme.colorScheme.errorContainer
                                        else -> MaterialTheme.colorScheme.surface
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = bg,
                                        modifier = Modifier.fillMaxWidth().clickable(enabled = picked == null) {
                                            picked = oIdx
                                            answeredCount++
                                            if (oIdx == ansIdx) score++
                                        }
                                    ) {
                                        Text(optText, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                                if (picked != null && q.optString("arabicExplanation").isNotBlank()) {
                                    ArabicTextBlock(text = "💡 ${q.optString("arabicExplanation")}", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }

                "AUDIO_STORY" -> {
                    val linkedBookId = payload.optString("linkedBookId")
                    val storyPreview = payload.optString("storyContentEn").take(450)
                    if (storyPreview.isNotBlank()) {
                        EnglishText(storyPreview)
                    }
                    if (linkedBookId.isNotBlank()) {
                        Button(
                            onClick = { onOpenBookById(linkedBookId) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Headphones, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("افتح في القارئ الصوتي المتزامن الآن")
                        }
                    }
                }

                "STUDY_PLAN" -> {
                    val days = payload.optJSONArray("studyPlanDays") ?: JSONArray()
                    for (d in 0 until days.length()) {
                        val dayObj = days.optJSONObject(d) ?: continue
                        val tasks = dayObj.optJSONArray("tasks") ?: JSONArray()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("📅 ${dayObj.optString("dayTitle")}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                for (t in 0 until tasks.length()) {
                                    val taskText = tasks.optString(t)
                                    val key = "d${d}_t${t}"
                                    val checked = progress.optBoolean(key, false)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth().clickable { onTogglePlanTask(key) }
                                    ) {
                                        Checkbox(checked = checked, onCheckedChange = { onTogglePlanTask(key) })
                                        Text(taskText, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                "ROLEPLAY_SCENARIO" -> {
                    val starter = payload.optString("roleplayStarterEn")
                    if (starter.isNotBlank()) {
                        EnglishText("\"$starter\"")
                    }
                    FilledTonalButton(
                        onClick = onOpenRoleplay,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ابدأ المحادثة التفاعلية الآن")
                    }
                }

                "APP_ACTION" -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "✅ تم تنفيذ الأمر داخل التطبيق: ${payload.optString("appActionCommand")}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}
