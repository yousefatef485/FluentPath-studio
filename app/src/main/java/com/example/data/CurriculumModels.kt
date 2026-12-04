package com.example.data

enum class CefrLevel(val code: String, val label: String, val arabicLabel: String) {
    A1("A1", "Beginner", "مبتدئ"),
    A2("A2", "Elementary", "أساسي"),
    B1("B1", "Intermediate", "متوسط"),
    B2("B2", "Upper-Int.", "فوق المتوسط"),
    C1("C1", "Advanced", "متقدم"),
    C2("C2", "Mastery", "إتقان");

    companion object {
        fun fromCode(raw: String): CefrLevel =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: B1
    }
}

enum class SpeechAccent(val code: String, val label: String) {
    US("US", "American (US)"),
    UK("UK", "British (UK)");

    companion object {
        fun fromCode(raw: String): SpeechAccent =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: US
    }
}

data class BilingualExample(
    val en: String,
    val ar: String
)

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val answerIndex: Int,
    val arabicExplanation: String
)

data class LessonItem(
    val id: String,
    val level: CefrLevel,
    val title: String,
    val arabicTitle: String,
    val arabicExplanation: String,
    val examples: List<BilingualExample>,
    val quiz: List<QuizQuestion>
)

data class VocabWord(
    val id: String,
    val word: String,
    val phonetic: String,
    val arabicMeaning: String,
    val example: String,
    val category: String
)

data class VocabDeck(
    val id: String,
    val category: String,
    val levelRange: String,
    val words: List<VocabWord>
)

data class ReadingListeningItem(
    val id: String,
    val level: CefrLevel,
    val title: String,
    val text: String,
    val question: String,
    val options: List<String>,
    val answerIndex: Int
)

data class SpeakingPrompt(
    val id: String,
    val level: CefrLevel,
    val text: String,
    val arabicHint: String
)

data class DictionaryEntry(
    val word: String,
    val phonetic: String,
    val arabicMeaning: String,
    val example: String,
    val category: String
)

data class RoleplayMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val correction: String? = null,
    val arabicTip: String? = null
)

data class RoleplayEvaluation(
    val reply: String,
    val correction: String?,
    val arabicTip: String
)

data class WritingEvaluation(
    val score: Int,
    val correctedText: String,
    val feedbackArabic: String
)
