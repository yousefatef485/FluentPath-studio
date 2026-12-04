package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppSettings
import com.example.data.CefrLevel
import com.example.data.DictionaryEntry
import com.example.data.FahhemniAiBreakdown
import com.example.data.LinguisticLabsData
import com.example.data.SpeechAccent
import com.example.data.SyntaxRole
import com.example.ui.theme.PhoneticTextStyle
import com.example.util.ExternalLinksHelper

data class FahhemniRequest(
    val topic: String,
    val contextSnippet: String = "",
    val isGeoscience: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FahhemniBottomSheet(
    request: FahhemniRequest,
    offlineEntry: DictionaryEntry?,
    aiBreakdown: FahhemniAiBreakdown?,
    aiLoading: Boolean,
    aiError: String?,
    isOnline: Boolean,
    settings: AppSettings,
    currentLevel: CefrLevel,
    onRequestAiBreakdown: () -> Unit,
    onSpeak: (String, SpeechAccent) -> Unit,
    onSaveToReview: (DictionaryEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }

    val quickSegments = remember(request.topic, request.contextSnippet) {
        val sample = if (request.topic.trim().contains(" ")) request.topic else request.contextSnippet
        if (sample.trim().split(Regex("\\s+")).size >= 3) {
            LinguisticLabsData.analyzeSentenceLocally(sample.take(160))
        } else emptyList()
    }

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
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "💡 ${stringResource(R.string.fahhemni_sheet_title)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    EnglishText(
                        text = request.topic,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalButton(
                        onClick = { onSpeak(request.topic, SpeechAccent.US) },
                        modifier = Modifier.testTag("fahhemni_speak_us")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("US")
                    }
                    FilledTonalButton(
                        onClick = { onSpeak(request.topic, SpeechAccent.UK) },
                        modifier = Modifier.testTag("fahhemni_speak_uk")
                    ) {
                        Text("UK")
                    }
                }
            }

            // 3 Tabs: Quick Offline | AI Breakdown | Dictionaries & Video
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(stringResource(R.string.fahhemni_tab_quick), maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = {
                        selectedTab = 1
                        if (aiBreakdown == null && !aiLoading) onRequestAiBreakdown()
                    },
                    text = { Text(stringResource(R.string.fahhemni_tab_ai), maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(stringResource(R.string.fahhemni_tab_sources), maxLines = 1) }
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        if (offlineEntry != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (offlineEntry.phonetic.isNotBlank()) {
                                        EnglishLtrBlock {
                                            Text(offlineEntry.phonetic, style = PhoneticTextStyle, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    ArabicTextBlock(
                                        text = offlineEntry.arabicMeaning,
                                        isTitle = true,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    if (offlineEntry.example.isNotBlank()) {
                                        EnglishText(text = offlineEntry.example, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ArabicTextBlock(
                                        text = "اضغط على تبويب «${stringResource(R.string.fahhemni_tab_ai)}» للحصول على شرح ذكي مفصل بالعربية والأمثلة، أو تصفح القواميس الموثوقة.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (quickSegments.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.sentence_structure_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            EnglishLtrBlock(modifier = Modifier.fillMaxWidth()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    quickSegments.forEach { seg ->
                                        val chipColor = syntaxRoleColor(seg.role)
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = chipColor.copy(alpha = 0.16f),
                                            border = BorderStroke(1.dp, chipColor)
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                                Text(seg.text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = chipColor)
                                                Text(seg.role.labelAr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (!isOnline) {
                            OfflineArabicBanner(isOnline = false)
                        }
                        if (aiLoading) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("جاري التحليل والشرح الذكي…")
                            }
                        } else if (aiError != null) {
                            Text(aiError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                            FilledTonalButton(onClick = onRequestAiBreakdown) {
                                Text(stringResource(R.string.retry))
                            }
                        } else if (aiBreakdown != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "✨ ${aiBreakdown.engineLabel}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    ArabicTextBlock(text = aiBreakdown.whyItWorksArabic)
                                    if (aiBreakdown.commonMistakesArabic.isNotBlank()) {
                                        Text("⚠️ أخطاء شائعة:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        ArabicTextBlock(text = aiBreakdown.commonMistakesArabic)
                                    }
                                    if (aiBreakdown.examples.isNotEmpty()) {
                                        Text("📝 أمثلة عملية:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        aiBreakdown.examples.forEach { ex ->
                                            EnglishText(text = "• $ex", style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                }
                            }
                        } else {
                            Button(
                                onClick = onRequestAiBreakdown,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("fahhemni_generate_ai_btn")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("اشرح بالتفصيل بالذكاء الاصطناعي")
                            }
                        }
                    }

                    2 -> {
                        val links = buildList {
                            if (request.isGeoscience) {
                                add("Mindat.org Mineral/Term Search" to ExternalLinksHelper.mindatSearchUrl(request.topic))
                                add("SEG Wiki (Geophysics)" to ExternalLinksHelper.segWikiSearchUrl(request.topic))
                                add("AAPG Wiki (Petroleum & Geology)" to ExternalLinksHelper.aapgWikiSearchUrl(request.topic))
                                add("YouTube Geoscience Explanation" to ExternalLinksHelper.youtubeGeologyUrl(request.topic))
                            }
                            add("Cambridge Dictionary" to ExternalLinksHelper.cambridgeUrl(request.topic))
                            add("Oxford Learner's Dictionary" to ExternalLinksHelper.oxfordUrl(request.topic))
                            add("Reverso Context (EN ↔ AR)" to ExternalLinksHelper.reversoUrl(request.topic))
                            add("YouGlish (Real Pronunciation)" to ExternalLinksHelper.youglishUrl(request.topic))
                            add("Merriam-Webster" to ExternalLinksHelper.merriamUrl(request.topic))
                            add(stringResource(R.string.watch_youtube_grammar) to ExternalLinksHelper.youtubeGrammarUrl(request.topic))
                        }
                        links.forEach { (label, url) ->
                            OutlinedButton(
                                onClick = { ExternalLinksHelper.openUrl(context, url) },
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(
                                    if (label.contains("YouTube", true)) Icons.Rounded.PlayCircle else Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(label, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Bottom Action Row: Save to Review + Ask Instinct
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        val entryToSave = offlineEntry ?: DictionaryEntry(
                            word = request.topic.take(60),
                            phonetic = "",
                            arabicMeaning = aiBreakdown?.whyItWorksArabic?.take(160) ?: "تم الحفظ من فهمني",
                            example = request.contextSnippet.take(240),
                            category = if (request.isGeoscience) "GeoPath" else "Fahhemni"
                        )
                        onSaveToReview(entryToSave)
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("fahhemni_save_review_btn")
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.save_to_review), maxLines = 1)
                }

                Button(
                    onClick = {
                        ExternalLinksHelper.askInstinct(
                            context = context,
                            settings = settings,
                            topic = request.topic,
                            contextSnippet = request.contextSnippet,
                            levelCode = currentLevel.code
                        )
                    },
                    modifier = Modifier.weight(1f).height(48.dp).testTag("fahhemni_ask_instinct_btn")
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("⚡ ${stringResource(R.string.ask_instinct_button)}", maxLines = 1)
                }
            }
        }
    }
}

fun syntaxRoleColor(role: SyntaxRole): Color = when (role) {
    SyntaxRole.SUBJECT -> Color(0xFF0284C7)
    SyntaxRole.VERB -> Color(0xFFDC2626)
    SyntaxRole.OBJECT -> Color(0xFF059669)
    SyntaxRole.PREPOSITIONAL -> Color(0xFF7C3AED)
    SyntaxRole.CLAUSE -> Color(0xFFD97706)
    SyntaxRole.MODIFIER -> Color(0xFF0D9488)
}
