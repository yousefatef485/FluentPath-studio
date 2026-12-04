package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.audio.AudioSpeechManager
import com.example.audio.RichSpeechResult
import com.example.audio.TtsController
import com.example.audio.VoiceOption
import com.example.data.AiTutorRepository
import com.example.data.AppLanguageOption
import com.example.data.AppReleaseInfo
import com.example.data.AppSettings
import com.example.data.AppSettingsStore
import com.example.data.AppThemeOption
import com.example.data.BookRepository
import com.example.data.CefrLevel
import com.example.data.CurriculumData
import com.example.data.CurriculumSyncManager
import com.example.data.CustomAiFeatureRow
import com.example.data.DictionaryEntry
import com.example.data.EnglishFontOption
import com.example.data.FahhemniAiBreakdown
import com.example.data.FontSizePreset
import com.example.data.GeoAiAnalysisResult
import com.example.data.GeoAnalyticalKbRow
import com.example.data.GeoMineralRow
import com.example.data.GeoRockRow
import com.example.data.GeoTermRow
import com.example.data.GrammarBook
import com.example.data.IdiomRow
import com.example.data.ImportedBookRow
import com.example.data.IrregularVerbRow
import com.example.data.LessonItem
import com.example.data.LinguisticLabsData
import com.example.data.MistakeCategory
import com.example.data.OfflineDbStats
import com.example.data.OfflineDictionaryHelper
import com.example.data.OfflineWordRow
import com.example.data.PlaylistVideoRow
import com.example.data.QuizQuestion
import com.example.data.RoleplayMessage
import com.example.data.SpeechAccent
import com.example.data.StoryBook
import com.example.data.SyntaxSegment
import com.example.data.ThemeMode
import com.example.data.UserProgress
import com.example.data.UserProgressRepository
import com.example.data.VoiceCoachEvaluation
import com.example.data.WordBookmark
import com.example.data.WritingEntry
import com.example.data.WritingEvaluation
import com.example.data.YouTubeFeedParser
import com.example.data.YouTubePlaylistRow
import com.example.data.room.BookChapterEntity
import com.example.data.room.BookEntity
import com.example.data.room.CurriculumRoomRepository
import com.example.data.room.CurriculumRoomRepository.Companion.toLessonItem
import com.example.data.room.ExpressionEntity
import com.example.data.room.RoleplayScenarioEntity
import com.example.data.room.SavedAiCreationEntity
import com.example.data.room.SrsCardEntity
import com.example.data.room.VocabItemEntity
import com.example.data.CameraAiStreamEvent
import com.example.data.CameraTranslationManager
import com.example.data.PermanentVaultStorage
import com.example.data.room.GeoExpandedItemEntity
import com.example.data.room.ShadowingDatabaseExpander
import com.example.data.room.ShadowingRepository
import com.example.data.room.ShadowingTrackEntity
import com.example.translation.TranslationEngineManager
import com.example.translation.TranslationEngineType
import com.example.translation.TranslationLang
import com.example.ui.components.FahhemniRequest
import com.example.util.ExternalLinksHelper
import com.example.widget.FluentPathAppWidgetProvider
import com.example.workers.DatabaseAutoExpanderWorker
import com.example.workers.WorkScheduler
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class VoiceDialogueTurn(
    val id: String = UUID.randomUUID().toString(),
    val fromUser: Boolean,
    val text: String,
    val richSpeech: RichSpeechResult? = null,
    val evaluation: VoiceCoachEvaluation? = null
)

data class BookImportProgress(
    val isImporting: Boolean = false,
    val currentChunk: Int = 0,
    val totalChunks: Int = 0,
    val statusMessage: String = ""
)

data class FluentPathUiState(
    val currentUser: FirebaseUser? = null,
    val authLoading: Boolean = false,
    val authError: String? = null,
    val isOnline: Boolean = true,
    val progress: UserProgress = UserProgress(),
    val bookmarks: List<WordBookmark> = emptyList(),
    val writingHistory: List<WritingEntry> = emptyList(),
    val offlineStats: OfflineDbStats = OfflineDbStats(),
    val availableVoices: List<VoiceOption> = emptyList(),
    val releaseUpdate: AppReleaseInfo? = null,
    val checkingUpdates: Boolean = false,
    val toastMessage: String? = null,
    // Roleplay AI Chat
    val roleplayScenario: String = "Job Interview",
    val roleplayMessages: List<RoleplayMessage> = emptyList(),
    val roleplayLoading: Boolean = false,
    val roleplayError: String? = null,
    // Voice Conversation & Pronunciation Coach
    val voiceScenario: String = "Free Talk",
    val voiceTurns: List<VoiceDialogueTurn> = emptyList(),
    val voiceLoading: Boolean = false,
    val voiceError: String? = null,
    val shadowingTargetSentence: String? = null,
    val shadowingBaselineScore: Int = 0,
    // Writing Lab
    val writingLoading: Boolean = false,
    val writingError: String? = null,
    val latestWritingEvaluation: WritingEvaluation? = null,
    // Fahhemni Helper Sheet
    val fahhemniRequest: FahhemniRequest? = null,
    val fahhemniOfflineEntry: DictionaryEntry? = null,
    val fahhemniAiBreakdown: FahhemniAiBreakdown? = null,
    val fahhemniLoading: Boolean = false,
    val fahhemniError: String? = null,
    // Offline Dictionary Pagination
    val dictWords: List<OfflineWordRow> = emptyList(),
    val dictVerbs: List<IrregularVerbRow> = emptyList(),
    val dictIdioms: List<IdiomRow> = emptyList(),
    val dictHasMoreWords: Boolean = true,
    // Books & Importer
    val grammarBook: GrammarBook? = null,
    val storyBook: StoryBook? = null,
    val importedBooks: List<ImportedBookRow> = emptyList(),
    val bookImportProgress: BookImportProgress = BookImportProgress(),
    // Visual Sentence Structure Analyzer
    val syntaxSegments: List<SyntaxSegment> = emptyList(),
    val syntaxLoading: Boolean = false,
    // GeoPath State
    val geoMinerals: List<GeoMineralRow> = emptyList(),
    val geoTerms: List<GeoTermRow> = emptyList(),
    val geoRocks: List<GeoRockRow> = emptyList(),
    val geoAnalyticalKb: List<GeoAnalyticalKbRow> = emptyList(),
    val geoAiResult: GeoAiAnalysisResult? = null,
    val geoAiAddedTermsCount: Int = 0,
    val geoAiLoading: Boolean = false,
    val geoAiError: String? = null,
    val geoFollowUpAnswer: String? = null,
    // AI Feature Builder Studio
    val customFeatures: List<CustomAiFeatureRow> = emptyList(),
    val featureGenerating: Boolean = false,
    val featureError: String? = null,
    // YouTube Playlists Auto-Updater
    val youtubePlaylists: List<YouTubePlaylistRow> = emptyList(),
    val selectedPlaylistVideos: List<PlaylistVideoRow> = emptyList(),
    val youtubeSyncing: Boolean = false,
    val youtubeStatusMessage: String = "",
    // Room Expanded Curriculum, SRS, Interactive Library & Smart Studio
    val roomVocab: List<VocabItemEntity> = emptyList(),
    val roomGrammarLessons: List<LessonItem> = emptyList(),
    val roomRoleplayScenarios: List<RoleplayScenarioEntity> = emptyList(),
    val roomExpressions: List<ExpressionEntity> = emptyList(),
    val srsCards: List<SrsCardEntity> = emptyList(),
    val dueSrsCards: List<SrsCardEntity> = emptyList(),
    val roomBooks: List<BookEntity> = emptyList(),
    val savedAiCreations: List<SavedAiCreationEntity> = emptyList(),
    val smartRequestLoading: Boolean = false,
    val smartRequestError: String? = null,
    val latestSmartCreation: SavedAiCreationEntity? = null,
    val microLessonLoading: Boolean = false,
    val microLessonJson: String? = null,
    val microLessonError: String? = null,
    val cloudCurriculumSyncing: Boolean = false,
    val geoExpandedItems: List<GeoExpandedItemEntity> = emptyList(),
    val vaultBusy: Boolean = false,
    // Shadowing Studio & Camera AI OCR
    val shadowingTracks: List<ShadowingTrackEntity> = emptyList(),
    val shadowingExpanding: Boolean = false,
    val cameraAiProcessing: Boolean = false,
    val cameraAiResult: String = "",
    val cameraAiError: String? = null
)

class FluentPathViewModel(application: Application) : AndroidViewModel(application) {

    private val auth = Firebase.auth
    private val progressRepo = UserProgressRepository(application)
    private val aiRepo = AiTutorRepository()
    val offlineDb = OfflineDictionaryHelper(application)
    val roomRepo = CurriculumRoomRepository(application)
    val shadowingRepo = ShadowingRepository(application)
    private val cameraTranslationManager = CameraTranslationManager()
    private val curriculumSyncManager = CurriculumSyncManager(application, roomRepo)
    val translationEngineManager = TranslationEngineManager()
    val settingsStore = AppSettingsStore(application)
    val ttsController = TtsController(application)
    val audioSpeechManager = AudioSpeechManager(ttsController)

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppSettings()
    )

    private val _uiState = MutableStateFlow(FluentPathUiState(currentUser = auth.currentUser))
    val uiState: StateFlow<FluentPathUiState> = _uiState.asStateFlow()

    private var userDataJobs: List<Job> = emptyList()
    private var connectivityCallback: ConnectivityManager.NetworkCallback? = null

    init {
        observeNetworkConnectivity()
        viewModelScope.launch {
            ttsController.availableVoices.collect { voices ->
                _uiState.update { it.copy(availableVoices = voices) }
            }
        }
        viewModelScope.launch {
            settings.collect { s ->
                FluentPathAppWidgetProvider.syncWidgetAppearance(
                    context = getApplication(),
                    theme = s.appTheme
                )
            }
        }
        loadInitialOfflineData()
        initializeRoomCurriculumAndObservers()
        auth.currentUser?.let { onAuthenticatedUser(it) }
    }

    private fun initializeRoomCurriculumAndObservers() {
        viewModelScope.launch {
            roomRepo.ensureBundledAssetsImported()
            shadowingRepo.ensureSeeded()
            val restored = PermanentVaultStorage.restoreOnFreshInstallIfAvailable(
                context = getApplication(),
                roomRepo = roomRepo,
                settingsStore = settingsStore,
                shadowingRepo = shadowingRepo
            )
            if (restored) {
                _uiState.update { it.copy(toastMessage = PermanentVaultStorage.RESTORE_SUCCESS_MESSAGE) }
            }
        }
        viewModelScope.launch {
            shadowingRepo.observeAll().catch { }.collect { list ->
                _uiState.update { it.copy(shadowingTracks = list) }
            }
        }
        viewModelScope.launch {
            roomRepo.vocabFlow.catch { }.collect { list ->
                _uiState.update { it.copy(roomVocab = list) }
            }
        }
        viewModelScope.launch {
            roomRepo.grammarLessonsFlow.catch { }.collect { list ->
                _uiState.update { it.copy(roomGrammarLessons = list.map { e -> e.toLessonItem() }) }
            }
        }
        viewModelScope.launch {
            roomRepo.roleplayScenariosFlow.catch { }.collect { list ->
                _uiState.update { it.copy(roomRoleplayScenarios = list) }
            }
        }
        viewModelScope.launch {
            roomRepo.expressionsFlow.catch { }.collect { list ->
                _uiState.update { it.copy(roomExpressions = list) }
            }
        }
        viewModelScope.launch {
            roomRepo.srsCardsFlow.catch { }.collect { list ->
                _uiState.update { it.copy(srsCards = list) }
            }
        }
        viewModelScope.launch {
            roomRepo.observeDueSrsCards().catch { }.collect { list ->
                _uiState.update { it.copy(dueSrsCards = list) }
            }
        }
        viewModelScope.launch {
            roomRepo.booksFlow.catch { }.collect { list ->
                _uiState.update { it.copy(roomBooks = list) }
            }
        }
        viewModelScope.launch {
            roomRepo.savedAiCreationsFlow.catch { }.collect { list ->
                _uiState.update { it.copy(savedAiCreations = list) }
            }
        }
        viewModelScope.launch {
            roomRepo.geoExpandedItemsFlow.catch { }.collect { list ->
                _uiState.update { it.copy(geoExpandedItems = list) }
            }
        }
    }

    private fun observeNetworkConnectivity() {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
        val currentlyOnline = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        _uiState.update { it.copy(isOnline = currentlyOnline) }

        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                _uiState.update { it.copy(isOnline = true) }
            }
            override fun onLost(network: Network) {
                _uiState.update { it.copy(isOnline = false) }
            }
        }
        connectivityCallback = cb
        runCatching { cm.registerDefaultNetworkCallback(cb) }
    }

    private fun loadInitialOfflineData() {
        viewModelScope.launch {
            val stats = offlineDb.getStats()
            val words = offlineDb.searchWords("", null, OfflineDictionaryHelper.PAGE_SIZE, 0)
            val verbs = offlineDb.searchIrregularVerbs("", 120, 0)
            val idioms = offlineDb.searchIdioms("", 60, 0)
            val grammar = runCatching { BookRepository.loadGrammarHandbook(getApplication()) }.getOrNull()
            val stories = runCatching { BookRepository.loadBilingualStories(getApplication()) }.getOrNull()
            val imported = offlineDb.getImportedBooks()
            val minerals = offlineDb.searchGeoMinerals()
            val geoTerms = offlineDb.searchGeoTerms()
            val rocks = offlineDb.searchGeoRocks()
            val kb = offlineDb.searchAnalyticalKb()
            val features = offlineDb.getCustomFeatures()
            val playlists = offlineDb.getYouTubePlaylists()

            _uiState.update {
                it.copy(
                    offlineStats = stats,
                    dictWords = words,
                    dictVerbs = verbs,
                    dictIdioms = idioms,
                    dictHasMoreWords = words.size >= OfflineDictionaryHelper.PAGE_SIZE,
                    grammarBook = grammar,
                    storyBook = stories,
                    importedBooks = imported,
                    geoMinerals = minerals,
                    geoTerms = geoTerms,
                    geoRocks = rocks,
                    geoAnalyticalKb = kb,
                    customFeatures = features,
                    youtubePlaylists = playlists
                )
            }
        }
    }

    fun onAuthenticatedUser(user: FirebaseUser) {
        _uiState.update { it.copy(currentUser = user, authLoading = false, authError = null) }
        userDataJobs.forEach { it.cancel() }
        val uid = user.uid

        viewModelScope.launch {
            progressRepo.ensureUserProfileExists(user.displayName ?: "Learner")
            val currentSettings = settingsStore.getSnapshot()
            if (currentSettings.notificationEmail.isBlank() && !user.email.isNullOrBlank()) {
                settingsStore.update { it.copy(notificationEmail = user.email.orEmpty()) }
            }
            if (currentSettings.checkAppVersionOnLaunch) {
                val release = progressRepo.checkLatestReleaseVersion(BuildConfig.VERSION_CODE)
                if (release != null) {
                    _uiState.update { it.copy(releaseUpdate = release) }
                }
            }
        }

        val j1 = viewModelScope.launch {
            progressRepo.observeUserProgress(uid)
                .catch { }
                .collect { prog ->
                    _uiState.update { it.copy(progress = prog) }
                    FluentPathAppWidgetProvider.syncWidgetAppearance(
                        context = getApplication(),
                        theme = settings.value.appTheme,
                        xp = prog.xp,
                        streak = prog.streakDays
                    )
                }
        }
        val j2 = viewModelScope.launch {
            progressRepo.observeBookmarks(uid)
                .catch { }
                .collect { list -> _uiState.update { it.copy(bookmarks = list) } }
        }
        val j3 = viewModelScope.launch {
            progressRepo.observeWritingHistory(uid)
                .catch { }
                .collect { list -> _uiState.update { it.copy(writingHistory = list) } }
        }
        userDataJobs = listOf(j1, j2, j3)
    }

    fun setAuthLoading(loading: Boolean) {
        _uiState.update { it.copy(authLoading = loading, authError = null) }
    }

    fun setAuthError(error: String?) {
        _uiState.update { it.copy(authLoading = false, authError = error) }
    }

    fun enterGuestMode() {
        viewModelScope.launch {
            settingsStore.update { it.copy(guestMode = true) }
            _uiState.update {
                it.copy(
                    progress = it.progress.copy(displayName = if (it.progress.displayName.isBlank()) "ضيف · Guest" else it.progress.displayName),
                    toastMessage = "✅ تم الدخول كضيف — جميع دروسك وكتبك محفوظة محلياً (Room + SQLite)."
                )
            }
        }
    }

    fun exitGuestModeToSignIn() {
        viewModelScope.launch {
            settingsStore.update { it.copy(guestMode = false) }
        }
    }

    fun signOut() {
        userDataJobs.forEach { it.cancel() }
        userDataJobs = emptyList()
        auth.signOut()
        viewModelScope.launch {
            settingsStore.update { it.copy(guestMode = false) }
        }
        _uiState.update { FluentPathUiState(currentUser = null, isOnline = it.isOnline) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    fun dismissReleaseBanner() {
        _uiState.update { it.copy(releaseUpdate = null) }
    }

    fun checkForAppUpdatesNow() {
        if (_uiState.value.checkingUpdates) return
        _uiState.update { it.copy(checkingUpdates = true) }
        viewModelScope.launch {
            val release = runCatching {
                progressRepo.checkLatestReleaseVersion(BuildConfig.VERSION_CODE)
            }.getOrNull()
            if (release != null) {
                _uiState.update {
                    it.copy(
                        checkingUpdates = false,
                        releaseUpdate = release,
                        toastMessage = "🚀 يتوفر إصدار جديد v${release.latestVersionName} جاهز للتحميل!"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        checkingUpdates = false,
                        toastMessage = "✅ أنت تستخدم أحدث إصدار من FluentPath (v${BuildConfig.VERSION_NAME})"
                    )
                }
            }
        }
    }

    // --- Settings & Progress ---
    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsStore.update(transform) }
    }

    fun selectLevel(level: CefrLevel) {
        _uiState.update { it.copy(progress = it.progress.copy(currentLevel = level.code)) }
        if (auth.currentUser != null) {
            viewModelScope.launch { progressRepo.updateLevel(level) }
        }
    }

    fun selectAccent(accent: SpeechAccent) {
        _uiState.update { it.copy(progress = it.progress.copy(accent = accent.code)) }
        if (auth.currentUser != null) {
            viewModelScope.launch { progressRepo.updateAccent(accent) }
        }
    }

    fun toggleAccent() {
        val current = SpeechAccent.fromCode(_uiState.value.progress.accent)
        selectAccent(if (current == SpeechAccent.US) SpeechAccent.UK else SpeechAccent.US)
    }

    fun speak(
        text: String,
        overrideAccent: SpeechAccent? = null,
        onDone: (() -> Unit)? = null
    ) {
        val s = settings.value
        val accent = overrideAccent ?: SpeechAccent.fromCode(_uiState.value.progress.accent)
        ttsController.speak(
            text = text,
            accent = accent,
            speechRate = s.speechSpeed,
            preferredVoiceName = s.voiceName,
            persona = s.voicePersona,
            onDone = onDone
        )
    }

    fun previewCurrentVoice() {
        val s = settings.value
        val accent = SpeechAccent.fromCode(_uiState.value.progress.accent)
        ttsController.previewVoice(accent, s.voiceName, s.voicePersona, s.speechSpeed)
    }

    fun completeLesson(lessonId: String, xpBonus: Long = 30L) {
        viewModelScope.launch {
            val cur = _uiState.value.progress
            if (auth.currentUser != null) {
                progressRepo.markLessonCompleted(cur, lessonId, xpBonus)
            } else {
                val updatedIds = (cur.completedLessonIds + lessonId).distinct()
                _uiState.update {
                    it.copy(progress = cur.copy(completedLessonIds = updatedIds, xp = cur.xp + xpBonus))
                }
            }
            settingsStore.recordDailyActivity(3)
        }
    }

    fun toggleWordMastered(wordId: String) {
        viewModelScope.launch {
            val cur = _uiState.value.progress
            if (auth.currentUser != null) {
                progressRepo.toggleWordMastered(cur, wordId)
            } else {
                val updated = if (wordId in cur.masteredWordIds) cur.masteredWordIds - wordId else cur.masteredWordIds + wordId
                _uiState.update { it.copy(progress = cur.copy(masteredWordIds = updated)) }
            }
            settingsStore.recordDailyActivity(1)
        }
    }

    fun completeReading(readingId: String) {
        viewModelScope.launch {
            val cur = _uiState.value.progress
            if (auth.currentUser != null) {
                progressRepo.markReadingCompleted(cur, readingId)
            } else {
                val updated = (cur.completedReadingIds + readingId).distinct()
                _uiState.update { it.copy(progress = cur.copy(completedReadingIds = updated, xp = cur.xp + 20L)) }
            }
            settingsStore.recordDailyActivity(2)
        }
    }

    fun completeSpeaking(speakingId: String) {
        viewModelScope.launch {
            val cur = _uiState.value.progress
            if (auth.currentUser != null) {
                progressRepo.markSpeakingCompleted(cur, speakingId)
            } else {
                val updated = (cur.completedSpeakingIds + speakingId).distinct()
                _uiState.update { it.copy(progress = cur.copy(completedSpeakingIds = updated, xp = cur.xp + 20L)) }
            }
            settingsStore.recordDailyActivity(2)
        }
    }

    fun awardPracticeXp(delta: Long, activityUnits: Int = 1) {
        viewModelScope.launch {
            val cur = _uiState.value.progress
            if (auth.currentUser != null) {
                progressRepo.awardPracticeXp(cur, delta)
            } else {
                _uiState.update { it.copy(progress = cur.copy(xp = cur.xp + delta)) }
            }
            settingsStore.recordDailyActivity(activityUnits)
        }
    }

    fun logMistake(category: MistakeCategory) {
        viewModelScope.launch { settingsStore.logMistake(category) }
    }

    fun saveStudyNote(key: String, note: String) {
        viewModelScope.launch {
            settingsStore.saveStudyNote(key, note)
            if (note.isNotBlank()) {
                progressRepo.saveBookmark(
                    DictionaryEntry(
                        word = "Note: ${key.take(40)}",
                        phonetic = "",
                        arabicMeaning = note.take(190),
                        example = key,
                        category = "StudyNote"
                    )
                )
            }
        }
    }

    fun saveBookChapterProgress(bookId: String, chapterIndex: Int) {
        viewModelScope.launch { settingsStore.saveBookChapterProgress(bookId, chapterIndex) }
    }

    fun updateWordBlitzHighScore(score: Int) {
        viewModelScope.launch {
            settingsStore.updateWordBlitzHighScore(score)
            if (score > 0) {
                progressRepo.awardPracticeXp(_uiState.value.progress, (score * 2L).coerceAtMost(80L))
                settingsStore.recordDailyActivity(2)
            }
        }
    }

    fun toggleBookmark(entry: DictionaryEntry) {
        viewModelScope.launch {
            val existing = _uiState.value.bookmarks.firstOrNull {
                it.word.equals(entry.word, ignoreCase = true)
            }
            if (existing != null) {
                progressRepo.removeBookmark(existing.id)
            } else {
                progressRepo.saveBookmark(entry)
            }
        }
    }

    fun removeBookmark(bookmarkId: String) {
        viewModelScope.launch { progressRepo.removeBookmark(bookmarkId) }
    }

    fun syncNow() {
        viewModelScope.launch {
            val res = progressRepo.syncNow()
            if (res.isSuccess) {
                val ts = res.getOrDefault(System.currentTimeMillis())
                settingsStore.update { it.copy(lastSyncTimestampMs = ts) }
                showToast("✅ تمت المزامنة السحابية بنجاح")
            } else {
                showToast("⚠️ تعذرت المزامنة — البيانات محفوظة محلياً")
            }
        }
    }

    fun resetLearningProgress() {
        viewModelScope.launch {
            progressRepo.resetProgress()
            settingsStore.update {
                it.copy(
                    activityHeatmap = emptyMap(),
                    mistakeCounts = emptyMap(),
                    wordBlitzHighScore = 0,
                    studyNotes = emptyMap(),
                    bookProgress = emptyMap()
                )
            }
            showToast("تمت إعادة ضبط التقدم بنجاح")
        }
    }

    fun exportProgressJson(): String {
        val p = _uiState.value.progress
        val s = settings.value
        val obj = JSONObject().apply {
            put("app", "FluentPath & GeoPath")
            put("displayName", p.displayName)
            put("level", p.currentLevel)
            put("xp", p.xp)
            put("streakDays", p.streakDays)
            put("completedLessons", p.completedLessonIds.size)
            put("masteredWords", p.masteredWordIds.size)
            put("wordBlitzHighScore", s.wordBlitzHighScore)
            put("savedWords", JSONArray().apply {
                _uiState.value.bookmarks.forEach { b ->
                    put(JSONObject().apply {
                        put("word", b.word)
                        put("arabic", b.arabicMeaning)
                        put("category", b.category)
                    })
                }
            })
        }
        return obj.toString(2)
    }

    fun sendTelegramBackupNow(onResult: (String) -> Unit) {
        viewModelScope.launch {
            val s = settings.value
            val p = _uiState.value.progress
            val caption = "📊 FluentPath Backup\nLevel: ${p.currentLevel} | XP: ${p.xp} | Streak: ${p.streakDays}d | Words: ${_uiState.value.offlineStats.wordCount} | GeoTerms: ${_uiState.value.offlineStats.geoTermCount}"
            val (_, msg) = ExternalLinksHelper.sendTelegramDocumentBackup(
                botToken = s.telegramBotToken,
                chatId = s.telegramChatId,
                fileName = "fluentpath_backup.json",
                jsonContent = exportProgressJson(),
                caption = caption
            )
            onResult(msg)
        }
    }

    // --- Offline Lookup & Fahhemni ---
    suspend fun lookupWordOffline(rawWord: String): DictionaryEntry? = offlineDb.lookupWord(rawWord)

    fun openFahhemni(topic: String, contextSnippet: String = "", isGeoscience: Boolean = false) {
        val cleanTopic = topic.trim()
        if (cleanTopic.isBlank()) return
        _uiState.update {
            it.copy(
                fahhemniRequest = FahhemniRequest(cleanTopic, contextSnippet, isGeoscience),
                fahhemniOfflineEntry = null,
                fahhemniAiBreakdown = null,
                fahhemniLoading = false,
                fahhemniError = null
            )
        }
        viewModelScope.launch {
            val entry = offlineDb.lookupWord(cleanTopic)
            _uiState.update { it.copy(fahhemniOfflineEntry = entry) }
        }
    }

    fun requestFahhemniAiBreakdown() {
        val req = _uiState.value.fahhemniRequest ?: return
        _uiState.update { it.copy(fahhemniLoading = true, fahhemniError = null) }
        viewModelScope.launch {
            val level = CefrLevel.fromCode(_uiState.value.progress.currentLevel)
            val res = aiRepo.explainConcept(req.topic, req.contextSnippet, level, settings.value)
            res.onSuccess { breakdown ->
                _uiState.update { it.copy(fahhemniLoading = false, fahhemniAiBreakdown = breakdown) }
            }.onFailure { err ->
                _uiState.update { it.copy(fahhemniLoading = false, fahhemniError = err.localizedMessage) }
            }
        }
    }

    fun closeFahhemni() {
        _uiState.update { it.copy(fahhemniRequest = null) }
    }

    // --- Offline Dictionary Search & Pagination ---
    fun searchOfflineWords(query: String, level: CefrLevel?, reset: Boolean = true) {
        viewModelScope.launch {
            val offset = if (reset) 0 else _uiState.value.dictWords.size
            val rows = offlineDb.searchWords(query, level, OfflineDictionaryHelper.PAGE_SIZE, offset)
            _uiState.update {
                it.copy(
                    dictWords = if (reset) rows else it.dictWords + rows,
                    dictHasMoreWords = rows.size >= OfflineDictionaryHelper.PAGE_SIZE
                )
            }
        }
    }

    fun searchOfflineVerbs(query: String) {
        viewModelScope.launch {
            val rows = offlineDb.searchIrregularVerbs(query, 120, 0)
            _uiState.update { it.copy(dictVerbs = rows) }
        }
    }

    fun searchOfflineIdioms(query: String) {
        viewModelScope.launch {
            val rows = offlineDb.searchIdioms(query, 60, 0)
            _uiState.update { it.copy(dictIdioms = rows) }
        }
    }

    // --- Roleplay Chat ---
    fun selectRoleplayScenario(scenario: String) {
        _uiState.update { it.copy(roleplayScenario = scenario, roleplayMessages = emptyList(), roleplayError = null) }
    }

    fun sendRoleplayMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return
        val userMsg = RoleplayMessage(id = UUID.randomUUID().toString(), fromUser = true, text = trimmed)
        val currentHistory = _uiState.value.roleplayMessages + userMsg
        _uiState.update { it.copy(roleplayMessages = currentHistory, roleplayLoading = true, roleplayError = null) }

        viewModelScope.launch {
            val level = CefrLevel.fromCode(_uiState.value.progress.currentLevel)
            val result = aiRepo.sendRoleplayTurn(trimmed, _uiState.value.roleplayScenario, level, currentHistory, settings.value)
            result.onSuccess { eval ->
                val aiMsg = RoleplayMessage(
                    id = UUID.randomUUID().toString(),
                    fromUser = false,
                    text = eval.reply,
                    correction = eval.correction,
                    arabicTip = eval.arabicTip
                )
                _uiState.update { it.copy(roleplayMessages = it.roleplayMessages + aiMsg, roleplayLoading = false) }
                awardPracticeXp(10L)
            }.onFailure { err ->
                _uiState.update { it.copy(roleplayLoading = false, roleplayError = err.localizedMessage) }
            }
        }
    }

    // --- Interactive AI Voice Conversation & Pronunciation Coach ---
    fun selectVoiceScenario(scenario: String) {
        _uiState.update {
            it.copy(
                voiceScenario = scenario,
                voiceTurns = emptyList(),
                voiceError = null,
                shadowingTargetSentence = null,
                shadowingBaselineScore = 0
            )
        }
    }

    fun startShadowingRetry(targetSentence: String, baselineScore: Int) {
        _uiState.update {
            it.copy(
                shadowingTargetSentence = targetSentence,
                shadowingBaselineScore = baselineScore
            )
        }
        speak(targetSentence)
    }

    fun cancelShadowingMode() {
        _uiState.update { it.copy(shadowingTargetSentence = null, shadowingBaselineScore = 0) }
    }

    fun submitVoiceUtterance(
        richSpeech: RichSpeechResult,
        autoSpeakReply: Boolean,
        onReplySpokenDone: (() -> Unit)? = null
    ) {
        val spoken = richSpeech.transcript.trim()
        if (spoken.isBlank()) return

        val shadowTarget = _uiState.value.shadowingTargetSentence
        if (shadowTarget != null) {
            val match = com.example.audio.PronunciationScorer.evaluate(shadowTarget, spoken)
            val combinedScore = ((match.matchPercent + richSpeech.overallScore) / 2).coerceIn(0, 100)
            val improved = combinedScore > _uiState.value.shadowingBaselineScore
            val bonusXp = if (improved) 20L else 10L
            awardPracticeXp(bonusXp, 2)
            _uiState.update {
                it.copy(
                    shadowingTargetSentence = null,
                    shadowingBaselineScore = 0,
                    toastMessage = if (improved) {
                        "🎯 ممتاز! تحسن نطقك إلى $combinedScore% (+$bonusXp XP)"
                    } else {
                        "محاولة جيدة ($combinedScore%) — استمر في التكرار (+$bonusXp XP)"
                    }
                )
            }
            return
        }

        val userTurn = VoiceDialogueTurn(fromUser = true, text = spoken, richSpeech = richSpeech)
        _uiState.update { it.copy(voiceTurns = it.voiceTurns + userTurn, voiceLoading = true, voiceError = null) }

        viewModelScope.launch {
            val level = CefrLevel.fromCode(_uiState.value.progress.currentLevel)
            val lowWords = richSpeech.words.filter { it.confidencePercent < 65 }.map { it.word }
            val historyLines = _uiState.value.voiceTurns.takeLast(6).map {
                "${if (it.fromUser) "Learner" else "Coach"}: ${it.text}"
            }
            val res = aiRepo.sendVoiceConversationTurn(
                spokenText = spoken,
                scenario = _uiState.value.voiceScenario,
                level = level,
                pronunciationScore = richSpeech.overallScore,
                lowConfidenceWords = lowWords,
                recentHistory = historyLines
            )
            res.onSuccess { eval ->
                val aiTurn = VoiceDialogueTurn(fromUser = false, text = eval.reply, evaluation = eval)
                _uiState.update { it.copy(voiceTurns = it.voiceTurns + aiTurn, voiceLoading = false) }
                if (eval.hasMistakes) logMistake(MistakeCategory.GRAMMAR_TENSES)
                awardPracticeXp(15L, 2)
                if (autoSpeakReply) {
                    speak(eval.reply, onDone = onReplySpokenDone)
                }
            }.onFailure { err ->
                _uiState.update { it.copy(voiceLoading = false, voiceError = err.localizedMessage) }
            }
        }
    }

    // --- Writing Lab ---
    fun evaluateWriting(text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return
        _uiState.update { it.copy(writingLoading = true, writingError = null) }
        viewModelScope.launch {
            val level = CefrLevel.fromCode(_uiState.value.progress.currentLevel)
            val res = aiRepo.evaluateWriting(trimmed, level)
            res.onSuccess { eval ->
                _uiState.update { it.copy(writingLoading = false, latestWritingEvaluation = eval) }
                progressRepo.saveWritingEntry(level, trimmed, eval)
                awardPracticeXp(25L, 2)
            }.onFailure { err ->
                _uiState.update { it.copy(writingLoading = false, writingError = err.localizedMessage) }
            }
        }
    }

    fun deleteWritingEntry(id: String) {
        viewModelScope.launch { progressRepo.deleteWritingEntry(id) }
    }

    // --- Visual Sentence Structure Analyzer ---
    fun analyzeSentenceSyntax(sentence: String) {
        val trimmed = sentence.trim()
        if (trimmed.isBlank()) return
        val localPreview = LinguisticLabsData.analyzeSentenceLocally(trimmed)
        _uiState.update { it.copy(syntaxSegments = localPreview, syntaxLoading = _uiState.value.isOnline) }
        if (!_uiState.value.isOnline) return
        viewModelScope.launch {
            val res = aiRepo.analyzeSentenceStructure(trimmed)
            res.onSuccess { segs ->
                _uiState.update { it.copy(syntaxSegments = segs, syntaxLoading = false) }
            }.onFailure {
                _uiState.update { it.copy(syntaxLoading = false) }
            }
        }
    }

    // --- Smart Book Importer & Automated AI Vocab Extractor ---
    fun importBookAndExtractVocab(uri: Uri, preferGeoscience: Boolean) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    bookImportProgress = BookImportProgress(
                        isImporting = true,
                        currentChunk = 0,
                        totalChunks = 1,
                        statusMessage = "جاري قراءة الكتاب وتجهيز الفصول..."
                    )
                )
            }
            val parsed = runCatching { BookRepository.parseUriDocument(getApplication(), uri, maxPdfRenderPages = 3) }
                .getOrElse { err ->
                    _uiState.update { it.copy(bookImportProgress = BookImportProgress()) }
                    showToast("تعذر قراءة الملف: ${err.localizedMessage}")
                    return@launch
                }

            val bookId = "imported_${System.currentTimeMillis()}"
            val contentJson = BookRepository.encodeChaptersToJson(parsed.chapters)
            val chunksToProcess = parsed.chapters.take(4)
            var totalAdded = 0

            chunksToProcess.forEachIndexed { idx, (_, text) ->
                _uiState.update {
                    it.copy(
                        bookImportProgress = BookImportProgress(
                            isImporting = true,
                            currentChunk = idx + 1,
                            totalChunks = chunksToProcess.size,
                            statusMessage = "تحليل الفصل ${idx + 1} من ${chunksToProcess.size} واستخراج المفردات…"
                        )
                    )
                }
                if (_uiState.value.isOnline && text.length > 60) {
                    aiRepo.extractVocabularyFromChunk(parsed.title, text, preferGeoscience).onSuccess { extracted ->
                        val (w, g) = offlineDb.insertExtractedVocabulary(extracted.words, "book:${parsed.title.take(30)}")
                        totalAdded += (w + g)
                    }
                }
            }

            offlineDb.saveImportedBook(
                ImportedBookRow(
                    id = bookId,
                    title = parsed.title,
                    fileType = parsed.fileType,
                    contentJson = contentJson,
                    totalChapters = parsed.chapters.size,
                    extractedWordsCount = totalAdded,
                    status = "Ready",
                    importedAt = System.currentTimeMillis()
                )
            )
            val refreshedBooks = offlineDb.getImportedBooks()
            val refreshedStats = offlineDb.getStats()
            val refreshedTerms = offlineDb.searchGeoTerms()
            _uiState.update {
                it.copy(
                    importedBooks = refreshedBooks,
                    offlineStats = refreshedStats,
                    geoTerms = refreshedTerms,
                    bookImportProgress = BookImportProgress(),
                    toastMessage = "📚 تم استيراد «${parsed.title}» وإضافة $totalAdded مفردة جديدة للقاموس!"
                )
            }
            notifyTelegramIfEnabled("📚 تم استيراد كتاب «${parsed.title}» وإضافة $totalAdded كلمة ومصطلح جديد إلى قاعدة بيانات FluentPath!")
        }
    }

    fun deleteImportedBook(bookId: String) {
        viewModelScope.launch {
            offlineDb.deleteImportedBook(bookId)
            _uiState.update { it.copy(importedBooks = offlineDb.getImportedBooks()) }
        }
    }

    // --- GeoPath Filters & Multimodal Geo-AI Analyzer ---
    fun filterGeoMinerals(query: String, category: String?, maxHardness: Double, luster: String?) {
        viewModelScope.launch {
            val rows = offlineDb.searchGeoMinerals(query, category, maxHardness, luster)
            _uiState.update { it.copy(geoMinerals = rows) }
            // Auto-expand local Room DB when user manually searches a mineral not in offline rows
            if (rows.isEmpty() && query.trim().length >= 4 && _uiState.value.isOnline) {
                val expanded = DatabaseAutoExpanderWorker.expandSingleGeoQuery(getApplication(), query.trim(), "mineral")
                if (expanded != null) {
                    _uiState.update { it.copy(toastMessage = "🪨 تم جلب «${expanded.name}» وحفظه للأبد في قاعدة بياناتك المحلية!") }
                    triggerBackgroundVaultBackup()
                }
            }
        }
    }

    fun filterGeoTerms(query: String, domain: String?, onlyAutoLearned: Boolean) {
        viewModelScope.launch {
            val rows = offlineDb.searchGeoTerms(query, domain, onlyAutoLearned)
            _uiState.update { it.copy(geoTerms = rows) }
        }
    }

    fun filterGeoRocks(query: String, rockType: String?) {
        viewModelScope.launch {
            val rows = offlineDb.searchGeoRocks(query, rockType)
            _uiState.update { it.copy(geoRocks = rows) }
            if (rows.isEmpty() && query.trim().length >= 4 && _uiState.value.isOnline) {
                val expanded = DatabaseAutoExpanderWorker.expandSingleGeoQuery(getApplication(), query.trim(), "rock")
                if (expanded != null) {
                    _uiState.update { it.copy(toastMessage = "🪨 تم جلب صخر «${expanded.name}» وحفظه للأبد في قاعدة بياناتك المحلية!") }
                    triggerBackgroundVaultBackup()
                }
            }
        }
    }

    fun searchGeoAnalyticalKb(query: String) {
        viewModelScope.launch {
            val rows = offlineDb.searchAnalyticalKb(query)
            _uiState.update { it.copy(geoAnalyticalKb = rows) }
        }
    }

    fun analyzeGeoscience(
        sourceTitle: String,
        sourceType: String,
        questionOrText: String,
        bitmap: Bitmap?
    ) {
        _uiState.update { it.copy(geoAiLoading = true, geoAiError = null, geoFollowUpAnswer = null, geoAiAddedTermsCount = 0) }
        viewModelScope.launch {
            val res = aiRepo.analyzeGeoscienceContent(sourceTitle, questionOrText, bitmap)
            res.onSuccess { analysis ->
                val (_, addedTerms) = offlineDb.insertExtractedVocabulary(analysis.extractedTerms, "geo_ai")
                offlineDb.saveAnalyticalKbEntry(
                    sourceTitle = sourceTitle,
                    sourceType = sourceType,
                    summaryAr = analysis.summaryAr,
                    summaryEn = analysis.summaryEn,
                    keyFormulas = analysis.keyFormulas,
                    fullAnalysis = analysis.fullAnalysis
                )
                val updatedKb = offlineDb.searchAnalyticalKb()
                val updatedTerms = offlineDb.searchGeoTerms()
                val updatedStats = offlineDb.getStats()
                _uiState.update {
                    it.copy(
                        geoAiLoading = false,
                        geoAiResult = analysis,
                        geoAiAddedTermsCount = addedTerms,
                        geoAnalyticalKb = updatedKb,
                        geoTerms = updatedTerms,
                        offlineStats = updatedStats
                    )
                }
                awardPracticeXp(30L, 3)
                if (addedTerms > 0) {
                    notifyTelegramIfEnabled("🪨 GeoPath AI: تم تحليل «$sourceTitle» وإضافة $addedTerms مصطلح جيولوجي/جيوفيزيائي جديد تلقائياً إلى قاموسك!")
                }
            }.onFailure { err ->
                _uiState.update { it.copy(geoAiLoading = false, geoAiError = err.localizedMessage) }
            }
        }
    }

    fun askGeoFollowUp(question: String) {
        val current = _uiState.value.geoAiResult ?: return
        if (question.isBlank()) return
        _uiState.update { it.copy(geoAiLoading = true) }
        viewModelScope.launch {
            val res = aiRepo.answerGeoDocumentFollowUp("GeoPath Analysis", current.fullAnalysis, question)
            res.onSuccess { ans ->
                _uiState.update { it.copy(geoAiLoading = false, geoFollowUpAnswer = ans) }
            }.onFailure { err ->
                _uiState.update { it.copy(geoAiLoading = false, geoAiError = err.localizedMessage) }
            }
        }
    }

    // --- Live AI Feature Builder Studio ---
    fun generateOrRefineCustomFeature(
        prompt: String,
        existingFeature: CustomAiFeatureRow? = null,
        isDark: Boolean = false,
        primaryHex: String = "#0284C7",
        backgroundHex: String = "#F0F9FF",
        isArabicUi: Boolean = true,
        onReady: (CustomAiFeatureRow) -> Unit = {}
    ) {
        if (prompt.isBlank()) return
        _uiState.update { it.copy(featureGenerating = true, featureError = null) }
        viewModelScope.launch {
            val res = aiRepo.generateOrRefineCustomFeature(
                userRequest = prompt,
                existingHtml = existingFeature?.htmlBundle,
                isDarkTheme = isDark,
                primaryHex = primaryHex,
                backgroundHex = backgroundHex,
                isArabicUi = isArabicUi
            )
            res.onSuccess { spec ->
                val now = System.currentTimeMillis()
                val row = CustomAiFeatureRow(
                    id = existingFeature?.id ?: "feat_$now",
                    titleAr = spec.titleAr,
                    titleEn = spec.titleEn,
                    descriptionAr = spec.descriptionAr,
                    iconEmoji = spec.iconEmoji,
                    category = spec.category,
                    htmlBundle = spec.htmlBundle,
                    moduleStateJson = existingFeature?.moduleStateJson ?: "{}",
                    isPinned = existingFeature?.isPinned ?: true,
                    createdAt = existingFeature?.createdAt ?: now,
                    updatedAt = now
                )
                offlineDb.upsertCustomFeature(row)
                val updated = offlineDb.getCustomFeatures()
                _uiState.update { it.copy(featureGenerating = false, customFeatures = updated) }
                awardPracticeXp(25L, 2)
                onReady(row)
            }.onFailure { err ->
                _uiState.update { it.copy(featureGenerating = false, featureError = err.localizedMessage) }
            }
        }
    }

    fun togglePinCustomFeature(feature: CustomAiFeatureRow) {
        viewModelScope.launch {
            offlineDb.togglePinCustomFeature(feature.id, !feature.isPinned)
            _uiState.update { it.copy(customFeatures = offlineDb.getCustomFeatures()) }
        }
    }

    fun duplicateCustomFeature(feature: CustomAiFeatureRow) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            offlineDb.upsertCustomFeature(
                feature.copy(
                    id = "feat_$now",
                    titleEn = "${feature.titleEn} (Copy)",
                    titleAr = "${feature.titleAr} (نسخة)",
                    createdAt = now,
                    updatedAt = now
                )
            )
            _uiState.update { it.copy(customFeatures = offlineDb.getCustomFeatures()) }
        }
    }

    fun deleteCustomFeature(id: String) {
        viewModelScope.launch {
            offlineDb.deleteCustomFeature(id)
            _uiState.update { it.copy(customFeatures = offlineDb.getCustomFeatures()) }
        }
    }

    // --- YouTube Playlists Auto-Updater ---
    fun addYouTubePlaylist(rawUrlOrId: String, category: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(youtubeSyncing = true, youtubeStatusMessage = "جاري جلب قائمة التشغيل من يوتيوب…") }
            val feedRes = YouTubeFeedParser.fetchPlaylistFeed(rawUrlOrId)
            feedRes.onSuccess { feed ->
                offlineDb.upsertYouTubePlaylist(
                    playlistId = feed.playlistId,
                    title = feed.title,
                    channelName = feed.channelName,
                    category = category,
                    autoSyncEnabled = true,
                    lastSyncedAt = System.currentTimeMillis(),
                    videoCount = feed.videos.size
                )
                feed.videos.forEach { v -> offlineDb.upsertPlaylistVideo(v) }
                val playlists = offlineDb.getYouTubePlaylists()
                val vids = offlineDb.getPlaylistVideos(feed.playlistId)
                _uiState.update {
                    it.copy(
                        youtubeSyncing = false,
                        youtubePlaylists = playlists,
                        selectedPlaylistVideos = vids,
                        youtubeStatusMessage = "✅ تمت إضافة «${feed.title}» (${feed.videos.size} فيديو)"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        youtubeSyncing = false,
                        youtubeStatusMessage = "❌ تعذر جلب القائمة: ${err.localizedMessage}"
                    )
                }
            }
        }
    }

    fun loadPlaylistVideos(playlistId: String) {
        viewModelScope.launch {
            val vids = offlineDb.getPlaylistVideos(playlistId)
            _uiState.update { it.copy(selectedPlaylistVideos = vids) }
        }
    }

    fun syncYouTubePlaylistNow(playlist: YouTubePlaylistRow) {
        viewModelScope.launch {
            _uiState.update { it.copy(youtubeSyncing = true, youtubeStatusMessage = "جاري فحص الفيديوهات الجديدة واستخراج المفردات…") }
            val feedRes = YouTubeFeedParser.fetchPlaylistFeed(playlist.playlistId)
            val feed = feedRes.getOrNull()
            if (feed == null) {
                _uiState.update { it.copy(youtubeSyncing = false, youtubeStatusMessage = "تعذر الاتصال بخدمة YouTube Feed") }
                return@launch
            }
            val existing = offlineDb.getPlaylistVideos(playlist.playlistId).associateBy { it.videoId }
            val isGeo = playlist.category.contains("Geo", ignoreCase = true)
            var totalAdded = 0
            var processedCount = 0

            feed.videos.take(5).forEach { v ->
                val prev = existing[v.videoId]
                if (prev?.isProcessed == true) return@forEach
                val captions = YouTubeFeedParser.fetchPublicTimedTextCaptions(v.videoId)
                val sourceText = buildString {
                    appendLine("Video Title: ${v.title}")
                    if (v.description.isNotBlank()) appendLine("Description: ${v.description}")
                    if (captions.isNotBlank()) appendLine("Transcript: $captions")
                }
                val extracted = aiRepo.extractVocabularyFromChunk(v.title, sourceText, isGeo).getOrNull()
                if (extracted != null) {
                    val (w, g) = offlineDb.insertExtractedVocabulary(extracted.words, "yt:${v.videoId}")
                    totalAdded += (w + g)
                    processedCount++
                    offlineDb.upsertPlaylistVideo(
                        v.copy(
                            summaryAr = extracted.summaryAr,
                            summaryEn = extracted.summaryEn,
                            extractedWordsCount = w + g,
                            isProcessed = true
                        )
                    )
                } else {
                    offlineDb.upsertPlaylistVideo(v)
                }
            }
            offlineDb.upsertYouTubePlaylist(
                playlistId = playlist.playlistId,
                title = feed.title,
                channelName = feed.channelName,
                category = playlist.category,
                autoSyncEnabled = playlist.autoSyncEnabled,
                lastSyncedAt = System.currentTimeMillis(),
                videoCount = feed.videos.size
            )
            _uiState.update {
                it.copy(
                    youtubeSyncing = false,
                    youtubePlaylists = offlineDb.getYouTubePlaylists(),
                    selectedPlaylistVideos = offlineDb.getPlaylistVideos(playlist.playlistId),
                    offlineStats = offlineDb.getStats(),
                    geoTerms = offlineDb.searchGeoTerms(),
                    youtubeStatusMessage = "✅ تمت مزامنة $processedCount فيديو جديد وإضافة $totalAdded مفردة لقاموسك!"
                )
            }
            if (totalAdded > 0) {
                notifyTelegramIfEnabled("▶️ يوتيوب (${feed.title}): تم تحليل $processedCount فيديو جديد وإضافة $totalAdded مفردة ومصطلح لقاعدة البيانات!")
            }
        }
    }

    fun deleteYouTubePlaylist(playlistId: String) {
        viewModelScope.launch {
            offlineDb.deleteYouTubePlaylist(playlistId)
            _uiState.update {
                it.copy(
                    youtubePlaylists = offlineDb.getYouTubePlaylists(),
                    selectedPlaylistVideos = emptyList()
                )
            }
        }
    }

    // --- Cloud Curriculum & Books Sync (Firestore -> Room) ---
    fun syncCloudCurriculumAndBooks() {
        if (_uiState.value.cloudCurriculumSyncing) return
        _uiState.update { it.copy(cloudCurriculumSyncing = true) }
        viewModelScope.launch {
            val summary = curriculumSyncManager.syncCloudCurriculumAndBooks()
            val msg = if (summary.errorMessage != null) {
                "تعذّر التحديث السحابي حالياً (${summary.errorMessage}) — مكتبتك المحلية تعمل بالكامل أوفلاين."
            } else {
                "☁️ تم التحديث السحابي: ${summary.vocabSynced} مفردة · ${summary.lessonsSynced} درس · ${summary.booksSynced} كتاب"
            }
            _uiState.update { it.copy(cloudCurriculumSyncing = false, toastMessage = msg) }
        }
    }

    // --- Spaced Repetition (SRS) & Adaptive Micro-Lesson ---
    fun recordSrsReview(wordId: String, quality: Int) {
        viewModelScope.launch {
            roomRepo.recordSrsReview(wordId, quality)
            awardPracticeXp(if (quality >= 4) 10L else 5L, 1)
            triggerBackgroundVaultBackup()
        }
    }

    fun addWordToSrs(
        word: String,
        arabicMeaning: String,
        phonetic: String = "",
        exampleEn: String = "",
        level: String = _uiState.value.progress.currentLevel,
        domain: String = "custom",
        markAsHard: Boolean = false
    ) {
        viewModelScope.launch {
            roomRepo.addWordToSrs(
                word = word,
                arabicMeaning = arabicMeaning,
                phonetic = phonetic,
                exampleEn = exampleEn,
                level = level,
                domain = domain,
                markAsHard = markAsHard
            )
            _uiState.update { it.copy(toastMessage = "✅ تم حفظ «$word» في جدول مراجعة الكلمات (SRS)") }
            triggerBackgroundVaultBackup()
        }
    }

    fun generateHardWordsMicroLesson() {
        _uiState.update { it.copy(microLessonLoading = true, microLessonError = null) }
        viewModelScope.launch {
            val hardWords = roomRepo.getHardWordsForMicroLesson(6).map { it.word }
            val level = CefrLevel.fromCode(_uiState.value.progress.currentLevel)
            val res = aiRepo.generateMicroLessonFromHardWords(hardWords, level)
            res.onSuccess { json ->
                _uiState.update { it.copy(microLessonLoading = false, microLessonJson = json.toString()) }
                awardPracticeXp(20L, 2)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        microLessonLoading = false,
                        microLessonError = err.localizedMessage ?: "تعذّر إنشاء الدرس المصغّر حالياً"
                    )
                }
            }
        }
    }

    // --- Interactive Audiobook Library (Room Books + Local Import + AI Companion) ---
    fun importBookIntoRoom(uri: Uri) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    bookImportProgress = BookImportProgress(
                        isImporting = true,
                        currentChunk = 1,
                        totalChunks = 2,
                        statusMessage = "جاري استيراد الكتاب وحفظه للعمل بدون إنترنت..."
                    )
                )
            }
            val parsed = runCatching { BookRepository.parseUriDocument(getApplication(), uri) }.getOrNull()
            if (parsed == null || parsed.chapters.isEmpty()) {
                _uiState.update {
                    it.copy(
                        bookImportProgress = BookImportProgress(),
                        toastMessage = "تعذّرت قراءة ملف الكتاب. اختر ملف .txt أو .epub صالحاً."
                    )
                }
                return@launch
            }
            val saved = roomRepo.saveBookWithChapters(
                title = parsed.title,
                author = "كتابي المستورد · Imported",
                category = "مكتبتي · My Books",
                level = _uiState.value.progress.currentLevel,
                descriptionAr = "كتاب مستورد (${parsed.fileType.uppercase()}) محفوظ في SQLite للقراءة الصوتية المتزامنة بدون إنترنت.",
                chapters = parsed.chapters,
                source = "imported",
                coverEmoji = "📚"
            )
            _uiState.update {
                it.copy(
                    bookImportProgress = BookImportProgress(),
                    toastMessage = "✅ تم استيراد «${saved.title}» (${saved.totalChapters} فصل) إلى المكتبة الصوتية!"
                )
            }
        }
    }

    suspend fun loadRoomBookChapters(bookId: String): List<BookChapterEntity> =
        roomRepo.getBookChapters(bookId)

    fun saveRoomBookProgress(bookId: String, chapterIndex: Int, sentenceIndex: Int) {
        viewModelScope.launch {
            roomRepo.updateBookReadingProgress(bookId, chapterIndex, sentenceIndex)
        }
    }

    fun toggleBookPageBookmark(bookId: String, chapterIndex: Int, pageIndex: Int) {
        viewModelScope.launch {
            val added = settingsStore.toggleBookPageBookmark(bookId, chapterIndex, pageIndex)
            _uiState.update {
                it.copy(
                    toastMessage = if (added) "🔖 تم حفظ العلامة المرجعية لصفحة ${pageIndex + 1}"
                    else "تمت إزالة العلامة المرجعية من صفحة ${pageIndex + 1}"
                )
            }
            triggerBackgroundVaultBackup()
        }
    }

    fun deleteRoomBook(bookId: String) {
        viewModelScope.launch {
            roomRepo.deleteBook(bookId)
            _uiState.update { it.copy(toastMessage = "تم حذف الكتاب من المكتبة المحلية") }
        }
    }

    suspend fun summarizeRoomBookChapter(chapterId: String, chapterTitle: String, chapterText: String): Result<String> {
        val res = aiRepo.summarizeBookChapterArabic(chapterTitle, chapterText)
        res.onSuccess { summary ->
            roomRepo.cacheChapterSummary(chapterId, summary)
        }
        return res
    }

    suspend fun generateRoomBookChapterQuiz(chapterTitle: String, chapterText: String): Result<List<QuizQuestion>> =
        aiRepo.generateChapterQuiz(chapterTitle, chapterText)

    // --- Hybrid Translation (Gemini / ML Kit Offline / DeepL / Google Cloud) ---
    fun downloadOfflineTranslationPack(
        sourceLang: TranslationLang = TranslationLang.ENGLISH,
        targetLang: TranslationLang = TranslationLang.ARABIC
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(toastMessage = "⬇️ جاري تحميل حزمة الترجمة الأوفلاين (${sourceLang.labelAr} ↔ ${targetLang.labelAr})...") }
            val r1 = translationEngineManager.mlKitOfflineEngine.downloadLanguagePack(sourceLang, targetLang, false)
            val r2 = translationEngineManager.mlKitOfflineEngine.downloadLanguagePack(targetLang, sourceLang, false)
            val msg = if (r1.isSuccess && r2.isSuccess) {
                "✅ تم تحميل حزم الترجمة الأوفلاين بنجاح! تعمل الآن بدون إنترنت."
            } else {
                r1.exceptionOrNull()?.localizedMessage ?: r2.exceptionOrNull()?.localizedMessage ?: "تعذّر تحميل الحزمة حالياً"
            }
            _uiState.update { it.copy(toastMessage = msg) }
        }
    }

    suspend fun translateTextSmart(
        text: String,
        sourceLang: TranslationLang,
        targetLang: TranslationLang,
        engineType: TranslationEngineType = TranslationEngineType.fromId(settings.value.translationEngine)
    ): Result<String> = translationEngineManager.translate(text, sourceLang, targetLang, engineType, settings.value)

    suspend fun translateBatchSmart(
        texts: List<String>,
        sourceLang: TranslationLang,
        targetLang: TranslationLang,
        engineType: TranslationEngineType = TranslationEngineType.fromId(settings.value.translationEngine)
    ): Result<List<String>> = translationEngineManager.translateBatch(texts, sourceLang, targetLang, engineType, settings.value)

    fun saveTranslatedDocumentAsAudiobook(
        title: String,
        previewText: String,
        onBookSaved: (String) -> Unit
    ) {
        viewModelScope.launch {
            val chapters = CurriculumRoomRepository.splitTextIntoChapters(previewText)
            val book = roomRepo.saveBookWithChapters(
                title = title,
                author = "مترجم FluentPath",
                category = "مستندات مترجمة · Translated",
                level = _uiState.value.progress.currentLevel,
                descriptionAr = "مستند مترجم محفوظ للقراءة الصوتية المتزامنة.",
                chapters = chapters,
                source = "translated",
                coverEmoji = "📄"
            )
            onBookSaved(book.id)
        }
    }

    // --- In-App AI Smart Studio & Action Engine ---
    fun executeSmartRequest(
        userPrompt: String,
        onOpenBook: (String) -> Unit,
        onOpenRoleplay: () -> Unit
    ) {
        val trimmed = userPrompt.trim()
        if (trimmed.isBlank()) return
        _uiState.update { it.copy(smartRequestLoading = true, smartRequestError = null) }
        viewModelScope.launch {
            val level = CefrLevel.fromCode(_uiState.value.progress.currentLevel)
            val res = aiRepo.executeSmartRequest(trimmed, level)
            res.onSuccess { json ->
                val resultType = json.optString("resultType", "CUSTOM_FLASHCARDS")
                val titleAr = json.optString("titleAr", "نتيجة ذكية")
                val titleEn = json.optString("titleEn", "Smart Creation")
                val creationId = "ai_${UUID.randomUUID().toString().take(8)}"

                when (resultType) {
                    "APP_ACTION" -> {
                        val cmd = json.optString("appActionCommand").uppercase()
                        applySmartAppAction(cmd)
                    }

                    "CUSTOM_FLASHCARDS" -> {
                        val arr = json.optJSONArray("flashcards") ?: JSONArray()
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val w = o.optString("word")
                            if (w.isNotBlank()) {
                                roomRepo.addWordToSrs(
                                    word = w,
                                    arabicMeaning = o.optString("arabicMeaning"),
                                    phonetic = o.optString("phonetic"),
                                    exampleEn = o.optString("exampleEn"),
                                    level = level.code,
                                    domain = "smart_studio"
                                )
                            }
                        }
                    }

                    "AUDIO_STORY" -> {
                        val content = json.optString("storyContentEn").ifBlank { json.optString("summaryAr") }
                        val storyLevel = json.optString("storyLevel", level.code)
                        val chapters = CurriculumRoomRepository.splitTextIntoChapters(content)
                        val book = roomRepo.saveBookWithChapters(
                            title = titleEn.ifBlank { titleAr },
                            author = "FluentPath AI Studio",
                            category = "قصص ذكية · AI Stories",
                            level = storyLevel,
                            descriptionAr = json.optString("summaryAr"),
                            chapters = chapters,
                            source = "ai_story",
                            coverEmoji = "🎧"
                        )
                        json.put("linkedBookId", book.id)
                        onOpenBook(book.id)
                    }

                    "ROLEPLAY_SCENARIO" -> {
                        val rpTitleEn = json.optString("roleplayTitleEn").ifBlank { titleEn }
                        val rpTitleAr = json.optString("roleplayTitleAr").ifBlank { titleAr }
                        val starter = json.optString("roleplayStarterEn").ifBlank {
                            "Hello! Let's practice our $rpTitleEn scenario together. How would you like to begin?"
                        }
                        roomRepo.upsertCustomRoleplayScenario(
                            RoleplayScenarioEntity(
                                id = "rp_$creationId",
                                titleEn = rpTitleEn,
                                titleAr = rpTitleAr,
                                category = "Smart Studio",
                                level = level.code,
                                systemPromptHint = trimmed,
                                starterMessageEn = starter
                            )
                        )
                        _uiState.update {
                            it.copy(
                                roleplayScenario = rpTitleEn,
                                roleplayMessages = listOf(
                                    RoleplayMessage(
                                        id = UUID.randomUUID().toString(),
                                        fromUser = false,
                                        text = starter
                                    )
                                )
                            )
                        }
                        onOpenRoleplay()
                    }
                }

                val entity = SavedAiCreationEntity(
                    id = creationId,
                    creationType = resultType,
                    prompt = trimmed,
                    titleAr = titleAr,
                    titleEn = titleEn,
                    payloadJson = json.toString(),
                    progressJson = "{}"
                )
                roomRepo.saveAiCreation(entity)
                awardPracticeXp(20L, 2)
                _uiState.update {
                    it.copy(
                        smartRequestLoading = false,
                        latestSmartCreation = entity,
                        toastMessage = "✨ $titleAr"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        smartRequestLoading = false,
                        smartRequestError = err.localizedMessage ?: "تعذّر تنفيذ الطلب الذكي حالياً"
                    )
                }
            }
        }
    }

    private fun applySmartAppAction(command: String) {
        updateSettings { s ->
            when {
                command.contains("DARK") -> s.copy(themeMode = ThemeMode.DARK, appTheme = AppThemeOption.MIDNIGHT_OLED)
                command.contains("LIGHT") -> s.copy(themeMode = ThemeMode.LIGHT, appTheme = AppThemeOption.SKY_BLUE)
                command.contains("INCREASE_FONT") -> s.copy(fontSizePreset = FontSizePreset.LARGE, readerFontSizeSp = (s.readerFontSizeSp + 2).coerceAtMost(24))
                command.contains("DECREASE_FONT") -> s.copy(fontSizePreset = FontSizePreset.SMALL, readerFontSizeSp = (s.readerFontSizeSp - 2).coerceAtLeast(14))
                command.contains("SPEED_SLOW") -> s.copy(speechSpeed = 0.75f)
                command.contains("SPEED_FAST") -> s.copy(speechSpeed = 1.25f)
                command.contains("SPEED_NORMAL") -> s.copy(speechSpeed = 1.0f)
                command.contains("ATKINSON") -> s.copy(englishFont = EnglishFontOption.ATKINSON)
                command.contains("ENABLE_SILENT") -> s.copy(silentNoMicMode = true)
                command.contains("DISABLE_SILENT") -> s.copy(silentNoMicMode = false)
                command.contains("CONTINUOUS") -> s.copy(continuousListeningMode = true)
                else -> s
            }
        }
    }

    fun selectSavedSmartCreation(entity: SavedAiCreationEntity) {
        _uiState.update { it.copy(latestSmartCreation = entity) }
    }

    fun toggleStudyPlanTask(creation: SavedAiCreationEntity, taskKey: String) {
        viewModelScope.launch {
            val obj = runCatching { JSONObject(creation.progressJson) }.getOrDefault(JSONObject())
            val next = !obj.optBoolean(taskKey, false)
            obj.put(taskKey, next)
            val updatedJson = obj.toString()
            roomRepo.updateAiCreationProgress(creation.id, updatedJson)
            if (_uiState.value.latestSmartCreation?.id == creation.id) {
                _uiState.update { it.copy(latestSmartCreation = creation.copy(progressJson = updatedJson)) }
            }
            if (next) awardPracticeXp(10L, 1)
        }
    }

    fun deleteSavedAiCreation(id: String) {
        viewModelScope.launch {
            roomRepo.deleteAiCreation(id)
            if (_uiState.value.latestSmartCreation?.id == id) {
                _uiState.update { it.copy(latestSmartCreation = null) }
            }
        }
    }

    // --- Shadowing Studio (60+ Seeded Tracks + Online Expander + Mastery Vault Sync) ---
    fun updateShadowingMastery(trackId: String, score: Int) {
        viewModelScope.launch {
            shadowingRepo.updateMastery(trackId, score)
            if (score >= 70) {
                awardPracticeXp(if (score >= 85) 15L else 8L, 1)
            }
            triggerBackgroundVaultBackup()
        }
    }

    fun expandShadowingDatabaseOnline() {
        if (_uiState.value.shadowingExpanding) return
        _uiState.update {
            it.copy(
                shadowingExpanding = true,
                toastMessage = "🌐 جاري جلب مقاطع Shadowing جديدة من Wikipedia و Gutendex وترجمتها..."
            )
        }
        viewModelScope.launch {
            val res = ShadowingDatabaseExpander.expandOnline(
                shadowingRepo = shadowingRepo,
                translationManager = translationEngineManager,
                settings = settings.value,
                maxNewTracks = 6
            )
            if (res.addedCount > 0) {
                PermanentVaultStorage.backupNow(getApplication(), roomRepo, settingsStore, shadowingRepo)
            }
            _uiState.update {
                it.copy(
                    shadowingExpanding = false,
                    toastMessage = res.message
                )
            }
        }
    }

    // --- Camera Photo OCR + Gemini AI Translation Stream ---
    fun translateCameraImageWithAi(uri: Uri) {
        _uiState.update { it.copy(cameraAiProcessing = true, cameraAiError = null, cameraAiResult = "") }
        viewModelScope.launch {
            val buffer = StringBuilder()
            cameraTranslationManager.extractAndTranslate(uri, getApplication()).collect { event ->
                when (event) {
                    is CameraAiStreamEvent.Chunk -> {
                        buffer.append(event.text)
                        _uiState.update { it.copy(cameraAiResult = buffer.toString()) }
                    }
                    is CameraAiStreamEvent.Error -> {
                        _uiState.update { it.copy(cameraAiProcessing = false, cameraAiError = event.message) }
                    }
                    CameraAiStreamEvent.Completed -> {
                        _uiState.update { it.copy(cameraAiProcessing = false) }
                    }
                    else -> {}
                }
            }
        }
    }

    // --- Permanent Phone Vault (Documents/FluentPath_Vault) & Database Auto-Expander ---
    private fun triggerBackgroundVaultBackup() {
        viewModelScope.launch {
            PermanentVaultStorage.backupNow(getApplication(), roomRepo, settingsStore, shadowingRepo)
        }
    }

    fun backupToPermanentVaultNow() {
        _uiState.update { it.copy(vaultBusy = true) }
        viewModelScope.launch {
            val res = PermanentVaultStorage.backupNow(getApplication(), roomRepo, settingsStore, shadowingRepo)
            _uiState.update { it.copy(vaultBusy = false, toastMessage = res.message) }
        }
    }

    fun restoreFromPermanentVaultNow() {
        _uiState.update { it.copy(vaultBusy = true) }
        viewModelScope.launch {
            val res = PermanentVaultStorage.restoreNow(getApplication(), roomRepo, settingsStore, shadowingRepo)
            _uiState.update { it.copy(vaultBusy = false, toastMessage = res.message) }
        }
    }

    fun expandDatabaseOnlineNow() {
        viewModelScope.launch {
            _uiState.update { it.copy(vaultBusy = true, toastMessage = "🌐 جاري توسيع المعادن والكتب من Wikipedia و Macrostrat و Gutendex...") }
            WorkScheduler.triggerDatabaseExpandNow(getApplication())
            val addedGeo = DatabaseAutoExpanderWorker.expandGeoscienceCatalog(roomRepo, batchLimit = 3)
            val addedBooks = DatabaseAutoExpanderWorker.expandMysteryBooksCatalog(roomRepo, limit = 2)
            PermanentVaultStorage.backupNow(getApplication(), roomRepo, settingsStore, shadowingRepo)
            _uiState.update {
                it.copy(
                    vaultBusy = false,
                    toastMessage = "✅ تم توسيع قاعدة البيانات: +$addedGeo معادن/صخور و +$addedBooks كتب جديدة (وحُفظت بالخزينة الدائمة)"
                )
            }
        }
    }

    private fun notifyTelegramIfEnabled(message: String) {
        val s = settings.value
        if (s.notifyDbUpdates && s.telegramBotToken.isNotBlank() && s.telegramChatId.isNotBlank()) {
            viewModelScope.launch {
                ExternalLinksHelper.sendTelegramMessage(s.telegramBotToken, s.telegramChatId, message)
            }
        }
    }

    override fun onCleared() {
        audioSpeechManager.stop()
        ttsController.shutdown()
        translationEngineManager.close()
        cameraTranslationManager.close()
        userDataJobs.forEach { it.cancel() }
        connectivityCallback?.let { cb ->
            val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            runCatching { cm?.unregisterNetworkCallback(cb) }
        }
        super.onCleared()
    }
}
