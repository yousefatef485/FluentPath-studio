package com.example.translation

import android.util.Log
import com.example.data.AppSettings
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private const val TRANS_TAG = "TranslationEngine"
private const val TRANS_MODEL = "gemini-3.8-flash"

enum class TranslationEngineType(val id: String, val labelEn: String, val labelAr: String) {
    GEMINI("gemini", "Gemini AI (High Accuracy)", "Gemini AI (دقة وسياق عالي)"),
    MLKIT_OFFLINE("mlkit_offline", "ML Kit (100% Offline)", "ML Kit (بدون إنترنت)"),
    DEEPL("deepl", "DeepL API (Optional Key)", "DeepL (مفتاح اختياري)"),
    GOOGLE_CLOUD("google_cloud", "Google Translate API (Optional)", "Google Cloud (مفتاح اختياري)");

    companion object {
        fun fromId(raw: String?): TranslationEngineType =
            entries.firstOrNull { it.id == raw || it.name == raw } ?: GEMINI
    }
}

enum class TranslationLang(val code: String, val mlKitCode: String, val labelEn: String, val labelAr: String) {
    ENGLISH("en", TranslateLanguage.ENGLISH, "English", "الإنجليزية"),
    ARABIC("ar", TranslateLanguage.ARABIC, "Arabic", "العربية"),
    FRENCH("fr", TranslateLanguage.FRENCH, "French", "الفرنسية"),
    GERMAN("de", TranslateLanguage.GERMAN, "German", "الألمانية"),
    SPANISH("es", TranslateLanguage.SPANISH, "Spanish", "الإسبانية"),
    TURKISH("tr", TranslateLanguage.TURKISH, "Turkish", "التركية")
}

interface TranslationEngine {
    suspend fun translateText(
        text: String,
        sourceLang: TranslationLang,
        targetLang: TranslationLang
    ): Result<String>

    suspend fun translateBatch(
        texts: List<String>,
        sourceLang: TranslationLang,
        targetLang: TranslationLang
    ): Result<List<String>>
}

class GeminiTranslationEngine : TranslationEngine {

    private val batchSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "translations" to Schema.array(
                    Schema.string(description = "Translated segment in exact same index order as input.")
                )
            )
        )
    }

    private val singleModel by lazy {
        Firebase.ai.generativeModel(modelName = TRANS_MODEL)
    }

    private val batchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = TRANS_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = batchSchema
            }
        )
    }

    override suspend fun translateText(
        text: String,
        sourceLang: TranslationLang,
        targetLang: TranslationLang
    ): Result<String> = withContext(Dispatchers.IO) {
        if (text.isBlank()) return@withContext Result.success(text)
        try {
            val prompt = """
                Translate the following text accurately and naturally from ${sourceLang.labelEn} to ${targetLang.labelEn}.
                Preserve technical/scientific terminology, numbers, and formatting. Return ONLY the translated text with no preamble.
                Text:
                $text
            """.trimIndent()
            val response = withTimeout(60_000L) { singleModel.generateContent(prompt) }
            val out = response.text?.trim().orEmpty()
            if (out.isBlank()) Result.failure(IllegalStateException("Empty translation response"))
            else Result.success(out)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TRANS_TAG, "Gemini translation failed", e)
            Result.failure(e)
        }
    }

    override suspend fun translateBatch(
        texts: List<String>,
        sourceLang: TranslationLang,
        targetLang: TranslationLang
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        if (texts.isEmpty()) return@withContext Result.success(emptyList())
        try {
            val inputJson = JSONArray()
            texts.forEach { inputJson.put(it) }
            val prompt = """
                Translate EVERY string in this JSON array from ${sourceLang.labelEn} to ${targetLang.labelEn}.
                Preserve technical terminology and return a JSON object with a "translations" array of EXACTLY ${texts.size} items in the exact same order.
                Input:
                $inputJson
            """.trimIndent()
            val response = withTimeout(60_000L) { batchModel.generateContent(prompt) }
            val raw = response.text ?: throw IllegalStateException("Empty Gemini batch response")
            val arr = JSONObject(raw).optJSONArray("translations") ?: JSONArray()
            val out = texts.indices.map { i ->
                arr.optString(i, texts[i]).ifBlank { texts[i] }
            }
            Result.success(out)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TRANS_TAG, "Gemini batch translation failed", e)
            Result.failure(e)
        }
    }
}

class MlKitOfflineEngine : TranslationEngine {

    private var cachedKey: String = ""
    private var cachedTranslator: Translator? = null

    private suspend fun getOrCreateTranslator(
        sourceLang: TranslationLang,
        targetLang: TranslationLang,
        requireWifi: Boolean = false
    ): Translator {
        val key = "${sourceLang.mlKitCode}->${targetLang.mlKitCode}"
        val existing = cachedTranslator
        if (existing != null && cachedKey == key) return existing

        cachedTranslator?.close()
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceLang.mlKitCode)
            .setTargetLanguage(targetLang.mlKitCode)
            .build()
        val translator = Translation.getClient(options)
        val conditions = DownloadConditions.Builder().apply {
            if (requireWifi) requireWifi()
        }.build()
        translator.downloadModelIfNeeded(conditions).await()
        cachedKey = key
        cachedTranslator = translator
        return translator
    }

    suspend fun downloadLanguagePack(
        sourceLang: TranslationLang,
        targetLang: TranslationLang,
        requireWifi: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            getOrCreateTranslator(sourceLang, targetLang, requireWifi)
            Result.success("✅ تم تحميل حزمة الترجمة الأوفلاين (${sourceLang.labelAr} ↔ ${targetLang.labelAr})")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TRANS_TAG, "ML Kit pack download failed", e)
            Result.failure(e)
        }
    }

    override suspend fun translateText(
        text: String,
        sourceLang: TranslationLang,
        targetLang: TranslationLang
    ): Result<String> = withContext(Dispatchers.IO) {
        if (text.isBlank()) return@withContext Result.success(text)
        try {
            val translator = getOrCreateTranslator(sourceLang, targetLang)
            val result = translator.translate(text).await()
            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TRANS_TAG, "ML Kit offline translation failed", e)
            Result.failure(e)
        }
    }

    override suspend fun translateBatch(
        texts: List<String>,
        sourceLang: TranslationLang,
        targetLang: TranslationLang
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        if (texts.isEmpty()) return@withContext Result.success(emptyList())
        try {
            val translator = getOrCreateTranslator(sourceLang, targetLang)
            val results = texts.map { item ->
                if (item.isBlank()) item else translator.translate(item).await()
            }
            Result.success(results)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun close() {
        runCatching { cachedTranslator?.close() }
        cachedTranslator = null
        cachedKey = ""
    }
}

class OptionalExternalApiEngine(
    private val provider: TranslationEngineType,
    private val apiKey: String
) : TranslationEngine {

    override suspend fun translateText(
        text: String,
        sourceLang: TranslationLang,
        targetLang: TranslationLang
    ): Result<String> = withContext(Dispatchers.IO) {
        val trimmedKey = apiKey.trim()
        if (trimmedKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("أدخل مفتاح ${provider.labelEn} في الإعدادات أولاً، أو بدّل إلى Gemini / ML Kit.")
            )
        }
        try {
            when (provider) {
                TranslationEngineType.DEEPL -> {
                    val host = if (trimmedKey.endsWith(":fx")) "https://api-free.deepl.com/v2/translate" else "https://api.deepl.com/v2/translate"
                    val conn = (URL(host).openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 15_000
                        readTimeout = 20_000
                        doOutput = true
                        setRequestProperty("Authorization", "DeepL-Auth-Key $trimmedKey")
                        setRequestProperty("Content-Type", "application/json")
                    }
                    val body = JSONObject().apply {
                        put("text", JSONArray().put(text))
                        put("source_lang", sourceLang.code.uppercase())
                        put("target_lang", targetLang.code.uppercase())
                    }.toString()
                    OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
                    val code = conn.responseCode
                    val resp = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText().orEmpty()
                    conn.disconnect()
                    if (code !in 200..299) {
                        return@withContext Result.failure(IllegalStateException("DeepL HTTP $code"))
                    }
                    val translated = JSONObject(resp).optJSONArray("translations")?.optJSONObject(0)?.optString("text").orEmpty()
                    Result.success(translated.ifBlank { text })
                }

                TranslationEngineType.GOOGLE_CLOUD -> {
                    val encodedKey = URLEncoder.encode(trimmedKey, "UTF-8")
                    val endpoint = "https://translation.googleapis.com/language/translate/v2?key=$encodedKey"
                    val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 15_000
                        readTimeout = 20_000
                        doOutput = true
                        setRequestProperty("Content-Type", "application/json")
                    }
                    val body = JSONObject().apply {
                        put("q", text)
                        put("source", sourceLang.code)
                        put("target", targetLang.code)
                        put("format", "text")
                    }.toString()
                    OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
                    val code = conn.responseCode
                    val resp = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.readText().orEmpty()
                    conn.disconnect()
                    if (code !in 200..299) {
                        return@withContext Result.failure(IllegalStateException("Google Translate HTTP $code"))
                    }
                    val translated = JSONObject(resp)
                        .optJSONObject("data")
                        ?.optJSONArray("translations")
                        ?.optJSONObject(0)
                        ?.optString("translatedText")
                        .orEmpty()
                    Result.success(translated.ifBlank { text })
                }

                else -> Result.failure(IllegalStateException("Unsupported external provider"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun translateBatch(
        texts: List<String>,
        sourceLang: TranslationLang,
        targetLang: TranslationLang
    ): Result<List<String>> {
        val out = mutableListOf<String>()
        for (t in texts) {
            if (t.isBlank()) {
                out.add(t)
            } else {
                val r = translateText(t, sourceLang, targetLang)
                if (r.isFailure) return Result.failure(r.exceptionOrNull()!!)
                out.add(r.getOrDefault(t))
            }
        }
        return Result.success(out)
    }
}

class TranslationEngineManager {
    val geminiEngine = GeminiTranslationEngine()
    val mlKitOfflineEngine = MlKitOfflineEngine()

    private fun resolveEngine(
        engineType: TranslationEngineType,
        settings: AppSettings
    ): TranslationEngine = when (engineType) {
        TranslationEngineType.GEMINI -> geminiEngine
        TranslationEngineType.MLKIT_OFFLINE -> mlKitOfflineEngine
        TranslationEngineType.DEEPL -> OptionalExternalApiEngine(TranslationEngineType.DEEPL, settings.deeplApiKey)
        TranslationEngineType.GOOGLE_CLOUD -> OptionalExternalApiEngine(TranslationEngineType.GOOGLE_CLOUD, settings.googleTranslateApiKey)
    }

    suspend fun translate(
        text: String,
        sourceLang: TranslationLang,
        targetLang: TranslationLang,
        engineType: TranslationEngineType,
        settings: AppSettings
    ): Result<String> {
        val primary = resolveEngine(engineType, settings).translateText(text, sourceLang, targetLang)
        if (primary.isSuccess) return primary
        // Graceful fallback to ML Kit offline if Gemini fails due to offline connectivity
        if (engineType == TranslationEngineType.GEMINI) {
            val fallback = mlKitOfflineEngine.translateText(text, sourceLang, targetLang)
            if (fallback.isSuccess) return fallback
        }
        return primary
    }

    suspend fun translateBatch(
        texts: List<String>,
        sourceLang: TranslationLang,
        targetLang: TranslationLang,
        engineType: TranslationEngineType,
        settings: AppSettings
    ): Result<List<String>> {
        val primary = resolveEngine(engineType, settings).translateBatch(texts, sourceLang, targetLang)
        if (primary.isSuccess) return primary
        if (engineType == TranslationEngineType.GEMINI) {
            val fallback = mlKitOfflineEngine.translateBatch(texts, sourceLang, targetLang)
            if (fallback.isSuccess) return fallback
        }
        return primary
    }

    fun close() {
        mlKitOfflineEngine.close()
    }
}
