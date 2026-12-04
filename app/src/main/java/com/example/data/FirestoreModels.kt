package com.example.data

import androidx.annotation.Keep

@Keep
data class UserProgress(
    val id: String = "local_user",
    val userId: String = "local_user",
    val displayName: String = "متعلم FluentPath",
    val currentLevel: String = "B1",
    val accent: String = "US",
    val xp: Long = 0L,
    val streakDays: Long = 1L,
    val lastActiveDate: String = "",
    val completedLessonIds: List<String> = emptyList(),
    val masteredWordIds: List<String> = emptyList(),
    val completedReadingIds: List<String> = emptyList(),
    val completedSpeakingIds: List<String> = emptyList(),
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

@Keep
data class WordBookmark(
    val id: String = "",
    val word: String = "",
    val phonetic: String = "",
    val arabicMeaning: String = "",
    val example: String = "",
    val category: String = "",
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
)

@Keep
data class WritingEntry(
    val id: String = "",
    val level: String = "B1",
    val originalText: String = "",
    val correctedText: String = "",
    val feedbackArabic: String = "",
    val score: Long = 0L,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L
)
