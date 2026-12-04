package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioSpeechManager
import com.example.data.AppSettings
import com.example.data.DictionaryEntry
import com.example.data.EnglishFontOption
import com.example.data.QuizQuestion
import com.example.data.SpeechAccent
import com.example.data.room.BookChapterEntity
import com.example.data.room.BookEntity
import com.example.translation.TranslationLang
import com.example.ui.components.ArabicTextBlock
import com.example.ui.theme.englishFontFamilyFor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private enum class BookPaperTexture(
    val labelAr: String,
    val pageBg: Color,
    val outerBg: Color,
    val inkColor: Color,
    val spineShadowColor: Color,
    val highlightBg: Color
) {
    CREAM(
        labelAr = "كريمي دافئ",
        pageBg = Color(0xFFFDF8EC),
        outerBg = Color(0xFFF3EBD8),
        inkColor = Color(0xFF292524),
        spineShadowColor = Color(0x26785A28),
        highlightBg = Color(0xFFFDE68A).copy(alpha = 0.55f)
    ),
    SEPIA(
        labelAr = "ورق عتيق",
        pageBg = Color(0xFFF2E5C9),
        outerBg = Color(0xFFE5D3AE),
        inkColor = Color(0xFF3E2C1B),
        spineShadowColor = Color(0x336B4423),
        highlightBg = Color(0xFFF59E0B).copy(alpha = 0.30f)
    ),
    WHITE(
        labelAr = "أبيض",
        pageBg = Color(0xFFFFFFFF),
        outerBg = Color(0xFFF1F5F9),
        inkColor = Color(0xFF0F172A),
        spineShadowColor = Color(0x1F0F172A),
        highlightBg = Color(0xFFBAE6FD).copy(alpha = 0.60f)
    ),
    NIGHT(
        labelAr = "ليلي",
        pageBg = Color(0xFF111827),
        outerBg = Color(0xFF030712),
        inkColor = Color(0xFFE2E8F0),
        spineShadowColor = Color(0x55000000),
        highlightBg = Color(0xFF0284C7).copy(alpha = 0.38f)
    )
}

private data class PagedSentenceEntry(
    val globalIndex: Int,
    val text: String
)

private data class MeasuredBookPage(
    val pageIndex: Int,
    val entries: List<PagedSentenceEntry>
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun AudiobookReaderScreen(
    book: BookEntity,
    settings: AppSettings,
    accent: SpeechAccent,
    audioSpeechManager: AudioSpeechManager,
    onLoadChapters: suspend (String) -> List<BookChapterEntity>,
    onSaveProgress: (bookId: String, chapterIndex: Int, sentenceIndex: Int) -> Unit,
    onTogglePageBookmark: (bookId: String, chapterIndex: Int, pageIndex: Int) -> Unit,
    onLookupWordOffline: suspend (String) -> DictionaryEntry?,
    onTranslateWordOnline: suspend (String, TranslationLang, TranslationLang) -> Result<String>,
    onSaveWordToSrs: (word: String, arabicMeaning: String, example: String) -> Unit,
    onSummarizeChapter: suspend (chapterId: String, title: String, text: String) -> Result<String>,
    onGenerateChapterQuiz: suspend (title: String, text: String) -> Result<List<QuizQuestion>>,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onToggleAccent: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler {
        audioSpeechManager.stop()
        onBack()
    }

    val scope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    var chapters by remember(book.id) { mutableStateOf<List<BookChapterEntity>>(emptyList()) }
    var chapterIdx by remember(book.id) { mutableIntStateOf(book.currentChapterIndex.coerceAtLeast(0)) }
    var activeSentenceIdx by remember(book.id) { mutableIntStateOf(book.currentSentenceIndex.coerceAtLeast(0)) }
    var isPlaying by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(settings.speechSpeed.coerceIn(0.75f, 1.25f)) }
    var sleepTimerMinutes by remember { mutableIntStateOf(0) }
    var paperTexture by remember { mutableStateOf(BookPaperTexture.CREAM) }
    var fontSizeSp by remember { mutableIntStateOf(settings.readerFontSizeSp.coerceIn(14, 24)) }

    // AI Companion states
    var summaryText by remember(chapterIdx) { mutableStateOf("") }
    var summaryLoading by remember { mutableStateOf(false) }
    var quizQuestions by remember(chapterIdx) { mutableStateOf<List<QuizQuestion>>(emptyList()) }
    var quizLoading by remember { mutableStateOf(false) }
    var showQuizDialog by remember { mutableStateOf(false) }

    // Quick-tap word translation dialog
    var tappedWord by remember { mutableStateOf<String?>(null) }
    var tappedWordMeaning by remember { mutableStateOf("") }
    var tappedWordSentence by remember { mutableStateOf("") }
    var tappedWordLoading by remember { mutableStateOf(false) }

    // Long-press / speaker full-sentence Arabic translation dialog
    var translatedSentenceEn by remember { mutableStateOf<String?>(null) }
    var translatedSentenceAr by remember { mutableStateOf("") }
    var translatedSentenceLoading by remember { mutableStateOf(false) }

    LaunchedEffect(book.id) {
        chapters = onLoadChapters(book.id)
        chapterIdx = book.currentChapterIndex.coerceIn(0, (chapters.size - 1).coerceAtLeast(0))
        activeSentenceIdx = book.currentSentenceIndex.coerceAtLeast(0)
    }

    val currentChapter = chapters.getOrNull(chapterIdx)
    val sentences = remember(currentChapter?.id, currentChapter?.contentText) {
        AudioSpeechManager.splitIntoSentences(currentChapter?.contentText.orEmpty())
    }

    LaunchedEffect(currentChapter?.id) {
        summaryText = currentChapter?.arabicSummaryCache.orEmpty()
    }

    DisposableEffect(Unit) {
        onDispose { audioSpeechManager.stop() }
    }

    // Sleep timer countdown
    LaunchedEffect(sleepTimerMinutes, isPlaying) {
        if (sleepTimerMinutes > 0 && isPlaying) {
            delay(sleepTimerMinutes * 60_000L)
            isPlaying = false
            audioSpeechManager.stop()
            sleepTimerMinutes = 0
        }
    }

    fun openWordQuickLookup(word: String, contextSentence: String) {
        tappedWord = word
        tappedWordSentence = contextSentence
        tappedWordMeaning = ""
        tappedWordLoading = true
        audioSpeechManager.speakWord(
            word = word,
            accent = accent,
            rate = 0.9f,
            preferredVoiceName = settings.voiceName,
            persona = settings.voicePersona
        )
        scope.launch {
            val offline = onLookupWordOffline(word)
            if (offline != null) {
                tappedWordMeaning = offline.arabicMeaning
                tappedWordLoading = false
            } else {
                val tr = onTranslateWordOnline(word, TranslationLang.ENGLISH, TranslationLang.ARABIC)
                tappedWordMeaning = tr.getOrDefault("اضغط حفظ لإضافتها إلى مراجعة الكلمات")
                tappedWordLoading = false
            }
        }
    }

    fun speakAndTranslateSentence(sentence: String, sentenceGlobalIndex: Int) {
        isPlaying = false
        activeSentenceIdx = sentenceGlobalIndex
        onSaveProgress(book.id, chapterIdx, sentenceGlobalIndex)
        translatedSentenceEn = sentence
        translatedSentenceAr = ""
        translatedSentenceLoading = true
        audioSpeechManager.speakSentence(
            sentence = sentence,
            accent = accent,
            rate = playbackSpeed,
            preferredVoiceName = settings.voiceName,
            persona = settings.voicePersona
        )
        scope.launch {
            val tr = onTranslateWordOnline(sentence, TranslationLang.ENGLISH, TranslationLang.ARABIC)
            translatedSentenceAr = tr.getOrDefault("تعذّرت ترجمة الجملة حالياً — تحقق من الاتصال أو حمّل حزمة ML Kit.")
            translatedSentenceLoading = false
        }
    }

    val bookmarkKey = "${book.id}_$chapterIdx"
    val bookmarkedSet = settings.bookmarkedPages[bookmarkKey].orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(paperTexture.outerBg)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    audioSpeechManager.stop()
                    onBack()
                },
                modifier = Modifier.testTag("audiobook_back_btn")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع", tint = paperTexture.inkColor)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${book.coverEmoji} ${book.title}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = paperTexture.inkColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${book.level} · ${currentChapter?.title ?: "Chapter ${chapterIdx + 1}"} (${chapterIdx + 1}/${chapters.size.coerceAtLeast(1)})",
                    style = MaterialTheme.typography.labelSmall,
                    color = paperTexture.inkColor.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(onClick = onToggleAccent) {
                Text(if (accent == SpeechAccent.US) "🇺🇸 US" else "🇬🇧 UK", fontWeight = FontWeight.Bold)
            }
        }

        // Reading Progress Bar
        val progressFraction = if (sentences.isEmpty()) 0f else (activeSentenceIdx + 1).toFloat() / sentences.size.toFloat()
        LinearProgressIndicator(
            progress = { progressFraction.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(3.dp)
        )

        // 4 Paper Textures + Font Size + Font Family Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BookPaperTexture.entries.forEach { tex ->
                FilterChip(
                    selected = paperTexture == tex,
                    onClick = { paperTexture = tex },
                    label = { Text(tex.labelAr, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("paper_texture_${tex.name.lowercase()}")
                )
            }
            OutlinedButton(onClick = {
                fontSizeSp = (fontSizeSp - 2).coerceAtLeast(14)
                onUpdateSettings { it.copy(readerFontSizeSp = fontSizeSp) }
            }) { Text("A-") }
            OutlinedButton(onClick = {
                fontSizeSp = (fontSizeSp + 2).coerceAtMost(24)
                onUpdateSettings { it.copy(readerFontSizeSp = fontSizeSp) }
            }) { Text("A+") }
            listOf(
                EnglishFontOption.MERRIWEATHER,
                EnglishFontOption.LORA,
                EnglishFontOption.ATKINSON,
                EnglishFontOption.INTER
            ).forEach { f ->
                FilterChip(
                    selected = settings.englishFont == f,
                    onClick = { onUpdateSettings { it.copy(englishFont = f) } },
                    label = { Text(f.displayName.substringBefore(' '), style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        // AI Chapter Companion Strip + Chapter Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilledTonalButton(
                onClick = {
                    val ch = currentChapter ?: return@FilledTonalButton
                    summaryLoading = true
                    scope.launch {
                        val res = onSummarizeChapter(ch.id, ch.title, ch.contentText)
                        summaryText = res.getOrElse { "تعذّر التلخيص حالياً: ${it.localizedMessage}" }
                        summaryLoading = false
                    }
                },
                enabled = !summaryLoading && currentChapter != null,
                modifier = Modifier.testTag("audiobook_summarize_btn")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (summaryLoading) "جاري التلخيص..." else "تلخيص الفصل", style = MaterialTheme.typography.labelMedium)
            }

            FilledTonalButton(
                onClick = {
                    val ch = currentChapter ?: return@FilledTonalButton
                    quizLoading = true
                    scope.launch {
                        val res = onGenerateChapterQuiz(ch.title, ch.contentText)
                        quizLoading = false
                        res.onSuccess { list ->
                            quizQuestions = list
                            showQuizDialog = true
                        }
                    }
                },
                enabled = !quizLoading && currentChapter != null,
                modifier = Modifier.testTag("audiobook_quiz_btn")
            ) {
                Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (quizLoading) "جاري التوليد..." else "اختبار الفصل", style = MaterialTheme.typography.labelMedium)
            }

            if (chapters.size > 1) {
                OutlinedButton(
                    onClick = {
                        isPlaying = false
                        audioSpeechManager.stop()
                        chapterIdx = (chapterIdx - 1).coerceAtLeast(0)
                        activeSentenceIdx = 0
                    },
                    enabled = chapterIdx > 0
                ) { Text("الفصل السابق", style = MaterialTheme.typography.labelMedium) }
                OutlinedButton(
                    onClick = {
                        isPlaying = false
                        audioSpeechManager.stop()
                        chapterIdx = (chapterIdx + 1).coerceAtMost(chapters.lastIndex)
                        activeSentenceIdx = 0
                    },
                    enabled = chapterIdx < chapters.lastIndex
                ) { Text("الفصل التالي", style = MaterialTheme.typography.labelMedium) }
            }
        }

        // Optional Cached Arabic Summary Strip
        if (summaryText.isNotBlank()) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.88f)),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("✨ ملخص الفصل بالعربية", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        TextButton(onClick = { summaryText = "" }) { Text("إخفاء") }
                    }
                    ArabicTextBlock(text = summaryText, color = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        }

        // Realistic Open-Book Paged Area (HorizontalPager + TextMeasurer auto-pagination + Page-Flip 3D transition)
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            val fontFamily = englishFontFamilyFor(settings.englishFont)
            val bodyStyle = TextStyle(
                fontFamily = fontFamily,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.52f).sp
            )

            // Reserve space for page header, footer, padding, and speaker action column
            val usableWidthPx = with(density) { (maxWidth - 78.dp).coerceAtLeast(160.dp).roundToPx() }
            val usableHeightPx = with(density) { (maxHeight - 128.dp).coerceAtLeast(180.dp).roundToPx() }
            val sentenceGapPx = with(density) { 18.dp.roundToPx() }

            val pages = remember(sentences, usableWidthPx, usableHeightPx, fontSizeSp, settings.englishFont) {
                paginateSentencesWithTextMeasurer(
                    sentences = sentences,
                    textMeasurer = textMeasurer,
                    textStyle = bodyStyle,
                    maxWidthPx = usableWidthPx,
                    maxHeightPx = usableHeightPx,
                    sentenceGapPx = sentenceGapPx
                )
            }

            val pageCount = pages.size.coerceAtLeast(1)
            val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount })

            // Map each sentence global index to its owning page index for Auto Page-Turn TTS
            val sentenceToPageMap = remember(pages) {
                buildMap {
                    pages.forEach { p ->
                        p.entries.forEach { entry -> put(entry.globalIndex, p.pageIndex) }
                    }
                }
            }

            // Reset to saved sentence's page whenever chapter or pagination changes
            LaunchedEffect(chapterIdx, pages.size) {
                val targetPage = (sentenceToPageMap[activeSentenceIdx] ?: 0).coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                if (pagerState.currentPage != targetPage) {
                    pagerState.scrollToPage(targetPage)
                }
            }

            fun startContinuousNarrationFrom(startIndex: Int) {
                if (sentences.isEmpty()) return
                val clamped = startIndex.coerceIn(0, sentences.lastIndex)
                isPlaying = true
                audioSpeechManager.speakParagraphSentences(
                    sentences = sentences,
                    startIndex = clamped,
                    accent = accent,
                    rate = playbackSpeed,
                    preferredVoiceName = settings.voiceName,
                    persona = settings.voicePersona,
                    onSentenceStarted = { idx ->
                        scope.launch {
                            activeSentenceIdx = idx
                            onSaveProgress(book.id, chapterIdx, idx)
                            // Auto Page-Turn: flip HorizontalPager seamlessly when entering next page
                            val ownerPage = sentenceToPageMap[idx] ?: 0
                            if (ownerPage != pagerState.currentPage && ownerPage in 0 until pageCount) {
                                runCatching { pagerState.animateScrollToPage(ownerPage) }
                            }
                        }
                    },
                    onParagraphFinished = {
                        scope.launch {
                            if (chapterIdx + 1 < chapters.size) {
                                chapterIdx += 1
                                activeSentenceIdx = 0
                                onSaveProgress(book.id, chapterIdx, 0)
                            }
                            isPlaying = false
                        }
                    }
                )
            }

            Column(modifier = Modifier.fillMaxSize()) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("book_horizontal_pager")
                ) { pageIdx ->
                    val pageOffset = ((pagerState.currentPage - pageIdx) + pagerState.currentPageOffsetFraction)
                    val pageData = pages.getOrNull(pageIdx)
                    val isPageBookmarked = pageIdx in bookmarkedSet

                    // Realistic 3D Page-Flip Transition via graphicsLayer
                    Surface(
                        shape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp, topStart = 4.dp, bottomStart = 4.dp),
                        color = paperTexture.pageBg,
                        shadowElevation = 6.dp,
                        border = BorderStroke(1.dp, paperTexture.spineShadowColor),
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                cameraDistance = 14f * density.density
                                transformOrigin = TransformOrigin(0f, 0.5f)
                                rotationY = (pageOffset * -28f).coerceIn(-45f, 45f)
                                alpha = (1f - pageOffset.absoluteValue * 0.25f).coerceIn(0.6f, 1f)
                            }
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            // Book Spine Shadow along inner left binding edge
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .fillMaxHeight()
                                    .width(18.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                paperTexture.spineShadowColor,
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )

                            // Left & Right Edge Tap Zones for effortless page-turning
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .fillMaxHeight()
                                    .width(20.dp)
                                    .clickable(enabled = pageIdx > 0) {
                                        scope.launch { pagerState.animateScrollToPage(pageIdx - 1) }
                                    }
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .fillMaxHeight()
                                    .width(20.dp)
                                    .clickable(enabled = pageIdx + 1 < pageCount) {
                                        scope.launch { pagerState.animateScrollToPage(pageIdx + 1) }
                                    }
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = 18.dp, end = 16.dp, top = 10.dp, bottom = 10.dp)
                            ) {
                                // Book Page Header + Bookmark Ribbon
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${book.title} · ${currentChapter?.title ?: "Chapter ${chapterIdx + 1}"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = paperTexture.inkColor.copy(alpha = 0.62f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { onTogglePageBookmark(book.id, chapterIdx, pageIdx) },
                                        modifier = Modifier.size(36.dp).testTag("book_ribbon_btn_$pageIdx")
                                    ) {
                                        Icon(
                                            imageVector = if (isPageBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                            contentDescription = "حفظ علامة مرجعية للصفحة",
                                            tint = if (isPageBookmarked) Color(0xFFDC2626) else paperTexture.inkColor.copy(alpha = 0.55f),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    color = paperTexture.inkColor.copy(alpha = 0.12f),
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )

                                // Page Body: Interactive BreakIterator Sentences & Words
                                Column(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (pageData == null || pageData.entries.isEmpty()) {
                                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "جاري تحميل صفحات الكتاب...",
                                                color = paperTexture.inkColor.copy(alpha = 0.6f)
                                            )
                                        }
                                    } else {
                                        pageData.entries.forEach { entry ->
                                            val isActive = entry.globalIndex == activeSentenceIdx
                                            val animatedBg by animateColorAsState(
                                                targetValue = if (isActive) paperTexture.highlightBg else Color.Transparent,
                                                label = "paged_sent_bg"
                                            )
                                            val tokens = remember(entry.text) {
                                                AudioSpeechManager.tokenizeWords(entry.text)
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = animatedBg,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .combinedClickable(
                                                        onClick = {
                                                            startContinuousNarrationFrom(entry.globalIndex)
                                                        },
                                                        onLongClick = {
                                                            speakAndTranslateSentence(entry.text, entry.globalIndex)
                                                        }
                                                    )
                                                    .testTag("paged_sentence_${entry.globalIndex}")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    FlowRow(
                                                        modifier = Modifier.weight(1f),
                                                        horizontalArrangement = Arrangement.spacedBy(0.dp),
                                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                                    ) {
                                                        tokens.forEach { span ->
                                                            if (span.isWord) {
                                                                Text(
                                                                    text = span.text,
                                                                    style = bodyStyle.copy(
                                                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                                                        color = paperTexture.inkColor
                                                                    ),
                                                                    modifier = Modifier
                                                                        .clip(RoundedCornerShape(4.dp))
                                                                        .combinedClickable(
                                                                            onClick = {
                                                                                openWordQuickLookup(span.text, entry.text)
                                                                            },
                                                                            onLongClick = {
                                                                                speakAndTranslateSentence(entry.text, entry.globalIndex)
                                                                            }
                                                                        )
                                                                )
                                                            } else {
                                                                Text(
                                                                    text = span.text,
                                                                    style = bodyStyle.copy(color = paperTexture.inkColor)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    // Dedicated per-sentence Listen & Translate icon
                                                    IconButton(
                                                        onClick = { speakAndTranslateSentence(entry.text, entry.globalIndex) },
                                                        modifier = Modifier.size(30.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                                            contentDescription = "نطق وترجمة الجملة كاملة",
                                                            tint = if (isActive) MaterialTheme.colorScheme.primary else paperTexture.inkColor.copy(alpha = 0.45f),
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Book Page Footer (Accurate Page X of Y + Quick Page Flip Buttons)
                                HorizontalDivider(
                                    color = paperTexture.inkColor.copy(alpha = 0.12f),
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (pageIdx > 0) scope.launch { pagerState.animateScrollToPage(pageIdx - 1) }
                                        },
                                        enabled = pageIdx > 0,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "الصفحة السابقة", tint = paperTexture.inkColor)
                                    }
                                    Text(
                                        text = "صفحة ${pageIdx + 1} من $pageCount",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = paperTexture.inkColor.copy(alpha = 0.78f),
                                        modifier = Modifier.testTag("book_page_footer")
                                    )
                                    IconButton(
                                        onClick = {
                                            if (pageIdx + 1 < pageCount) scope.launch { pagerState.animateScrollToPage(pageIdx + 1) }
                                        },
                                        enabled = pageIdx + 1 < pageCount,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Rounded.ChevronRight, contentDescription = "الصفحة التالية", tint = paperTexture.inkColor)
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Continuous Audio Control Bar (Auto Page-Turn TTS)
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                playbackSpeed = when {
                                    playbackSpeed < 0.9f -> 1.0f
                                    playbackSpeed < 1.15f -> 1.25f
                                    else -> 0.75f
                                }
                                onUpdateSettings { it.copy(speechSpeed = playbackSpeed) }
                                if (isPlaying) startContinuousNarrationFrom(activeSentenceIdx)
                            },
                            modifier = Modifier.testTag("audiobook_speed_btn")
                        ) {
                            Text("${playbackSpeed}x", fontWeight = FontWeight.Bold)
                        }

                        IconButton(
                            onClick = {
                                val prev = (activeSentenceIdx - 1).coerceAtLeast(0)
                                activeSentenceIdx = prev
                                if (isPlaying) startContinuousNarrationFrom(prev)
                                else {
                                    val owner = sentenceToPageMap[prev] ?: 0
                                    scope.launch { pagerState.animateScrollToPage(owner) }
                                }
                            },
                            modifier = Modifier.testTag("audiobook_prev_sentence_btn")
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "الجملة السابقة")
                        }

                        FilledIconButton(
                            onClick = {
                                if (isPlaying) {
                                    isPlaying = false
                                    audioSpeechManager.stop()
                                } else {
                                    val startIdx = pages.getOrNull(pagerState.currentPage)?.entries?.firstOrNull()?.globalIndex
                                        ?: activeSentenceIdx
                                    val chosen = if (activeSentenceIdx in (pages.getOrNull(pagerState.currentPage)?.entries?.map { it.globalIndex }.orEmpty())) {
                                        activeSentenceIdx
                                    } else {
                                        startIdx
                                    }
                                    startContinuousNarrationFrom(chosen)
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier.size(50.dp).testTag("audiobook_play_pause_btn")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "إيقاف مؤقت" else "قراءة متصلة مع تقليب تلقائي",
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                val next = (activeSentenceIdx + 1).coerceAtMost((sentences.size - 1).coerceAtLeast(0))
                                activeSentenceIdx = next
                                if (isPlaying) startContinuousNarrationFrom(next)
                                else {
                                    val owner = sentenceToPageMap[next] ?: 0
                                    scope.launch { pagerState.animateScrollToPage(owner) }
                                }
                            },
                            modifier = Modifier.testTag("audiobook_next_sentence_btn")
                        ) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "الجملة التالية")
                        }

                        TextButton(
                            onClick = {
                                sleepTimerMinutes = when (sleepTimerMinutes) {
                                    0 -> 5
                                    5 -> 15
                                    15 -> 30
                                    else -> 0
                                }
                            },
                            modifier = Modifier.testTag("audiobook_sleep_timer_btn")
                        ) {
                            Icon(
                                imageVector = if (sleepTimerMinutes > 0) Icons.Rounded.NightlightRound else Icons.Rounded.Timer,
                                contentDescription = "مؤقت النوم",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(if (sleepTimerMinutes > 0) "${sleepTimerMinutes}m" else "مؤقت")
                        }
                    }
                }
            }
        }
    }

    // Quick-Tap Single Word Dialog (Pronunciation + Instant Arabic Translation + Save to SRS)
    tappedWord?.let { word ->
        AlertDialog(
            onDismissRequest = { tappedWord = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(word, fontWeight = FontWeight.Bold)
                    IconButton(onClick = {
                        audioSpeechManager.speakWord(word, accent = accent, rate = 0.88f, preferredVoiceName = settings.voiceName)
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "نطق الكلمة")
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (tappedWordLoading) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("جاري الترجمة الفورية...")
                        }
                    } else {
                        ArabicTextBlock(text = tappedWordMeaning)
                    }
                    Text(
                        text = "\"$tappedWordSentence\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveWordToSrs(word, tappedWordMeaning.ifBlank { "كلمة من القارئ" }, tappedWordSentence)
                    tappedWord = null
                }) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("حفظ في SRS")
                }
            },
            dismissButton = {
                TextButton(onClick = { tappedWord = null }) { Text("إغلاق") }
            }
        )
    }

    // Long-Press / Speaker Full-Sentence Translation Dialog
    translatedSentenceEn?.let { sent ->
        AlertDialog(
            onDismissRequest = { translatedSentenceEn = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("🔊 نطق وترجمة الجملة كاملة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = {
                        audioSpeechManager.speakSentence(sent, accent = accent, rate = playbackSpeed, preferredVoiceName = settings.voiceName)
                    }) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = "إعادة نطق الجملة")
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(sent, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    HorizontalDivider()
                    if (translatedSentenceLoading) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("جاري ترجمة الجملة للعربية...")
                        }
                    } else {
                        ArabicTextBlock(text = translatedSentenceAr, color = MaterialTheme.colorScheme.primary)
                    }
                }
            },
            confirmButton = {
                Button(onClick = { translatedSentenceEn = null }) { Text("حسناً") }
            }
        )
    }

    // Interactive 5-Question Chapter Comprehension Quiz Dialog
    if (showQuizDialog && quizQuestions.isNotEmpty()) {
        ChapterQuizDialog(
            questions = quizQuestions,
            onDismiss = { showQuizDialog = false }
        )
    }
}

/**
 * Uses Compose TextMeasurer to measure every sentence at the current font size & screen width
 * and pack sentences into full pages with zero clipped lines.
 */
private fun paginateSentencesWithTextMeasurer(
    sentences: List<String>,
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
    textStyle: TextStyle,
    maxWidthPx: Int,
    maxHeightPx: Int,
    sentenceGapPx: Int
): List<MeasuredBookPage> {
    if (sentences.isEmpty()) return listOf(MeasuredBookPage(0, emptyList()))
    val pages = mutableListOf<MeasuredBookPage>()
    var currentEntries = mutableListOf<PagedSentenceEntry>()
    var usedHeight = 0

    sentences.forEachIndexed { idx, sentence ->
        val measuredHeight = runCatching {
            textMeasurer.measure(
                text = sentence,
                style = textStyle,
                constraints = Constraints(maxWidth = maxWidthPx.coerceAtLeast(120))
            ).size.height
        }.getOrDefault(64)

        val itemHeight = measuredHeight + sentenceGapPx
        if (currentEntries.isNotEmpty() && usedHeight + itemHeight > maxHeightPx) {
            pages.add(MeasuredBookPage(pages.size, currentEntries))
            currentEntries = mutableListOf()
            usedHeight = 0
        }
        currentEntries.add(PagedSentenceEntry(globalIndex = idx, text = sentence))
        usedHeight += itemHeight
    }

    if (currentEntries.isNotEmpty()) {
        pages.add(MeasuredBookPage(pages.size, currentEntries))
    }
    return pages.ifEmpty { listOf(MeasuredBookPage(0, emptyList())) }
}

@Composable
private fun ChapterQuizDialog(
    questions: List<QuizQuestion>,
    onDismiss: () -> Unit
) {
    var currentIdx by remember { mutableIntStateOf(0) }
    var selectedOpt by remember(currentIdx) { mutableStateOf<Int?>(null) }
    var score by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (finished) "🎉 نتيجة اختبار الفصل" else "📝 سؤال ${currentIdx + 1} من ${questions.size}",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            if (finished) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "أحرزت $score من ${questions.size} إجابات صحيحة!",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("ممتاز! الاستمرار في قراءة الكتب والإجابة على أسئلة الفهم يضاعف استيعابك.")
                }
            } else {
                val q = questions[currentIdx]
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(q.question, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    q.options.forEachIndexed { idx, opt ->
                        val isPicked = selectedOpt == idx
                        val isCorrect = idx == q.answerIndex
                        val color = when {
                            selectedOpt == null -> MaterialTheme.colorScheme.surfaceVariant
                            isCorrect -> Color(0xFF16A34A).copy(alpha = 0.22f)
                            isPicked -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = color,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = selectedOpt == null) {
                                    selectedOpt = idx
                                    if (idx == q.answerIndex) score++
                                }
                        ) {
                            Text(opt, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (selectedOpt != null && q.arabicExplanation.isNotBlank()) {
                        ArabicTextBlock(
                            text = "💡 ${q.arabicExplanation}",
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (finished) {
                Button(onClick = onDismiss) { Text("تم") }
            } else {
                Button(
                    enabled = selectedOpt != null,
                    onClick = {
                        if (currentIdx + 1 < questions.size) currentIdx++ else finished = true
                    }
                ) { Text(if (currentIdx + 1 < questions.size) "السؤال التالي" else "عرض النتيجة") }
            }
        },
        dismissButton = {
            if (!finished) TextButton(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}
