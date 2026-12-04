package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

private const val AI_TAG = "AiTutorRepository"
private const val MODEL_NAME = "gemini-3.8-flash"
private const val AI_TIMEOUT_MS = 65_000L

data class FahhemniAiBreakdown(
    val whyItWorksArabic: String,
    val commonMistakesArabic: String,
    val examples: List<String>,
    val engineLabel: String = "Gemini AI"
)

data class VoiceCoachEvaluation(
    val reply: String,
    val hasMistakes: Boolean,
    val correctedSentence: String,
    val explanationArabic: String,
    val phoneticTipArabic: String
)

data class GeoAiAnalysisResult(
    val summaryAr: String,
    val summaryEn: String,
    val keyFormulas: String,
    val fullAnalysis: String,
    val extractedTerms: List<ExtractedVocabInput>
)

data class ChunkVocabExtractionResult(
    val summaryAr: String,
    val summaryEn: String,
    val words: List<ExtractedVocabInput>
)

data class GeneratedAiFeatureSpec(
    val titleAr: String,
    val titleEn: String,
    val descriptionAr: String,
    val iconEmoji: String,
    val category: String,
    val htmlBundle: String
)

class AiTutorRepository {

    private val roleplaySchema by lazy {
        Schema.obj(
            properties = mapOf(
                "reply" to Schema.string(description = "1 to 3 friendly, natural conversational sentences in English."),
                "correction" to Schema.string(description = "Gentle grammar or phrasing improvement in English, or empty if accurate.", nullable = true),
                "arabicTip" to Schema.string(description = "Concise, encouraging coaching tip in Arabic.")
            ),
            optionalProperties = listOf("correction")
        )
    }

    private val voiceCoachSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "reply" to Schema.string(description = "Natural conversational reply continuing the dialogue in English."),
                "hasMistakes" to Schema.boolean(description = "True if grammar, word choice, or phrasing can be improved."),
                "correctedSentence" to Schema.string(description = "Grammatically accurate, natural native phrasing of the user's message."),
                "explanationArabic" to Schema.string(description = "Clear, concise Arabic explanation of what was wrong and why the corrected version is better."),
                "phoneticTipArabic" to Schema.string(description = "Brief Arabic pronunciation tip for common Arabic-speaker slips (e.g. /p/ vs /b/, vowel length), or empty string if none.")
            )
        )
    }

    private val writingSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "score" to Schema.integer(description = "Writing quality score 0-100 calibrated to target CEFR level."),
                "correctedText" to Schema.string(description = "Polished English revision."),
                "feedbackArabic" to Schema.string(description = "Constructive feedback in Arabic.")
            )
        )
    }

    private val fahhemniSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "whyItWorksArabic" to Schema.string(description = "Clear, friendly Arabic explanation of why this English rule, word, or geological concept works."),
                "commonMistakesArabic" to Schema.string(description = "Common mistakes Arabic speakers make with this concept and how to avoid them."),
                "examples" to Schema.array(Schema.string(description = "Practical English example with brief Arabic translation."))
            )
        )
    }

    private val syntaxSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "segments" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "text" to Schema.string(description = "Exact phrase from the sentence."),
                            "role" to Schema.string(description = "One of: SUBJECT, VERB, OBJECT, PREPOSITIONAL, CLAUSE, MODIFIER."),
                            "explanationArabic" to Schema.string(description = "Short Arabic explanation of this part's grammatical role.")
                        )
                    )
                )
            )
        )
    }

    private val geoAnalysisSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "summaryAr" to Schema.string(description = "Structured Arabic summary (الأهداف، التراكيب/التكوينات، الطرق، النتائج)."),
                "summaryEn" to Schema.string(description = "Concise technical English summary."),
                "keyFormulas" to Schema.string(description = "Key equations or petrophysical/geophysical formulas used, separated by newlines."),
                "fullAnalysis" to Schema.string(description = "Detailed step-by-step bilingual solution/interpretation."),
                "extractedTerms" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "term_en" to Schema.string(description = "Specialized English geological/geophysical term."),
                            "term_ar" to Schema.string(description = "Accurate Arabic translation."),
                            "phonetic" to Schema.string(description = "IPA transcription."),
                            "domain" to Schema.string(description = "Domain such as Exploration Geophysics, Petrophysics & Well Logging, Structural & Petroleum, Mining & Economic Geology, Remote Sensing & GIS."),
                            "definition_en" to Schema.string(description = "Concise English definition."),
                            "explanation_ar" to Schema.string(description = "Clear Arabic explanation."),
                            "example_en" to Schema.string(description = "Practical technical example sentence.")
                        )
                    )
                )
            )
        )
    }

    private val vocabExtractionSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "summaryAr" to Schema.string(description = "Concise Arabic summary of the passage or video."),
                "summaryEn" to Schema.string(description = "Concise English summary."),
                "words" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "word" to Schema.string(description = "High-value English word or Geoscience term (no basic stop-words)."),
                            "phonetic" to Schema.string(description = "IPA transcription."),
                            "pos" to Schema.string(description = "Part of speech (noun, verb, adj, term)."),
                            "level" to Schema.string(description = "CEFR level A1, A2, B1, B2, C1, or C2."),
                            "arabic" to Schema.string(description = "Clear Arabic meaning."),
                            "definition_en" to Schema.string(description = "Short English definition."),
                            "example_sentence" to Schema.string(description = "Clear example sentence."),
                            "is_geoscience" to Schema.boolean(description = "True if this is a Geology, Geophysics, Petrophysics, Mining, or GIS term.")
                        )
                    )
                )
            )
        )
    }

    private val featureBuilderSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title_ar" to Schema.string(description = "Short Arabic title of the generated tool/mini-app."),
                "title_en" to Schema.string(description = "Short English title."),
                "description_ar" to Schema.string(description = "1-sentence Arabic description."),
                "icon_emoji" to Schema.string(description = "Single relevant emoji."),
                "category" to Schema.string(description = "Category: Learning, GeoPath, Game, Calculator, or Tracker."),
                "html_bundle" to Schema.string(description = "Complete self-contained single-file HTML5 + inline CSS + inline JS mobile-first interactive web app using FluentPathBridge.")
            )
        )
    }

    private fun jsonModel(schema: Schema) = Firebase.ai.generativeModel(
        modelName = MODEL_NAME,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
        }
    )

    private val plainTextModel by lazy {
        Firebase.ai.generativeModel(modelName = MODEL_NAME)
    }

    // Optional Instinct Custom API POST call (returns JSON string or null on failure -> automatic Gemini fallback!)
    private suspend fun callInstinctCustomApi(
        settings: AppSettings?,
        taskType: String,
        prompt: String
    ): String? = withContext(Dispatchers.IO) {
        if (settings == null || settings.instinctMode != InstinctMode.CUSTOM_API) return@withContext null
        val endpoint = settings.instinctEndpointUrl.trim()
        if (!endpoint.startsWith("http://") && !endpoint.startsWith("https://")) return@withContext null
        return@withContext try {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 9000
                readTimeout = 15000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                if (settings.instinctApiKey.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${settings.instinctApiKey.trim()}")
                }
            }
            val payload = JSONObject().apply {
                put("task", taskType)
                put("prompt", prompt)
            }.toString()
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload) }
            val code = conn.responseCode
            val text = if (code in 200..299) conn.inputStream.bufferedReader().use { it.readText() } else null
            conn.disconnect()
            text?.takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            Log.w(AI_TAG, "Instinct Custom API fallback to Gemini: ${e.message}")
            null
        }
    }

    suspend fun sendRoleplayTurn(
        message: String,
        scenario: String,
        level: CefrLevel,
        history: List<RoleplayMessage>,
        settings: AppSettings? = null
    ): Result<RoleplayEvaluation> {
        return try {
            val recentHistory = history.takeLast(6).joinToString("\n") { msg ->
                "${if (msg.fromUser) "Learner" else "Tutor"}: ${msg.text}"
            }
            val prompt = buildString {
                appendLine("You are FluentPath's friendly English & Geoscience career tutor conducting an interactive roleplay.")
                appendLine("Scenario: $scenario")
                appendLine("Learner CEFR Level: ${level.code} (${level.label})")
                if (recentHistory.isNotBlank()) {
                    appendLine("Recent conversation:")
                    appendLine(recentHistory)
                }
                appendLine("Learner's latest message: $message")
                appendLine("Respond naturally in character, gently correct mistakes if needed, and give a concise coaching tip in Arabic.")
            }

            // Try Instinct Custom API if configured; fall back cleanly to Gemini
            val instinctRaw = callInstinctCustomApi(settings, "roleplay", prompt)
            if (instinctRaw != null) {
                runCatching {
                    val obj = JSONObject(instinctRaw)
                    val reply = obj.optString("reply", obj.optString("response", "")).trim()
                    if (reply.isNotBlank()) {
                        return Result.success(
                            RoleplayEvaluation(
                                reply = reply,
                                correction = obj.optString("correction", "").takeIf { it.isNotBlank() && it != "null" },
                                arabicTip = obj.optString("arabicTip", "⚡ إجابة من خادم Instinct المخصص.")
                            )
                        )
                    }
                }
            }

            val response = withTimeout(AI_TIMEOUT_MS) { jsonModel(roleplaySchema).generateContent(prompt) }
            val json = JSONObject(response.text ?: return Result.failure(IllegalStateException("Empty AI response.")))
            val reply = json.optString("reply", "").trim()
            if (reply.isBlank()) return Result.failure(IllegalStateException("Empty AI reply."))
            val rawCorr = if (json.isNull("correction")) "" else json.optString("correction", "").trim()
            Result.success(
                RoleplayEvaluation(
                    reply = reply,
                    correction = rawCorr.takeIf { it.isNotBlank() && !it.equals("null", true) },
                    arabicTip = json.optString("arabicTip", "").ifBlank { "استمر في المحادثة! جملك تتحسن باستمرار." }
                )
            )
        } catch (e: TimeoutCancellationException) {
            Result.failure(Exception("AI tutor timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Roleplay failed", e)
            Result.failure(Exception(e.localizedMessage ?: "AI tutor request failed."))
        }
    }

    suspend fun sendVoiceConversationTurn(
        spokenText: String,
        scenario: String,
        level: CefrLevel,
        pronunciationScore: Int,
        lowConfidenceWords: List<String>,
        recentHistory: List<String>
    ): Result<VoiceCoachEvaluation> {
        return try {
            val prompt = buildString {
                appendLine("You are FluentPath's Interactive AI Voice Conversation & Pronunciation Coach for Arabic speakers.")
                appendLine("Scenario: $scenario | Learner Level: ${level.code}")
                appendLine("ASR Pronunciation Accuracy Estimate: $pronunciationScore%")
                if (lowConfidenceWords.isNotEmpty()) {
                    appendLine("Words with lower speech recognition confidence: ${lowConfidenceWords.joinToString(", ")}")
                }
                if (recentHistory.isNotEmpty()) {
                    appendLine("Recent dialogue:")
                    recentHistory.takeLast(6).forEach { appendLine(it) }
                }
                appendLine("Learner just spoke: \"$spokenText\"")
                appendLine("Return strict JSON with: reply (natural response continuing conversation), hasMistakes (boolean), correctedSentence (natural native version of what learner meant), explanationArabic (concise Arabic grammar/phrasing explanation), and phoneticTipArabic (brief Arabic tip for any pronunciation slip like /p/ vs /b/, /v/ vs /f/, silent letters, or vowel length).")
            }

            val response = withTimeout(AI_TIMEOUT_MS) { jsonModel(voiceCoachSchema).generateContent(prompt) }
            val json = JSONObject(response.text ?: return Result.failure(IllegalStateException("Empty response.")))
            Result.success(
                VoiceCoachEvaluation(
                    reply = json.optString("reply", "Great point! Tell me more about that.").trim(),
                    hasMistakes = json.optBoolean("hasMistakes", false),
                    correctedSentence = json.optString("correctedSentence", spokenText).trim().ifBlank { spokenText },
                    explanationArabic = json.optString("explanationArabic", "").trim(),
                    phoneticTipArabic = json.optString("phoneticTipArabic", "").trim()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Voice coach failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Voice Coach request failed."))
        }
    }

    suspend fun evaluateWriting(text: String, level: CefrLevel): Result<WritingEvaluation> {
        return try {
            val prompt = """
                You are an expert English writing coach for Arabic-speaking learners.
                Target CEFR Level: ${level.code} (${level.label}).
                Evaluate grammar, clarity, natural phrasing, vocabulary, and coherence.
                Learner's text:
                $text
            """.trimIndent()
            val response = withTimeout(AI_TIMEOUT_MS) { jsonModel(writingSchema).generateContent(prompt) }
            val json = JSONObject(response.text ?: return Result.failure(IllegalStateException("Empty response.")))
            Result.success(
                WritingEvaluation(
                    score = json.optInt("score", 75).coerceIn(0, 100),
                    correctedText = json.optString("correctedText", text).trim().ifBlank { text },
                    feedbackArabic = json.optString("feedbackArabic", "أحسنت! النص واضح ومفهوم.").trim()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Writing evaluation failed."))
        }
    }

    suspend fun explainConcept(
        topic: String,
        contextText: String,
        level: CefrLevel,
        settings: AppSettings? = null
    ): Result<FahhemniAiBreakdown> {
        return try {
            val prompt = buildString {
                appendLine("You are FluentPath's 'فهمني' (Explain to Me) bilingual tutor.")
                appendLine("Learner Level: ${level.code}")
                appendLine("Topic/Word/Term: $topic")
                if (contextText.isNotBlank()) appendLine("Context: $contextText")
                appendLine("Explain in clear, friendly Arabic why this rule/word/term works, highlight common mistakes Arabic speakers make, and give 3 practical English examples with brief Arabic meanings.")
            }

            val instinctRaw = callInstinctCustomApi(settings, "fahhemni", prompt)
            if (instinctRaw != null) {
                runCatching {
                    val obj = JSONObject(instinctRaw)
                    val why = obj.optString("whyItWorksArabic", obj.optString("response", "")).trim()
                    if (why.isNotBlank()) {
                        val exArr = obj.optJSONArray("examples")
                        val examples = if (exArr != null) (0 until exArr.length()).map { exArr.getString(it) } else emptyList()
                        return Result.success(
                            FahhemniAiBreakdown(
                                whyItWorksArabic = why,
                                commonMistakesArabic = obj.optString("commonMistakesArabic", ""),
                                examples = examples,
                                engineLabel = "Instinct Custom API"
                            )
                        )
                    }
                }
            }

            val response = withTimeout(AI_TIMEOUT_MS) { jsonModel(fahhemniSchema).generateContent(prompt) }
            val json = JSONObject(response.text ?: return Result.failure(IllegalStateException("Empty AI response.")))
            val exArr = json.optJSONArray("examples") ?: JSONArray()
            val examples = (0 until exArr.length()).map { exArr.getString(it) }.filter { it.isNotBlank() }
            Result.success(
                FahhemniAiBreakdown(
                    whyItWorksArabic = json.optString("whyItWorksArabic", "").trim(),
                    commonMistakesArabic = json.optString("commonMistakesArabic", "").trim(),
                    examples = examples,
                    engineLabel = "Gemini AI"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Failed to generate explanation."))
        }
    }

    suspend fun analyzeSentenceStructure(sentence: String): Result<List<SyntaxSegment>> {
        val trimmed = sentence.trim()
        if (trimmed.isBlank()) return Result.success(emptyList())
        return try {
            val prompt = """
                Break down this English sentence into sequential grammatical phrase segments for an Arabic learner.
                Label each segment with role: SUBJECT, VERB, OBJECT, PREPOSITIONAL, CLAUSE, or MODIFIER, and a brief Arabic explanation.
                Sentence: "$trimmed"
            """.trimIndent()
            val response = withTimeout(40_000L) { jsonModel(syntaxSchema).generateContent(prompt) }
            val json = JSONObject(response.text ?: return Result.success(LinguisticLabsData.analyzeSentenceLocally(trimmed)))
            val arr = json.optJSONArray("segments") ?: JSONArray()
            val segments = (0 until arr.length()).mapNotNull { i ->
                val obj = arr.getJSONObject(i)
                val t = obj.optString("text", "").trim()
                if (t.isBlank()) return@mapNotNull null
                val role = runCatching { SyntaxRole.valueOf(obj.optString("role", "MODIFIER").uppercase()) }
                    .getOrDefault(SyntaxRole.MODIFIER)
                SyntaxSegment(t, role, obj.optString("explanationArabic", "").trim())
            }
            Result.success(segments.ifEmpty { LinguisticLabsData.analyzeSentenceLocally(trimmed) })
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.success(LinguisticLabsData.analyzeSentenceLocally(trimmed))
        }
    }

    suspend fun analyzeGeoscienceContent(
        sourceTitle: String,
        questionOrText: String,
        bitmap: Bitmap? = null
    ): Result<GeoAiAnalysisResult> {
        return try {
            val sysPrompt = buildString {
                appendLine("You are GeoPath's Senior Geophysicist, Petrophysicist & Petroleum/Mining Geologist AI.")
                appendLine("Analyze the provided geological/geophysical document, well-log/seismic/rock image, or technical calculation problem.")
                appendLine("1. If it contains a geophysical/petrophysical calculation (Archie's equation, Bouguer/Free-Air anomaly, seismic velocity/depth, dip/strike, porosity/permeability), solve it step-by-step with exact units and Arabic + English explanation.")
                appendLine("2. If it is a PDF/LAS/CSV/report, summarize Objectives, Formations/Structures, Methods, and Key Findings.")
                appendLine("3. If an image is attached (well log, seismic section, rock, mineral, map), interpret visible curves, anomalies, lithology, or structures.")
                appendLine("4. ALWAYS extract 5 to 12 key specialized English geological/geophysical terms into the `extractedTerms` JSON array with accurate Arabic translations, IPA phonetics, domain, and examples.")
                appendLine("Source Title: $sourceTitle")
                if (questionOrText.isNotBlank()) {
                    appendLine("Input Content / Question:")
                    appendLine(questionOrText.take(6000))
                }
            }

            val inputContent = content {
                if (bitmap != null) image(bitmap)
                text(sysPrompt)
            }

            val response = withTimeout(AI_TIMEOUT_MS) { jsonModel(geoAnalysisSchema).generateContent(inputContent) }
            val json = JSONObject(response.text ?: return Result.failure(IllegalStateException("Empty Geo-AI response.")))
            val termsArr = json.optJSONArray("extractedTerms") ?: JSONArray()
            val extracted = (0 until termsArr.length()).mapNotNull { i ->
                val t = termsArr.getJSONObject(i)
                val en = t.optString("term_en", "").trim()
                val ar = t.optString("term_ar", "").trim()
                if (en.isBlank() || ar.isBlank()) return@mapNotNull null
                ExtractedVocabInput(
                    word = en,
                    phonetic = t.optString("phonetic", ""),
                    pos = "term",
                    level = "C1",
                    arabic = ar,
                    definitionEn = t.optString("definition_en", ""),
                    exampleSentence = t.optString("example_en", ""),
                    isGeoscience = true,
                    domain = t.optString("domain", "Exploration Geophysics")
                )
            }
            Result.success(
                GeoAiAnalysisResult(
                    summaryAr = json.optString("summaryAr", "").trim(),
                    summaryEn = json.optString("summaryEn", "").trim(),
                    keyFormulas = json.optString("keyFormulas", "").trim(),
                    fullAnalysis = json.optString("fullAnalysis", "").trim(),
                    extractedTerms = extracted
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Geo-AI analysis failed", e)
            Result.failure(Exception(e.localizedMessage ?: "Geo-AI analysis failed."))
        }
    }

    suspend fun answerGeoDocumentFollowUp(
        sourceTitle: String,
        previousAnalysis: String,
        followUpQuestion: String
    ): Result<String> {
        return try {
            val prompt = """
                You are GeoPath's Senior Geoscience AI Tutor.
                Document/Problem: $sourceTitle
                Previous Analysis Summary:
                ${previousAnalysis.take(3500)}

                User's follow-up question:
                $followUpQuestion

                Answer clearly in bilingual Arabic & English with formulas if needed.
            """.trimIndent()
            val res = withTimeout(45_000L) { plainTextModel.generateContent(prompt) }
            Result.success(res.text?.trim().orEmpty().ifBlank { "No answer returned." })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Follow-up failed."))
        }
    }

    suspend fun extractVocabularyFromChunk(
        sourceTitle: String,
        chunkText: String,
        preferGeoscience: Boolean
    ): Result<ChunkVocabExtractionResult> {
        return try {
            val prompt = buildString {
                appendLine("You are FluentPath's Knowledge Ingestion & Vocabulary Extractor.")
                appendLine("Source: $sourceTitle")
                appendLine("Category preference: ${if (preferGeoscience) "Geology & Geophysics" else "General & Academic English"}")
                appendLine("1. Provide a concise bilingual summary (summaryAr, summaryEn).")
                appendLine("2. Extract 6 to 12 high-value English vocabulary words or technical Geoscience terms from the text. Filter out basic stop-words (the, and, is, very, etc.).")
                appendLine("3. For each item return word, phonetic (IPA), pos, level (A1-C2), arabic, definition_en, example_sentence, and is_geoscience (boolean).")
                appendLine("Text:")
                appendLine(chunkText.take(3800))
            }
            val response = withTimeout(AI_TIMEOUT_MS) { jsonModel(vocabExtractionSchema).generateContent(prompt) }
            val json = JSONObject(response.text ?: return Result.failure(IllegalStateException("Empty extraction response.")))
            val arr = json.optJSONArray("words") ?: JSONArray()
            val words = (0 until arr.length()).mapNotNull { i ->
                val obj = arr.getJSONObject(i)
                val w = obj.optString("word", "").trim()
                val ar = obj.optString("arabic", "").trim()
                if (w.isBlank() || ar.isBlank()) return@mapNotNull null
                ExtractedVocabInput(
                    word = w,
                    phonetic = obj.optString("phonetic", ""),
                    pos = obj.optString("pos", "vocab"),
                    level = obj.optString("level", "B2"),
                    arabic = ar,
                    definitionEn = obj.optString("definition_en", ""),
                    exampleSentence = obj.optString("example_sentence", ""),
                    isGeoscience = obj.optBoolean("is_geoscience", preferGeoscience),
                    domain = if (preferGeoscience) "Exploration Geophysics" else "General"
                )
            }
            Result.success(
                ChunkVocabExtractionResult(
                    summaryAr = json.optString("summaryAr", "").trim(),
                    summaryEn = json.optString("summaryEn", "").trim(),
                    words = words
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Vocabulary extraction failed."))
        }
    }

    suspend fun generateOrRefineCustomFeature(
        userRequest: String,
        existingHtml: String? = null,
        isDarkTheme: Boolean = false,
        primaryHex: String = "#0284C7",
        backgroundHex: String = "#F0F9FF",
        isArabicUi: Boolean = true
    ): Result<GeneratedAiFeatureSpec> {
        return try {
            val prompt = buildString {
                appendLine("You are FluentPath's Live AI Feature Builder Studio.")
                appendLine("Generate a complete, single-file, responsive, mobile-first HTML5 mini-app (with inline <style> and inline <script>) that works 100% OFFLINE inside an Android WebView (no external CDN scripts/fonts).")
                appendLine("Theme styling: primary=$primaryHex, background=$backgroundHex, darkMode=$isDarkTheme, UI direction=${if (isArabicUi) "RTL for Arabic labels, LTR dir='ltr' for English sentences/formulas" else "LTR"}.")
                appendLine("Available native Android JavaScript bridge (`window.FluentPathBridge` — always guard with `if (window.FluentPathBridge)`):")
                appendLine("  - FluentPathBridge.speak(text, 'US'|'UK') — offline pronunciation")
                appendLine("  - FluentPathBridge.saveWord(word, arabic, phonetic) — saves word to user's bookmarks")
                appendLine("  - FluentPathBridge.addXp(amount) — awards real FluentPath XP")
                appendLine("  - FluentPathBridge.openFahhemni(topic) — opens native Fahhemni helper sheet")
                appendLine("  - FluentPathBridge.saveModuleData(jsonString) — persists module state offline in SQLite")
                appendLine("  - FluentPathBridge.loadModuleData() — returns previously saved JSON string")
                appendLine("Design clean rounded cards, touch-friendly 48px buttons, instant visual feedback, and persist user state using loadModuleData/saveModuleData.")
                if (!existingHtml.isNullOrBlank()) {
                    appendLine("REFINE the existing feature HTML below according to the user's follow-up instruction:")
                    appendLine("User refinement request: $userRequest")
                    appendLine("Existing HTML:")
                    appendLine(existingHtml.take(8000))
                } else {
                    appendLine("Build this new feature: $userRequest")
                }
            }
            val response = withTimeout(AI_TIMEOUT_MS) { jsonModel(featureBuilderSchema).generateContent(prompt) }
            val json = JSONObject(response.text ?: return Result.failure(IllegalStateException("Empty feature response.")))
            val html = json.optString("html_bundle", "").trim()
            if (html.isBlank()) return Result.failure(IllegalStateException("Generated HTML bundle was empty."))
            Result.success(
                GeneratedAiFeatureSpec(
                    titleAr = json.optString("title_ar", "أداة مخصصة").trim(),
                    titleEn = json.optString("title_en", "Custom Tool").trim(),
                    descriptionAr = json.optString("description_ar", "").trim(),
                    iconEmoji = json.optString("icon_emoji", "✨").trim().take(4),
                    category = json.optString("category", "Learning").trim(),
                    htmlBundle = html
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Failed to generate feature."))
        }
    }

    private val microLessonSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "titleAr" to Schema.string(description = "Arabic micro-lesson title."),
                "titleEn" to Schema.string(description = "English micro-lesson title."),
                "explanationAr" to Schema.string(description = "Clear, friendly Arabic lesson explaining the user's difficult words/mistakes."),
                "examples" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "en" to Schema.string(),
                            "ar" to Schema.string()
                        )
                    )
                ),
                "quiz" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "question" to Schema.string(),
                            "options" to Schema.array(Schema.string()),
                            "answerIndex" to Schema.integer(),
                            "arabicExplanation" to Schema.string()
                        )
                    )
                )
            )
        )
    }

    private val chapterQuizSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "questions" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "question" to Schema.string(description = "Comprehension question in English based on the chapter."),
                            "options" to Schema.array(Schema.string(description = "4 multiple-choice options.")),
                            "answerIndex" to Schema.integer(description = "Zero-based index of the correct option (0-3)."),
                            "arabicExplanation" to Schema.string(description = "Short Arabic explanation of why the answer is correct.")
                        )
                    )
                )
            )
        )
    }

    private val smartActionSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "resultType" to Schema.enumeration(
                    values = listOf(
                        "CUSTOM_FLASHCARDS",
                        "INTERACTIVE_QUIZ",
                        "AUDIO_STORY",
                        "STUDY_PLAN",
                        "ROLEPLAY_SCENARIO",
                        "APP_ACTION"
                    ),
                    description = "Select the single best action type matching the user's request."
                ),
                "titleAr" to Schema.string(description = "Clear Arabic title for the generated item or action."),
                "titleEn" to Schema.string(description = "Clear English title."),
                "summaryAr" to Schema.string(description = "Short Arabic explanation of what was created or executed."),
                "flashcards" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "word" to Schema.string(),
                            "phonetic" to Schema.string(),
                            "arabicMeaning" to Schema.string(),
                            "exampleEn" to Schema.string()
                        )
                    )
                ),
                "quizQuestions" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "question" to Schema.string(),
                            "options" to Schema.array(Schema.string()),
                            "answerIndex" to Schema.integer(),
                            "arabicExplanation" to Schema.string()
                        )
                    )
                ),
                "storyContentEn" to Schema.string(description = "Full English story or article (~200-350 words) when resultType is AUDIO_STORY."),
                "storyLevel" to Schema.string(description = "CEFR level A1-C2."),
                "studyPlanDays" to Schema.array(
                    Schema.obj(
                        properties = mapOf(
                            "dayTitle" to Schema.string(),
                            "tasks" to Schema.array(Schema.string())
                        )
                    )
                ),
                "roleplayTitleEn" to Schema.string(description = "Roleplay scenario English title."),
                "roleplayTitleAr" to Schema.string(description = "Roleplay scenario Arabic title."),
                "roleplayStarterEn" to Schema.string(description = "First AI greeting sentence to start the conversation."),
                "appActionCommand" to Schema.string(
                    description = "For APP_ACTION only: one of SET_DARK_MODE, SET_LIGHT_MODE, INCREASE_FONT, DECREASE_FONT, SET_SPEED_SLOW, SET_SPEED_NORMAL, SET_SPEED_FAST, ENABLE_ATKINSON_FONT, ENABLE_SILENT_MODE, DISABLE_SILENT_MODE, ENABLE_CONTINUOUS_LISTENING."
                )
            ),
            optionalProperties = listOf(
                "flashcards",
                "quizQuestions",
                "storyContentEn",
                "storyLevel",
                "studyPlanDays",
                "roleplayTitleEn",
                "roleplayTitleAr",
                "roleplayStarterEn",
                "appActionCommand"
            )
        )
    }

    suspend fun generateMicroLessonFromHardWords(
        hardWords: List<String>,
        level: CefrLevel
    ): Result<JSONObject> {
        return try {
            val wordsText = hardWords.ifEmpty { listOf("resilience", "hypothesis", "negotiate", "breakthrough") }
                .joinToString(", ")
            val prompt = """
                You are an expert English tutor for Arabic learners (target CEFR level: ${level.code}).
                The learner struggled with these words/mistakes: $wordsText.
                Create a focused, memorable micro-lesson in Arabic explaining how to master and remember them,
                with 3 natural bilingual examples and 3 multiple-choice quiz questions.
            """.trimIndent()
            val response = withTimeout(AI_TIMEOUT_MS) { jsonModel(microLessonSchema).generateContent(prompt) }
            val raw = response.text ?: return Result.failure(IllegalStateException("Empty micro-lesson response"))
            Result.success(JSONObject(raw))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun summarizeBookChapterArabic(
        chapterTitle: String,
        chapterText: String
    ): Result<String> {
        return try {
            val prompt = """
                لخّص الفصل التالي من الكتاب باللغة العربية الفصحى الواضحة والمنظمة في نقاط رئيسية (5-7 نقاط)، مع إبراز أهم 5 مفردات إنجليزية وردت في الفصل وترجمتها.
                عنوان الفصل: $chapterTitle
                النص:
                ${chapterText.take(6500)}
            """.trimIndent()
            val response = withTimeout(AI_TIMEOUT_MS) { plainTextModel.generateContent(prompt) }
            val text = response.text?.trim().orEmpty()
            if (text.isBlank()) Result.failure(IllegalStateException("Empty chapter summary"))
            else Result.success(text)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generateChapterQuiz(
        chapterTitle: String,
        chapterText: String
    ): Result<List<QuizQuestion>> {
        return try {
            val prompt = """
                Generate EXACTLY 5 multiple-choice reading comprehension questions (with 4 options each) testing understanding of this book chapter.
                Provide a brief Arabic explanation for every answer.
                Chapter Title: $chapterTitle
                Chapter Text:
                ${chapterText.take(6500)}
            """.trimIndent()
            val response = withTimeout(AI_TIMEOUT_MS) { jsonModel(chapterQuizSchema).generateContent(prompt) }
            val raw = response.text ?: return Result.failure(IllegalStateException("Empty chapter quiz"))
            val arr = JSONObject(raw).optJSONArray("questions") ?: JSONArray()
            val questions = (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val optArr = o.optJSONArray("options") ?: JSONArray()
                val opts = (0 until optArr.length()).map { optArr.getString(it) }
                QuizQuestion(
                    question = o.optString("question"),
                    options = opts,
                    answerIndex = o.optInt("answerIndex", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0)),
                    arabicExplanation = o.optString("arabicExplanation")
                )
            }
            Result.success(questions)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun executeSmartRequest(
        userPrompt: String,
        level: CefrLevel
    ): Result<JSONObject> {
        return try {
            val prompt = """
                You are FluentPath's In-App AI Smart Studio & Action Engine for an Arabic-speaking learner (CEFR ${level.code}).
                Analyze the user's natural-language request (Arabic or English) and route it to EXACTLY ONE resultType:
                - APP_ACTION: when the user asks to change app settings (dark mode, light mode, font size, speech speed 0.75x/1x/1.25x, Atkinson font, silent no-mic mode, continuous listening).
                - CUSTOM_FLASHCARDS: when the user asks for vocabulary cards, words, phrases, or grammar cards (generate 6-10 rich flashcards).
                - INTERACTIVE_QUIZ: when the user asks for a test, quiz, exercise, or error correction drill (generate 5 multiple-choice questions).
                - AUDIO_STORY: when the user asks for a story, reading passage, essay, or knowledge article to listen to (write 220-320 words in clean English sentences in storyContentEn).
                - STUDY_PLAN: when the user asks for a study schedule, roadmap, or daily plan (generate 5-7 structured days with actionable tasks in studyPlanDays).
                - ROLEPLAY_SCENARIO: when the user asks to practice a conversation, interview, or dialogue scenario (fill roleplayTitleEn, roleplayTitleAr, roleplayStarterEn).

                User request: $userPrompt
            """.trimIndent()
            val response = withTimeout(AI_TIMEOUT_MS) { jsonModel(smartActionSchema).generateContent(prompt) }
            val raw = response.text ?: return Result.failure(IllegalStateException("Empty Smart Action Engine response"))
            Result.success(JSONObject(raw))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
