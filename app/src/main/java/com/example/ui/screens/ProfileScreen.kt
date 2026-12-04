package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppSettings
import com.example.data.CefrLevel
import com.example.data.CurriculumData
import com.example.data.LinguisticLabsData
import com.example.data.MistakeCategory
import com.example.data.UserProgress
import com.example.ui.components.ArabicTextBlock
import com.example.ui.components.CefrBadge
import com.example.ui.components.EnglishText
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun ProfileScreen(
    progress: UserProgress,
    userEmail: String?,
    bookmarkCount: Int,
    settings: AppSettings,
    onOpenSettings: () -> Unit,
    onOpenFeatureStudio: () -> Unit,
    onAwardDrillXp: (Long) -> Unit,
    onSignOut: () -> Unit
) {
    val activeLevel = CefrLevel.fromCode(progress.currentLevel)
    var showWeaknessDrill by remember { mutableStateOf(false) }

    val mistakeEntries = remember(settings.mistakeCounts) {
        listOf(
            Triple(MistakeCategory.GRAMMAR_TENSES, R.string.weakspot_grammar, settings.mistakeCounts[MistakeCategory.GRAMMAR_TENSES.key] ?: 0),
            Triple(MistakeCategory.PREPOSITIONS, R.string.weakspot_prepositions, settings.mistakeCounts[MistakeCategory.PREPOSITIONS.key] ?: 0),
            Triple(MistakeCategory.VOCABULARY, R.string.weakspot_vocabulary, settings.mistakeCounts[MistakeCategory.VOCABULARY.key] ?: 0),
            Triple(MistakeCategory.SPELLING, R.string.weakspot_spelling, settings.mistakeCounts[MistakeCategory.SPELLING.key] ?: 0)
        )
    }
    val maxMistakes = mistakeEntries.maxOfOrNull { it.third }?.coerceAtLeast(1) ?: 1

    // Build 84-day (12 weeks x 7 days) GitHub-style activity heatmap
    val last84Days = remember(settings.activityHeatmap) {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -83)
        (0 until 84).map {
            val key = fmt.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            settings.activityHeatmap[key] ?: 0
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // User Profile Header Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = progress.displayName.ifBlank { "Learner" },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (!userEmail.isNullOrBlank()) {
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                    CefrBadge(level = activeLevel)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("${progress.xp} XP", fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("${progress.streakDays}d Streak", fontWeight = FontWeight.Bold)
                    }
                    Text("🔖 $bookmarkCount Saved", fontWeight = FontWeight.SemiBold)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("profile_open_settings_btn")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.settings_title))
                    }
                    FilledTonalButton(
                        onClick = onOpenFeatureStudio,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI Studio", maxLines = 1)
                    }
                }
            }
        }

        // GitHub-Style 84-Day Study Activity Heatmap
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("📅 ${stringResource(R.string.analytics_heatmap_title)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    for (week in 0 until 12) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (day in 0 until 7) {
                                val count = last84Days[week * 7 + day]
                                val alpha = when {
                                    count == 0 -> 0.12f
                                    count <= 2 -> 0.40f
                                    count <= 5 -> 0.72f
                                    else -> 1.0f
                                }
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha))
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "Lessons: ${progress.completedLessonIds.size} · Words Mastered: ${progress.masteredWordIds.size} · Blitz Best: ${settings.wordBlitzHighScore}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Weak-Spot Analyzer + Targeted Weakness Drill
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("🎯 ${stringResource(R.string.analytics_weakspot_title)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                mistakeEntries.forEach { (_, labelRes, count) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(labelRes), style = MaterialTheme.typography.bodyMedium)
                            Text("$count", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                        LinearProgressIndicator(
                            progress = { (count.toFloat() / maxMistakes.toFloat()).coerceIn(0.05f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Button(
                    onClick = { showWeaknessDrill = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("targeted_weakness_drill_btn")
                ) {
                    Text("⚡ ${stringResource(R.string.analytics_targeted_drill)}")
                }
            }
        }

        OutlinedButton(
            onClick = onSignOut,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_sign_out_btn")
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.sign_out))
        }
    }

    if (showWeaknessDrill) {
        TargetedWeaknessDrillDialog(
            onComplete = { xp ->
                onAwardDrillXp(xp)
                showWeaknessDrill = false
            },
            onDismiss = { showWeaknessDrill = false }
        )
    }
}

@Composable
private fun TargetedWeaknessDrillDialog(
    onComplete: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val drillQuestions = remember {
        val fromConfusables = LinguisticLabsData.confusableWords.map {
            Triple(it.quizQuestion, it.quizOptions, it.answerIndex to it.quizTipAr)
        }
        val fromLessons = CurriculumData.lessons.flatMap { it.quiz }.map {
            Triple(it.question, it.options, it.answerIndex to it.arabicExplanation)
        }
        (fromConfusables + fromLessons).shuffled().take(5)
    }
    var idx by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var chosen by remember(idx) { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🎯 ${stringResource(R.string.analytics_targeted_drill)}") },
        text = {
            if (idx >= drillQuestions.size) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("🎉 Completed: $correctCount / ${drillQuestions.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    ArabicTextBlock("أحسنت! تم تعزيز نقاط الضعف لديك بنجاح.")
                }
            } else {
                val (q, opts, ansPair) = drillQuestions[idx]
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Question ${idx + 1} / ${drillQuestions.size}", style = MaterialTheme.typography.labelMedium)
                    EnglishText(q, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    opts.forEachIndexed { oIdx, opt ->
                        val prefix = when {
                            chosen == null -> ""
                            oIdx == ansPair.first -> "✅ "
                            chosen == oIdx -> "❌ "
                            else -> ""
                        }
                        OutlinedButton(
                            onClick = {
                                if (chosen == null) {
                                    chosen = oIdx
                                    if (oIdx == ansPair.first) correctCount++
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("$prefix$opt") }
                    }
                    if (chosen != null) {
                        ArabicTextBlock("💡 ${ansPair.second}", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        },
        confirmButton = {
            if (idx >= drillQuestions.size) {
                Button(onClick = { onComplete((correctCount * 10L).coerceAtLeast(15L)) }) {
                    Text("Collect XP")
                }
            } else if (chosen != null) {
                Button(onClick = { idx++ }) { Text(stringResource(R.string.next)) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        }
    )
}
