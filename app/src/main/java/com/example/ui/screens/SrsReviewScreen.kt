package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.room.SrsCardEntity
import com.example.ui.components.ArabicTextBlock
import com.example.ui.components.EnglishText
import org.json.JSONArray
import org.json.JSONObject

@Composable
fun SrsReviewScreen(
    allCards: List<SrsCardEntity>,
    dueCards: List<SrsCardEntity>,
    microLessonLoading: Boolean,
    microLessonJson: String?,
    microLessonError: String?,
    onRateCard: (wordId: String, quality: Int) -> Unit,
    onGenerateMicroLesson: () -> Unit,
    onSpeak: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var selectedDomain by remember { mutableStateOf("ALL") }
    var selectedLevel by remember { mutableStateOf("ALL") }
    var cardIndex by remember { mutableIntStateOf(0) }
    var revealed by remember(cardIndex, selectedDomain, selectedLevel) { mutableStateOf(false) }

    val domains = remember(allCards) {
        listOf("ALL") + allCards.map { it.domain }.distinct().sorted()
    }
    val levels = listOf("ALL", "A1", "A2", "B1", "B2", "C1", "C2")

    val activeDeck = remember(dueCards, allCards, selectedDomain, selectedLevel) {
        val base = dueCards.ifEmpty { allCards }
        base.filter { card ->
            (selectedDomain == "ALL" || card.domain.equals(selectedDomain, true)) &&
                (selectedLevel == "ALL" || card.level.equals(selectedLevel, true))
        }
    }
    val currentCard = activeDeck.getOrNull(cardIndex.coerceIn(0, (activeDeck.size - 1).coerceAtLeast(0)))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("srs_back_btn")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "🧠 المراجعة المتباعدة (SM-2 SRS)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "مستحق للمراجعة: ${dueCards.size} · إجمالي البطاقات: ${allCards.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Level filter row
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            levels.forEach { lvl ->
                FilterChip(
                    selected = selectedLevel == lvl,
                    onClick = {
                        selectedLevel = lvl
                        cardIndex = 0
                    },
                    label = { Text(if (lvl == "ALL") "كل المستويات" else lvl) }
                )
            }
        }

        // Domain filter row
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            domains.forEach { dom ->
                FilterChip(
                    selected = selectedDomain == dom,
                    onClick = {
                        selectedDomain = dom
                        cardIndex = 0
                    },
                    label = { Text(if (dom == "ALL") "كل المجالات" else dom.replace('_', ' ')) }
                )
            }
        }

        // Active SRS Flashcard
        if (currentCard != null) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { revealed = !revealed }
                    .testTag("srs_active_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${currentCard.level} · ${currentCard.domain.replace('_', ' ')}",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        if (currentCard.isHard) {
                            Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.errorContainer) {
                                Text(
                                    text = "🔥 كلمة صعبة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        IconButton(onClick = { onSpeak(currentCard.word) }) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "نطق الكلمة")
                        }
                    }

                    Text(
                        text = currentCard.word,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (currentCard.phonetic.isNotBlank()) {
                        Text(
                            text = currentCard.phonetic,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (!revealed) {
                        Spacer(modifier = Modifier.height(8.dp))
                        FilledTonalButton(
                            onClick = { revealed = true },
                            modifier = Modifier.testTag("srs_reveal_btn")
                        ) {
                            Text("اضغط لإظهار المعنى والمثال")
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ArabicTextBlock(text = currentCard.arabicMeaning)
                                if (currentCard.exampleEn.isNotBlank()) {
                                    EnglishText(currentCard.exampleEn)
                                    TextButton(onClick = { onSpeak(currentCard.exampleEn) }) {
                                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("استمع للمثال")
                                    }
                                }
                            }
                        }

                        // SM-2 Rating Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = {
                                    onRateCard(currentCard.wordId, 1)
                                    cardIndex = (cardIndex + 1) % activeDeck.size.coerceAtLeast(1)
                                    revealed = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(1f).testTag("srs_rate_again")
                            ) { Text("نسيتها", maxLines = 1) }
                            OutlinedButton(
                                onClick = {
                                    onRateCard(currentCard.wordId, 3)
                                    cardIndex = (cardIndex + 1) % activeDeck.size.coerceAtLeast(1)
                                    revealed = false
                                },
                                modifier = Modifier.weight(1f).testTag("srs_rate_hard")
                            ) { Text("صعبة", maxLines = 1) }
                            FilledTonalButton(
                                onClick = {
                                    onRateCard(currentCard.wordId, 4)
                                    cardIndex = (cardIndex + 1) % activeDeck.size.coerceAtLeast(1)
                                    revealed = false
                                },
                                modifier = Modifier.weight(1f).testTag("srs_rate_good")
                            ) { Text("جيدة", maxLines = 1) }
                            Button(
                                onClick = {
                                    onRateCard(currentCard.wordId, 5)
                                    cardIndex = (cardIndex + 1) % activeDeck.size.coerceAtLeast(1)
                                    revealed = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D)),
                                modifier = Modifier.weight(1f).testTag("srs_rate_easy")
                            ) { Text("سهلة", maxLines = 1) }
                        }
                    }
                }
            }
        } else {
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🎉 لا توجد بطاقات مطابقة لهذا الفلتر حالياً.", style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        // Adaptive AI Micro-Lesson from Hard Words
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "✨ درس مصغّر ذكي من كلماتك الصعبة",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "يحلّل الذكاء الاصطناعي الكلمات التي تعثّرت فيها ويبني لك درساً سريعاً مع أمثلة واختبار فوري.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onGenerateMicroLesson,
                    enabled = !microLessonLoading,
                    modifier = Modifier.fillMaxWidth().testTag("srs_generate_microlesson_btn")
                ) {
                    if (microLessonLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("جاري بناء الدرس المصغّر...")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("أنشئ درساً مصغّراً الآن")
                    }
                }

                if (!microLessonError.isNullOrBlank()) {
                    Text(microLessonError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                if (!microLessonJson.isNullOrBlank()) {
                    MicroLessonResultView(rawJson = microLessonJson, onSpeak = onSpeak)
                }
            }
        }
    }
}

@Composable
private fun MicroLessonResultView(rawJson: String, onSpeak: (String) -> Unit) {
    val parsed = remember(rawJson) { runCatching { JSONObject(rawJson) }.getOrNull() } ?: return
    val titleAr = parsed.optString("titleAr")
    val explanationAr = parsed.optString("explanationAr")
    val examples = parsed.optJSONArray("examples") ?: JSONArray()

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (titleAr.isNotBlank()) {
                Text(titleAr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
            if (explanationAr.isNotBlank()) {
                ArabicTextBlock(text = explanationAr)
            }
            for (i in 0 until examples.length()) {
                val ex = examples.optJSONObject(i) ?: continue
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        EnglishText(ex.optString("en"))
                        ArabicTextBlock(text = ex.optString("ar"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { onSpeak(ex.optString("en")) }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "نطق المثال")
                    }
                }
            }
        }
    }
}
