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
    private var syncedVocabCount = 0
    private var syncedSentenceCount = 0

    suspend fun syncNextBatch(context: Context, vocabBatch: Int = 2, sentenceBatch: Int = 3) = withContext(Dispatchers.IO) {
        runCatching {
            _syncStatus.value = "جاري الاتصال بفهرس قاعدة البيانات (10M)..."
            _syncProgress.value = 0.05f

            val manifestText = fetchText(MANIFEST_URL)
            val manifest = JSONObject(manifestText)
            val baseUrl = manifest.optString("base_url", "https://raw.githubusercontent.com/yousefatef485/FluentPath-data/main/")
            val vocabArr = manifest.getJSONArray("vocab_chunks")
            val sentArr = manifest.getJSONArray("sentence_chunks")

            val vStart = syncedVocabCount
            val vEnd = minOf(vStart + vocabBatch, vocabArr.length())
            val sStart = syncedSentenceCount
            val sEnd = minOf(sStart + sentenceBatch, sentArr.length())

            val totalSteps = ((vEnd - vStart) + (sEnd - sStart)).coerceAtLeast(1)
            var done = 0

            val cacheDir = File(context.filesDir, "fluentpath_10m_cache").apply { mkdirs() }

            for (i in vStart until vEnd) {
                val rel = vocabArr.getString(i)
                _syncStatus.value = "تحميل حزمة المفردات (${i + 1}/${vocabArr.length()})..."
                val jsonStr = downloadAndDecompressGzip(baseUrl + rel, File(cacheDir, "vocab_$i.json"))
                parseVocabChunk(jsonStr)
                syncedVocabCount = i + 1
                done++
                _syncProgress.value = done.toFloat() / totalSteps
            }

            for (i in sStart until sEnd) {
                val rel = sentArr.getString(i)
                _syncStatus.value = "تحميل حزمة الجمل (${i + 1}/${sentArr.length()})..."
                val jsonStr = downloadAndDecompressGzip(baseUrl + rel, File(cacheDir, "sent_$i.json"))
                parseSentenceChunk(jsonStr)
                syncedSentenceCount = i + 1
                done++
                _syncProgress.value = done.toFloat() / totalSteps
            }

            _syncProgress.value = 1f
            _syncStatus.value = "✅ متاح أوفلاين الآن: ${cachedWords.size} كلمة و ${cachedSentences.size} جملة (من أصل 10M سجل)"
        }.onFailure { e ->
            _syncStatus.value = "⚠️ تعذر الاتصال بالسحابة: ${e.localizedMessage ?: "تأكد من الإنترنت"}"
        }
    }

    fun loadLocalCacheIfAvailable(context: Context) {
        if (cachedWords.isNotEmpty() || cachedSentences.isNotEmpty()) return
        val cacheDir = File(context.filesDir, "fluentpath_10m_cache")
        if (!cacheDir.exists()) return
        cacheDir.listFiles()?.sortedBy { it.name }?.forEach { file ->
            runCatching {
                val txt = file.readText(Charsets.UTF_8)
                if (file.name.startsWith("vocab_")) {
                    parseVocabChunk(txt)
                    syncedVocabCount++
                } else if (file.name.startsWith("sent_")) {
                    parseSentenceChunk(txt)
                    syncedSentenceCount++
                }
            }
        }
        if (cachedWords.isNotEmpty() || cachedSentences.isNotEmpty()) {
            _syncStatus.value = "✅ محمّل محلياً: ${cachedWords.size} كلمة و ${cachedSentences.size} جملة"
        }
    }

    fun searchWords(query: String, limit: Int = 30): List<LexiconItem> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return cachedWords.take(limit)
        val results = ArrayList<LexiconItem>(limit)
        for (item in cachedWords) {
            if (item.word.lowercase().contains(q) || item.translation.lowercase().contains(q)) {
                results.add(item)
                if (results.size >= limit) break
            }
        }
        return results
    }

    fun searchSentences(query: String, limit: Int = 20): List<BilingualSentence> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return cachedSentences.take(limit)
        val results = ArrayList<BilingualSentence>(limit)
        for (item in cachedSentences) {
            if (item.en.lowercase().contains(q) || item.ar.lowercase().contains(q)) {
                results.add(item)
                if (results.size >= limit) break
            }
        }
        return results
    }

    private fun parseVocabChunk(jsonStr: String) {
        val arr = JSONArray(jsonStr)
        for (i in 0 until minOf(arr.length(), 30000)) {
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
        for (i in 0 until minOf(arr.length(), 30000)) {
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
