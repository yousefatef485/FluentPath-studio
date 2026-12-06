package com.example.data
import com.example.data.VaultDatabaseManager

import android.graphics.Bitmap
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

private const val AI_TAG = "AiTutorRepository"

data class FahhemniAiBreakdown(
    val whyItWorksArabic: String,
    val commonMistakesArabic: String,
    val examples: List<String>,
    val engineLabel: String = "المحلّل المحلي (Offline)"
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

/**
 * 100% Offline-first Smart Linguistic & Geoscience Coach Repository.
 * Zero Firebase / cloud AI SDK dependencies — works cleanly offline with rule-based
 * coaching, local syntax analysis, local quiz/flashcard generation, and optional
 * user-configured Instinct Custom API support.
 */
class AiTutorRepository {

    private suspend fun callInstinctCustomApi(
        settings: AppSettings?,
        taskType: String,
        prompt: String
    ): String? = withContext(Dispatchers.IO) {
        if (settings == null || settings.instinctMode != InstinctMode.CUSTOM_API) return@withContext null
        val endpoint = settings.instinctEndpointUrl.trim()
        if (!endpoint.startsWith("https://") && !endpoint.startsWith("https://")) return@withContext null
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
            Log.w(AI_TAG, "Instinct Custom API skipped: ${e.message}")
            null
        }
    }

    suspend fun sendRoleplayTurn(
        message: String,
        scenario: String,
        level: CefrLevel,
        history: List<RoleplayMessage>,
        settings: AppSettings? = null
    ): Result<RoleplayEvaluation> = withContext(Dispatchers.IO) {
        try {
            val instinctRaw = callInstinctCustomApi(
                settings,
                "roleplay",
                "Scenario: $scenario | Level: ${level.code} | Message: $message"
            )
            if (instinctRaw != null) {
                runCatching {
                    val obj = JSONObject(instinctRaw)
                    val reply = obj.optString("reply", obj.optString("response", "")).trim()
                    if (reply.isNotBlank()) {
                        return@withContext Result.success(
                            RoleplayEvaluation(
                                reply = reply,
                                correction = obj.optString("correction", "").takeIf { it.isNotBlank() && it != "null" },
                                arabicTip = obj.optString("arabicTip", "⚡ إجابة من خادم Instinct المخصص.")
                            )
                        )
                    }
                }
            }

            val polished = polishEnglishSentence(message)
            val hasCorrection = !polished.equals(message.trim(), ignoreCase = false)
            val turnIndex = history.size
            val reply = when {
                scenario.contains("Interview", true) -> when (turnIndex % 3) {
                    0 -> "Thank you for sharing that. Could you tell me about a challenging project you completed recently?"
                    1 -> "That sounds impressive. How do you handle tight deadlines and teamwork under pressure?"
                    else -> "Excellent point! What technical or language skills are you currently focusing on improving?"
                }
                scenario.contains("Travel", true) || scenario.contains("Airport", true) -> when (turnIndex % 3) {
                    0 -> "Welcome! May I see your passport and boarding pass, please? Would you prefer a window or aisle seat?"
                    1 -> "Everything is confirmed. Your departure gate is B12—do you have any luggage to check in today?"
                    else -> "Have a safe and pleasant journey! Please let me know if you need directions to the lounge."
                }
                scenario.contains("Geo", true) || scenario.contains("Field", true) -> when (turnIndex % 3) {
                    0 -> "Interesting geological observation. What lithology and structural dip did you record at the outcrop?"
                    1 -> "Good interpretation! How do the well-log porosity and resistivity readings support that formation?"
                    else -> "Solid field report. Let's verify the stratigraphic correlation with the seismic horizon next."
                }
                else -> when (turnIndex % 3) {
                    0 -> "That is a very clear response! Can you give me one more detail or example about that?"
                    1 -> "I see what you mean. How would you explain this idea to a colleague or friend?"
                    else -> "Great job keeping the conversation flowing! What would you like to discuss next in '$scenario'?"
                }
            }

            val tip = if (hasCorrection) {
                "ممتاز! لاحظ التحسين البسيط في الصياغة أو علامات الترقيم أعلاه لمستوى ${level.code}."
            } else {
                "أحسنت! جملتك واضحة ومنظمة (وضع التدريب المحلي بدون إنترنت)."
            }

            Result.success(
                RoleplayEvaluation(
                    reply = reply,
                    correction = if (hasCorrection) polished else null,
                    arabicTip = tip
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendVoiceConversationTurn(
        spokenText: String,
        scenario: String,
        level: CefrLevel,
        pronunciationScore: Int,
        lowConfidenceWords: List<String>,
        recentHistory: List<String>
    ): Result<VoiceCoachEvaluation> = withContext(Dispatchers.IO) {
        try {
            val polished = polishEnglishSentence(spokenText)
            val hasMistakes = !polished.equals(spokenText.trim(), ignoreCase = true) || pronunciationScore < 80
            val phoneticTip = if (lowConfidenceWords.isNotEmpty()) {
                "ركّز على وضوح نطق الكلمات التالية ببطء: ${lowConfidenceWords.take(4).joinToString("، ")}."
            } else {
                "نطقك واضح ومتزن! جرّب ربط الكلمات بسلاسة مع التشديد على المقاطع الرئيسية."
            }
            val explanation = when {
                pronunciationScore >= 85 -> "أداء صوتي ممتاز (${pronunciationScore}%)! استمر في التحدث بثقة في سيناريو $scenario."
                pronunciationScore >= 65 -> "أداء جيد (${pronunciationScore}%) لمستوى ${level.code}. أعد نطق الجملة المصححة مرة أخرى لتعزيز الطلاقة."
                else -> "بداية رائعة! جرّب استخدام زر التظليل الصوتي (Shadowing) لتكرار الجملة ببطء ووضوح."
            }
            val reply = when (recentHistory.size % 3) {
                0 -> "I heard you clearly! Tell me a bit more about your thoughts on $scenario."
                1 -> "Nice expression! Can you expand on that with one practical example?"
                else -> "Great speaking practice! How would you summarize your main point in one sentence?"
            }

            Result.success(
                VoiceCoachEvaluation(
                    reply = reply,
                    hasMistakes = hasMistakes,
                    correctedSentence = polished,
                    explanationArabic = explanation,
                    phoneticTipArabic = phoneticTip
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun evaluateWriting(text: String, level: CefrLevel): Result<WritingEvaluation> =
        withContext(Dispatchers.IO) {
            try {
                val trimmed = text.trim()
                val words = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
                val sentences = trimmed.split(Regex("[.!?]+")).filter { it.isNotBlank() }
                val corrected = polishEnglishSentence(trimmed)

                var score = 70
                if (words.size >= 15) score += 10
                if (words.size >= 35) score += 6
                if (sentences.size >= 2) score += 5
                if (trimmed.firstOrNull()?.isUpperCase() == true) score += 3
                if (trimmed.endsWith(".") || trimmed.endsWith("!") || trimmed.endsWith("?")) score += 3
                if (Regex("\\b(however|therefore|although|because|moreover|consequently)\\b", RegexOption.IGNORE_CASE).containsMatchIn(trimmed)) {
                    score += 5
                }
                if (Regex("\\bi\\b").containsMatchIn(trimmed)) score -= 5
                score = score.coerceIn(45, 96)

                val feedback = buildString {
                    append("تقييم محلي فوري لمستوى ${level.code}: ")
                    append("عدد الكلمات ${words.size} في ${sentences.size.coerceAtLeast(1)} جملة. ")
                    if (Regex("\\bi\\b").containsMatchIn(trimmed)) {
                        append("تذكّر كتابة الضمير (I) بحرف كبير دائماً. ")
                    }
                    if (!trimmed.endsWith(".") && !trimmed.endsWith("!") && !trimmed.endsWith("?")) {
                        append("أضف علامة ترقيم في نهاية الجملة. ")
                    }
                    if (words.size < 15) {
                        append("جرّب توسيع الفقرة باستخدام روابط مثل because / however لرفع درجتك.")
                    } else {
                        append("أحسنت في بناء الفقرة! قارن نصك بالنسخة المنقحة أعلاه.")
                    }
                }

                Result.success(
                    WritingEvaluation(
                        score = score,
                        correctedText = corrected,
                        feedbackArabic = feedback
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun explainConcept(
        topic: String,
        contextText: String,
        level: CefrLevel,
        settings: AppSettings? = null
    ): Result<FahhemniAiBreakdown> = withContext(Dispatchers.IO) {
        try {
            val instinctRaw = callInstinctCustomApi(
                settings,
                "fahhemni",
                "Topic: $topic | Level: ${level.code} | Context: $contextText"
            )
            if (instinctRaw != null) {
                runCatching {
                    val obj = JSONObject(instinctRaw)
                    val why = obj.optString("whyItWorksArabic", obj.optString("response", "")).trim()
                    if (why.isNotBlank()) {
                        val exArr = obj.optJSONArray("examples")
                        val examples = if (exArr != null) (0 until exArr.length()).map { exArr.getString(it) } else emptyList()
                        return@withContext Result.success(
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

            val cleanTopic = topic.trim().ifBlank { "English Concept" }
            val whyAr = buildString {
                append("المصطلح أو القاعدة «$cleanTopic» تُستخدم بشكل شائع في مستوى ${level.code}. ")
                if (contextText.isNotBlank()) {
                    append("في هذا السياق، يساعد فهم الكلمة داخل الجملة الكاملة على تثبيت معناها الدقيق وطريقة ربطها بالفعل والفاعل.")
                } else {
                    append("يُنصح بحفظها داخل جملة عملية كاملة وتكرار نطقها بصوت عالٍ لربطها بالذاكرة السمعية.")
                }
            }
            val mistakesAr = "من الأخطاء الشائعة ترجمة «$cleanTopic» حرفياً كلمةً بكلمة بدلاً من فهم معناها الوظيفي داخل الجملة، أو نسيان حرف الجر المصاحب لها."
            val examples = listOf(
                "We use \"$cleanTopic\" naturally in everyday academic and professional English. — نستخدم هذا التعبير بسلاسة في الإنجليزية الأكاديمية والعملية.",
                "Pay attention to the stress and pronunciation of \"$cleanTopic\". — انتبه للتشديد الصوتي ونطق الكلمة بدقة.",
                "Try writing one personal sentence using \"$cleanTopic\" today. — جرّب كتابة جملة شخصية تستخدم فيها هذا المصطلح اليوم."
            )

            Result.success(
                FahhemniAiBreakdown(
                    whyItWorksArabic = whyAr,
                    commonMistakesArabic = mistakesAr,
                    examples = examples,
                    engineLabel = "المحلّل المحلي (Offline)"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun analyzeSentenceStructure(sentence: String): Result<List<SyntaxSegment>> =
        withContext(Dispatchers.IO) {
            val trimmed = sentence.trim()
            if (trimmed.isBlank()) return@withContext Result.success(emptyList())
            Result.success(LinguisticLabsData.analyzeSentenceLocally(trimmed))
        }

    suspend fun analyzeGeoscienceContent(
        sourceTitle: String,
        questionOrText: String,
        @Suppress("UNUSED_PARAMETER") bitmap: Bitmap? = null
    ): Result<GeoAiAnalysisResult> = withContext(Dispatchers.IO) {
        try {
            val text = questionOrText.trim()
            val extracted = extractGeoTermsLocally(text)
            val formulas = buildString {
                if (text.contains("archie", true) || text.contains("sw", true) || text.contains("porosity", true)) {
                    appendLine("Archie's Equation: Sw^n = (a * Rw) / (Phi^m * Rt)")
                }
                if (text.contains("bouguer", true) || text.contains("gravity", true)) {
                    appendLine("Bouguer Anomaly: ΔgB = g_obs - g_n + 0.3086h - 0.0419ρh")
                }
                if (text.contains("seismic", true) || text.contains("velocity", true) || text.contains("snell", true)) {
                    appendLine("Snell's Law: sin(θ1)/V1 = sin(θ2)/V2 | Depth Z = (V * TWT) / 2")
                }
                if (isEmpty()) {
                    appendLine("Porosity: φ = (ρ_ma - ρ_b) / (ρ_ma - ρ_fl)")
                    appendLine("Darcy's Law: Q = -(k * A / μ) * (ΔP / ΔL)")
                }
            }.trim()

            Result.success(
                GeoAiAnalysisResult(
                    summaryAr = "تم تحليل محتوى «$sourceTitle» محلياً بدون إنترنت، مع استخراج أهم المصطلحات الجيولوجية والمعادلات البتروفيزيائية المرتبطة.",
                    summaryEn = "Local offline geoscience analysis completed for \"$sourceTitle\" (${extracted.size} key technical terms identified).",
                    keyFormulas = formulas,
                    fullAnalysis = buildString {
                        appendLine("📌 المصدر: $sourceTitle")
                        if (text.isNotBlank()) {
                            appendLine("\nملخص النص المدخل:")
                            appendLine(text.take(600))
                        }
                        appendLine("\nالمعادلات المرجعية المقترحة:")
                        appendLine(formulas)
                    }.trim(),
                    extractedTerms = extracted
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun answerGeoDocumentFollowUp(
        sourceTitle: String,
        previousAnalysis: String,
        followUpQuestion: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val answer = buildString {
            appendLine("📘 إجابة مرجعية محلية حول «$sourceTitle»:")
            appendLine("سؤالك: $followUpQuestion")
            appendLine()
            appendLine("بناءً على التحليل السابق، تحقّق من الوحدات القياسية (SI أو الحقلية) واربط الخواص الفيزيائية (المسامية، النفاذية، المقاومية، السرعة السيزمية) بالصخارية السائدة في التكوين.")
            if (previousAnalysis.isNotBlank()) {
                appendLine("\nمقتطف ذو صلة من التحليل:")
                appendLine(previousAnalysis.take(280))
            }
        }
        Result.success(answer.trim())
    }

    suspend fun extractVocabularyFromChunk(
        sourceTitle: String,
        chunkText: String,
        preferGeoscience: Boolean
    ): Result<ChunkVocabExtractionResult> = withContext(Dispatchers.IO) {
        try {
            val stopWords = setOf(
                "the", "and", "that", "have", "for", "not", "with", "you", "this", "but",
                "from", "they", "which", "would", "there", "their", "what", "about", "when",
                "make", "like", "time", "just", "know", "take", "into", "year", "your", "some",
                "could", "them", "other", "than", "then", "look", "only", "come", "over", "also"
            )
            val candidates = Regex("[A-Za-z]{5,}")
                .findAll(chunkText)
                .map { it.value.lowercase(Locale.US) }
                .filter { it !in stopWords }
                .distinct()
                .take(8)
                .toList()

            val words = candidates.map { w ->
                ExtractedVocabInput(
                    word = w.replaceFirstChar { it.uppercase() },
                    phonetic = "/$w/",
                    pos = if (preferGeoscience) "term" else "vocab",
                    level = "B2",
                    arabic = "مصطلح مستخرج من $sourceTitle",
                    definitionEn = "Key vocabulary term extracted offline from $sourceTitle.",
                    exampleSentence = findSentenceContaining(chunkText, w),
                    isGeoscience = preferGeoscience,
                    domain = if (preferGeoscience) "Exploration Geophysics" else "General"
                )
            }

            Result.success(
                ChunkVocabExtractionResult(
                    summaryAr = "تم استخراج ${words.size} كلمة مفتاحية من «$sourceTitle» محلياً بدون إنترنت.",
                    summaryEn = "Extracted ${words.size} key terms offline from $sourceTitle.",
                    words = words
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generateOrRefineCustomFeature(
        userRequest: String,
        existingHtml: String? = null,
        isDarkTheme: Boolean = false,
        primaryHex: String = "#0284C7",
        backgroundHex: String = "#F0F9FF",
        isArabicUi: Boolean = true
    ): Result<GeneratedAiFeatureSpec> = withContext(Dispatchers.IO) {
        val cleanTitle = userRequest.trim().take(36).ifBlank { "أداة تدريب محلية" }
        val textColor = if (isDarkTheme) "#F8FAFC" else "#0F172A"
        val cardBg = if (isDarkTheme) "#1E293B" else "#FFFFFF"
        val dir = if (isArabicUi) "rtl" else "ltr"
        val html = existingHtml?.takeIf { it.isNotBlank() } ?: """
            <!DOCTYPE html>
            <html lang="ar" dir="$dir">
            <head>
              <meta charset="UTF-8" />
              <meta name="viewport" content="width=device-width, initial-scale=1.0" />
              <style>
                body { font-family: sans-serif; background: $backgroundHex; color: $textColor; margin: 0; padding: 16px; }
                .card { background: $cardBg; border-radius: 16px; padding: 18px; box-shadow: 0 4px 16px rgba(0,0,0,0.08); margin-bottom: 14px; }
                h2 { margin: 0 0 8px; color: $primaryHex; }
                input, textarea { width: 100%; box-sizing: border-box; padding: 12px; border-radius: 12px; border: 1px solid #94A3B8; margin: 8px 0; font-size: 16px; }
                button { background: $primaryHex; color: #fff; border: none; border-radius: 12px; padding: 12px 18px; font-size: 15px; font-weight: bold; width: 100%; margin-top: 8px; }
                .item { padding: 10px; border-bottom: 1px solid rgba(148,163,184,0.3); display: flex; justify-content: space-between; align-items: center; }
              </style>
            </head>
            <body>
              <div class="card">
                <h2>✨ $cleanTitle</h2>
                <p>أداة تفاعلية محلية تعمل 100% بدون إنترنت مع حفظ تلقائي.</p>
                <input id="noteInput" placeholder="أضف كلمة أو ملاحظة أو جملة..." />
                <button onclick="addItem()">حفظ وإضافة +10 XP</button>
              </div>
              <div class="card" id="list"></div>
              <script>
                let items = [];
                try {
                  if (window.FluentPathBridge) {
                    const saved = FluentPathBridge.loadModuleData();
                    if (saved) items = JSON.parse(saved);
                  }
                } catch (e) {}
                function render() {
                  const box = document.getElementById('list');
                  box.innerHTML = items.length ? items.map((t, i) =>
                    '<div class="item"><span>' + t + '</span><button style="width:auto;padding:6px 12px" onclick="speakItem(' + i + ')">🔊</button></div>'
                  ).join('') : '<p>لا توجد عناصر محفوظة بعد.</p>';
                }
                function speakItem(i) { if (window.FluentPathBridge) FluentPathBridge.speak(items[i], 'US'); }
                function addItem() {
                  const inp = document.getElementById('noteInput');
                  const v = inp.value.trim();
                  if (!v) return;
                  items.unshift(v);
                  inp.value = '';
                  if (window.FluentPathBridge) {
                    FluentPathBridge.saveModuleData(JSON.stringify(items));
                    FluentPathBridge.addXp(10);
                  }
                  render();
                }
                render();
              </script>
            </body>
            </html>
        """.trimIndent()

        Result.success(
            GeneratedAiFeatureSpec(
                titleAr = cleanTitle,
                titleEn = "Offline Interactive Tool",
                descriptionAr = "أداة تعليمية محلية تعمل بالكامل بدون إنترنت مع حفظ في SQLite.",
                iconEmoji = "⚡",
                category = "Learning",
                htmlBundle = html
            )
        )
    }

    suspend fun generateMicroLessonFromHardWords(
        hardWords: List<String>,
        level: CefrLevel
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val targetWords = hardWords.ifEmpty { listOf("resilience", "hypothesis", "negotiate") }.take(4)
        val examples = JSONArray()
        targetWords.forEach { w ->
            examples.put(JSONObject().apply {
                put("en", "Consistent practice makes \"$w\" easy to recall in ${level.code} conversations.")
                put("ar", "الممارسة اليومية تجعل استخدام كلمة ($w) سهلاً وطبيعياً في المحادثة.")
            })
        }
        val quiz = JSONArray()
        targetWords.take(3).forEach { w ->
            quiz.put(JSONObject().apply {
                put("question", "Which word best completes a focused review card for \"$w\"?")
                put("options", JSONArray(listOf(w, "random", "ignored", "skipped")))
                put("answerIndex", 0)
                put("arabicExplanation", "الكلمة المستهدفة في بطاقة المراجعة هي «$w». كرّر نطقها بصوت مسموع لتثبيتها.")
            })
        }
        val obj = JSONObject().apply {
            put("titleAr", "درس مصغّر محلي للكلمات الصعبة (${level.code})")
            put("titleEn", "Offline Micro-Lesson: ${targetWords.joinToString(", ")}")
            put("explanationAr", "ركّز اليوم على هذه الكلمات: ${targetWords.joinToString("، ")}. استمع لكل مثال وكرّره بصوت واضح ثم حلّ الاختبار السريع بالأسفل.")
            put("examples", examples)
            put("quiz", quiz)
        }
        Result.success(obj)
    }

    suspend fun summarizeBookChapterArabic(
        chapterTitle: String,
        chapterText: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val sentences = chapterText.split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.length > 25 }
        val keyPoints = sentences.take(5)
        val topWords = Regex("[A-Za-z]{6,}")
            .findAll(chapterText)
            .map { it.value.lowercase(Locale.US) }
            .distinct()
            .take(5)
            .toList()

        val summary = buildString {
            appendLine("📖 ملخص محلي للفصل: $chapterTitle")
            appendLine()
            if (keyPoints.isNotEmpty()) {
                appendLine("أبرز الجمل والمحاور في الفصل:")
                keyPoints.forEachIndexed { idx, s -> appendLine("${idx + 1}. $s") }
            } else {
                appendLine(chapterText.take(400))
            }
            if (topWords.isNotEmpty()) {
                appendLine()
                appendLine("🔑 أهم المفردات للمراجعة: ${topWords.joinToString(" · ")}")
            }
        }
        Result.success(summary.trim())
    }

    suspend fun generateChapterQuiz(
        chapterTitle: String,
        chapterText: String
    ): Result<List<QuizQuestion>> = withContext(Dispatchers.IO) {
        val keyWords = Regex("[A-Za-z]{6,}")
            .findAll(chapterText)
            .map { it.value }
            .distinctBy { it.lowercase(Locale.US) }
            .take(5)
            .toList()
        if (keyWords.isEmpty()) {
            return@withContext Result.success(
                listOf(
                    QuizQuestion(
                        question = "What is the title of this chapter?",
                        options = listOf(chapterTitle, "Introduction Only", "Appendix", "Glossary"),
                        answerIndex = 0,
                        arabicExplanation = "عنوان هذا الفصل هو «$chapterTitle»."
                    )
                )
            )
        }
        val distractors = listOf("algorithm", "formation", "strategy", "horizon", "momentum")
        val questions = keyWords.mapIndexed { idx, kw ->
            val sentence = findSentenceContaining(chapterText, kw)
            val blanked = sentence.replace(kw, "_____", ignoreCase = true)
            val opts = (listOf(kw) + distractors.filterNot { it.equals(kw, true) }.take(3)).shuffled()
            val ansIdx = opts.indexOf(kw).coerceAtLeast(0)
            QuizQuestion(
                question = "Complete the sentence from \"$chapterTitle\":\n\"$blanked\"",
                options = opts,
                answerIndex = ansIdx,
                arabicExplanation = "الكلمة الصحيحة الواردة في نص الفصل هي «$kw»."
            )
        }
        Result.success(questions)
    }

    suspend fun executeSmartRequest(
        userPrompt: String,
        level: CefrLevel
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        val lower = userPrompt.lowercase(Locale.US)
        val appAction = when {
            lower.contains("dark") || userPrompt.contains("داكن") || userPrompt.contains("ليلي") -> "SET_DARK_MODE"
            lower.contains("light") || userPrompt.contains("فاتح") || userPrompt.contains("نهاري") -> "SET_LIGHT_MODE"
            lower.contains("bigger font") || userPrompt.contains("كبر الخط") || userPrompt.contains("تكبير الخط") -> "INCREASE_FONT"
            lower.contains("smaller font") || userPrompt.contains("صغر الخط") || userPrompt.contains("تصغير الخط") -> "DECREASE_FONT"
            lower.contains("slow") || userPrompt.contains("بطيء") || userPrompt.contains("أبطأ") -> "SET_SPEED_SLOW"
            lower.contains("fast") || userPrompt.contains("سريع") || userPrompt.contains("أسرع") -> "SET_SPEED_FAST"
            lower.contains("atkinson") || userPrompt.contains("أتكنسون") -> "ENABLE_ATKINSON_FONT"
            lower.contains("silent") || userPrompt.contains("صامت") || userPrompt.contains("بدون مايك") -> "ENABLE_SILENT_MODE"
            else -> null
        }

        if (appAction != null) {
            return@withContext Result.success(
                JSONObject().apply {
                    put("resultType", "APP_ACTION")
                    put("titleAr", "تنفيذ أمر سريع في التطبيق")
                    put("titleEn", "Quick App Action")
                    put("summaryAr", "تم تنفيذ الإعداد المطلوب محلياً بنجاح.")
                    put("appActionCommand", appAction)
                }
            )
        }

        val obj = when {
            lower.contains("plan") || userPrompt.contains("خطة") || userPrompt.contains("جدول") -> {
                val days = JSONArray().apply {
                    for (d in 1..5) {
                        put(JSONObject().apply {
                            put("dayTitle", "اليوم $d · Day $d (${level.code})")
                            put("tasks", JSONArray(listOf(
                                "مراجعة 10 بطاقات SRS محلية",
                                "جلسة Shadowing لمدة 10 دقائق",
                                "قراءة فصل قصير مع النطق الصوتي"
                            )))
                        })
                    }
                }
                JSONObject().apply {
                    put("resultType", "STUDY_PLAN")
                    put("titleAr", "خطة دراسية محلية (${level.code})")
                    put("titleEn", "5-Day Offline Study Plan")
                    put("summaryAr", "خطة عملية منظمة بناءً على طلبك تعمل 100% بدون إنترنت.")
                    put("studyPlanDays", days)
                }
            }

            lower.contains("quiz") || lower.contains("test") || userPrompt.contains("اختبار") || userPrompt.contains("كويز") -> {
                val qs = JSONArray().apply {
                    put(JSONObject().apply {
                        put("question", "Choose the correct sentence:")
                        put("options", JSONArray(listOf(
                            "She has been studying English since 2022.",
                            "She have been studying English since 2022.",
                            "She studying English since 2022.",
                            "She is study English since 2022."
                        )))
                        put("answerIndex", 0)
                        put("arabicExplanation", "نستخدم has been + verb-ing مع المفرد الغائب للتعبير عن حدث بدأ في الماضي وما زال مستمراً.")
                    })
                    put(JSONObject().apply {
                        put("question", "Which connector shows contrast?")
                        put("options", JSONArray(listOf("However", "Therefore", "Because", "Moreover")))
                        put("answerIndex", 0)
                        put("arabicExplanation", "كلمة However تعني (ومع ذلك) وتُستخدم للتعبير عن التناقض.")
                    })
                }
                JSONObject().apply {
                    put("resultType", "INTERACTIVE_QUIZ")
                    put("titleAr", "اختبار تفاعلي سريع (${level.code})")
                    put("titleEn", "Quick Offline Quiz")
                    put("summaryAr", "اختبار محلي لتثبيت القواعد والمفردات.")
                    put("quizQuestions", qs)
                }
            }

            lower.contains("story") || userPrompt.contains("قصة") || userPrompt.contains("مقال") -> {
                JSONObject().apply {
                    put("resultType", "AUDIO_STORY")
                    put("titleAr", "قصة صوتية محلية (${level.code})")
                    put("titleEn", "The Compass and the Quiet Trail")
                    put("summaryAr", "قصة قصيرة جاهزة للقراءة والاستماع الصوتي الأوفلاين.")
                    put("storyLevel", level.code)
                    put(
                        "storyContentEn",
                        "Early in the morning, Nadia packed her notebook and stepped onto the mountain trail. The air was cool and clear, and layers of ancient sandstone glowed in the rising sunlight. Every step reminded her that steady daily effort builds extraordinary mastery over time. By noon, she reached the ridge, recorded her observations in crisp English sentences, and realized how much confidence she had gained simply by practicing every single day."
                    )
                }
            }

            lower.contains("roleplay") || userPrompt.contains("محادثة") || userPrompt.contains("مقابلة") -> {
                JSONObject().apply {
                    put("resultType", "ROLEPLAY_SCENARIO")
                    put("titleAr", "سيناريو محادثة تفاعلية")
                    put("titleEn", "Interactive Conversation Practice")
                    put("summaryAr", "تم تجهيز سيناريو المحادثة في استوديو المحادثة.")
                    put("roleplayTitleEn", userPrompt.take(48).ifBlank { "Daily Conversation" })
                    put("roleplayTitleAr", "محادثة: ${userPrompt.take(36)}")
                    put("roleplayStarterEn", "Hello! I'm glad we can practice together today. How would you like to begin?")
                }
            }

            else -> {
                val cards = JSONArray().apply {
                    listOf(
                        listOf("Consistent", "/kənˈsɪs.tənt/", "ثابت ومستمر", "Consistent practice leads to real fluency."),
                        listOf("Articulate", "/ɑːrˈtɪk.jə.lət/", "فصيح وواضح التعبير", "She gave an articulate presentation to the team."),
                        listOf("Insightful", "/ˈɪn.saɪt.fəl/", "عميق الفهم وثاقب النظر", "That was a very insightful geological report."),
                        listOf("Resilient", "/rɪˈzɪl.jənt/", "مرن وقادر على التكيّف", "Resilient learners turn mistakes into progress.")
                    ).forEach { (w, ph, ar, ex) ->
                        put(JSONObject().apply {
                            put("word", w)
                            put("phonetic", ph)
                            put("arabicMeaning", ar)
                            put("exampleEn", ex)
                        })
                    }
                }
                JSONObject().apply {
                    put("resultType", "CUSTOM_FLASHCARDS")
                    put("titleAr", "بطاقات مفردات مخصصة (${level.code})")
                    put("titleEn", "Offline Vocabulary Flashcards")
                    put("summaryAr", "تم إنشاء بطاقات مفردات جاهزة للمراجعة والنطق الصوتي محلياً.")
                    put("flashcards", cards)
                }
            }
        }
        Result.success(obj)
    }

    private fun polishEnglishSentence(raw: String): String {
        val cleaned = raw.trim().replace(Regex("\\s+"), " ")
        if (cleaned.isBlank()) return cleaned
        val fixedPronoun = cleaned.replace(Regex("\\bi\\b"), "I")
        val capitalized = fixedPronoun.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString()
        }
        return if (capitalized.last() in listOf('.', '!', '?')) capitalized else "$capitalized."
    }

    private fun findSentenceContaining(text: String, keyword: String): String {
        val match = text.split(Regex("(?<=[.!?])\\s+"))
            .firstOrNull { it.contains(keyword, ignoreCase = true) }
            ?.trim()
            ?.take(220)
        return match ?: "The term $keyword is highlighted for vocabulary review."
    }

    private fun extractGeoTermsLocally(text: String): List<ExtractedVocabInput> {
        val catalog = listOf(
            Triple("Porosity", "المسامية", "Percentage of void space in a rock."),
            Triple("Permeability", "النفاذية", "Ability of a rock to transmit fluids."),
            Triple("Stratigraphy", "علم الطبقات", "Study of rock layers and layering."),
            Triple("Lithology", "الصخارية", "Physical characteristics of a rock unit."),
            Triple("Seismic", "سيزمي / زلزالي", "Related to elastic waves propagating through Earth."),
            Triple("Anticline", "طية محدبة", "Arch-like fold in rock strata."),
            Triple("Fault", "صدع / فالق", "Fracture along which rock blocks have moved."),
            Triple("Resistivity", "المقاومية الكهربائية", "Electrical resistance used to distinguish hydrocarbons from brine.")
        )
        val matched = catalog.filter { text.contains(it.first, ignoreCase = true) }
        val chosen = if (matched.isNotEmpty()) matched else catalog.take(4)
        return chosen.map { (en, ar, def) ->
            ExtractedVocabInput(
                word = en,
                phonetic = "/${en.lowercase(Locale.US)}/",
                pos = "term",
                level = "C1",
                arabic = ar,
                definitionEn = def,
                exampleSentence = "Accurate measurement of ${en.lowercase(Locale.US)} is essential in reservoir characterization.",
                isGeoscience = true,
                domain = "Exploration Geophysics"
            )
        }
    }

    fun translateFrom10MVault(text: String): String? = VaultDatabaseManager.translateOffline(text)
}
