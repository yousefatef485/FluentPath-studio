package com.example
import com.example.creative.CreativeHubFloatingLauncher

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LocalLibrary
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocalLibrary
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.SoundHapticsManager
import com.example.data.AppLanguageOption
import com.example.data.CefrLevel
import com.example.data.CustomAiFeatureRow
import com.example.data.SpeechAccent
import com.example.data.room.BookEntity
import com.example.translation.TranslationEngineType
import com.example.ui.components.FahhemniBottomSheet
import com.example.ui.screens.AiFeatureStudioScreen
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.AudiobookReaderScreen
import com.example.ui.screens.BookReaderScreen
import com.example.ui.screens.CameraTranslatorScreen
import com.example.ui.screens.CustomAiFeatureRunnerScreen
import com.example.ui.screens.DocumentTranslatorScreen
import com.example.ui.screens.GeoPathScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.LibraryToolsScreen
import com.example.ui.screens.OpenBookTarget
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShadowingStudioScreen
import com.example.ui.screens.SmartRequestScreen
import com.example.ui.screens.SrsReviewScreen
import com.example.ui.theme.AppShapeTheme
import com.example.ui.theme.FluentPathTheme
import com.example.ui.theme.LiveThemeBackground
import com.example.ui.theme.LocalFluentTypographyConfig
import com.example.util.ExternalLinksHelper
import com.example.viewmodel.FluentPathViewModel
import com.example.workers.WorkScheduler

class MainActivity : AppCompatActivity() {
        FluentPathRootWrapper {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // CrashSafeHandler
        val prevHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                getSharedPreferences("crash_prefs", MODE_PRIVATE)
                    .edit()
                    .putString("last_crash", android.util.Log.getStackTraceString(throwable))
                    .commit()
            } catch (_: Throwable) {}
            prevHandler?.uncaughtException(thread, throwable)
        }
        val savedCrash = getSharedPreferences("crash_prefs", MODE_PRIVATE).getString("last_crash", null)
        if (!savedCrash.isNullOrBlank()) {
            getSharedPreferences("crash_prefs", MODE_PRIVATE).edit().remove("last_crash").apply()
            android.app.AlertDialog.Builder(this)
                .setTitle("سبب الإغلاق السابق")
                .setMessage(savedCrash.take(3500))
                .setPositiveButton("موافق", null)
                .show()
        }


        // Startup Crash Catcher: show a readable AlertDialog with stack trace instead of a silent black screen.
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val stackTrace = Log.getStackTraceString(throwable)
            Log.e("FluentPathCrash", "Uncaught exception on thread ${thread.name}", throwable)
            if (!isFinishing && !isDestroyed) {
                Handler(Looper.getMainLooper()).post {
                    try {
                        AlertDialog.Builder(this@MainActivity)
                            .setTitle("FluentPath Startup Error")
                            .setMessage(stackTrace.take(3500))
                            .setPositiveButton("Close") { dialog, _ ->
                                dialog.dismiss()
                            }
                            .setCancelable(true)
                            .show()
                    } catch (_: Exception) {
                        previousHandler?.uncaughtException(thread, throwable)
                    }
                }
            } else {
                previousHandler?.uncaughtException(thread, throwable)
            }
        }

        enableEdgeToEdge()

        val initialFahhemniQuery = intent?.getStringExtra(ProcessTextLookupActivity.EXTRA_FAHHEMNI_QUERY)

        setContent {
            val vm: FluentPathViewModel = viewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()

            LaunchedEffect(settings.wifiOnlySync) {
                runCatching {
                    WorkScheduler.schedulePlaylistSync(applicationContext, settings.wifiOnlySync)
                    WorkScheduler.scheduleDatabaseAutoExpander(applicationContext)
                }
            }

            FluentPathTheme(settings = settings) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        LiveThemeBackground(shapeTheme = AppShapeTheme.fromId(settings.shapeTheme))
                        FluentPathAppRoot(
                            viewModel = vm,
                            initialFahhemniQuery = initialFahhemniQuery
                        )
                    }
                }
            }
        }
    }
}

private enum class AppTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    LEARN("learn", R.string.nav_learn, Icons.Rounded.MenuBook, Icons.Outlined.MenuBook),
    PRACTICE("practice", R.string.nav_practice, Icons.Rounded.Explore, Icons.Outlined.Explore),
    AI_STUDIO("ai_studio", R.string.nav_ai_studio, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    LIBRARY("library", R.string.nav_bookmarks, Icons.Rounded.LocalLibrary, Icons.Outlined.LocalLibrary),
    PROFILE("profile", R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person)
}

private sealed interface ActiveOverlay {
    data object None : ActiveOverlay
    data object Settings : ActiveOverlay
    data object GeoPath : ActiveOverlay
    data object FeatureStudio : ActiveOverlay
    data object SmartRequest : ActiveOverlay
    data object CameraTranslator : ActiveOverlay
    data object DocumentTranslator : ActiveOverlay
    data object SrsReview : ActiveOverlay
    data object ShadowingStudio : ActiveOverlay
    data class FeatureRunner(val feature: CustomAiFeatureRow) : ActiveOverlay
    data class BookReader(val target: OpenBookTarget) : ActiveOverlay
    data class RoomAudiobook(val bookId: String) : ActiveOverlay
}

@Composable
private fun FluentPathAppRoot(
    viewModel: FluentPathViewModel,
    initialFahhemniQuery: String?
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isArUi = LocalFluentTypographyConfig.current.isArabicUi

    val context = LocalContext.current
    val soundHaptics = remember { SoundHapticsManager() }
    DisposableEffect(Unit) { onDispose { soundHaptics.release() } }

    LaunchedEffect(initialFahhemniQuery) {
        if (!initialFahhemniQuery.isNullOrBlank()) {
            viewModel.openFahhemni(initialFahhemniQuery)
        }
    }

    val isGuest = true

    var currentTab by rememberSaveable { mutableStateOf(AppTab.LEARN) }
    var activeOverlay by remember { mutableStateOf<ActiveOverlay>(ActiveOverlay.None) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    fun toggleAppLanguage() {
        val next = if (isArUi) AppLanguageOption.ENGLISH else AppLanguageOption.ARABIC
        viewModel.updateSettings { it.copy(appLanguage = next) }
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(next.tag))
    }

    fun performSignOut() {
        viewModel.ttsController.stop()
        viewModel.signOut()
    }

    val showBottomChrome = activeOverlay == ActiveOverlay.None

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showBottomChrome && !useNavRail) {
                    NavigationBar {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Optional In-App Release Update Banner
                uiState.releaseUpdate?.let { rel ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🚀 Update v${rel.latestVersionName} available!",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.weight(1f)
                            )
                            if (rel.downloadUrl.isNotBlank()) {
                                TextButton(onClick = { ExternalLinksHelper.openUrl(context, rel.downloadUrl) }) {
                                    Text("Download")
                                }
                            }
                            TextButton(onClick = viewModel::dismissReleaseBanner) {
                                Text(stringResource(R.string.close))
                            }
                        }
                    }
                }

                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (showBottomChrome && useNavRail) {
                        NavigationRail {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                    modifier = Modifier.testTag("nav_rail_${tab.route}")
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (val overlay = activeOverlay) {
                            ActiveOverlay.Settings -> SettingsScreen(
                                settings = settings,
                                progress = uiState.progress,
                                userEmail = null,
                                offlineStats = uiState.offlineStats,
                                availableVoices = uiState.availableVoices,
                                onBack = { activeOverlay = ActiveOverlay.None },
                                onUpdateSettings = viewModel::updateSettings,
                                onSelectLevel = viewModel::selectLevel,
                                onSelectAccent = viewModel::selectAccent,
                                onPreviewVoice = viewModel::previewCurrentVoice,
                                onOpenFeatureStudio = { activeOverlay = ActiveOverlay.FeatureStudio },
                                onSyncNow = viewModel::syncNow,
                                onSyncCloudCurriculum = viewModel::syncCloudCurriculumAndBooks,
                                onDownloadOfflineTranslationPack = { viewModel.downloadOfflineTranslationPack() },
                                onExportProgressJson = viewModel::exportProgressJson,
                                onSendTelegramBackupNow = viewModel::sendTelegramBackupNow,
                                onResetProgress = viewModel::resetLearningProgress,
                                onSignOut = ::performSignOut,
                                isGuestMode = isGuest,
                                geoExpandedCount = uiState.geoExpandedItems.size,
                                vaultBusy = uiState.vaultBusy,
                                onBackupVaultNow = viewModel::backupToPermanentVaultNow,
                                onRestoreVaultNow = viewModel::restoreFromPermanentVaultNow,
                                onExpandDatabaseNow = viewModel::expandDatabaseOnlineNow,
                                releaseUpdate = uiState.releaseUpdate,
                                checkingUpdates = uiState.checkingUpdates,
                                onCheckForUpdates = viewModel::checkForAppUpdatesNow
                            )

                            ActiveOverlay.GeoPath -> GeoPathScreen(
                                minerals = uiState.geoMinerals,
                                geoTerms = uiState.geoTerms,
                                rocks = uiState.geoRocks,
                                analyticalKb = uiState.geoAnalyticalKb,
                                geoAiResult = uiState.geoAiResult,
                                geoAiAddedTermsCount = uiState.geoAiAddedTermsCount,
                                geoAiLoading = uiState.geoAiLoading,
                                geoAiError = uiState.geoAiError,
                                geoFollowUpAnswer = uiState.geoFollowUpAnswer,
                                isOnline = uiState.isOnline,
                                onBack = { activeOverlay = ActiveOverlay.None },
                                onFilterMinerals = viewModel::filterGeoMinerals,
                                onFilterTerms = viewModel::filterGeoTerms,
                                onFilterRocks = viewModel::filterGeoRocks,
                                onSearchKb = viewModel::searchGeoAnalyticalKb,
                                onAnalyzeGeoscience = viewModel::analyzeGeoscience,
                                onAskFollowUp = viewModel::askGeoFollowUp,
                                onSpeak = { text, acc -> viewModel.speak(text, acc) },
                                onOpenFahhemni = { topic, ctx -> viewModel.openFahhemni(topic, ctx, isGeoscience = true) },
                                onAwardGeoXp = { xp -> viewModel.awardPracticeXp(xp, 2) }
                            )

                            ActiveOverlay.FeatureStudio -> AiFeatureStudioScreen(
                                features = uiState.customFeatures,
                                generating = uiState.featureGenerating,
                                error = uiState.featureError,
                                isOnline = uiState.isOnline,
                                onBack = { activeOverlay = ActiveOverlay.None },
                                onGenerateOrRefine = viewModel::generateOrRefineCustomFeature,
                                onRunFeature = { feat -> activeOverlay = ActiveOverlay.FeatureRunner(feat) },
                                onTogglePin = viewModel::togglePinCustomFeature,
                                onDuplicate = viewModel::duplicateCustomFeature,
                                onDelete = viewModel::deleteCustomFeature
                            )

                            ActiveOverlay.SmartRequest -> SmartRequestScreen(
                                loading = uiState.smartRequestLoading,
                                error = uiState.smartRequestError,
                                latestCreation = uiState.latestSmartCreation,
                                savedCreations = uiState.savedAiCreations,
                                accent = SpeechAccent.fromCode(uiState.progress.accent),
                                onExecutePrompt = { prompt ->
                                    viewModel.executeSmartRequest(
                                        userPrompt = prompt,
                                        onOpenBook = { bookId -> activeOverlay = ActiveOverlay.RoomAudiobook(bookId) },
                                        onOpenRoleplay = {
                                            activeOverlay = ActiveOverlay.None
                                            currentTab = AppTab.AI_STUDIO
                                        }
                                    )
                                },
                                onSelectCreation = viewModel::selectSavedSmartCreation,
                                onTogglePlanTask = viewModel::toggleStudyPlanTask,
                                onDeleteCreation = viewModel::deleteSavedAiCreation,
                                onOpenBookById = { bookId -> activeOverlay = ActiveOverlay.RoomAudiobook(bookId) },
                                onOpenRoleplay = {
                                    activeOverlay = ActiveOverlay.None
                                    currentTab = AppTab.AI_STUDIO
                                },
                                onSpeak = { text -> viewModel.speak(text) },
                                onBack = { activeOverlay = ActiveOverlay.None }
                            )

                            ActiveOverlay.CameraTranslator -> CameraTranslatorScreen(
                                defaultEngine = TranslationEngineType.fromId(settings.translationEngine),
                                onTranslateBatch = { list, src, tgt, eng ->
                                    viewModel.translateBatchSmart(list, src, tgt, eng)
                                },
                                onTranslateWord = { word, src, tgt, eng ->
                                    viewModel.translateTextSmart(word, src, tgt, eng)
                                },
                                onSaveWordToSrs = { word, ar, ex ->
                                    viewModel.addWordToSrs(word = word, arabicMeaning = ar, exampleEn = ex, domain = "camera_ar")
                                },
                                onSpeak = { text -> viewModel.speak(text) },
                                onBack = { activeOverlay = ActiveOverlay.None }
                            )

                            ActiveOverlay.DocumentTranslator -> DocumentTranslatorScreen(
                                defaultEngine = TranslationEngineType.fromId(settings.translationEngine),
                                onSelectDefaultEngine = { eng ->
                                    viewModel.updateSettings { it.copy(translationEngine = eng.id) }
                                },
                                onDownloadOfflinePack = { src, tgt ->
                                    viewModel.downloadOfflineTranslationPack(src, tgt)
                                },
                                onOpenTranslatedInReader = { title, preview ->
                                    viewModel.saveTranslatedDocumentAsAudiobook(title, preview) { bookId ->
                                        activeOverlay = ActiveOverlay.RoomAudiobook(bookId)
                                    }
                                },
                                onBack = { activeOverlay = ActiveOverlay.None }
                            )

                            ActiveOverlay.SrsReview -> SrsReviewScreen(
                                allCards = uiState.srsCards,
                                dueCards = uiState.dueSrsCards,
                                microLessonLoading = uiState.microLessonLoading,
                                microLessonJson = uiState.microLessonJson,
                                microLessonError = uiState.microLessonError,
                                onRateCard = viewModel::recordSrsReview,
                                onGenerateMicroLesson = viewModel::generateHardWordsMicroLesson,
                                onSpeak = { text -> viewModel.speak(text) },
                                onBack = { activeOverlay = ActiveOverlay.None }
                            )

                            ActiveOverlay.ShadowingStudio -> ShadowingStudioScreen(
                                tracks = uiState.shadowingTracks,
                                defaultAccent = SpeechAccent.fromCode(uiState.progress.accent),
                                isExpanding = uiState.shadowingExpanding,
                                onExpandDatabase = viewModel::expandShadowingDatabaseOnline,
                                onUpdateMastery = viewModel::updateShadowingMastery,
                                onLookupWordOffline = viewModel::lookupWordOffline,
                                onTranslateWordOnline = { word, src, tgt ->
                                    viewModel.translateTextSmart(word, src, tgt)
                                },
                                onSaveWordToSrs = { word, ar, ex ->
                                    viewModel.addWordToSrs(word = word, arabicMeaning = ar, exampleEn = ex, domain = "shadowing")
                                },
                                onBack = { activeOverlay = ActiveOverlay.None }
                            )

                            is ActiveOverlay.RoomAudiobook -> {
                                val targetBook = uiState.roomBooks.firstOrNull { it.id == overlay.bookId }
                                if (targetBook != null) {
                                    AudiobookReaderScreen(
                                        book = targetBook,
                                        settings = settings,
                                        accent = SpeechAccent.fromCode(uiState.progress.accent),
                                        audioSpeechManager = viewModel.audioSpeechManager,
                                        onLoadChapters = viewModel::loadRoomBookChapters,
                                        onSaveProgress = viewModel::saveRoomBookProgress,
                                        onTogglePageBookmark = viewModel::toggleBookPageBookmark,
                                        onLookupWordOffline = viewModel::lookupWordOffline,
                                        onTranslateWordOnline = { w, src, tgt ->
                                            viewModel.translateTextSmart(w, src, tgt)
                                        },
                                        onSaveWordToSrs = { w, ar, ex ->
                                            viewModel.addWordToSrs(word = w, arabicMeaning = ar, exampleEn = ex, domain = "audiobook")
                                        },
                                        onSummarizeChapter = viewModel::summarizeRoomBookChapter,
                                        onGenerateChapterQuiz = viewModel::generateRoomBookChapterQuiz,
                                        onUpdateSettings = viewModel::updateSettings,
                                        onToggleAccent = viewModel::toggleAccent,
                                        onBack = { activeOverlay = ActiveOverlay.None }
                                    )
                                } else {
                                    LaunchedEffect(overlay.bookId) { activeOverlay = ActiveOverlay.None }
                                }
                            }

                            is ActiveOverlay.FeatureRunner -> CustomAiFeatureRunnerScreen(
                                feature = overlay.feature,
                                offlineDb = viewModel.offlineDb,
                                onBack = { activeOverlay = ActiveOverlay.FeatureStudio },
                                onSpeak = { text, acc -> viewModel.speak(text, acc) },
                                onSaveWord = viewModel::toggleBookmark,
                                onAddXp = { xp -> viewModel.awardPracticeXp(xp, 1) },
                                onOpenFahhemni = { topic -> viewModel.openFahhemni(topic) }
                            )

                            is ActiveOverlay.BookReader -> BookReaderScreen(
                                target = overlay.target,
                                settings = settings,
                                accent = SpeechAccent.fromCode(uiState.progress.accent),
                                bookmarks = uiState.bookmarks,
                                onBack = { activeOverlay = ActiveOverlay.None },
                                onUpdateSettings = viewModel::updateSettings,
                                onSaveChapterProgress = viewModel::saveBookChapterProgress,
                                onSpeak = { text -> viewModel.speak(text) },
                                onLookupWordOffline = viewModel::lookupWordOffline,
                                onToggleBookmark = viewModel::toggleBookmark,
                                onSaveNote = viewModel::saveStudyNote,
                                onOpenFahhemni = { topic, ctx -> viewModel.openFahhemni(topic, ctx) }
                            )

                            ActiveOverlay.None -> when (currentTab) {
                                AppTab.LEARN -> LearnScreen(
                                    progress = uiState.progress,
                                    settings = settings,
                                    pinnedFeatures = uiState.customFeatures.filter { it.isPinned },
                                    roomGrammarLessons = uiState.roomGrammarLessons,
                                    dueSrsCount = uiState.dueSrsCards.size,
                                    soundHaptics = soundHaptics,
                                    onSelectLevel = viewModel::selectLevel,
                                    onToggleAccent = viewModel::toggleAccent,
                                    onToggleLanguage = ::toggleAppLanguage,
                                    onOpenSettings = { activeOverlay = ActiveOverlay.Settings },
                                    onOpenGeoPath = { activeOverlay = ActiveOverlay.GeoPath },
                                    onOpenFeatureStudio = { activeOverlay = ActiveOverlay.FeatureStudio },
                                    onOpenSmartRequest = { activeOverlay = ActiveOverlay.SmartRequest },
                                    onOpenCameraTranslator = { activeOverlay = ActiveOverlay.CameraTranslator },
                                    onOpenDocumentTranslator = { activeOverlay = ActiveOverlay.DocumentTranslator },
                                    onOpenSrsReview = { activeOverlay = ActiveOverlay.SrsReview },
                                    onOpenShadowingStudio = { activeOverlay = ActiveOverlay.ShadowingStudio },
                                    shadowingTrackCount = uiState.shadowingTracks.size,
                                    onLookupWordOffline = viewModel::lookupWordOffline,
                                    onRunFeature = { feat -> activeOverlay = ActiveOverlay.FeatureRunner(feat) },
                                    onSpeak = { text -> viewModel.speak(text) },
                                    onCompleteLesson = viewModel::completeLesson,
                                    onAwardDailyChallengeXp = { xp -> viewModel.awardPracticeXp(xp, 3) },
                                    onLogMistake = viewModel::logMistake,
                                    onSaveStudyNote = viewModel::saveStudyNote,
                                    onOpenFahhemni = { topic, ctx -> viewModel.openFahhemni(topic, ctx) }
                                )

                                AppTab.PRACTICE -> PracticeScreen(
                                    progress = uiState.progress,
                                    settings = settings,
                                    bookmarks = uiState.bookmarks,
                                    soundHaptics = soundHaptics,
                                    onSpeak = { text -> viewModel.speak(text) },
                                    onToggleWordMastered = viewModel::toggleWordMastered,
                                    onCompleteReading = viewModel::completeReading,
                                    onCompleteSpeaking = viewModel::completeSpeaking,
                                    onToggleBookmark = viewModel::toggleBookmark,
                                    onLookupWordOffline = viewModel::lookupWordOffline,
                                    onSelectVoicePersona = { persona ->
                                        viewModel.updateSettings { it.copy(voicePersona = persona, speechSpeed = persona.rate) }
                                    },
                                    onOpenFahhemni = { topic, ctx -> viewModel.openFahhemni(topic, ctx) }
                                )

                                AppTab.AI_STUDIO -> AiStudioScreen(
                                    level = CefrLevel.fromCode(uiState.progress.currentLevel),
                                    settings = settings,
                                    isOnline = uiState.isOnline,
                                    voiceScenario = uiState.voiceScenario,
                                    voiceTurns = uiState.voiceTurns,
                                    voiceLoading = uiState.voiceLoading,
                                    voiceError = uiState.voiceError,
                                    shadowingTarget = uiState.shadowingTargetSentence,
                                    onSelectVoiceScenario = viewModel::selectVoiceScenario,
                                    onSubmitVoiceUtterance = viewModel::submitVoiceUtterance,
                                    onStartShadowing = viewModel::startShadowingRetry,
                                    onCancelShadowing = viewModel::cancelShadowingMode,
                                    roleplayScenario = uiState.roleplayScenario,
                                    roleplayMessages = uiState.roleplayMessages,
                                    roleplayLoading = uiState.roleplayLoading,
                                    roleplayError = uiState.roleplayError,
                                    onSelectRoleplayScenario = viewModel::selectRoleplayScenario,
                                    onSendRoleplayMessage = viewModel::sendRoleplayMessage,
                                    writingLoading = uiState.writingLoading,
                                    writingError = uiState.writingError,
                                    latestWritingEval = uiState.latestWritingEvaluation,
                                    writingHistory = uiState.writingHistory,
                                    onEvaluateWriting = viewModel::evaluateWriting,
                                    onDeleteWriting = viewModel::deleteWritingEntry,
                                    onSpeak = { text -> viewModel.speak(text) },
                                    onOpenFahhemni = { topic, ctx -> viewModel.openFahhemni(topic, ctx) }
                                )

                                AppTab.LIBRARY -> LibraryToolsScreen(
                                    settings = settings,
                                    accentCode = uiState.progress.accent,
                                    bookmarks = uiState.bookmarks,
                                    dictWords = uiState.dictWords,
                                    dictVerbs = uiState.dictVerbs,
                                    dictIdioms = uiState.dictIdioms,
                                    dictHasMoreWords = uiState.dictHasMoreWords,
                                    grammarBook = uiState.grammarBook,
                                    storyBook = uiState.storyBook,
                                    importedBooks = uiState.importedBooks,
                                    bookImportProgress = uiState.bookImportProgress,
                                    syntaxSegments = uiState.syntaxSegments,
                                    syntaxLoading = uiState.syntaxLoading,
                                    youtubePlaylists = uiState.youtubePlaylists,
                                    selectedPlaylistVideos = uiState.selectedPlaylistVideos,
                                    youtubeSyncing = uiState.youtubeSyncing,
                                    youtubeStatusMessage = uiState.youtubeStatusMessage,
                                    soundHaptics = soundHaptics,
                                    roomBooks = uiState.roomBooks,
                                    cloudSyncing = uiState.cloudCurriculumSyncing,
                                    onOpenRoomBook = { book -> activeOverlay = ActiveOverlay.RoomAudiobook(book.id) },
                                    onImportRoomBook = viewModel::importBookIntoRoom,
                                    onDeleteRoomBook = viewModel::deleteRoomBook,
                                    onSyncCloudBooks = viewModel::syncCloudCurriculumAndBooks,
                                    onOpenCameraTranslator = { activeOverlay = ActiveOverlay.CameraTranslator },
                                    onOpenDocumentTranslator = { activeOverlay = ActiveOverlay.DocumentTranslator },
                                    onOpenBook = { target -> activeOverlay = ActiveOverlay.BookReader(target) },
                                    onImportBook = viewModel::importBookAndExtractVocab,
                                    onDeleteImportedBook = viewModel::deleteImportedBook,
                                    onSearchWords = viewModel::searchOfflineWords,
                                    onSearchVerbs = viewModel::searchOfflineVerbs,
                                    onSearchIdioms = viewModel::searchOfflineIdioms,
                                    onToggleBookmark = viewModel::toggleBookmark,
                                    onRemoveBookmark = viewModel::removeBookmark,
                                    onSpeak = { text -> viewModel.speak(text) },
                                    onOpenFahhemni = { topic, ctx -> viewModel.openFahhemni(topic, ctx) },
                                    onAnalyzeSyntax = viewModel::analyzeSentenceSyntax,
                                    onUpdateWordBlitzHighScore = viewModel::updateWordBlitzHighScore,
                                    onAwardLabXp = { xp -> viewModel.awardPracticeXp(xp, 1) },
                                    onLogMistake = viewModel::logMistake,
                                    onAddPlaylist = viewModel::addYouTubePlaylist,
                                    onSelectPlaylist = viewModel::loadPlaylistVideos,
                                    onSyncPlaylist = viewModel::syncYouTubePlaylistNow,
                                    onDeletePlaylist = viewModel::deleteYouTubePlaylist
                                )

                                AppTab.PROFILE -> ProfileScreen(
                                    progress = uiState.progress,
                                    userEmail = "الوضع المحلي · Offline Mode (100%)",
                                    bookmarkCount = uiState.bookmarks.size,
                                    settings = settings,
                                    onOpenSettings = { activeOverlay = ActiveOverlay.Settings },
                                    onOpenFeatureStudio = { activeOverlay = ActiveOverlay.FeatureStudio },
                                    onAwardDrillXp = { xp -> viewModel.awardPracticeXp(xp, 2) },
                                    onSignOut = ::performSignOut
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Global Contextual "💡 فهمني" Smart Helper Sheet
    uiState.fahhemniRequest?.let { req ->
        FahhemniBottomSheet(
            request = req,
            offlineEntry = uiState.fahhemniOfflineEntry,
            aiBreakdown = uiState.fahhemniAiBreakdown,
            aiLoading = uiState.fahhemniLoading,
            aiError = uiState.fahhemniError,
            isOnline = uiState.isOnline,
            settings = settings,
            currentLevel = CefrLevel.fromCode(uiState.progress.currentLevel),
            onRequestAiBreakdown = viewModel::requestFahhemniAiBreakdown,
            onSpeak = { text, acc -> viewModel.speak(text, acc) },
            onSaveToReview = { entry ->
                viewModel.toggleBookmark(entry)
                viewModel.showToast("✅ تم الحفظ للمراجعة")
            },
            onDismiss = viewModel::closeFahhemni
        )
            }
    }
}


@androidx.compose.runtime.Composable
private fun FluentPathRootWrapper(content: @androidx.compose.runtime.Composable () -> Unit) {
    androidx.compose.foundation.layout.Box(modifier = androidx.compose.ui.Modifier.fillMaxSize()) {
        content()
        CreativeHubFloatingLauncher()
    }
}
