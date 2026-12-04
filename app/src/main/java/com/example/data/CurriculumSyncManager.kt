package com.example.data

import android.content.Context
import android.util.Log
import com.example.data.room.CurriculumRoomRepository
import com.example.data.room.GrammarLessonEntity
import com.example.data.room.VocabItemEntity
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray

private const val SYNC_TAG = "CurriculumSyncManager"

data class CloudSyncSummary(
    val vocabSynced: Int = 0,
    val lessonsSynced: Int = 0,
    val booksSynced: Int = 0,
    val errorMessage: String? = null
)

/**
 * Fetches read-only cloud curriculum updates (curriculum_vocab, curriculum_lessons, cloud_books)
 * from the named Firebase Firestore database and caches them into Room for 100% offline study.
 */
class CurriculumSyncManager(
    context: Context,
    private val roomRepo: CurriculumRoomRepository,
    private val db: FirebaseFirestore = UserProgressRepository.createConfiguredFirestore(context)
) {
    suspend fun syncCloudCurriculumAndBooks(): CloudSyncSummary = withContext(Dispatchers.IO) {
        var vocabCount = 0
        var lessonCount = 0
        var bookCount = 0
        try {
            // 1. Sync cloud vocabulary
            val vocabSnap = db.collection("curriculum_vocab").limit(200).get().await()
            val vocabItems = vocabSnap.documents.mapNotNull { doc ->
                val word = doc.getString("word")?.trim().orEmpty()
                if (word.isBlank()) return@mapNotNull null
                VocabItemEntity(
                    id = "cloud_${doc.id}",
                    word = word,
                    phonetic = doc.getString("phonetic").orEmpty(),
                    arabicMeaning = doc.getString("arabicMeaning").orEmpty().ifBlank { "—" },
                    exampleEn = doc.getString("exampleEn").orEmpty(),
                    exampleAr = doc.getString("exampleAr").orEmpty(),
                    level = doc.getString("level").orEmpty().ifBlank { "B1" },
                    domain = doc.getString("domain").orEmpty().ifBlank { "daily_life" },
                    source = "cloud_sync"
                )
            }
            if (vocabItems.isNotEmpty()) {
                roomRepo.upsertCloudVocab(vocabItems)
                vocabCount = vocabItems.size
            }

            // 2. Sync cloud grammar lessons
            val lessonsSnap = db.collection("curriculum_lessons").limit(100).get().await()
            val lessons = lessonsSnap.documents.mapNotNull { doc ->
                val titleEn = doc.getString("titleEn")?.trim().orEmpty()
                if (titleEn.isBlank()) return@mapNotNull null
                GrammarLessonEntity(
                    id = "cloud_${doc.id}",
                    level = doc.getString("level").orEmpty().ifBlank { "B1" },
                    titleEn = titleEn,
                    titleAr = doc.getString("titleAr").orEmpty().ifBlank { titleEn },
                    explanationAr = doc.getString("explanationAr").orEmpty(),
                    examplesJson = doc.getString("examplesJson").orEmpty().ifBlank { "[]" },
                    quizJson = doc.getString("quizJson").orEmpty().ifBlank { "[]" },
                    source = "cloud_sync"
                )
            }
            if (lessons.isNotEmpty()) {
                roomRepo.upsertCloudLessons(lessons)
                lessonCount = lessons.size
            }

            // 3. Sync cloud books
            val booksSnap = db.collection("cloud_books").limit(50).get().await()
            booksSnap.documents.forEach { doc ->
                val title = doc.getString("title")?.trim().orEmpty()
                if (title.isBlank()) return@forEach
                val chaptersJson = doc.getString("chaptersJson").orEmpty()
                val chapters = parseChaptersJson(chaptersJson)
                if (chapters.isNotEmpty()) {
                    roomRepo.saveBookWithChapters(
                        title = title,
                        author = doc.getString("author").orEmpty().ifBlank { "FluentPath Cloud" },
                        category = doc.getString("category").orEmpty().ifBlank { "سحابي · Cloud" },
                        level = doc.getString("level").orEmpty().ifBlank { "B1" },
                        descriptionAr = doc.getString("descriptionAr").orEmpty(),
                        chapters = chapters,
                        source = "cloud",
                        coverEmoji = doc.getString("coverEmoji").orEmpty().ifBlank { "☁️" },
                        customId = "cloud_book_${doc.id}"
                    )
                    bookCount++
                }
            }

            CloudSyncSummary(
                vocabSynced = vocabCount,
                lessonsSynced = lessonCount,
                booksSynced = bookCount
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(SYNC_TAG, "Cloud curriculum sync skipped/failed: ${e.message}")
            CloudSyncSummary(errorMessage = e.localizedMessage)
        }
    }

    private fun parseChaptersJson(raw: String): List<Pair<String, String>> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val t = o.optString("title", "Chapter ${i + 1}")
                val c = o.optString("content")
                if (c.isBlank()) null else (t to c)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
