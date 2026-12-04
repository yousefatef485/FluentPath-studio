package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppSettings
import com.example.data.BookRepository
import com.example.data.DictionaryEntry
import com.example.data.GrammarBook
import com.example.data.ImportedBookRow
import com.example.data.SpeechAccent
import com.example.data.StoryBook
import com.example.data.WordBookmark
import com.example.ui.components.ArabicTextBlock
import com.example.ui.components.DictionaryEntrySheet
import com.example.ui.components.EnglishLtrBlock
import com.example.ui.components.EnglishText
import com.example.ui.components.FahhemniChipButton
import com.example.ui.components.PersonalNotesCard
import com.example.ui.components.ReaderTypographySheet
import kotlinx.coroutines.launch

sealed interface OpenBookTarget {
    data class Grammar(val book: GrammarBook) : OpenBookTarget
    data class Stories(val book: StoryBook) : OpenBookTarget
    data class Imported(val book: ImportedBookRow) : OpenBookTarget
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookReaderScreen(
    target: OpenBookTarget,
    settings: AppSettings,
    accent: SpeechAccent,
    bookmarks: List<WordBookmark>,
    onBack: () -> Unit,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onSaveChapterProgress: (String, Int) -> Unit,
    onSpeak: (String) -> Unit,
    onLookupWordOffline: suspend (String) -> DictionaryEntry?,
    onToggleBookmark: (DictionaryEntry) -> Unit,
    onSaveNote: (String, String) -> Unit,
    onOpenFahhemni: (String, String) -> Unit
) {
    BackHandler { onBack() }
    val scope = rememberCoroutineScope()

    val bookId = when (target) {
        is OpenBookTarget.Grammar -> target.book.id
        is OpenBookTarget.Stories -> target.book.id
        is OpenBookTarget.Imported -> target.book.id
    }
    val bookTitle = when (target) {
        is OpenBookTarget.Grammar -> target.book.title
        is OpenBookTarget.Stories -> target.book.title
        is OpenBookTarget.Imported -> target.book.title
    }
    val importedChapters = remember(target) {
        if (target is OpenBookTarget.Imported) BookRepository.decodeChaptersFromJson(target.book.contentJson)
        else emptyList()
    }
    val totalChapters = when (target) {
        is OpenBookTarget.Grammar -> target.book.chapters.size
        is OpenBookTarget.Stories -> target.book.chapters.size
        is OpenBookTarget.Imported -> importedChapters.size
    }.coerceAtLeast(1)

    var chapterIdx by remember(bookId) {
        mutableIntStateOf((settings.bookProgress[bookId] ?: 0).coerceIn(0, totalChapters - 1))
    }
    var showArabic by remember { mutableStateOf(!settings.challengeMode) }
    var showTypographySheet by remember { mutableStateOf(false) }
    var activeLookup by remember { mutableStateOf<DictionaryEntry?>(null) }
    var grammarQuizAnswer by remember(bookId, chapterIdx) { mutableStateOf<Int?>(null) }

    fun navigateChapter(next: Int) {
        val clamped = next.coerceIn(0, totalChapters - 1)
        chapterIdx = clamped
        onSaveChapterProgress(bookId, clamped)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Reader Bar
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("reader_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(bookTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text("Chapter ${chapterIdx + 1} / $totalChapters", style = MaterialTheme.typography.labelSmall)
                }
                IconButton(
                    onClick = { showTypographySheet = true },
                    modifier = Modifier.testTag("reader_typography_btn")
                ) {
                    Icon(Icons.Rounded.FormatSize, contentDescription = stringResource(R.string.cd_typography))
                }
                FilledTonalButton(onClick = { showArabic = !showArabic }) {
                    Text(if (showArabic) "AR ✓" else "AR", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        LinearProgressIndicator(
            progress = { (chapterIdx + 1f) / totalChapters.toFloat() },
            modifier = Modifier.fillMaxWidth()
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (target) {
                is OpenBookTarget.Grammar -> {
                    val ch = target.book.chapters[chapterIdx]
                    EnglishText("${ch.number}. ${ch.title} (${ch.level})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    if (showArabic) ArabicTextBlock(ch.arabicTitle, isTitle = true, color = MaterialTheme.colorScheme.primary)

                    FilledTonalButton(onClick = { onSpeak("${ch.title}. ${ch.summary}") }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.read_chapter_aloud))
                    }

                    EnglishText(ch.summary, isReaderText = true)
                    if (showArabic) ArabicTextBlock(ch.arabicExplanation, isReaderText = true)

                    if (ch.tableRows.isNotEmpty()) {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (ch.tableHeaders.isNotEmpty()) {
                                    EnglishText(ch.tableHeaders.joinToString("  |  "), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                ch.tableRows.forEach { row ->
                                    EnglishText(row.joinToString("  ·  "), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }

                    if (ch.quizQuestion.isNotBlank()) {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                EnglishText("Quick Check: ${ch.quizQuestion}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                ch.quizOptions.forEachIndexed { idx, opt ->
                                    val prefix = when {
                                        grammarQuizAnswer == null -> ""
                                        idx == ch.quizAnswerIndex -> "✅ "
                                        grammarQuizAnswer == idx -> "❌ "
                                        else -> ""
                                    }
                                    OutlinedButton(
                                        onClick = { if (grammarQuizAnswer == null) grammarQuizAnswer = idx },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("$prefix$opt") }
                                }
                                if (grammarQuizAnswer != null) {
                                    ArabicTextBlock("💡 ${ch.quizArabicTip}", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }

                    FahhemniChipButton(onClick = { onOpenFahhemni(ch.title, ch.summary) })
                }

                is OpenBookTarget.Stories -> {
                    val ch = target.book.chapters[chapterIdx]
                    EnglishText("${ch.number}. ${ch.title} (${ch.level})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    if (showArabic) ArabicTextBlock(ch.arabicTitle, isTitle = true, color = MaterialTheme.colorScheme.primary)

                    val fullEn = ch.paragraphs.joinToString(" ") { it.en }
                    FilledTonalButton(onClick = { onSpeak(fullEn) }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.read_chapter_aloud))
                    }

                    ch.paragraphs.forEach { para ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                EnglishLtrBlock {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        para.en.split(Regex("\\s+")).forEach { token ->
                                            Surface(
                                                onClick = {
                                                    scope.launch {
                                                        activeLookup = onLookupWordOffline(token) ?: DictionaryEntry(
                                                            word = token.replace(Regex("[^A-Za-z'-]"), ""),
                                                            phonetic = "",
                                                            arabicMeaning = "اضغط فهمني للترجمة السياقية",
                                                            example = para.en.take(140),
                                                            category = "Story"
                                                        )
                                                    }
                                                },
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                            ) {
                                                EnglishText(token, isReaderText = true, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                                            }
                                        }
                                    }
                                }
                                if (showArabic) {
                                    ArabicTextBlock(para.ar, isReaderText = true, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    FahhemniChipButton(onClick = { onOpenFahhemni(ch.title, fullEn.take(240)) })
                }

                is OpenBookTarget.Imported -> {
                    val (chTitle, chBody) = importedChapters.getOrElse(chapterIdx) { "Chapter 1" to "" }
                    EnglishText(chTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    FilledTonalButton(onClick = { onSpeak(chBody.take(1500)) }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.read_chapter_aloud))
                    }
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        EnglishLtrBlock(modifier = Modifier.padding(14.dp)) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                chBody.split(Regex("\\s+")).take(350).forEach { token ->
                                    Surface(
                                        onClick = {
                                            scope.launch {
                                                activeLookup = onLookupWordOffline(token) ?: DictionaryEntry(
                                                    word = token.replace(Regex("[^A-Za-z'-]"), ""),
                                                    phonetic = "",
                                                    arabicMeaning = "اضغط فهمني للترجمة السياقية",
                                                    example = "",
                                                    category = "Imported Book"
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                    ) {
                                        EnglishText(token, isReaderText = true, modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp))
                                    }
                                }
                            }
                        }
                    }
                    FahhemniChipButton(onClick = { onOpenFahhemni(chTitle, chBody.take(240)) })
                }
            }

            PersonalNotesCard(
                noteKey = "book_${bookId}_ch_$chapterIdx",
                initialNote = settings.studyNotes["book_${bookId}_ch_$chapterIdx"].orEmpty(),
                onSaveNote = onSaveNote
            )
        }

        // Bottom Chapter Navigation Bar
        Surface(tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { navigateChapter(chapterIdx - 1) },
                    enabled = chapterIdx > 0,
                    modifier = Modifier.height(48.dp)
                ) { Text(stringResource(R.string.previous)) }
                Text("${chapterIdx + 1} / $totalChapters", style = MaterialTheme.typography.labelLarge)
                Button(
                    onClick = { navigateChapter(chapterIdx + 1) },
                    enabled = chapterIdx + 1 < totalChapters,
                    modifier = Modifier.height(48.dp)
                ) { Text(stringResource(R.string.next)) }
            }
        }
    }

    if (showTypographySheet) {
        ReaderTypographySheet(
            settings = settings,
            onUpdateSettings = onUpdateSettings,
            onDismiss = { showTypographySheet = false }
        )
    }

    activeLookup?.let { entry ->
        val saved = bookmarks.any { it.word.equals(entry.word, ignoreCase = true) }
        DictionaryEntrySheet(
            entry = entry,
            bookmarked = saved,
            accent = accent,
            onDismiss = { activeLookup = null },
            onSpeak = onSpeak,
            onToggleBookmark = { onToggleBookmark(entry) },
            onOpenFahhemni = { onOpenFahhemni(entry.word, bookTitle) }
        )
    }
}
