package com.example.data.room

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "vocab_items",
    indices = [Index("level"), Index("domain"), Index(value = ["word"], unique = true)]
)
data class VocabItemEntity(
    @PrimaryKey val id: String,
    val word: String,
    val phonetic: String = "",
    val arabicMeaning: String,
    val exampleEn: String = "",
    val exampleAr: String = "",
    val level: String = "B1",
    val domain: String = "daily_life",
    val source: String = "bundled",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "grammar_lessons",
    indices = [Index("level")]
)
data class GrammarLessonEntity(
    @PrimaryKey val id: String,
    val level: String,
    val titleEn: String,
    val titleAr: String,
    val explanationAr: String,
    val examplesJson: String = "[]",
    val quizJson: String = "[]",
    val source: String = "bundled",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "roleplay_scenarios",
    indices = [Index("category"), Index("level")]
)
data class RoleplayScenarioEntity(
    @PrimaryKey val id: String,
    val titleEn: String,
    val titleAr: String,
    val category: String,
    val level: String,
    val systemPromptHint: String,
    val starterMessageEn: String
)

@Entity(
    tableName = "expressions",
    indices = [Index("level"), Index("category")]
)
data class ExpressionEntity(
    @PrimaryKey val id: String,
    val expression: String,
    val arabicMeaning: String,
    val exampleEn: String,
    val level: String,
    val category: String
)

@Entity(
    tableName = "srs_cards",
    indices = [Index("nextReviewAtMs"), Index("isHard")]
)
data class SrsCardEntity(
    @PrimaryKey val wordId: String,
    val word: String,
    val phonetic: String = "",
    val arabicMeaning: String,
    val exampleEn: String = "",
    val level: String = "B1",
    val domain: String = "daily_life",
    val easeFactor: Float = 2.5f,
    val intervalDays: Int = 0,
    val repetitions: Int = 0,
    val lapses: Int = 0,
    val nextReviewAtMs: Long = 0L,
    val lastReviewedAtMs: Long = 0L,
    val isHard: Boolean = false
)

@Entity(
    tableName = "books",
    indices = [Index("level"), Index("category")]
)
data class BookEntity(
    @PrimaryKey val id: String,
    val title: String,
    val author: String,
    val category: String,
    val level: String,
    val coverEmoji: String = "📘",
    val coverColorHex: String = "#0284C7",
    val descriptionAr: String = "",
    val source: String = "bundled",
    val currentChapterIndex: Int = 0,
    val currentSentenceIndex: Int = 0,
    val totalChapters: Int = 1,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "book_chapters",
    indices = [Index("bookId"), Index(value = ["bookId", "chapterIndex"], unique = true)]
)
data class BookChapterEntity(
    @PrimaryKey val id: String,
    val bookId: String,
    val chapterIndex: Int,
    val title: String,
    val contentText: String,
    val arabicSummaryCache: String = ""
)

@Entity(
    tableName = "saved_ai_creations",
    indices = [Index("creationType"), Index("createdAtMs")]
)
data class SavedAiCreationEntity(
    @PrimaryKey val id: String,
    val creationType: String, // CUSTOM_FLASHCARDS, INTERACTIVE_QUIZ, AUDIO_STORY, STUDY_PLAN, ROLEPLAY_SCENARIO, MICRO_LESSON
    val prompt: String,
    val titleAr: String,
    val titleEn: String,
    val payloadJson: String,
    val progressJson: String = "{}",
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "geo_expanded_items",
    indices = [Index(value = ["name"], unique = true), Index("itemType")]
)
data class GeoExpandedItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val itemType: String = "mineral", // "mineral" or "rock"
    val formulaOrCategory: String = "",
    val summaryEn: String = "",
    val summaryAr: String = "",
    val imageUrl: String = "",
    val sourceApi: String = "wikipedia_macrostrat",
    val createdAtMs: Long = System.currentTimeMillis()
)

