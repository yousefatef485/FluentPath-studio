package com.example.workers

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.AiTutorRepository
import com.example.data.AppSettingsStore
import com.example.data.OfflineDictionaryHelper
import com.example.data.YouTubeFeedParser
import com.example.notifications.StudyReminderScheduler
import com.example.util.ExternalLinksHelper
import java.util.concurrent.TimeUnit

private const val WORKER_TAG = "FluentPathWorkers"

class PlaylistSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val db = OfflineDictionaryHelper(applicationContext)
        val settingsStore = AppSettingsStore(applicationContext)
        val aiRepo = AiTutorRepository()

        return try {
            val playlists = db.getYouTubePlaylists().filter { it.autoSyncEnabled }
            if (playlists.isEmpty()) return Result.success()

            var totalNewVideos = 0
            var totalNewWords = 0

            for (pl in playlists) {
                val feedRes = YouTubeFeedParser.fetchPlaylistFeed(pl.playlistId)
                val feed = feedRes.getOrNull() ?: continue
                val existingIds = db.getPlaylistVideos(pl.playlistId)
                    .filter { it.isProcessed }
                    .map { it.videoId }
                    .toSet()

                val isGeo = pl.category.contains("Geo", ignoreCase = true)
                var processedInThisRun = 0
                for (video in feed.videos) {
                    if (video.videoId in existingIds) {
                        db.upsertPlaylistVideo(video)
                        continue
                    }
                    if (processedInThisRun >= 3) {
                        db.upsertPlaylistVideo(video)
                        continue
                    }
                    val captions = YouTubeFeedParser.fetchPublicTimedTextCaptions(video.videoId)
                    val combinedText = buildString {
                        appendLine("Video Title: ${video.title}")
                        if (video.description.isNotBlank()) appendLine("Description: ${video.description}")
                        if (captions.isNotBlank()) appendLine("Captions: $captions")
                    }
                    val aiResult = aiRepo.extractVocabularyFromChunk(
                        sourceTitle = video.title,
                        chunkText = combinedText,
                        preferGeoscience = isGeo
                    ).getOrNull()

                    if (aiResult != null) {
                        val (wAdded, gAdded) = db.insertExtractedVocabulary(
                            items = aiResult.words,
                            sourceTag = "YT:${pl.title.take(24)}"
                        )
                        val addedCount = wAdded + gAdded
                        db.upsertPlaylistVideo(
                            video.copy(
                                summaryAr = aiResult.summaryAr,
                                summaryEn = aiResult.summaryEn,
                                extractedWordsCount = addedCount,
                                isProcessed = true
                            )
                        )
                        totalNewVideos++
                        totalNewWords += addedCount
                        processedInThisRun++
                    } else {
                        db.upsertPlaylistVideo(video)
                    }
                }

                db.upsertYouTubePlaylist(
                    playlistId = pl.playlistId,
                    title = feed.title.ifBlank { pl.title },
                    channelName = feed.channelName.ifBlank { pl.channelName },
                    category = pl.category,
                    autoSyncEnabled = pl.autoSyncEnabled,
                    lastSyncedAt = System.currentTimeMillis(),
                    videoCount = feed.videos.size
                )
            }

            if (totalNewVideos > 0 || totalNewWords > 0) {
                val msg = "تم تحديث قاعدة البيانات: +$totalNewVideos فيديو و +$totalNewWords كلمة جديدة"
                StudyReminderScheduler.showNotification(
                    context = applicationContext,
                    title = "FluentPath · تحديث قوائم يوتيوب",
                    body = msg
                )
                val settings = settingsStore.getSnapshot()
                if (settings.notifyDbUpdates && settings.local_digestBotToken.isNotBlank() && settings.local_digestChatId.isNotBlank()) {
                    ExternalLinksHelper.sendlocal_digestMessage(
                        botToken = settings.local_digestBotToken,
                        chatId = settings.local_digestChatId,
                        messageText = "📚 $msg\n(YouTube Playlists Auto-Sync)"
                    )
                }
            }
            Result.success()
        } catch (e: Exception) {
            Log.w(WORKER_TAG, "PlaylistSyncWorker failed: ${e.message}")
            Result.retry()
        }
    }
}

class StudyReportWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settingsStore = AppSettingsStore(applicationContext)
        val db = OfflineDictionaryHelper(applicationContext)
        val settings = settingsStore.getSnapshot()
        if (!settings.periodicStudyReportEnabled ||
            settings.local_digestBotToken.isBlank() ||
            settings.local_digestChatId.isBlank()
        ) {
            return Result.success()
        }

        val stats = db.getStats()
        val totalSessions = settings.activityHeatmap.values.sum()
        val report = buildString {
            appendLine("📊 FluentPath · تقرير المذاكرة الدوري")
            appendLine("────────────────────")
            appendLine("🔥 إجمالي جلسات النشاط: $totalSessions")
            appendLine("⚡ أعلى نتيجة في تحدي السرعة: ${settings.wordBlitzHighScore}")
            appendLine("📖 القاموس الأوفلاين: ${stats.wordCount} كلمة إنجليزية | ${stats.geoTermCount} مصطلح جيولوجي")
            appendLine("🪨 المعادن والصخور: ${stats.geoMineralCount} معدن | ${stats.geoRockCount} صخر")
            appendLine("📝 ملاحظاتك المحفوظة: ${settings.studyNotes.size}")
            appendLine("✨ واصل رحلتك اليومية نحو الإتقان!")
        }
        ExternalLinksHelper.sendlocal_digestMessage(
            botToken = settings.local_digestBotToken,
            chatId = settings.local_digestChatId,
            messageText = report
        )
        return Result.success()
    }
}

object WorkScheduler {
    private const val PLAYLIST_WORK_NAME = "fluentpath_youtube_playlist_sync"
    private const val STUDY_REPORT_WORK_NAME = "fluentpath_local_digest_study_report"

    fun schedulePlaylistSync(context: Context, wifiOnly: Boolean) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<PlaylistSyncWorker>(12, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            PLAYLIST_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun scheduleStudyReport(context: Context, enabled: Boolean) {
        val wm = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            wm.cancelUniqueWork(STUDY_REPORT_WORK_NAME)
            return
        }
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<StudyReportWorker>(24, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        wm.enqueueUniquePeriodicWork(
            STUDY_REPORT_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    private const val AUTO_EXPANDER_WORK_NAME = "fluentpath_database_auto_expander"

    fun scheduleDatabaseAutoExpander(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<DatabaseAutoExpanderWorker>(24, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            AUTO_EXPANDER_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun triggerDatabaseExpandNow(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val oneTime = androidx.work.OneTimeWorkRequestBuilder<DatabaseAutoExpanderWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueue(oneTime)
    }
}

