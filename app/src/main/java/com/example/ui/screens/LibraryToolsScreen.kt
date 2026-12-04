package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.CommuteAudioItem
import com.example.audio.CommuteAudioService
import com.example.audio.SoundHapticsManager
import com.example.data.AppSettings
import com.example.data.CefrLevel
import com.example.data.DictionaryEntry
import com.example.data.GrammarBook
import com.example.data.IdiomRow
import com.example.data.ImportedBookRow
import com.example.data.IrregularVerbRow
import com.example.data.MistakeCategory
import com.example.data.OfflineWordRow
import com.example.data.PlaylistVideoRow
import com.example.data.StoryBook
import com.example.data.SyntaxSegment
import com.example.data.WordBookmark
import com.example.data.YouTubePlaylistRow
import com.example.ui.components.ArabicTextBlock
import com.example.ui.components.AudioSpeakButton
import com.example.ui.components.EnglishLtrBlock
import com.example.ui.components.EnglishText
import com.example.ui.components.FahhemniChipButton
import com.example.ui.theme.PhoneticTextStyle
import com.example.util.ExternalLinksHelper
import com.example.viewmodel.BookImportProgress

@Composable
fun LibraryToolsScreen(
    settings: AppSettings,
    accentCode: String,
    bookmarks: List<WordBookmark>,
    dictWords: List<OfflineWordRow>,
    dictVerbs: List<IrregularVerbRow>,
    dictIdioms: List<IdiomRow>,
    dictHasMoreWords: Boolean,
    grammarBook: GrammarBook?,
    storyBook: StoryBook?,
    importedBooks: List<ImportedBookRow>,
    bookImportProgress: BookImportProgress,
    syntaxSegments: List<SyntaxSegment>,
    syntaxLoading: Boolean,
    youtubePlaylists: List<YouTubePlaylistRow>,
    selectedPlaylistVideos: List<PlaylistVideoRow>,
    youtubeSyncing: Boolean,
    youtubeStatusMessage: String,
    soundHaptics: SoundHapticsManager,
    roomBooks: List<com.example.data.room.BookEntity> = emptyList(),
    cloudSyncing: Boolean = false,
    onOpenRoomBook: (com.example.data.room.BookEntity) -> Unit = {},
    onImportRoomBook: (Uri) -> Unit = {},
    onDeleteRoomBook: (String) -> Unit = {},
    onSyncCloudBooks: () -> Unit = {},
    onOpenCameraTranslator: () -> Unit = {},
    onOpenDocumentTranslator: () -> Unit = {},
    onOpenBook: (OpenBookTarget) -> Unit,
    onImportBook: (Uri, Boolean) -> Unit,
    onDeleteImportedBook: (String) -> Unit,
    onSearchWords: (String, CefrLevel?, Boolean) -> Unit,
    onSearchVerbs: (String) -> Unit,
    onSearchIdioms: (String) -> Unit,
    onToggleBookmark: (DictionaryEntry) -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onSpeak: (String) -> Unit,
    onOpenFahhemni: (String, String) -> Unit,
    onAnalyzeSyntax: (String) -> Unit,
    onUpdateWordBlitzHighScore: (Int) -> Unit,
    onAwardLabXp: (Long) -> Unit,
    onLogMistake: (MistakeCategory) -> Unit,
    onAddPlaylist: (String, String) -> Unit,
    onSelectPlaylist: (String) -> Unit,
    onSyncPlaylist: (YouTubePlaylistRow) -> Unit,
    onDeletePlaylist: (String) -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = activeTab) {
            Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text(stringResource(R.string.lib_tab_books), maxLines = 1) })
            Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text(stringResource(R.string.lib_tab_dictionary), maxLines = 1) })
            Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text(stringResource(R.string.lib_tab_labs), maxLines = 1) })
            Tab(selected = activeTab == 3, onClick = { activeTab = 3 }, text = { Text(stringResource(R.string.lib_tab_youtube), maxLines = 1) })
        }

        when (activeTab) {
            0 -> BooksAndImporterTab(
                grammarBook = grammarBook,
                storyBook = storyBook,
                importedBooks = importedBooks,
                roomBooks = roomBooks,
                cloudSyncing = cloudSyncing,
                importProgress = bookImportProgress,
                onOpenRoomBook = onOpenRoomBook,
                onImportRoomBook = onImportRoomBook,
                onDeleteRoomBook = onDeleteRoomBook,
                onSyncCloudBooks = onSyncCloudBooks,
                onOpenCameraTranslator = onOpenCameraTranslator,
                onOpenDocumentTranslator = onOpenDocumentTranslator,
                onOpenBook = onOpenBook,
                onImportBook = onImportBook,
                onDeleteImported = onDeleteImportedBook
            )
            1 -> DictionaryAndBookmarksTab(
                accentCode = accentCode,
                bookmarks = bookmarks,
                dictWords = dictWords,
                dictVerbs = dictVerbs,
                dictIdioms = dictIdioms,
                hasMoreWords = dictHasMoreWords,
                onSearchWords = onSearchWords,
                onSearchVerbs = onSearchVerbs,
                onSearchIdioms = onSearchIdioms,
                onToggleBookmark = onToggleBookmark,
                onRemoveBookmark = onRemoveBookmark,
                onSpeak = onSpeak,
                onOpenFahhemni = onOpenFahhemni
            )
            2 -> InteractiveLabsView(
                settings = settings,
                dictWordsPool = dictWords,
                syntaxSegments = syntaxSegments,
                syntaxLoading = syntaxLoading,
                soundHaptics = soundHaptics,
                onSpeak = onSpeak,
                onAnalyzeSyntax = onAnalyzeSyntax,
                onUpdateWordBlitzHighScore = onUpdateWordBlitzHighScore,
                onAwardLabXp = onAwardLabXp,
                onLogMistake = onLogMistake
            )
            3 -> YouTubeHubTab(
                playlists = youtubePlaylists,
                selectedVideos = selectedPlaylistVideos,
                syncing = youtubeSyncing,
                statusMessage = youtubeStatusMessage,
                onAddPlaylist = onAddPlaylist,
                onSelectPlaylist = onSelectPlaylist,
                onSyncPlaylist = onSyncPlaylist,
                onDeletePlaylist = onDeletePlaylist
            )
        }
    }
}

@Composable
private fun BooksAndImporterTab(
    grammarBook: GrammarBook?,
    storyBook: StoryBook?,
    importedBooks: List<ImportedBookRow>,
    roomBooks: List<com.example.data.room.BookEntity>,
    cloudSyncing: Boolean,
    importProgress: BookImportProgress,
    onOpenRoomBook: (com.example.data.room.BookEntity) -> Unit,
    onImportRoomBook: (Uri) -> Unit,
    onDeleteRoomBook: (String) -> Unit,
    onSyncCloudBooks: () -> Unit,
    onOpenCameraTranslator: () -> Unit,
    onOpenDocumentTranslator: () -> Unit,
    onOpenBook: (OpenBookTarget) -> Unit,
    onImportBook: (Uri, Boolean) -> Unit,
    onDeleteImported: (String) -> Unit
) {
    var preferGeoscience by remember { mutableStateOf(false) }
    var selectedBookLevel by remember { mutableStateOf("ALL") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportBook(uri, preferGeoscience)
    }
    val roomBookPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportRoomBook(uri)
    }
    val filteredRoomBooks = remember(roomBooks, selectedBookLevel) {
        if (selectedBookLevel == "ALL") roomBooks else roomBooks.filter { it.level.equals(selectedBookLevel, true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick Camera AR & Multi-Format Document Translator Strip
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onOpenCameraTranslator,
                    modifier = Modifier.weight(1f).testTag("lib_open_cam_translator")
                ) { Text("📷 مترجم الكاميرا") }
                FilledTonalButton(
                    onClick = onOpenDocumentTranslator,
                    modifier = Modifier.weight(1f).testTag("lib_open_doc_translator")
                ) { Text("📄 مترجم الملفات") }
            }
        }

        // Interactive Audiobook Library (Room + Cloud + Local Import .txt/.epub)
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🎧 مكتبة الكتب والقارئ الصوتي المتزامن (${roomBooks.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("قراءة وتظليل صوتي فوري للجمل + ملخص بالعربية + اختبار فهم + عمل كامل بدون إنترنت.", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { roomBookPicker.launch(arrayOf("application/epub+zip", "text/plain", "text/*")) },
                            modifier = Modifier.weight(1f).testTag("room_import_book_btn")
                        ) {
                            Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("استيراد كتاب (.txt/.epub)", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onSyncCloudBooks,
                            enabled = !cloudSyncing,
                            modifier = Modifier.weight(1f).testTag("room_sync_cloud_books_btn")
                        ) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (cloudSyncing) "جاري الجلب..." else "كتب سحابية", maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("ALL", "A1", "A2", "B1", "B2", "C1", "C2").forEach { lvl ->
                            FilterChip(
                                selected = selectedBookLevel == lvl,
                                onClick = { selectedBookLevel = lvl },
                                label = { Text(if (lvl == "ALL") "الكل" else lvl) }
                            )
                        }
                    }
                }
            }
        }

        items(filteredRoomBooks, key = { "room_book_${it.id}" }) { book ->
            Card(
                onClick = { onOpenRoomBook(book) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth().testTag("open_room_book_${book.id}")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(book.coverEmoji, style = MaterialTheme.typography.headlineMedium)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        EnglishText(book.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${book.level} · ${book.category} · ${book.totalChapters} فصل (فصل ${book.currentChapterIndex + 1})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (book.descriptionAr.isNotBlank()) {
                            ArabicTextBlock(book.descriptionAr, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Icon(Icons.Rounded.Headphones, contentDescription = "تشغيل القارئ الصوتي", tint = MaterialTheme.colorScheme.primary)
                    if (book.source != "bundled") {
                        IconButton(onClick = { onDeleteRoomBook(book.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "حذف الكتاب", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        // Smart Book Importer & Automated AI Vocab Extractor Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("📥 ${stringResource(R.string.smart_book_importer_title)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.smart_book_importer_subtitle), style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !preferGeoscience,
                            onClick = { preferGeoscience = false },
                            label = { Text("General English") }
                        )
                        FilterChip(
                            selected = preferGeoscience,
                            onClick = { preferGeoscience = true },
                            label = { Text("🪨 Geology / Geophysics") }
                        )
                    }
                    Button(
                        onClick = { picker.launch(arrayOf("application/pdf", "application/epub+zip", "text/*")) },
                        enabled = !importProgress.isImporting,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("import_book_btn")
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.import_book_button))
                    }
                    if (importProgress.isImporting) {
                        LinearProgressIndicator(
                            progress = {
                                (importProgress.currentChunk.toFloat() / importProgress.totalChunks.coerceAtLeast(1)).coerceIn(0f, 1f)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(importProgress.statusMessage, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Built-in Books
        grammarBook?.let { gb ->
            item {
                Card(
                    onClick = { onOpenBook(OpenBookTarget.Grammar(gb)) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().testTag("open_grammar_handbook")
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            EnglishText(gb.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            ArabicTextBlock("${gb.arabicTitle} · ${gb.chapters.size} فصل", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        storyBook?.let { sb ->
            item {
                Card(
                    onClick = { onOpenBook(OpenBookTarget.Stories(sb)) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().testTag("open_bilingual_stories")
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(32.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            EnglishText(sb.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            ArabicTextBlock("${sb.arabicTitle} · ${sb.chapters.size} قصة", color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }

        // Imported Books
        if (importedBooks.isNotEmpty()) {
            item {
                Text("📚 Imported Books (${importedBooks.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            items(importedBooks, key = { it.id }) { book ->
                Card(
                    onClick = { onOpenBook(OpenBookTarget.Imported(book)) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(book.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "${book.fileType} · ${book.totalChapters} ch · +${book.extractedWordsCount} words extracted",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { onDeleteImported(book.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.cd_delete_entry))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DictionaryAndBookmarksTab(
    accentCode: String,
    bookmarks: List<WordBookmark>,
    dictWords: List<OfflineWordRow>,
    dictVerbs: List<IrregularVerbRow>,
    dictIdioms: List<IdiomRow>,
    hasMoreWords: Boolean,
    onSearchWords: (String, CefrLevel?, Boolean) -> Unit,
    onSearchVerbs: (String) -> Unit,
    onSearchIdioms: (String) -> Unit,
    onToggleBookmark: (DictionaryEntry) -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onSpeak: (String) -> Unit,
    onOpenFahhemni: (String, String) -> Unit
) {
    val context = LocalContext.current
    var subTab by remember { mutableIntStateOf(1) } // 0=Saved, 1=Words, 2=Verbs, 3=Idioms
    var query by remember { mutableStateOf("") }
    var selectedLevel by remember { mutableStateOf<CefrLevel?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "${stringResource(R.string.dict_subtab_saved)} (${bookmarks.size})",
                stringResource(R.string.dict_subtab_words),
                stringResource(R.string.dict_subtab_verbs),
                stringResource(R.string.dict_subtab_idioms)
            ).forEachIndexed { idx, lbl ->
                FilterChip(selected = subTab == idx, onClick = { subTab = idx }, label = { Text(lbl) })
            }
        }

        if (subTab != 0) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    when (subTab) {
                        1 -> onSearchWords(it, selectedLevel, true)
                        2 -> onSearchVerbs(it)
                        3 -> onSearchIdioms(it)
                    }
                },
                placeholder = { Text(stringResource(R.string.search_dictionary_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("dictionary_search_input")
            )
        }

        if (subTab == 1) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = selectedLevel == null,
                    onClick = {
                        selectedLevel = null
                        onSearchWords(query, null, true)
                    },
                    label = { Text("All") }
                )
                CefrLevel.entries.forEach { lvl ->
                    FilterChip(
                        selected = selectedLevel == lvl,
                        onClick = {
                            selectedLevel = lvl
                            onSearchWords(query, lvl, true)
                        },
                        label = { Text(lvl.code) }
                    )
                }
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (subTab) {
                0 -> {
                    if (bookmarks.isNotEmpty()) {
                        item {
                            FilledTonalButton(
                                onClick = {
                                    val items = bookmarks.map { CommuteAudioItem(it.word, it.arabicMeaning, it.example) }
                                    CommuteAudioService.start(context, items, accentCode)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Headphones, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("🎧 Play Saved Words in Commute Mode")
                            }
                        }
                    }
                    items(bookmarks, key = { it.id }) { bm ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    EnglishText(bm.word, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    ArabicTextBlock(bm.arabicMeaning, color = MaterialTheme.colorScheme.primary)
                                }
                                AudioSpeakButton(speaking = false, onClick = { onSpeak(bm.word) })
                                IconButton(onClick = { onRemoveBookmark(bm.id) }) {
                                    Icon(Icons.Rounded.BookmarkRemove, contentDescription = stringResource(R.string.cd_delete_entry))
                                }
                            }
                        }
                    }
                }
                1 -> {
                    items(dictWords, key = { it.id }) { w ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    EnglishLtrBlock(modifier = Modifier.weight(1f)) {
                                        Column {
                                            EnglishText("${w.word} (${w.level})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            if (w.phonetic.isNotBlank()) Text(w.phonetic, style = PhoneticTextStyle, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    AudioSpeakButton(speaking = false, onClick = { onSpeak(w.word) })
                                }
                                ArabicTextBlock(w.arabic, color = MaterialTheme.colorScheme.primary)
                                if (w.example.isNotBlank()) EnglishText(w.example, style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onToggleBookmark(w.toDictionaryEntry()) }) { Text(stringResource(R.string.save)) }
                                    FahhemniChipButton(onClick = { onOpenFahhemni(w.word, w.example) })
                                }
                            }
                        }
                    }
                    if (hasMoreWords) {
                        item {
                            FilledTonalButton(
                                onClick = { onSearchWords(query, selectedLevel, false) },
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text(stringResource(R.string.load_more)) }
                        }
                    }
                }
                2 -> {
                    items(dictVerbs, key = { it.id }) { v ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    EnglishText("${v.base}  →  ${v.past}  →  ${v.pastParticiple}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    ArabicTextBlock(v.arabic, color = MaterialTheme.colorScheme.primary)
                                }
                                AudioSpeakButton(speaking = false, onClick = { onSpeak("${v.base}, ${v.past}, ${v.pastParticiple}") })
                            }
                        }
                    }
                }
                3 -> {
                    items(dictIdioms, key = { it.id }) { idm ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    EnglishText(idm.phrase, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    AudioSpeakButton(speaking = false, onClick = { onSpeak(idm.phrase) })
                                }
                                ArabicTextBlock(idm.meaningAr, color = MaterialTheme.colorScheme.primary)
                                EnglishText(idm.example, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun YouTubeHubTab(
    playlists: List<YouTubePlaylistRow>,
    selectedVideos: List<PlaylistVideoRow>,
    syncing: Boolean,
    statusMessage: String,
    onAddPlaylist: (String, String) -> Unit,
    onSelectPlaylist: (String) -> Unit,
    onSyncPlaylist: (YouTubePlaylistRow) -> Unit,
    onDeletePlaylist: (String) -> Unit
) {
    val context = LocalContext.current
    var playlistUrl by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("General English") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Auto-Updating YouTube Playlists Hub
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("▶️ ${stringResource(R.string.yt_playlists_title)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.yt_playlists_subtitle), style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = playlistUrl,
                        onValueChange = { playlistUrl = it },
                        label = { Text(stringResource(R.string.yt_playlists_add)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("yt_playlist_url_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = category == "General English", onClick = { category = "General English" }, label = { Text("General English") })
                        FilterChip(selected = category == "Geology & Geophysics", onClick = { category = "Geology & Geophysics" }, label = { Text("🪨 Geology") })
                    }
                    Button(
                        onClick = {
                            onAddPlaylist(playlistUrl, category)
                            playlistUrl = ""
                        },
                        enabled = !syncing && playlistUrl.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("yt_add_playlist_btn")
                    ) {
                        if (syncing) CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                        else {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.yt_playlists_add))
                        }
                    }
                    if (statusMessage.isNotBlank()) {
                        Text(statusMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        items(playlists, key = { it.playlistId }) { pl ->
            Card(
                onClick = { onSelectPlaylist(pl.playlistId) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(pl.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("${pl.channelName} · ${pl.category} · ${pl.videoCount} videos", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = { onSyncPlaylist(pl) }, enabled = !syncing) {
                            Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.yt_playlists_sync_now))
                        }
                        OutlinedButton(onClick = { onDeletePlaylist(pl.playlistId) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        if (selectedVideos.isNotEmpty()) {
            item { Text("🎬 Synced Videos (${selectedVideos.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
            items(selectedVideos, key = { it.videoId }) { vid ->
                Card(
                    onClick = { ExternalLinksHelper.openUrl(context, "https://www.youtube.com/watch?v=${vid.videoId}") },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(vid.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        if (vid.summaryAr.isNotBlank()) {
                            ArabicTextBlock(vid.summaryAr, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (vid.extractedWordsCount > 0) {
                            Text("✨ +${vid.extractedWordsCount} words added to offline dictionary", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        // Curated 8 Trusted English Channels
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Text("📺 Trusted English YouTube Channels", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        items(ExternalLinksHelper.trustedYouTubeChannels, key = { it.url }) { ch ->
            Card(
                onClick = { ExternalLinksHelper.openUrl(context, ch.url) },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        EnglishText("${ch.name} (${ch.levelRange})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        ArabicTextBlock(ch.subtitleAr, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
