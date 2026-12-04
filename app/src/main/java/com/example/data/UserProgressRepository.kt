package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val REPO_TAG = "UserProgressRepo"
private const val PREFS_NAME = "fluentpath_local_progress_v1"
private const val KEY_PROGRESS_JSON = "user_progress_json"
private const val KEY_BOOKMARKS_JSON = "bookmarks_json"
private const val KEY_WRITING_JSON = "writing_history_json"
private const val GITHUB_LATEST_RELEASE_URL =
    "https://api.github.com/repos/yousefatef485/FluentPath-studio/releases/latest"

data class AppReleaseInfo(
    val latestVersionCode: Int,
    val latestVersionName: String,
    val releaseNotes: String,
    val downloadUrl: String
)

/**
 * 100% Offline-first local repository persisting user XP, streak, completed lessons,
 * bookmarks, and writing history in local SharedPreferences (JSON-serialized),
 * with reactive StateFlow observers and optional GitHub Releases version checking.
 */
class UserProgressRepository(context: Context) {

    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val _progressFlow = MutableStateFlow(UserProgress())
    private val _bookmarksFlow = MutableStateFlow<List<WordBookmark>>(emptyList())
    private val _writingHistoryFlow = MutableStateFlow<List<WritingEntry>>(emptyList())

    @Volatile
    private var loadedFromDisk = false

    suspend fun loadInitialFromDisk() = withContext(Dispatchers.IO) {
        if (loadedFromDisk) return@withContext
        try {
            val loadedProgress = readProgressFromPrefs()
            val loadedBookmarks = readBookmarksFromPrefs()
            val loadedWritings = readWritingsFromPrefs()
            _progressFlow.value = loadedProgress
            _bookmarksFlow.value = loadedBookmarks
            _writingHistoryFlow.value = loadedWritings
            loadedFromDisk = true
        } catch (e: Exception) {
            Log.w(REPO_TAG, "Failed to load local progress from disk, using defaults: ${e.message}")
            loadedFromDisk = true
        }
    }

    private fun todayDateString(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(Date())
    }

    private fun sanitizeDocumentId(raw: String): String {
        return raw.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9_\\-]"), "_")
            .take(64)
            .ifBlank { "item_${System.currentTimeMillis()}" }
    }

    suspend fun ensureUserProfileExists(displayName: String = "متعلم FluentPath"): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                loadInitialFromDisk()
                val cur = _progressFlow.value
                val safeName = displayName.trim().ifBlank { "متعلم FluentPath" }.take(60)
                if (cur.createdAtMs == 0L || cur.displayName.isBlank()) {
                    val now = System.currentTimeMillis()
                    val updated = cur.copy(
                        id = LOCAL_USER_ID,
                        userId = LOCAL_USER_ID,
                        displayName = if (cur.displayName.isBlank()) safeName else cur.displayName,
                        lastActiveDate = cur.lastActiveDate.ifBlank { todayDateString() },
                        createdAtMs = if (cur.createdAtMs == 0L) now else cur.createdAtMs,
                        updatedAtMs = now
                    )
                    saveProgressLocked(updated)
                }
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(REPO_TAG, "ensureUserProfileExists error: ${e.message}")
                Result.failure(e)
            }
        }

    fun observeUserProgress(@Suppress("UNUSED_PARAMETER") userId: String = LOCAL_USER_ID): Flow<UserProgress> =
        _progressFlow.asStateFlow()

    fun observeBookmarks(@Suppress("UNUSED_PARAMETER") userId: String = LOCAL_USER_ID): Flow<List<WordBookmark>> =
        _bookmarksFlow.asStateFlow()

    fun observeWritingHistory(@Suppress("UNUSED_PARAMETER") userId: String = LOCAL_USER_ID): Flow<List<WritingEntry>> =
        _writingHistoryFlow.asStateFlow()

    suspend fun syncNow(): Result<Long> = withContext(Dispatchers.IO) {
        try {
            loadInitialFromDisk()
            saveProgressLocked(_progressFlow.value.copy(updatedAtMs = System.currentTimeMillis()))
            Result.success(System.currentTimeMillis())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resetProgress(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val now = System.currentTimeMillis()
            val reset = UserProgress(
                id = LOCAL_USER_ID,
                userId = LOCAL_USER_ID,
                displayName = _progressFlow.value.displayName.ifBlank { "متعلم FluentPath" },
                currentLevel = _progressFlow.value.currentLevel.ifBlank { CefrLevel.B1.code },
                accent = _progressFlow.value.accent.ifBlank { SpeechAccent.US.code },
                xp = 0L,
                streakDays = 1L,
                lastActiveDate = todayDateString(),
                completedLessonIds = emptyList(),
                masteredWordIds = emptyList(),
                completedReadingIds = emptyList(),
                completedSpeakingIds = emptyList(),
                createdAtMs = now,
                updatedAtMs = now
            )
            saveProgressLocked(reset)
            saveBookmarksLocked(emptyList())
            saveWritingsLocked(emptyList())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun checkLatestReleaseVersion(currentVersionCode: Int): AppReleaseInfo? =
        withContext(Dispatchers.IO) {
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(GITHUB_LATEST_RELEASE_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "FluentPath-Android")
                }
                if (conn.responseCode !in 200..299) return@withContext null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val tag = json.optString("tag_name", "").trim()
                val versionName = tag.removePrefix("v").removePrefix("V").ifBlank { return@withContext null }
                val numericCode = parseVersionCode(versionName)
                val apkUrl = findApkDownloadUrl(json).ifBlank {
                    json.optString("html_url", "")
                }
                if (numericCode > currentVersionCode) {
                    AppReleaseInfo(
                        latestVersionCode = numericCode,
                        latestVersionName = versionName,
                        releaseNotes = json.optString("body", "").take(400),
                        downloadUrl = apkUrl
                    )
                } else null
            } catch (_: Exception) {
                null
            } finally {
                runCatching { conn?.disconnect() }
            }
        }

    private fun parseVersionCode(versionName: String): Int {
        val parts = versionName.split(".").mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        return when (parts.size) {
            0 -> 0
            1 -> parts[0]
            2 -> parts[0] * 100 + parts[1]
            else -> parts[0] * 10000 + parts[1] * 100 + parts[2]
        }
    }

    private fun findApkDownloadUrl(releaseJson: JSONObject): String {
        val assets = releaseJson.optJSONArray("assets") ?: return ""
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name", "")
            val url = asset.optString("browser_download_url", "")
            if (name.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
                return url
            }
        }
        return ""
    }

    suspend fun updateLevel(level: CefrLevel): Result<Unit> = withContext(Dispatchers.IO) {
        updateProgress { it.copy(currentLevel = level.code) }
    }

    suspend fun updateAccent(accent: SpeechAccent): Result<Unit> = withContext(Dispatchers.IO) {
        updateProgress { it.copy(accent = accent.code) }
    }

    suspend fun markLessonCompleted(
        current: UserProgress,
        lessonId: String,
        xpBonus: Long = 30L
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val alreadyDone = current.completedLessonIds.contains(lessonId)
        val updatedLessons = if (alreadyDone) current.completedLessonIds else (current.completedLessonIds + lessonId).take(200)
        val earnedXp = if (alreadyDone) 5L else xpBonus
        updateActivityProgress(current, earnedXp) { it.copy(completedLessonIds = updatedLessons) }
    }

    suspend fun toggleWordMastered(current: UserProgress, wordId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val exists = current.masteredWordIds.contains(wordId)
            val updated = if (exists) {
                current.masteredWordIds.filterNot { it == wordId }
            } else {
                (current.masteredWordIds + wordId).take(1000)
            }
            updateActivityProgress(current, if (exists) 0L else 15L) { it.copy(masteredWordIds = updated) }
        }

    suspend fun markReadingCompleted(current: UserProgress, readingId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val alreadyDone = current.completedReadingIds.contains(readingId)
            val updated = if (alreadyDone) current.completedReadingIds else (current.completedReadingIds + readingId).take(200)
            updateActivityProgress(current, if (alreadyDone) 5L else 25L) { it.copy(completedReadingIds = updated) }
        }

    suspend fun markSpeakingCompleted(current: UserProgress, speakingId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val alreadyDone = current.completedSpeakingIds.contains(speakingId)
            val updated = if (alreadyDone) current.completedSpeakingIds else (current.completedSpeakingIds + speakingId).take(200)
            updateActivityProgress(current, if (alreadyDone) 5L else 25L) { it.copy(completedSpeakingIds = updated) }
        }

    suspend fun awardPracticeXp(current: UserProgress, xpDelta: Long): Result<Unit> =
        withContext(Dispatchers.IO) {
            updateActivityProgress(current, xpDelta) { it }
        }

    private fun updateActivityProgress(
        current: UserProgress,
        xpDelta: Long,
        transform: (UserProgress) -> UserProgress
    ): Result<Unit> {
        val today = todayDateString()
        val nextStreak = when {
            current.lastActiveDate == today -> current.streakDays.coerceAtLeast(1L)
            current.lastActiveDate.isBlank() -> 1L
            else -> (current.streakDays + 1L).coerceAtMost(10000L)
        }
        val nextXp = (current.xp + xpDelta).coerceIn(0L, 1_000_000L)
        return updateProgress { base ->
            transform(
                base.copy(
                    xp = nextXp,
                    streakDays = nextStreak,
                    lastActiveDate = today
                )
            )
        }
    }

    private fun updateProgress(transform: (UserProgress) -> UserProgress): Result<Unit> {
        return try {
            val next = transform(_progressFlow.value).copy(updatedAtMs = System.currentTimeMillis())
            saveProgressLocked(next)
            Result.success(Unit)
        } catch (e: Exception) {
            Log.w(REPO_TAG, "updateProgress failed: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun saveBookmark(entry: DictionaryEntry): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            loadInitialFromDisk()
            val docId = "word_${sanitizeDocumentId(entry.word)}"
            val now = System.currentTimeMillis()
            val item = WordBookmark(
                id = docId,
                word = entry.word.trim().take(80).ifBlank { "Word" },
                phonetic = entry.phonetic.trim().take(80),
                arabicMeaning = entry.arabicMeaning.trim().take(200).ifBlank { "—" },
                example = entry.example.trim().take(300),
                category = entry.category.trim().take(60).ifBlank { "Vocabulary" },
                createdAtMs = now,
                updatedAtMs = now
            )
            val updated = (listOf(item) + _bookmarksFlow.value.filterNot { it.id == docId || it.word.equals(item.word, true) })
                .take(1000)
            saveBookmarksLocked(updated)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeBookmark(bookmarkId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            loadInitialFromDisk()
            val updated = _bookmarksFlow.value.filterNot { it.id == bookmarkId }
            saveBookmarksLocked(updated)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveWritingEntry(
        level: CefrLevel,
        originalText: String,
        evaluation: WritingEvaluation
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            loadInitialFromDisk()
            val now = System.currentTimeMillis()
            val item = WritingEntry(
                id = "writing_${UUID.randomUUID().toString().take(8)}",
                level = level.code,
                originalText = originalText.trim().take(3000).ifBlank { "." },
                correctedText = evaluation.correctedText.trim().take(4000).ifBlank { originalText.trim().take(3000) },
                feedbackArabic = evaluation.feedbackArabic.trim().take(2000).ifBlank { "أحسنت!" },
                score = evaluation.score.coerceIn(0, 100).toLong(),
                createdAtMs = now,
                updatedAtMs = now
            )
            val updated = (listOf(item) + _writingHistoryFlow.value).take(200)
            saveWritingsLocked(updated)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteWritingEntry(entryId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            loadInitialFromDisk()
            val updated = _writingHistoryFlow.value.filterNot { it.id == entryId }
            saveWritingsLocked(updated)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @Synchronized
    private fun saveProgressLocked(progress: UserProgress) {
        _progressFlow.value = progress
        val obj = JSONObject().apply {
            put("id", progress.id)
            put("userId", progress.userId)
            put("displayName", progress.displayName)
            put("currentLevel", progress.currentLevel)
            put("accent", progress.accent)
            put("xp", progress.xp)
            put("streakDays", progress.streakDays)
            put("lastActiveDate", progress.lastActiveDate)
            put("completedLessonIds", JSONArray(progress.completedLessonIds))
            put("masteredWordIds", JSONArray(progress.masteredWordIds))
            put("completedReadingIds", JSONArray(progress.completedReadingIds))
            put("completedSpeakingIds", JSONArray(progress.completedSpeakingIds))
            put("createdAtMs", progress.createdAtMs)
            put("updatedAtMs", progress.updatedAtMs)
        }
        prefs.edit().putString(KEY_PROGRESS_JSON, obj.toString()).apply()
    }

    private fun readProgressFromPrefs(): UserProgress {
        val raw = prefs.getString(KEY_PROGRESS_JSON, null) ?: return UserProgress(
            lastActiveDate = todayDateString(),
            createdAtMs = System.currentTimeMillis(),
            updatedAtMs = System.currentTimeMillis()
        )
        val obj = JSONObject(raw)
        fun readList(key: String): List<String> {
            val arr = obj.optJSONArray(key) ?: return emptyList()
            return (0 until arr.length()).mapNotNull { i -> arr.optString(i).takeIf { it.isNotBlank() } }
        }
        return UserProgress(
            id = obj.optString("id", LOCAL_USER_ID),
            userId = obj.optString("userId", LOCAL_USER_ID),
            displayName = obj.optString("displayName", "متعلم FluentPath").ifBlank { "متعلم FluentPath" },
            currentLevel = obj.optString("currentLevel", CefrLevel.B1.code),
            accent = obj.optString("accent", SpeechAccent.US.code),
            xp = obj.optLong("xp", 0L),
            streakDays = obj.optLong("streakDays", 1L).coerceAtLeast(1L),
            lastActiveDate = obj.optString("lastActiveDate", todayDateString()),
            completedLessonIds = readList("completedLessonIds"),
            masteredWordIds = readList("masteredWordIds"),
            completedReadingIds = readList("completedReadingIds"),
            completedSpeakingIds = readList("completedSpeakingIds"),
            createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
            updatedAtMs = obj.optLong("updatedAtMs", System.currentTimeMillis())
        )
    }

    @Synchronized
    private fun saveBookmarksLocked(list: List<WordBookmark>) {
        _bookmarksFlow.value = list
        val arr = JSONArray()
        list.forEach { b ->
            arr.put(JSONObject().apply {
                put("id", b.id)
                put("word", b.word)
                put("phonetic", b.phonetic)
                put("arabicMeaning", b.arabicMeaning)
                put("example", b.example)
                put("category", b.category)
                put("createdAtMs", b.createdAtMs)
                put("updatedAtMs", b.updatedAtMs)
            })
        }
        prefs.edit().putString(KEY_BOOKMARKS_JSON, arr.toString()).apply()
    }

    private fun readBookmarksFromPrefs(): List<WordBookmark> {
        val raw = prefs.getString(KEY_BOOKMARKS_JSON, null) ?: return emptyList()
        val arr = JSONArray(raw)
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            WordBookmark(
                id = o.optString("id"),
                word = o.optString("word"),
                phonetic = o.optString("phonetic"),
                arabicMeaning = o.optString("arabicMeaning"),
                example = o.optString("example"),
                category = o.optString("category"),
                createdAtMs = o.optLong("createdAtMs", 0L),
                updatedAtMs = o.optLong("updatedAtMs", 0L)
            )
        }.sortedByDescending { it.createdAtMs }
    }

    @Synchronized
    private fun saveWritingsLocked(list: List<WritingEntry>) {
        _writingHistoryFlow.value = list
        val arr = JSONArray()
        list.forEach { w ->
            arr.put(JSONObject().apply {
                put("id", w.id)
                put("level", w.level)
                put("originalText", w.originalText)
                put("correctedText", w.correctedText)
                put("feedbackArabic", w.feedbackArabic)
                put("score", w.score)
                put("createdAtMs", w.createdAtMs)
                put("updatedAtMs", w.updatedAtMs)
            })
        }
        prefs.edit().putString(KEY_WRITING_JSON, arr.toString()).apply()
    }

    private fun readWritingsFromPrefs(): List<WritingEntry> {
        val raw = prefs.getString(KEY_WRITING_JSON, null) ?: return emptyList()
        val arr = JSONArray(raw)
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            WritingEntry(
                id = o.optString("id"),
                level = o.optString("level", "B1"),
                originalText = o.optString("originalText"),
                correctedText = o.optString("correctedText"),
                feedbackArabic = o.optString("feedbackArabic"),
                score = o.optLong("score", 0L),
                createdAtMs = o.optLong("createdAtMs", 0L),
                updatedAtMs = o.optLong("updatedAtMs", 0L)
            )
        }.sortedByDescending { it.createdAtMs }
    }

    companion object {
        const val LOCAL_USER_ID = "local_user"
    }
}
