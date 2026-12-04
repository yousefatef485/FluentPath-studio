package com.example.translation

import android.util.Log
import com.example.data.AppSettings
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val TRANS_TAG = "TranslationEngine"

/**
 * Lightweight Play Services Task -> Coroutine bridge so ML Kit works cleanly
 * without depending on Firebase or kotlinx-coroutines-play-services.
 */
suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { exc ->
        if (cont.isActive) cont.resumeWithException(exc)
    }
    addOnCanceledListener {
        if (cont.isActive) cont.cancel()
    }
}

enum class TranslationEngineType(val id: String, val labelEn: String, val labelAr: String) {
    MLKIT_OFFLINE("mlkit_offline", "ML Kit (100% Offline)", "ML Kit (بدون إنترنت)"),
    GEMINI("gemini", "Smart Offline Engine", "المحرك الذكي المحلي (أوفلاين)"),
    DEEPL("deepl", "DeepL API (Optional Key)", "DeepL (مفتاح اختياري)"),
    GOOGLE_CLOUD("google_cloud", "Google Translate API (Optional)", "Google Cloud (مفتاح اختياري)");

    companion object {
        fun fromId(raw: String?): TranslationEngineType =
            entries.firstOrNull { it.id == raw || it.name == raw } ?: MLKIT_OFFLINE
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

        runCatching { cachedTranslator?.close() }
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceLang.mlKitCode)
            .setTargetLanguage(targetLang.mlKitCode)
            .build()
        val translator = Translation.getClient(options)
        val conditions = DownloadConditions.Builder().apply {
            if (requireWifi) requireWifi()
        }.build()
        translator.downloadModelIfNeeded(conditions).awaitResult()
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
            val result = translator.translate(text).awaitResult()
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
                if (item.isBlank()) item else translator.translate(item).awaitResult()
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
                IllegalStateException("أدخل مفتاح ${provider.labelEn} في الإعدادات أولاً، أو استخدم محرك ML Kit الأوفلاين.")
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
    val mlKitOfflineEngine = MlKitOfflineEngine()

    private fun resolveEngine(
        engineType: TranslationEngineType,
        settings: AppSettings
    ): TranslationEngine = when (engineType) {
        TranslationEngineType.MLKIT_OFFLINE,
        TranslationEngineType.GEMINI -> mlKitOfflineEngine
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
        if (engineType != TranslationEngineType.MLKIT_OFFLINE) {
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
        if (engineType != TranslationEngineType.MLKIT_OFFLINE) {
            val fallback = mlKitOfflineEngine.translateBatch(texts, sourceLang, targetLang)
            if (fallback.isSuccess) return fallback
        }
        return primary
    }

    fun close() {
        mlKitOfflineEngine.close()
    }
}
