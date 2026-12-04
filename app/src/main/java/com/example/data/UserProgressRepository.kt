package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppReleaseInfo(
    val latestVersionCode: Int,
    val latestVersionName: String,
    val releaseNotes: String,
    val downloadUrl: String
)

class UserProgressRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        createConfiguredFirestore(context)
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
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

    suspend fun ensureUserProfileExists(displayName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val docPath = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "Learner" }.take(60)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "currentLevel" to CefrLevel.B1.code,
                    "accent" to SpeechAccent.US.code,
                    "xp" to 0L,
                    "streakDays" to 1L,
                    "lastActiveDate" to todayDateString(),
                    "completedLessonIds" to emptyList<String>(),
                    "masteredWordIds" to emptyList<String>(),
                    "completedReadingIds" to emptyList<String>(),
                    "completedSpeakingIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeUserProgress(userId: String): Flow<UserProgress> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: UserProgress(
                        id = uid,
                        userId = uid,
                        displayName = auth.currentUser?.displayName ?: "Learner"
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeBookmarks(userId: String): Flow<List<WordBookmark>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/bookmarks"
        emitAll(
            db.collection("users").document(uid).collection("bookmarks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WordBookmark::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeWritingHistory(userId: String): Flow<List<WritingEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/writing_history"
        emitAll(
            db.collection("users").document(uid).collection("writing_history")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WritingEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun syncNow(): Result<Long> {
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).get(Source.SERVER).await()
            Result.success(System.currentTimeMillis())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resetProgress(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            val resetFields = mapOf(
                "xp" to 0L,
                "streakDays" to 1L,
                "lastActiveDate" to todayDateString(),
                "completedLessonIds" to emptyList<String>(),
                "masteredWordIds" to emptyList<String>(),
                "completedReadingIds" to emptyList<String>(),
                "completedSpeakingIds" to emptyList<String>(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userRef.update(resetFields).await()

            val bookmarks = userRef.collection("bookmarks").get().await()
            val writings = userRef.collection("writing_history").get().await()
            val batch = db.batch()
            bookmarks.documents.forEach { batch.delete(it.reference) }
            writings.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun checkLatestReleaseVersion(currentVersionCode: Int): AppReleaseInfo? {
        return try {
            val primarySnap = runCatching {
                db.collection("app_config").document("latest_release").get().await()
            }.getOrNull()
            val snap = if (primarySnap != null && primarySnap.exists()) {
                primarySnap
            } else {
                db.collection("app_meta").document("latest_release").get().await()
            }
            if (!snap.exists()) return null
            val latestCode = snap.getLong("versionCode")?.toInt() ?: return null
            if (latestCode > currentVersionCode) {
                AppReleaseInfo(
                    latestVersionCode = latestCode,
                    latestVersionName = snap.getString("versionName").orEmpty().ifBlank { "1.0.$latestCode" },
                    releaseNotes = snap.getString("releaseNotes").orEmpty(),
                    downloadUrl = snap.getString("downloadUrl").orEmpty()
                )
            } else null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun updateLevel(level: CefrLevel): Result<Unit> = updateUserFields(
        mapOf("currentLevel" to level.code, "updatedAt" to FieldValue.serverTimestamp())
    )

    suspend fun updateAccent(accent: SpeechAccent): Result<Unit> = updateUserFields(
        mapOf("accent" to accent.code, "updatedAt" to FieldValue.serverTimestamp())
    )

    suspend fun markLessonCompleted(current: UserProgress, lessonId: String, xpBonus: Long = 30L): Result<Unit> {
        val alreadyDone = current.completedLessonIds.contains(lessonId)
        val updatedLessons = if (alreadyDone) current.completedLessonIds else (current.completedLessonIds + lessonId).take(100)
        val earnedXp = if (alreadyDone) 5L else xpBonus
        return updateActivityProgress(
            current = current,
            xpDelta = earnedXp,
            extraFields = mapOf("completedLessonIds" to updatedLessons)
        )
    }

    suspend fun toggleWordMastered(current: UserProgress, wordId: String): Result<Unit> {
        val exists = current.masteredWordIds.contains(wordId)
        val updated = if (exists) {
            current.masteredWordIds.filterNot { it == wordId }
        } else {
            (current.masteredWordIds + wordId).take(500)
        }
        return updateActivityProgress(
            current = current,
            xpDelta = if (exists) 0L else 15L,
            extraFields = mapOf("masteredWordIds" to updated)
        )
    }

    suspend fun markReadingCompleted(current: UserProgress, readingId: String): Result<Unit> {
        val alreadyDone = current.completedReadingIds.contains(readingId)
        val updated = if (alreadyDone) current.completedReadingIds else (current.completedReadingIds + readingId).take(100)
        return updateActivityProgress(
            current = current,
            xpDelta = if (alreadyDone) 5L else 25L,
            extraFields = mapOf("completedReadingIds" to updated)
        )
    }

    suspend fun markSpeakingCompleted(current: UserProgress, speakingId: String): Result<Unit> {
        val alreadyDone = current.completedSpeakingIds.contains(speakingId)
        val updated = if (alreadyDone) current.completedSpeakingIds else (current.completedSpeakingIds + speakingId).take(100)
        return updateActivityProgress(
            current = current,
            xpDelta = if (alreadyDone) 5L else 25L,
            extraFields = mapOf("completedSpeakingIds" to updated)
        )
    }

    suspend fun awardPracticeXp(current: UserProgress, xpDelta: Long): Result<Unit> {
        return updateActivityProgress(current = current, xpDelta = xpDelta, extraFields = emptyMap())
    }

    private suspend fun updateActivityProgress(
        current: UserProgress,
        xpDelta: Long,
        extraFields: Map<String, Any>
    ): Result<Unit> {
        val today = todayDateString()
        val nextStreak = when {
            current.lastActiveDate == today -> current.streakDays.coerceAtLeast(1L)
            current.lastActiveDate.isBlank() -> 1L
            else -> (current.streakDays + 1L).coerceAtMost(10000L)
        }
        val nextXp = (current.xp + xpDelta).coerceIn(0L, 1_000_000L)
        val fields = buildMap<String, Any> {
            put("xp", nextXp)
            put("streakDays", nextStreak)
            put("lastActiveDate", today)
            put("updatedAt", FieldValue.serverTimestamp())
            putAll(extraFields)
        }
        return updateUserFields(fields)
    }

    private suspend fun updateUserFields(fields: Map<String, Any>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                ensureUserProfileExists(auth.currentUser?.displayName ?: "Learner").getOrThrow()
            }
            docRef.update(fields).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveBookmark(entry: DictionaryEntry): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/bookmarks"
        return try {
            val uid = requireUserId()
            val docId = "word_${sanitizeDocumentId(entry.word)}"
            val docRef = db.collection("users").document(uid)
                .collection("bookmarks").document(docId)
            docPath = docRef.path
            val payload = mapOf(
                "word" to entry.word.trim().take(80).ifBlank { "Word" },
                "phonetic" to entry.phonetic.trim().take(80),
                "arabicMeaning" to entry.arabicMeaning.trim().take(200).ifBlank { "—" },
                "example" to entry.example.trim().take(300),
                "category" to entry.category.trim().take(60).ifBlank { "Vocabulary" },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeBookmark(bookmarkId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/bookmarks/$bookmarkId"
        return try {
            val uid = requireUserId()
            require(bookmarkId.isNotBlank()) { "Bookmark ID must not be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("bookmarks").document(bookmarkId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveWritingEntry(
        level: CefrLevel,
        originalText: String,
        evaluation: WritingEvaluation
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/writing_history"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("writing_history").document()
            docPath = docRef.path
            val payload = mapOf(
                "level" to level.code,
                "originalText" to originalText.trim().take(3000).ifBlank { "." },
                "correctedText" to evaluation.correctedText.trim().take(4000).ifBlank { originalText.trim().take(3000) },
                "feedbackArabic" to evaluation.feedbackArabic.trim().take(2000).ifBlank { "أحسنت!" },
                "score" to evaluation.score.coerceIn(0, 100).toLong(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteWritingEntry(entryId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/writing_history/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank()) { "Entry ID must not be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("writing_history").document(entryId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        fun createConfiguredFirestore(context: Context): FirebaseFirestore {
            val dbId = context.applicationContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            try {
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(
                        PersistentCacheSettings.newBuilder()
                            .setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                            .build()
                    )
                    .build()
                db.firestoreSettings = settings
            } catch (e: IllegalStateException) {
                Log.d("UserProgressRepo", "Firestore persistence already configured.")
            }
            return db
        }
    }
}
