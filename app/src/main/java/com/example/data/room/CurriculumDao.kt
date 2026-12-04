package com.example.data.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CurriculumDao {

    // Vocabulary
    @Query("SELECT * FROM vocab_items ORDER BY level ASC, word ASC")
    fun observeAllVocab(): Flow<List<VocabItemEntity>>

    @Query("SELECT COUNT(*) FROM vocab_items")
    suspend fun countVocab(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertVocabIgnore(items: List<VocabItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVocab(items: List<VocabItemEntity>)

    // Grammar Lessons
    @Query("SELECT * FROM grammar_lessons ORDER BY level ASC, createdAtMs DESC")
    fun observeAllGrammarLessons(): Flow<List<GrammarLessonEntity>>

    @Query("SELECT COUNT(*) FROM grammar_lessons")
    suspend fun countGrammarLessons(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLessonsIgnore(lessons: List<GrammarLessonEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLessons(lessons: List<GrammarLessonEntity>)

    // Roleplay Scenarios
    @Query("SELECT * FROM roleplay_scenarios ORDER BY category ASC, level ASC")
    fun observeAllRoleplayScenarios(): Flow<List<RoleplayScenarioEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRoleplayScenariosIgnore(scenarios: List<RoleplayScenarioEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoleplayScenario(scenario: RoleplayScenarioEntity)

    // Expressions & Idioms
    @Query("SELECT * FROM expressions ORDER BY level ASC, expression ASC")
    fun observeAllExpressions(): Flow<List<ExpressionEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExpressionsIgnore(items: List<ExpressionEntity>)

    // Spaced Repetition (SRS)
    @Query("SELECT * FROM srs_cards ORDER BY isHard DESC, nextReviewAtMs ASC")
    fun observeAllSrsCards(): Flow<List<SrsCardEntity>>

    @Query("SELECT * FROM srs_cards WHERE nextReviewAtMs <= :nowMs ORDER BY isHard DESC, nextReviewAtMs ASC LIMIT 40")
    fun observeDueSrsCards(nowMs: Long): Flow<List<SrsCardEntity>>

    @Query("SELECT * FROM srs_cards WHERE wordId = :wordId LIMIT 1")
    suspend fun getSrsCardById(wordId: String): SrsCardEntity?

    @Query("SELECT * FROM srs_cards WHERE isHard = 1 OR lapses > 0 ORDER BY lapses DESC, lastReviewedAtMs DESC LIMIT :limit")
    suspend fun getHardWords(limit: Int = 8): List<SrsCardEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSrsCardsIgnore(cards: List<SrsCardEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSrsCard(card: SrsCardEntity)

    // Interactive Books & Chapters
    @Query("SELECT * FROM books ORDER BY createdAtMs DESC")
    fun observeAllBooks(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE id = :bookId LIMIT 1")
    suspend fun getBookById(bookId: String): BookEntity?

    @Query("SELECT * FROM book_chapters WHERE bookId = :bookId ORDER BY chapterIndex ASC")
    fun observeChaptersForBook(bookId: String): Flow<List<BookChapterEntity>>

    @Query("SELECT * FROM book_chapters WHERE bookId = :bookId ORDER BY chapterIndex ASC")
    suspend fun getChaptersForBook(bookId: String): List<BookChapterEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBooksIgnore(books: List<BookEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBook(book: BookEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertChaptersIgnore(chapters: List<BookChapterEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChapters(chapters: List<BookChapterEntity>)

    @Query("UPDATE books SET currentChapterIndex = :chapterIndex, currentSentenceIndex = :sentenceIndex WHERE id = :bookId")
    suspend fun updateBookReadingProgress(bookId: String, chapterIndex: Int, sentenceIndex: Int)

    @Query("UPDATE book_chapters SET arabicSummaryCache = :summaryAr WHERE id = :chapterId")
    suspend fun updateChapterSummary(chapterId: String, summaryAr: String)

    @Query("DELETE FROM book_chapters WHERE bookId = :bookId")
    suspend fun deleteChaptersForBook(bookId: String)

    @Query("DELETE FROM books WHERE id = :bookId")
    suspend fun deleteBook(bookId: String)

    // Saved AI Creations (Smart Studio)
    @Query("SELECT * FROM saved_ai_creations ORDER BY createdAtMs DESC")
    fun observeSavedAiCreations(): Flow<List<SavedAiCreationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedAiCreation(item: SavedAiCreationEntity)

    @Query("UPDATE saved_ai_creations SET progressJson = :progressJson WHERE id = :id")
    suspend fun updateSavedAiCreationProgress(id: String, progressJson: String)

    @Query("DELETE FROM saved_ai_creations WHERE id = :id")
    suspend fun deleteSavedAiCreation(id: String)

    // Auto-Expanded Minerals & Rocks (Wikipedia + Macrostrat)
    @Query("SELECT * FROM geo_expanded_items ORDER BY createdAtMs DESC")
    fun observeAllGeoExpandedItems(): Flow<List<GeoExpandedItemEntity>>

    @Query("SELECT * FROM geo_expanded_items ORDER BY createdAtMs DESC")
    suspend fun getAllGeoExpandedItemsOnce(): List<GeoExpandedItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGeoExpandedItems(items: List<GeoExpandedItemEntity>)

    // One-shot Snapshot Queries for PermanentVaultStorage
    @Query("SELECT * FROM vocab_items")
    suspend fun getAllVocabOnce(): List<VocabItemEntity>

    @Query("SELECT * FROM srs_cards")
    suspend fun getAllSrsCardsOnce(): List<SrsCardEntity>

    @Query("SELECT * FROM books")
    suspend fun getAllBooksOnce(): List<BookEntity>

    @Query("SELECT * FROM book_chapters")
    suspend fun getAllBookChaptersOnce(): List<BookChapterEntity>

    @Query("SELECT * FROM saved_ai_creations")
    suspend fun getAllSavedAiCreationsOnce(): List<SavedAiCreationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSrsCards(cards: List<SrsCardEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedAiCreations(items: List<SavedAiCreationEntity>)
}

