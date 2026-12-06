package com.example.data.room

import android.content.Context
import android.util.Log
import com.example.data.BilingualExample
import com.example.data.CefrLevel
import com.example.data.LessonItem
import com.example.data.QuizQuestion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

private const val ROOM_REPO_TAG = "CurriculumRoomRepo"

class CurriculumRoomRepository(
    private val context: Context,
    private val dao: CurriculumDao = FluentPathRoomDatabase.getInstance(context).curriculumDao()
) {
    val vocabFlow: Flow<List<VocabItemEntity>> = dao.observeAllVocab()
    val grammarLessonsFlow: Flow<List<GrammarLessonEntity>> = dao.observeAllGrammarLessons()
    val roleplayScenariosFlow: Flow<List<RoleplayScenarioEntity>> = dao.observeAllRoleplayScenarios()
    val expressionsFlow: Flow<List<ExpressionEntity>> = dao.observeAllExpressions()
    val srsCardsFlow: Flow<List<SrsCardEntity>> = dao.observeAllSrsCards()
    val booksFlow: Flow<List<BookEntity>> = dao.observeAllBooks()
    val savedAiCreationsFlow: Flow<List<SavedAiCreationEntity>> = dao.observeSavedAiCreations()
    val geoExpandedItemsFlow: Flow<List<GeoExpandedItemEntity>> = dao.observeAllGeoExpandedItems()

    fun observeDueSrsCards(): Flow<List<SrsCardEntity>> =
        dao.observeDueSrsCards(System.currentTimeMillis())

    fun observeBookChapters(bookId: String): Flow<List<BookChapterEntity>> =
        dao.observeChaptersForBook(bookId)

    suspend fun getBookChapters(bookId: String): List<BookChapterEntity> =
        withContext(Dispatchers.IO) { dao.getChaptersForBook(bookId) }

    suspend fun getBookById(bookId: String): BookEntity? =
        withContext(Dispatchers.IO) { dao.getBookById(bookId) }

    /**
     * Auto-imports all bundled JSON curriculum & audiobook assets into Room once.
     * Uses INSERT OR IGNORE so user progress, SRS intervals, and cloud-synced items are preserved.
     */
    suspend fun ensureBundledAssetsImported() = withContext(Dispatchers.IO) {
        try {
            importBundledVocabulary()
            importBundledGrammarLessons()
            importBundledRoleplayScenarios()
            importBundledExpressions()
            importBundledBooks()
        } catch (e: Exception) {
            Log.e(ROOM_REPO_TAG, "Failed seeding bundled Room assets", e)
        }
    }

    private suspend fun importBundledVocabulary() {
        val raw = readAssetText("curriculum/vocabulary.json") ?: return
        val arr = JSONArray(raw)
        val vocabList = mutableListOf<VocabItemEntity>()
        val srsList = mutableListOf<SrsCardEntity>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val id = obj.optString("id", "cv_$i")
            val word = obj.optString("word")
            val phonetic = obj.optString("phonetic")
            val arabic = obj.optString("arabicMeaning")
            val exEn = obj.optString("exampleEn")
            val exAr = obj.optString("exampleAr")
            val level = obj.optString("level", "B1")
            val domain = obj.optString("domain", "daily_life")
            if (word.isNotBlank()) {
                vocabList.add(
                    VocabItemEntity(
                        id = id,
                        word = word,
                        phonetic = phonetic,
                        arabicMeaning = arabic,
                        exampleEn = exEn,
                        exampleAr = exAr,
                        level = level,
                        domain = domain,
                        source = "bundled"
                    )
                )
                srsList.add(
                    SrsCardEntity(
                        wordId = id,
                        word = word,
                        phonetic = phonetic,
                        arabicMeaning = arabic,
                        exampleEn = exEn,
                        level = level,
                        domain = domain,
                        nextReviewAtMs = 0L
                    )
                )
            }
        }
        dao.insertVocabIgnore(vocabList)
        dao.insertSrsCardsIgnore(srsList)
    }

    private suspend fun importBundledGrammarLessons() {
        val raw = readAssetText("curriculum/grammar_lessons.json") ?: return
        val arr = JSONArray(raw)
        val lessons = mutableListOf<GrammarLessonEntity>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            lessons.add(
                GrammarLessonEntity(
                    id = obj.optString("id", "gr_$i"),
                    level = obj.optString("level", "B1"),
                    titleEn = obj.optString("titleEn"),
                    titleAr = obj.optString("titleAr"),
                    explanationAr = obj.optString("explanationAr"),
                    examplesJson = obj.optJSONArray("examples")?.toString() ?: "[]",
                    quizJson = obj.optJSONArray("quiz")?.toString() ?: "[]",
                    source = "bundled"
                )
            )
        }
        dao.insertLessonsIgnore(lessons)
    }

    private suspend fun importBundledRoleplayScenarios() {
        val raw = readAssetText("curriculum/roleplay_scenarios.json") ?: return
        val arr = JSONArray(raw)
        val list = mutableListOf<RoleplayScenarioEntity>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            list.add(
                RoleplayScenarioEntity(
                    id = obj.optString("id", "rp_$i"),
                    titleEn = obj.optString("titleEn"),
                    titleAr = obj.optString("titleAr"),
                    category = obj.optString("category", "Daily Life"),
                    level = obj.optString("level", "B1"),
                    systemPromptHint = obj.optString("systemPromptHint"),
                    starterMessageEn = obj.optString("starterMessageEn")
                )
            )
        }
        dao.insertRoleplayScenariosIgnore(list)
    }

    private suspend fun importBundledExpressions() {
        val raw = readAssetText("curriculum/idioms_expressions.json") ?: return
        val arr = JSONArray(raw)
        val list = mutableListOf<ExpressionEntity>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            list.add(
                ExpressionEntity(
                    id = obj.optString("id", "ex_$i"),
                    expression = obj.optString("expression"),
                    arabicMeaning = obj.optString("arabicMeaning"),
                    exampleEn = obj.optString("exampleEn"),
                    level = obj.optString("level", "B1"),
                    category = obj.optString("category", "Daily")
                )
            )
        }
        dao.insertExpressionsIgnore(list)
    }

    private suspend fun importBundledBooks() {
        val raw = readAssetText("books/bundled_books.json") ?: return
        val arr = JSONArray(raw)
        val books = mutableListOf<BookEntity>()
        val chapters = mutableListOf<BookChapterEntity>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val bookId = obj.optString("id", "book_$i")
            val chArr = obj.optJSONArray("chapters") ?: JSONArray()
            books.add(
                BookEntity(
                    id = bookId,
                    title = obj.optString("title"),
                    author = obj.optString("author", "FluentPath · 🗄️ 9M"),
                    category = obj.optString("category", "General"),
                    level = obj.optString("level", "B1"),
                    coverEmoji = obj.optString("coverEmoji", "📘"),
                    coverColorHex = obj.optString("coverColorHex", "#0284C7"),
                    descriptionAr = obj.optString("descriptionAr"),
                    source = "bundled",
                    totalChapters = chArr.length().coerceAtLeast(1)
                )
            )
            for (c in 0 until chArr.length()) {
                val chObj = chArr.getJSONObject(c)
                chapters.add(
                    BookChapterEntity(
                        id = "${bookId}_ch_$c",
                        bookId = bookId,
                        chapterIndex = c,
                        title = chObj.optString("title", "Chapter ${c + 1}"),
                        contentText = chObj.optString("content")
                    )
                )
            }
        }
        dao.insertBooksIgnore(books)
        dao.insertChaptersIgnore(chapters)
    }

    /**
     * SM-2 Spaced Repetition rating update:
     * quality: 1 = Again (Hard/Forgotten), 3 = Hard, 4 = Good, 5 = Easy
     */
    suspend fun recordSrsReview(wordId: String, quality: Int) = withContext(Dispatchers.IO) {
        val current = dao.getSrsCardById(wordId) ?: return@withContext
        val now = System.currentTimeMillis()
        val q = quality.coerceIn(1, 5)
        var ef = current.easeFactor
        var reps = current.repetitions
        var interval = current.intervalDays
        var lapses = current.lapses
        var isHard = current.isHard

        if (q < 3) {
            reps = 0
            interval = 1
            lapses += 1
            isHard = true
        } else {
            reps += 1
            interval = when (reps) {
                1 -> 1
                2 -> 3
                else -> (interval.coerceAtLeast(1) * ef).roundToInt().coerceAtMost(180)
            }
            if (q == 3) {
                isHard = true
                interval = (interval * 0.7f).roundToInt().coerceAtLeast(1)
            } else if (q >= 4) {
                isHard = false
            }
        }

        ef = (ef + (0.1f - (5 - q) * (0.08f + (5 - q) * 0.02f))).coerceIn(1.3f, 2.8f)
        val nextReviewAt = if (q < 3) {
            now + 10L * 60L * 1000L // Retry in 10 minutes
        } else {
            now + interval.toLong() * 24L * 60L * 60L * 1000L
        }

        dao.upsertSrsCard(
            current.copy(
                easeFactor = ef,
                intervalDays = interval,
                repetitions = reps,
                lapses = lapses,
                nextReviewAtMs = nextReviewAt,
                lastReviewedAtMs = now,
                isHard = isHard
            )
        )
    }

    suspend fun addWordToSrs(
        word: String,
        arabicMeaning: String,
        phonetic: String = "",
        exampleEn: String = "",
        level: String = "B1",
        domain: String = "custom",
        markAsHard: Boolean = false
    ) = withContext(Dispatchers.IO) {
        val clean = word.trim()
        if (clean.isBlank()) return@withContext
        val id = "srs_${clean.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_")}"
        val existing = dao.getSrsCardById(id)
        if (existing != null) {
            dao.upsertSrsCard(
                existing.copy(
                    arabicMeaning = arabicMeaning.ifBlank { existing.arabicMeaning },
                    isHard = existing.isHard || markAsHard,
                    lapses = if (markAsHard) existing.lapses + 1 else existing.lapses,
                    nextReviewAtMs = if (markAsHard) 0L else existing.nextReviewAtMs
                )
            )
        } else {
            dao.upsertSrsCard(
                SrsCardEntity(
                    wordId = id,
                    word = clean,
                    phonetic = phonetic,
                    arabicMeaning = arabicMeaning.ifBlank { "كلمة محفوظة للمراجعة" },
                    exampleEn = exampleEn,
                    level = level,
                    domain = domain,
                    lapses = if (markAsHard) 1 else 0,
                    isHard = markAsHard,
                    nextReviewAtMs = 0L
                )
            )
        }
    }

    suspend fun getHardWordsForMicroLesson(limit: Int = 6): List<SrsCardEntity> =
        withContext(Dispatchers.IO) { dao.getHardWords(limit) }

    suspend fun upsertCloudVocab(items: List<VocabItemEntity>) = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext
        dao.upsertVocab(items)
        val srs = items.map {
            SrsCardEntity(
                wordId = it.id,
                word = it.word,
                phonetic = it.phonetic,
                arabicMeaning = it.arabicMeaning,
                exampleEn = it.exampleEn,
                level = it.level,
                domain = it.domain,
                nextReviewAtMs = 0L
            )
        }
        dao.insertSrsCardsIgnore(srs)
    }

    suspend fun upsertCloudLessons(lessons: List<GrammarLessonEntity>) = withContext(Dispatchers.IO) {
        if (lessons.isNotEmpty()) dao.upsertLessons(lessons)
    }

    suspend fun saveBookWithChapters(
        title: String,
        author: String,
        category: String,
        level: String,
        descriptionAr: String,
        chapters: List<Pair<String, String>>,
        source: String = "imported",
        coverEmoji: String = "📖",
        customId: String? = null
    ): BookEntity = withContext(Dispatchers.IO) {
        val safeChapters = chapters.ifEmpty { listOf("Chapter 1" to "No readable content found.") }
        val bookId = customId ?: "book_${UUID.randomUUID().toString().take(8)}"
        val book = BookEntity(
            id = bookId,
            title = title.trim().ifBlank { "Untitled Book" },
            author = author.trim().ifBlank { "Imported Library" },
            category = category.ifBlank { "مكتبتي · Imported" },
            level = level.ifBlank { "B1" },
            coverEmoji = coverEmoji,
            descriptionAr = descriptionAr,
            source = source,
            totalChapters = safeChapters.size,
            createdAtMs = System.currentTimeMillis()
        )
        val chapterEntities = safeChapters.mapIndexed { index, (chTitle, body) ->
            BookChapterEntity(
                id = "${bookId}_ch_$index",
                bookId = bookId,
                chapterIndex = index,
                title = chTitle.ifBlank { "Chapter ${index + 1}" },
                contentText = body
            )
        }
        dao.upsertBook(book)
        dao.deleteChaptersForBook(bookId)
        dao.upsertChapters(chapterEntities)
        book
    }

    suspend fun updateBookReadingProgress(bookId: String, chapterIndex: Int, sentenceIndex: Int) =
        withContext(Dispatchers.IO) {
            dao.updateBookReadingProgress(bookId, chapterIndex, sentenceIndex)
        }

    suspend fun cacheChapterSummary(chapterId: String, summaryAr: String) =
        withContext(Dispatchers.IO) {
            dao.updateChapterSummary(chapterId, summaryAr)
        }

    suspend fun deleteBook(bookId: String) = withContext(Dispatchers.IO) {
        dao.deleteChaptersForBook(bookId)
        dao.deleteBook(bookId)
    }

    suspend fun upsertCustomRoleplayScenario(scenario: RoleplayScenarioEntity) =
        withContext(Dispatchers.IO) {
            dao.upsertRoleplayScenario(scenario)
        }

    suspend fun saveAiCreation(entity: SavedAiCreationEntity) = withContext(Dispatchers.IO) {
        dao.upsertSavedAiCreation(entity)
    }

    suspend fun updateAiCreationProgress(id: String, progressJson: String) = withContext(Dispatchers.IO) {
        dao.updateSavedAiCreationProgress(id, progressJson)
    }

    suspend fun deleteAiCreation(id: String) = withContext(Dispatchers.IO) {
        dao.deleteSavedAiCreation(id)
    }

    suspend fun upsertGeoExpandedItems(items: List<GeoExpandedItemEntity>) = withContext(Dispatchers.IO) {
        if (items.isNotEmpty()) dao.upsertGeoExpandedItems(items)
    }

    suspend fun getGeoExpandedItemsOnce(): List<GeoExpandedItemEntity> = withContext(Dispatchers.IO) {
        dao.getAllGeoExpandedItemsOnce()
    }

    suspend fun exportRoomVaultJson(): JSONObject = withContext(Dispatchers.IO) {
        val root = JSONObject()
        val vocabArr = JSONArray()
        dao.getAllVocabOnce().filter { it.source != "bundled" }.forEach { v ->
            vocabArr.put(
                JSONObject().apply {
                    put("id", v.id); put("word", v.word); put("phonetic", v.phonetic)
                    put("arabicMeaning", v.arabicMeaning); put("exampleEn", v.exampleEn)
                    put("exampleAr", v.exampleAr); put("level", v.level); put("domain", v.domain)
                    put("source", v.source); put("createdAtMs", v.createdAtMs)
                }
            )
        }
        val srsArr = JSONArray()
        dao.getAllSrsCardsOnce().filter { it.lastReviewedAtMs > 0L || it.domain == "custom" || it.domain == "audiobook" || it.domain == "camera_ar" || it.domain == "smart_studio" }.forEach { s ->
            srsArr.put(
                JSONObject().apply {
                    put("wordId", s.wordId); put("word", s.word); put("phonetic", s.phonetic)
                    put("arabicMeaning", s.arabicMeaning); put("exampleEn", s.exampleEn)
                    put("level", s.level); put("domain", s.domain); put("easeFactor", s.easeFactor.toDouble())
                    put("intervalDays", s.intervalDays); put("repetitions", s.repetitions)
                    put("lapses", s.lapses); put("nextReviewAtMs", s.nextReviewAtMs)
                    put("lastReviewedAtMs", s.lastReviewedAtMs); put("isHard", s.isHard)
                }
            )
        }
        val booksArr = JSONArray()
        val nonBundledBookIds = mutableSetOf<String>()
        dao.getAllBooksOnce().forEach { b ->
            if (b.source != "bundled" || b.currentChapterIndex > 0 || b.currentSentenceIndex > 0) {
                nonBundledBookIds.add(b.id)
                booksArr.put(
                    JSONObject().apply {
                        put("id", b.id); put("title", b.title); put("author", b.author)
                        put("category", b.category); put("level", b.level); put("coverEmoji", b.coverEmoji)
                        put("coverColorHex", b.coverColorHex); put("descriptionAr", b.descriptionAr)
                        put("source", b.source); put("currentChapterIndex", b.currentChapterIndex)
                        put("currentSentenceIndex", b.currentSentenceIndex); put("totalChapters", b.totalChapters)
                        put("createdAtMs", b.createdAtMs)
                    }
                )
            }
        }
        val chaptersArr = JSONArray()
        dao.getAllBookChaptersOnce().filter { it.bookId in nonBundledBookIds }.forEach { c ->
            chaptersArr.put(
                JSONObject().apply {
                    put("id", c.id); put("bookId", c.bookId); put("chapterIndex", c.chapterIndex)
                    put("title", c.title); put("contentText", c.contentText)
                    put("arabicSummaryCache", c.arabicSummaryCache)
                }
            )
        }
        val aiArr = JSONArray()
        dao.getAllSavedAiCreationsOnce().forEach { a ->
            aiArr.put(
                JSONObject().apply {
                    put("id", a.id); put("creationType", a.creationType); put("prompt", a.prompt)
                    put("titleAr", a.titleAr); put("titleEn", a.titleEn)
                    put("payloadJson", a.payloadJson); put("progressJson", a.progressJson)
                    put("createdAtMs", a.createdAtMs)
                }
            )
        }
        val geoArr = JSONArray()
        dao.getAllGeoExpandedItemsOnce().forEach { g ->
            geoArr.put(
                JSONObject().apply {
                    put("id", g.id); put("name", g.name); put("itemType", g.itemType)
                    put("formulaOrCategory", g.formulaOrCategory); put("summaryEn", g.summaryEn)
                    put("summaryAr", g.summaryAr); put("imageUrl", g.imageUrl)
                    put("sourceApi", g.sourceApi); put("createdAtMs", g.createdAtMs)
                }
            )
        }
        root.put("vocab", vocabArr)
        root.put("srs", srsArr)
        root.put("books", booksArr)
        root.put("chapters", chaptersArr)
        root.put("aiCreations", aiArr)
        root.put("geoExpanded", geoArr)
        root
    }

    suspend fun restoreRoomVaultJson(root: JSONObject): Int = withContext(Dispatchers.IO) {
        var restoredCount = 0
        val vocabArr = root.optJSONArray("vocab") ?: JSONArray()
        val vocabList = mutableListOf<VocabItemEntity>()
        for (i in 0 until vocabArr.length()) {
            val o = vocabArr.optJSONObject(i) ?: continue
            val word = o.optString("word")
            if (word.isNotBlank()) {
                vocabList.add(
                    VocabItemEntity(
                        id = o.optString("id"),
                        word = word,
                        phonetic = o.optString("phonetic"),
                        arabicMeaning = o.optString("arabicMeaning"),
                        exampleEn = o.optString("exampleEn"),
                        exampleAr = o.optString("exampleAr"),
                        level = o.optString("level", "B1"),
                        domain = o.optString("domain", "daily_life"),
                        source = o.optString("source", "vault"),
                        createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
                    )
                )
            }
        }
        if (vocabList.isNotEmpty()) {
            dao.upsertVocab(vocabList)
            restoredCount += vocabList.size
        }

        val srsArr = root.optJSONArray("srs") ?: JSONArray()
        val srsList = mutableListOf<SrsCardEntity>()
        for (i in 0 until srsArr.length()) {
            val o = srsArr.optJSONObject(i) ?: continue
            val word = o.optString("word")
            if (word.isNotBlank()) {
                srsList.add(
                    SrsCardEntity(
                        wordId = o.optString("wordId"),
                        word = word,
                        phonetic = o.optString("phonetic"),
                        arabicMeaning = o.optString("arabicMeaning"),
                        exampleEn = o.optString("exampleEn"),
                        level = o.optString("level", "B1"),
                        domain = o.optString("domain", "custom"),
                        easeFactor = o.optDouble("easeFactor", 2.5).toFloat(),
                        intervalDays = o.optInt("intervalDays", 0),
                        repetitions = o.optInt("repetitions", 0),
                        lapses = o.optInt("lapses", 0),
                        nextReviewAtMs = o.optLong("nextReviewAtMs", 0L),
                        lastReviewedAtMs = o.optLong("lastReviewedAtMs", 0L),
                        isHard = o.optBoolean("isHard", false)
                    )
                )
            }
        }
        if (srsList.isNotEmpty()) {
            dao.upsertSrsCards(srsList)
            restoredCount += srsList.size
        }

        val booksArr = root.optJSONArray("books") ?: JSONArray()
        for (i in 0 until booksArr.length()) {
            val o = booksArr.optJSONObject(i) ?: continue
            val id = o.optString("id")
            if (id.isNotBlank()) {
                dao.upsertBook(
                    BookEntity(
                        id = id,
                        title = o.optString("title"),
                        author = o.optString("author"),
                        category = o.optString("category"),
                        level = o.optString("level", "B1"),
                        coverEmoji = o.optString("coverEmoji", "📘"),
                        coverColorHex = o.optString("coverColorHex", "#0284C7"),
                        descriptionAr = o.optString("descriptionAr"),
                        source = o.optString("source", "vault"),
                        currentChapterIndex = o.optInt("currentChapterIndex", 0),
                        currentSentenceIndex = o.optInt("currentSentenceIndex", 0),
                        totalChapters = o.optInt("totalChapters", 1),
                        createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
                    )
                )
                restoredCount++
            }
        }

        val chaptersArr = root.optJSONArray("chapters") ?: JSONArray()
        val chapterList = mutableListOf<BookChapterEntity>()
        for (i in 0 until chaptersArr.length()) {
            val o = chaptersArr.optJSONObject(i) ?: continue
            val id = o.optString("id")
            if (id.isNotBlank()) {
                chapterList.add(
                    BookChapterEntity(
                        id = id,
                        bookId = o.optString("bookId"),
                        chapterIndex = o.optInt("chapterIndex", 0),
                        title = o.optString("title"),
                        contentText = o.optString("contentText"),
                        arabicSummaryCache = o.optString("arabicSummaryCache")
                    )
                )
            }
        }
        if (chapterList.isNotEmpty()) dao.upsertChapters(chapterList)

        val aiArr = root.optJSONArray("aiCreations") ?: JSONArray()
        val aiList = mutableListOf<SavedAiCreationEntity>()
        for (i in 0 until aiArr.length()) {
            val o = aiArr.optJSONObject(i) ?: continue
            val id = o.optString("id")
            if (id.isNotBlank()) {
                aiList.add(
                    SavedAiCreationEntity(
                        id = id,
                        creationType = o.optString("creationType"),
                        prompt = o.optString("prompt"),
                        titleAr = o.optString("titleAr"),
                        titleEn = o.optString("titleEn"),
                        payloadJson = o.optString("payloadJson", "{}"),
                        progressJson = o.optString("progressJson", "{}"),
                        createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
                    )
                )
            }
        }
        if (aiList.isNotEmpty()) {
            dao.upsertSavedAiCreations(aiList)
            restoredCount += aiList.size
        }

        val geoArr = root.optJSONArray("geoExpanded") ?: JSONArray()
        val geoList = mutableListOf<GeoExpandedItemEntity>()
        for (i in 0 until geoArr.length()) {
            val o = geoArr.optJSONObject(i) ?: continue
            val name = o.optString("name")
            if (name.isNotBlank()) {
                geoList.add(
                    GeoExpandedItemEntity(
                        id = o.optString("id"),
                        name = name,
                        itemType = o.optString("itemType", "mineral"),
                        formulaOrCategory = o.optString("formulaOrCategory"),
                        summaryEn = o.optString("summaryEn"),
                        summaryAr = o.optString("summaryAr"),
                        imageUrl = o.optString("imageUrl"),
                        sourceApi = o.optString("sourceApi", "vault"),
                        createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis())
                    )
                )
            }
        }
        if (geoList.isNotEmpty()) {
            dao.upsertGeoExpandedItems(geoList)
            restoredCount += geoList.size
        }
        restoredCount
    }

    private fun readAssetText(path: String): String? = try {
        context.assets.open(path).bufferedReader().use { it.readText() }
    } catch (e: Exception) {
        Log.w(ROOM_REPO_TAG, "Asset $path not found: ${e.message}")
        null
    }

    companion object {
        fun GrammarLessonEntity.toLessonItem(): LessonItem {
            val examples = mutableListOf<BilingualExample>()
            runCatching {
                val arr = JSONArray(examplesJson)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    examples.add(BilingualExample(o.optString("en"), o.optString("ar")))
                }
            }
            val quiz = mutableListOf<QuizQuestion>()
            runCatching {
                val arr = JSONArray(quizJson)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val optArr = o.optJSONArray("options") ?: JSONArray()
                    val opts = (0 until optArr.length()).map { optArr.getString(it) }
                    quiz.add(
                        QuizQuestion(
                            question = o.optString("question"),
                            options = opts,
                            answerIndex = o.optInt("answerIndex", 0),
                            arabicExplanation = o.optString("arabicExplanation")
                        )
                    )
                }
            }
            return LessonItem(
                id = id,
                level = CefrLevel.fromCode(level),
                title = titleEn,
                arabicTitle = titleAr,
                arabicExplanation = explanationAr,
                examples = examples,
                quiz = quiz
            )
        }

        fun splitTextIntoChapters(fullText: String, maxCharsPerChapter: Int = 3200): List<Pair<String, String>> {
            val cleaned = fullText.replace("\r\n", "\n").trim()
            if (cleaned.isBlank()) return listOf("Chapter 1" to "")
            val chunks = mutableListOf<Pair<String, String>>()
            val paragraphs = cleaned.split(Regex("\n{2,}")).map { it.trim() }.filter { it.isNotBlank() }
            val current = StringBuilder()
            var chapterNum = 1
            for (p in paragraphs) {
                if (current.length + p.length > maxCharsPerChapter && current.isNotEmpty()) {
                    chunks.add("Chapter $chapterNum" to current.toString().trim())
                    current.clear()
                    chapterNum++
                }
                current.append(p).append("\n\n")
            }
            if (current.isNotBlank()) {
                chunks.add("Chapter $chapterNum" to current.toString().trim())
            }
            return chunks.ifEmpty { listOf("Chapter 1" to cleaned.take(maxCharsPerChapter)) }
        }
    }
}
