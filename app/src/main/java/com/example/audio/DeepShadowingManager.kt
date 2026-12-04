package com.example.audio

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.data.SpeechAccent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

private const val DEEP_SHADOW_TAG = "DeepShadowingManager"

data class ShadowingWordToken(
    val displayText: String,
    val cleanWord: String,
    val startIndex: Int,
    val endIndex: Int
)

data class ShadowingWordMatch(
    val displayWord: String,
    val cleanWord: String,
    val matched: Boolean
)

data class ShadowingEvaluation(
    val spokenText: String,
    val accuracyPercent: Int,
    val matchedCount: Int,
    val totalCount: Int,
    val wordResults: List<ShadowingWordMatch>
)

/**
 * Deep Shadowing Engine combining:
 * 1) TextToSpeech with live word-level highlighting via UtteranceProgressListener.onRangeStart
 *    (+ smooth fallback highlighter if the device TTS engine omits range events),
 *    speed controls (0.75x / 1.0x / 1.15x), and automatic Loop mode.
 * 2) Android SpeechRecognizer for real-time Shadowing imitation and word-by-word green/orange grading.
 */
class DeepShadowingManager(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var speechRecognizer: SpeechRecognizer? = null

    private var currentSentence: String = ""
    private var currentTokens: List<ShadowingWordToken> = emptyList()
    private var currentSpeed: Float = 1.0f
    private var currentAccent: SpeechAccent = SpeechAccent.US
    private var activeUtteranceId: String = ""
    private var receivedNativeRangeCallback = false
    private var fallbackHighlightJob: Job? = null
    private var loopDelayJob: Job? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _activeWordIndex = MutableStateFlow(-1)
    val activeWordIndex: StateFlow<Int> = _activeWordIndex.asStateFlow()

    private val _isLooping = MutableStateFlow(false)
    val isLooping: StateFlow<Boolean> = _isLooping.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _spokenText = MutableStateFlow("")
    val spokenText: StateFlow<String> = _spokenText.asStateFlow()

    private val _speechError = MutableStateFlow<String?>(null)
    val speechError: StateFlow<String?> = _speechError.asStateFlow()

    private val _evaluation = MutableStateFlow<ShadowingEvaluation?>(null)
    val evaluation: StateFlow<ShadowingEvaluation?> = _evaluation.asStateFlow()

    init {
        Thread {
            try {
                tts = TextToSpeech(context.applicationContext) { status ->
                    try {
                        ttsReady = (status == TextToSpeech.SUCCESS)
                        if (ttsReady) {
                            runCatching { tts?.language = Locale.US }
                            runCatching {
                                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                                    override fun onStart(utteranceId: String?) {
                                        if (utteranceId != activeUtteranceId) return
                                        mainHandler.post {
                                            _isSpeaking.value = true
                                            receivedNativeRangeCallback = false
                                            startFallbackHighlightTimer(utteranceId)
                                        }
                                    }

                                    override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                                        if (utteranceId != activeUtteranceId) return
                                        receivedNativeRangeCallback = true
                                        fallbackHighlightJob?.cancel()
                                        val idx = currentTokens.indexOfFirst { token ->
                                            start < token.endIndex && end > token.startIndex
                                        }
                                        if (idx >= 0) {
                                            mainHandler.post {
                                                _activeWordIndex.value = idx
                                            }
                                        }
                                    }

                                    override fun onDone(utteranceId: String?) {
                                        if (utteranceId != activeUtteranceId) return
                                        mainHandler.post {
                                            fallbackHighlightJob?.cancel()
                                            _isSpeaking.value = false
                                            _activeWordIndex.value = -1
                                            if (_isLooping.value && currentSentence.isNotBlank()) {
                                                loopDelayJob?.cancel()
                                                loopDelayJob = scope.launch {
                                                    delay(650L)
                                                    if (_isLooping.value && currentSentence.isNotBlank()) {
                                                        speakSentence(currentSentence, currentSpeed, currentAccent)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    @Deprecated("Deprecated in Java")
                                    override fun onError(utteranceId: String?) {
                                        if (utteranceId != activeUtteranceId) return
                                        mainHandler.post {
                                            fallbackHighlightJob?.cancel()
                                            _isSpeaking.value = false
                                            _activeWordIndex.value = -1
                                        }
                                    }
                                })
                            }
                        } else {
                            Log.w(DEEP_SHADOW_TAG, "TTS init failed: status=$status")
                        }
                    } catch (e: Exception) {
                        Log.w(DEEP_SHADOW_TAG, "TTS callback error: ${e.message}")
                        ttsReady = false
                    }
                }
            } catch (e: Exception) {
                Log.w(DEEP_SHADOW_TAG, "TTS constructor failed: ${e.message}")
                ttsReady = false
            }
        }.start()
    }

    fun setLooping(enabled: Boolean) {
        _isLooping.value = enabled
        if (!enabled) {
            loopDelayJob?.cancel()
        }
    }

    fun speakSingleWord(word: String, accent: SpeechAccent = currentAccent) {
        val clean = word.trim()
        if (clean.isBlank() || !ttsReady) return
        stopSpeaking()
        val engine = tts ?: return
        engine.language = if (accent == SpeechAccent.UK) Locale.UK else Locale.US
        engine.setSpeechRate(0.90f)
        activeUtteranceId = "word_${System.nanoTime()}"
        engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, activeUtteranceId)
    }

    fun speakSentence(
        sentence: String,
        speed: Float = 1.0f,
        accent: SpeechAccent = SpeechAccent.US
    ) {
        val clean = sentence.trim()
        if (clean.isBlank()) return
        stopListening()
        loopDelayJob?.cancel()
        fallbackHighlightJob?.cancel()

        currentSentence = clean
        currentTokens = tokenizeSentence(clean)
        currentSpeed = speed.coerceIn(0.65f, 1.35f)
        currentAccent = accent

        val engine = tts ?: return
        if (!ttsReady) return

        val locale = if (accent == SpeechAccent.UK) Locale.UK else Locale.US
        val res = engine.setLanguage(locale)
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            engine.setLanguage(Locale.US)
        }
        engine.setSpeechRate(currentSpeed)
        activeUtteranceId = "shadow_${System.nanoTime()}"
        _isSpeaking.value = true
        _activeWordIndex.value = 0
        engine.speak(clean, TextToSpeech.QUEUE_FLUSH, null, activeUtteranceId)
    }

    private fun startFallbackHighlightTimer(expectedUtteranceId: String) {
        fallbackHighlightJob?.cancel()
        val tokensSnapshot = currentTokens
        if (tokensSnapshot.isEmpty()) return
        fallbackHighlightJob = scope.launch {
            // Give native UtteranceProgressListener.onRangeStart (API 26+) a short head start
            val waitFirstMs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) 320L else 60L
            delay(waitFirstMs)
            if (receivedNativeRangeCallback || activeUtteranceId != expectedUtteranceId || !_isSpeaking.value) {
                return@launch
            }
            for (i in tokensSnapshot.indices) {
                if (receivedNativeRangeCallback || activeUtteranceId != expectedUtteranceId || !_isSpeaking.value) {
                    break
                }
                _activeWordIndex.value = i
                val wordLen = tokensSnapshot[i].cleanWord.length.coerceAtLeast(3)
                val baseMs = (180L + wordLen * 44L)
                val adjustedMs = (baseMs / currentSpeed).toLong().coerceIn(140L, 750L)
                delay(adjustedMs)
            }
        }
    }

    fun stopSpeaking() {
        loopDelayJob?.cancel()
        fallbackHighlightJob?.cancel()
        activeUtteranceId = ""
        tts?.stop()
        _isSpeaking.value = false
        _activeWordIndex.value = -1
    }

    fun clearEvaluation() {
        _evaluation.value = null
        _spokenText.value = ""
        _partialText.value = ""
        _speechError.value = null
    }

    fun startListening(
        targetSentence: String,
        accent: SpeechAccent = SpeechAccent.US,
        onEvaluated: (ShadowingEvaluation) -> Unit = {}
    ) {
        stopSpeaking()
        stopListening()
        _speechError.value = null
        _partialText.value = ""

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _speechError.value = "خدمة التعرف على الصوت غير متاحة على هذا الجهاز."
            return
        }

        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        speechRecognizer = recognizer
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _isListening.value = true
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                _isListening.value = false
            }

            override fun onError(error: Int) {
                _isListening.value = false
                _speechError.value = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "لم أتمكن من تمييز الكلمات بوضوح، حاول النطق مرة أخرى."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "لم يُلتقط صوت. اضغط زر التسجيل واقرأ الجملة بصوت واضح."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "يلزم منح إذن الميكروفون للتدريب الصوتي."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "حدثت مشكلة بالشبكة أثناء تحليل الصوت. حاول مجدداً."
                    else -> "تعذّر تسجيل الصوت (رمز $error). حاول مرة أخرى."
                }
            }

            override fun onResults(results: Bundle?) {
                _isListening.value = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val best = matches.firstOrNull().orEmpty().trim()
                if (best.isBlank()) {
                    _speechError.value = "لم يُلتقط نص واضح، جرّب إعادة النطق."
                    return
                }
                _spokenText.value = best
                _partialText.value = ""
                val eval = evaluateShadowing(targetSentence, best)
                _evaluation.value = eval
                onEvaluated(eval)
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (partial.isNotBlank()) {
                    _partialText.value = partial
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val langTag = if (accent == SpeechAccent.UK) "en-GB" else "en-US"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        }
        _isListening.value = true
        recognizer.startListening(intent)
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            Log.w(DEEP_SHADOW_TAG, "Error stopping recognizer: ${e.message}")
        } finally {
            speechRecognizer = null
            _isListening.value = false
        }
    }

    fun destroy() {
        stopSpeaking()
        stopListening()
        tts?.shutdown()
        tts = null
        ttsReady = false
        scope.cancel()
    }

    companion object {
        fun tokenizeSentence(sentence: String): List<ShadowingWordToken> {
            val tokens = mutableListOf<ShadowingWordToken>()
            val regex = Regex("\\S+")
            regex.findAll(sentence).forEach { match ->
                val raw = match.value
                val clean = raw.lowercase(Locale.US).replace(Regex("[^a-z0-9']"), "")
                tokens.add(
                    ShadowingWordToken(
                        displayText = raw,
                        cleanWord = clean,
                        startIndex = match.range.first,
                        endIndex = match.range.last + 1
                    )
                )
            }
            return tokens
        }

        fun evaluateShadowing(targetSentence: String, spokenTranscript: String): ShadowingEvaluation {
            val targetTokens = tokenizeSentence(targetSentence)
            val spokenWords = spokenTranscript.lowercase(Locale.US)
                .replace(Regex("[^a-z0-9'\\s]"), " ")
                .split(Regex("\\s+"))
                .filter { it.isNotBlank() }

            if (targetTokens.isEmpty()) {
                return ShadowingEvaluation(spokenTranscript, 0, 0, 0, emptyList())
            }

            val wordResults = targetTokens.map { token ->
                val clean = token.cleanWord
                val isMatched = if (clean.isBlank()) {
                    true
                } else {
                    spokenWords.any { sp -> isWordMatch(clean, sp) }
                }
                ShadowingWordMatch(
                    displayWord = token.displayText,
                    cleanWord = clean,
                    matched = isMatched
                )
            }

            val scoreable = wordResults.filter { it.cleanWord.isNotBlank() }
            val matchedCount = scoreable.count { it.matched }
            val totalCount = scoreable.size.coerceAtLeast(1)
            val pct = ((matchedCount.toFloat() / totalCount.toFloat()) * 100f)
                .toInt()
                .coerceIn(0, 100)

            return ShadowingEvaluation(
                spokenText = spokenTranscript,
                accuracyPercent = pct,
                matchedCount = matchedCount,
                totalCount = totalCount,
                wordResults = wordResults
            )
        }

        private fun isWordMatch(target: String, spoken: String): Boolean {
            if (target == spoken) return true
            if (target.length >= 4 && spoken.length >= 4 && abs(target.length - spoken.length) <= 1) {
                return levenshtein(target, spoken) <= 1
            }
            return false
        }

        private fun levenshtein(a: String, b: String): Int {
            val dp = IntArray(b.length + 1) { it }
            for (i in 1..a.length) {
                var prev = i - 1
                dp[0] = i
                for (j in 1..b.length) {
                    val temp = dp[j]
                    val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                    dp[j] = minOf(dp[j] + 1, dp[j - 1] + 1, prev + cost)
                    prev = temp
                }
            }
            return dp[b.length]
        }
    }
}
