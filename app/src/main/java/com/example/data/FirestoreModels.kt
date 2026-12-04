package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Learner",
    val currentLevel: String = "B1",
    val accent: String = "US",
    val xp: Long = 0L,
    val streakDays: Long = 1L,
    val lastActiveDate: String = "",
    val completedLessonIds: List<String> = emptyList(),
    val masteredWordIds: List<String> = emptyList(),
    val completedReadingIds: List<String> = emptyList(),
    val completedSpeakingIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WordBookmark(
    @DocumentId val id: String = "",
    val word: String = "",
    val phonetic: String = "",
    val arabicMeaning: String = "",
    val example: String = "",
    val category: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WritingEntry(
    @DocumentId val id: String = "",
    val level: String = "B1",
    val originalText: String = "",
    val correctedText: String = "",
    val feedbackArabic: String = "",
    val score: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
