package com.example.creative

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream

data class LexiconItem(
    val id: Int,
    val word: String,
    val lang: String,
    val translation: String,
    val level: String
)

data class BilingualSentence(
    val id: Int,
    val en: String,
    val ar: String,
    val category: String,
    val level: String
)

object Cloud10MRepository {
    private const val MANIFEST_URL = "https://raw.githubusercontent.com/yousefatef485/FluentPath-data/main/manifest.json"

    private val _syncProgress = MutableStateFlow(0f)
    val syncProgress: StateFlow<Float> = _syncProgress

    private val _syncStatus = MutableStateFlow("جاهز للمزامنة (10,000,000 سجل متاح على السحابة)")
    val syncStatus: StateFlow<String> = _syncStatus

    val cachedWords = mutableListOf<LexiconItem>()
    val cachedSentences = mutableListOf<BilingualSentence>()

    suspend fun syncChunks(context: Context, maxVocabChunks: Int = 2, maxSentenceChunks: Int = 3) = withContext(Dispatchers.IO) {
        runCatching {
            _syncStatus.value = "جاري الاتصال بفهرس قاعدة البيانات (10M)..."
            _syncProgress.value = 0.05f

            val manifestText = fetchText(MANIFEST_URL)
            val manifest = JSONObject(manifestText)
            val baseUrl = manifest.optString("base_url", "https://raw.githubusercontent.com/yousefatef485/FluentPath-data/main/")
            val vocabArr = manifest.getJSONArray("vocab_chunks")
            val sentArr = manifest.getJSONArray("sentence_chunks")

            val vCount = minOf(maxVocabChunks, vocabArr.length())
            val sCount = minOf(maxSentenceChunks, sentArr.length())
            val totalSteps = (vCount + sCount).coerceAtLeast(1)
            var done = 0

            val cacheDir = File(context.filesDir, "fluentpath_10m_cache").apply { mkdirs() }

            for (i in 0 until vCount) {
                val rel = vocabArr.getString(i)
                _syncStatus.value = "تحميل حزمة المفردات (${i + 1}/$vCount)..."
                val jsonStr = downloadAndDecompressGzip(baseUrl + rel, File(cacheDir, "vocab_$i.json"))
                parseVocabChunk(jsonStr)
                done++
                _syncProgress.value = done.toFloat() / totalSteps
            }

            for (i in 0 until sCount) {
                val rel = sentArr.getString(i)
                _syncStatus.value = "تحميل حزمة الجمل (${i + 1}/$sCount)..."
                val jsonStr = downloadAndDecompressGzip(baseUrl + rel, File(cacheDir, "sent_$i.json"))
                parseSentenceChunk(jsonStr)
                done++
                _syncProgress.value = done.toFloat() / totalSteps
            }

            _syncProgress.value = 1f
            _syncStatus.value = "✅ اكتملت المزامنة: ${cachedWords.size} كلمة و ${cachedSentences.size} جملة جاهزة أوفلاين!"
        }.onFailure { e ->
            _syncStatus.value = "⚠️ تعذر الاتصال بالسحابة: ${e.localizedMessage ?: "تأكد من الإنترنت"}"
        }
    }

    fun loadLocalCacheIfAvailable(context: Context) {
        if (cachedWords.isNotEmpty() || cachedSentences.isNotEmpty()) return
        val cacheDir = File(context.filesDir, "fluentpath_10m_cache")
        if (!cacheDir.exists()) return
        cacheDir.listFiles()?.forEach { file ->
            runCatching {
                val txt = file.readText(Charsets.UTF_8)
                if (file.name.startsWith("vocab_")) parseVocabChunk(txt)
                else if (file.name.startsWith("sent_")) parseSentenceChunk(txt)
            }
        }
    }

    private fun parseVocabChunk(jsonStr: String) {
        val arr = JSONArray(jsonStr)
        for (i in 0 until minOf(arr.length(), 25000)) {
            val o = arr.getJSONObject(i)
            cachedWords.add(
                LexiconItem(
                    id = o.optInt("id"),
                    word = o.optString("word"),
                    lang = o.optString("lang", "en"),
                    translation = o.optString("translation"),
                    level = o.optString("level", "B1")
                )
            )
        }
    }

    private fun parseSentenceChunk(jsonStr: String) {
        val arr = JSONArray(jsonStr)
        for (i in 0 until minOf(arr.length(), 25000)) {
            val o = arr.getJSONObject(i)
            cachedSentences.add(
                BilingualSentence(
                    id = o.optInt("id"),
                    en = o.optString("en"),
                    ar = o.optString("ar"),
                    category = o.optString("category", "General"),
                    level = o.optString("level", "B1")
                )
            )
        }
    }

    private fun fetchText(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 20000
        }
        return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    private fun downloadAndDecompressGzip(urlStr: String, targetFile: File): String {
        if (targetFile.exists() && targetFile.length() > 100) {
            return targetFile.readText(Charsets.UTF_8)
        }
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20000
            readTimeout = 30000
        }
        val text = GZIPInputStream(conn.inputStream).use { gz ->
            BufferedReader(InputStreamReader(gz, Charsets.UTF_8)).readText()
        }
        targetFile.writeText(text, Charsets.UTF_8)
        return text
    }
}
