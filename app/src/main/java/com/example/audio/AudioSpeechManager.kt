package com.example.audio

import com.example.data.SpeechAccent
import com.example.data.VoicePersona
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.BreakIterator
import java.util.Locale

data class SentenceTokenSpan(
    val text: String,
    val startIndex: Int,
    val endIndex: Int,
    val isWord: Boolean
)

/**
 * Full-Sentence & Paragraph Audio Engine built over TtsController.
 * Uses java.text.BreakIterator for accurate English sentence and word segmentation,
 * supports seamless continuous paragraph narration at 0.75x / 1.0x / 1.25x,
 * and exposes live active sentence index callbacks for Auto Page-Turn synchronization.
 */
class AudioSpeechManager(
    private val ttsController: TtsController
) {
    private val _isSpeakingParagraph = MutableStateFlow(false)
    val isSpeakingParagraph: StateFlow<Boolean> = _isSpeakingParagraph.asStateFlow()

    private val _activeSentenceIndex = MutableStateFlow(-1)
    val activeSentenceIndex: StateFlow<Int> = _activeSentenceIndex.asStateFlow()

    private var currentSentences: List<String> = emptyList()
    private var activeAccent: SpeechAccent = SpeechAccent.US
    private var activeRate: Float = 1.0f
    private var activeVoiceName: String = ""
    private var activePersona: VoicePersona? = null
    private var onSentenceStartedCb: ((Int) -> Unit)? = null
    private var onParagraphFinishedCb: (() -> Unit)? = null

    fun speakWord(
        word: String,
        accent: SpeechAccent = SpeechAccent.US,
        rate: Float = 0.9f,
        preferredVoiceName: String = "",
        persona: VoicePersona? = null
    ) {
        val clean = word.trim()
        if (clean.isBlank()) return
        stop()
        ttsController.speak(
            text = clean,
            accent = accent,
            speechRate = rate.coerceIn(0.70f, 1.30f),
            utteranceKey = "word_${clean.lowercase(Locale.US)}",
            preferredVoiceName = preferredVoiceName,
            persona = persona
        )
    }

    fun speakSentence(
        sentence: String,
        accent: SpeechAccent = SpeechAccent.US,
        rate: Float = 1.0f,
        preferredVoiceName: String = "",
        persona: VoicePersona? = null,
        onDone: (() -> Unit)? = null
    ) {
        val clean = sentence.trim()
        if (clean.isBlank()) return
        stop()
        ttsController.speak(
            text = clean,
            accent = accent,
            speechRate = rate.coerceIn(0.75f, 1.25f),
            utteranceKey = "sentence_${clean.hashCode()}",
            preferredVoiceName = preferredVoiceName,
            persona = persona,
            onDone = onDone
        )
    }

    /**
     * Speaks an ordered list of sentences continuously starting from [startIndex],
     * invoking [onSentenceStarted] for each sentence so UI highlights & auto-flips pages.
     */
    fun speakParagraphSentences(
        sentences: List<String>,
        startIndex: Int = 0,
        accent: SpeechAccent = SpeechAccent.US,
        rate: Float = 1.0f,
        preferredVoiceName: String = "",
        persona: VoicePersona? = null,
        onSentenceStarted: (Int) -> Unit = {},
        onParagraphFinished: () -> Unit = {}
    ) {
        if (sentences.isEmpty()) return
        stop()
        currentSentences = sentences
        activeAccent = accent
        activeRate = rate.coerceIn(0.75f, 1.25f)
        activeVoiceName = preferredVoiceName
        activePersona = persona
        onSentenceStartedCb = onSentenceStarted
        onParagraphFinishedCb = onParagraphFinished
        _isSpeakingParagraph.value = true
        speakNextAt(startIndex.coerceIn(0, sentences.lastIndex))
    }

    private fun speakNextAt(index: Int) {
        if (!_isSpeakingParagraph.value || index !in currentSentences.indices) {
            _isSpeakingParagraph.value = false
            _activeSentenceIndex.value = -1
            onParagraphFinishedCb?.invoke()
            return
        }
        _activeSentenceIndex.value = index
        onSentenceStartedCb?.invoke(index)
        val sentence = currentSentences[index]
        ttsController.speak(
            text = sentence,
            accent = activeAccent,
            speechRate = activeRate,
            utteranceKey = "para_sent_$index",
            preferredVoiceName = activeVoiceName,
            persona = activePersona,
            onDone = {
                if (_isSpeakingParagraph.value) {
                    if (index + 1 < currentSentences.size) {
                        speakNextAt(index + 1)
                    } else {
                        _isSpeakingParagraph.value = false
                        _activeSentenceIndex.value = -1
                        onParagraphFinishedCb?.invoke()
                    }
                }
            }
        )
    }

    fun stop() {
        _isSpeakingParagraph.value = false
        _activeSentenceIndex.value = -1
        onSentenceStartedCb = null
        onParagraphFinishedCb = null
        ttsController.stop()
    }

    companion object {
        val SPEED_PRESETS = listOf(0.75f, 1.0f, 1.25f)

        /**
         * Splits raw prose into natural English sentences using java.text.BreakIterator.
         */
        fun splitIntoSentences(text: String): List<String> {
            val normalized = text.replace("\r\n", "\n").trim()
            if (normalized.isBlank()) return emptyList()
            val results = mutableListOf<String>()
            val paragraphs = normalized.split(Regex("\n{2,}"))
            for (para in paragraphs) {
                val cleanPara = para.trim()
                if (cleanPara.isBlank()) continue
                val iterator = BreakIterator.getSentenceInstance(Locale.US)
                iterator.setText(cleanPara)
                var start = iterator.first()
                var end = iterator.next()
                while (end != BreakIterator.DONE) {
                    val piece = cleanPara.substring(start, end).trim()
                    if (piece.isNotBlank()) results.add(piece)
                    start = end
                    end = iterator.next()
                }
            }
            return results.ifEmpty { listOf(normalized) }
        }

        /**
         * Tokenizes a sentence into exact words and punctuation spans using BreakIterator.
         */
        fun tokenizeWords(sentence: String): List<SentenceTokenSpan> {
            if (sentence.isBlank()) return emptyList()
            val spans = mutableListOf<SentenceTokenSpan>()
            val iterator = BreakIterator.getWordInstance(Locale.US)
            iterator.setText(sentence)
            var start = iterator.first()
            var end = iterator.next()
            while (end != BreakIterator.DONE) {
                val piece = sentence.substring(start, end)
                val isWord = piece.any { it.isLetter() }
                spans.add(SentenceTokenSpan(piece, start, end, isWord))
                start = end
                end = iterator.next()
            }
            return spans
        }
    }
}
