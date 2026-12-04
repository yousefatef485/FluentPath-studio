package com.example.audio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.SpeechAccent
import com.example.data.VoicePersona
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val SPEECH_TAG = "SpeechServices"

data class VoiceOption(
    val voiceName: String,
    val displayLabel: String,
    val localeTag: String,
    val groupLabel: String,
    val genderHint: String,
    val pitchFallback: Float = 1.0f
)

data class WordConfidence(
    val word: String,
    val confidencePercent: Int
)

data class RichSpeechResult(
    val transcript: String,
    val overallScore: Int,
    val words: List<WordConfidence>
)

class TtsController(context: Context) {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var activeCompletionCallback: (() -> Unit)? = null

    private val _speakingUtterance = MutableStateFlow<String?>(null)
    val speakingUtterance: StateFlow<String?> = _speakingUtterance.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<VoiceOption>>(defaultFallbackVoices())
    val availableVoices: StateFlow<List<VoiceOption>> = _availableVoices.asStateFlow()

    init {
        Thread {
            try {
                tts = TextToSpeech(context.applicationContext) { status ->
                    try {
                        ready = (status == TextToSpeech.SUCCESS)
                        if (ready) {
                            runCatching { tts?.language = Locale.US }
                            Thread { discoverVoices() }.start()
                            runCatching {
                                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                                    override fun onStart(utteranceId: String?) {
                                        _speakingUtterance.value = utteranceId
                                    }

                                    override fun onDone(utteranceId: String?) {
                                        if (_speakingUtterance.value == utteranceId) {
                                            _speakingUtterance.value = null
                                            val cb = activeCompletionCallback
                                            activeCompletionCallback = null
                                            cb?.invoke()
                                        }
                                    }

                                    @Deprecated("Deprecated in Java")
                                    override fun onError(utteranceId: String?) {
                                        if (_speakingUtterance.value == utteranceId) {
                                            _speakingUtterance.value = null
                                            activeCompletionCallback = null
                                        }
                                    }
                                })
                            }
                        } else {
                            Log.w(SPEECH_TAG, "TextToSpeech initialization failed with status=$status")
                        }
                    } catch (e: Exception) {
                        Log.w(SPEECH_TAG, "TextToSpeech callback error: ${e.message}")
                        ready = false
                    }
                }
            } catch (e: Exception) {
                Log.w(SPEECH_TAG, "TextToSpeech constructor failed: ${e.message}")
                ready = false
            }
        }.start()
    }

    private fun discoverVoices() {
        val engine = tts ?: return
        val supportedLocales = setOf("en-US", "en-GB", "en-AU", "en-CA")
        val discovered = mutableListOf<VoiceOption>()
        try {
            val voices = engine.voices.orEmpty()
                .filter { v ->
                    val tag = v.locale.toLanguageTag()
                    supportedLocales.any { tag.startsWith(it, ignoreCase = true) }
                }
                .sortedWith(compareBy({ it.locale.toLanguageTag() }, { it.isNetworkConnectionRequired }, { it.name }))

            val groupedCount = mutableMapOf<String, Int>()
            voices.forEach { v ->
                val tag = v.locale.toLanguageTag().take(5)
                val group = when {
                    tag.startsWith("en-GB", true) -> "British (en-GB)"
                    tag.startsWith("en-AU", true) -> "Australian (en-AU)"
                    tag.startsWith("en-CA", true) -> "Canadian (en-CA)"
                    else -> "American (en-US)"
                }
                val count = (groupedCount[group] ?: 0) + 1
                if (count <= 4) {
                    groupedCount[group] = count
                    val lower = v.name.lowercase(Locale.US)
                    val gender = when {
                        lower.contains("female") || lower.contains("sfg") || lower.contains("tpd") || lower.contains("rjs").not() && count % 2 == 1 -> "Female"
                        else -> "Male"
                    }
                    val offlineLabel = if (v.isNetworkConnectionRequired) "Online" else "Offline"
                    discovered.add(
                        VoiceOption(
                            voiceName = v.name,
                            displayLabel = "$group · $gender #$count ($offlineLabel)",
                            localeTag = tag,
                            groupLabel = group,
                            genderHint = gender
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(SPEECH_TAG, "Voice enumeration failed: ${e.message}")
        }

        _availableVoices.value = if (discovered.isNotEmpty()) discovered else defaultFallbackVoices()
    }

    fun speak(
        text: String,
        accent: SpeechAccent = SpeechAccent.US,
        speechRate: Float = 1.0f,
        utteranceKey: String = UUID.randomUUID().toString(),
        preferredVoiceName: String = "",
        persona: VoicePersona? = null,
        onDone: (() -> Unit)? = null
    ) {
        val engine = tts ?: return
        if (!ready || text.isBlank()) return
        activeCompletionCallback = onDone

        val targetOption = _availableVoices.value.firstOrNull { it.voiceName == preferredVoiceName }
        var appliedVoice = false
        if (preferredVoiceName.isNotBlank() && !preferredVoiceName.startsWith("fallback_")) {
            try {
                val match = engine.voices?.firstOrNull { it.name == preferredVoiceName }
                if (match != null) {
                    engine.voice = match
                    appliedVoice = true
                }
            } catch (_: Exception) {
            }
        }
        if (!appliedVoice) {
            val locale = when {
                targetOption?.localeTag?.startsWith("en-GB", true) == true || accent == SpeechAccent.UK -> Locale.UK
                targetOption?.localeTag?.startsWith("en-AU", true) == true -> Locale("en", "AU")
                targetOption?.localeTag?.startsWith("en-CA", true) == true -> Locale.CANADA
                else -> Locale.US
            }
            val offlineMatch = runCatching {
                engine.voices?.firstOrNull { v ->
                    !v.isNetworkConnectionRequired && v.locale.toLanguageTag().startsWith(locale.toLanguageTag().take(5), true)
                }
            }.getOrNull()
            if (offlineMatch != null) {
                runCatching { engine.voice = offlineMatch }
            } else {
                val langResult = engine.setLanguage(locale)
                if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.US)
                }
            }
        }

        val finalRate = speechRate.coerceIn(0.65f, 1.4f)
        val finalPitch = ((targetOption?.pitchFallback ?: 1.0f) * (persona?.pitch ?: 1.0f)).coerceIn(0.75f, 1.3f)
        engine.setSpeechRate(finalRate)
        engine.setPitch(finalPitch)
        _speakingUtterance.value = utteranceKey
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceKey)
    }

    fun previewVoice(
        accent: SpeechAccent,
        voiceName: String,
        persona: VoicePersona,
        speed: Float
    ) {
        val sample = "Welcome to FluentPath! Consistent daily practice builds real English and Geoscience fluency."
        speak(
            text = sample,
            accent = accent,
            speechRate = speed,
            utteranceKey = "voice_preview",
            preferredVoiceName = voiceName,
            persona = persona
        )
    }

    fun stop() {
        activeCompletionCallback = null
        tts?.stop()
        _speakingUtterance.value = null
    }

    fun shutdown() {
        activeCompletionCallback = null
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
        _speakingUtterance.value = null
    }

    companion object {
        fun defaultFallbackVoices(): List<VoiceOption> = listOf(
            VoiceOption("fallback_us_f", "American (en-US) · Female (Offline)", "en-US", "American (en-US)", "Female", 1.06f),
            VoiceOption("fallback_us_m", "American (en-US) · Male (Offline)", "en-US", "American (en-US)", "Male", 0.90f),
            VoiceOption("fallback_uk_f", "British (en-GB) · Female (Offline)", "en-GB", "British (en-GB)", "Female", 1.05f),
            VoiceOption("fallback_uk_m", "British (en-GB) · Male (Offline)", "en-GB", "British (en-GB)", "Male", 0.88f),
            VoiceOption("fallback_au_f", "Australian (en-AU) · Clear (Offline)", "en-AU", "Australian (en-AU)", "Female", 1.03f),
            VoiceOption("fallback_ca_m", "Canadian (en-CA) · Clear (Offline)", "en-CA", "Canadian (en-CA)", "Male", 0.94f)
        )
    }
}

data class SpeakingEvaluationResult(
    val spokenText: String,
    val matchPercent: Int,
    val matchedWords: Set<String>
)

object PronunciationScorer {
    fun evaluate(target: String, spoken: String): SpeakingEvaluationResult {
        val targetTokens = tokenize(target)
        val spokenTokens = tokenize(spoken).toSet()
        if (targetTokens.isEmpty()) {
            return SpeakingEvaluationResult(spoken, 0, emptySet())
        }
        val matched = targetTokens.filter { it in spokenTokens }
        val pct = ((matched.size.toFloat() / targetTokens.size.toFloat()) * 100f)
            .toInt()
            .coerceIn(0, 100)
        return SpeakingEvaluationResult(
            spokenText = spoken,
            matchPercent = pct,
            matchedWords = matched.toSet()
        )
    }

    fun buildWordConfidences(
        bestTranscript: String,
        alternatives: List<String>,
        sentenceConfidence: Float?
    ): RichSpeechResult {
        val tokens = bestTranscript.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) {
            return RichSpeechResult("", 0, emptyList())
        }
        val baseScore = when {
            sentenceConfidence != null && sentenceConfidence > 0f -> (sentenceConfidence * 100f).toInt().coerceIn(35, 99)
            else -> 82
        }
        val altTokenSets = alternatives.drop(1).map { tokenize(it).toSet() }
        val wordList = tokens.map { raw ->
            val clean = raw.lowercase(Locale.US).replace(Regex("[^a-z']"), "")
            val inAlts = if (altTokenSets.isEmpty()) 1f else {
                altTokenSets.count { clean in it }.toFloat() / altTokenSets.size.toFloat()
            }
            val lengthBonus = if (clean.length <= 3) 4 else 0
            val score = ((baseScore * 0.72f) + (inAlts * 28f) + lengthBonus).toInt().coerceIn(28, 99)
            WordConfidence(word = raw, confidencePercent = score)
        }
        val overall = wordList.map { it.confidencePercent }.average().toInt().coerceIn(0, 100)
        return RichSpeechResult(
            transcript = bestTranscript.trim(),
            overallScore = overall,
            words = wordList
        )
    }

    fun tokenize(text: String): List<String> =
        text.lowercase(Locale.US)
            .replace(Regex("[^a-z\\s']"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
}

class VoiceRecognizerController(private val context: Context) {
    private var speechRecognizer: SpeechRecognizer? = null

    fun isAvailable(): Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    fun startListening(
        accent: SpeechAccent,
        onPartialResult: (String) -> Unit,
        onFinalResult: (String) -> Unit,
        onRichResult: ((RichSpeechResult) -> Unit)? = null,
        onError: (String) -> Unit,
        onListeningChanged: (Boolean) -> Unit
    ) {
        if (!isAvailable()) {
            onError("Speech recognition service is not available on this device.")
            return
        }
        stopListening()
        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        speechRecognizer = recognizer

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = onListeningChanged(true)
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() = onListeningChanged(false)

            override fun onError(error: Int) {
                onListeningChanged(false)
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "Could not hear clearly. Please try speaking again."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Tap the microphone and speak clearly."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required for speaking practice."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Network issue during speech recognition. Please check your connection."
                    else -> "Speech recognition encountered an issue (code $error). Try again."
                }
                onError(msg)
            }

            override fun onResults(results: Bundle?) {
                onListeningChanged(false)
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val confidences = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)
                val best = matches.firstOrNull().orEmpty()
                if (best.isNotBlank()) {
                    val topConf = confidences?.firstOrNull()
                    val rich = PronunciationScorer.buildWordConfidences(best, matches, topConf)
                    onRichResult?.invoke(rich)
                    onFinalResult(best)
                } else {
                    onError("Could not recognize speech. Please try again.")
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (partial.isNotBlank()) onPartialResult(partial)
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val langTag = if (accent == SpeechAccent.UK) "en-GB" else "en-US"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 4)
        }
        onListeningChanged(true)
        recognizer.startListening(intent)
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            Log.w(SPEECH_TAG, "Error stopping recognizer: ${e.message}")
        } finally {
            speechRecognizer = null
        }
    }
}
