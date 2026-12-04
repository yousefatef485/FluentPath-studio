package com.example.creative

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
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
    private const val PREFS_NAME = "fluentpath_sync_meta"

    private val _syncProgress = MutableStateFlow(0f)
    val syncProgress: StateFlow<Float> = _syncProgress

    private val _syncStatus = MutableStateFlow("جاهز للمزامنة (SQLite المفهرس)")
    val syncStatus: StateFlow<String> = _syncStatus

    @Volatile
    private var dbHelper: FluentPathDatabaseHelper? = null

    private fun db(context: Context): FluentPathDatabaseHelper {
        return dbHelper ?: synchronized(this) {
            dbHelper ?: FluentPathDatabaseHelper(context.applicationContext).also { dbHelper = it }
        }
    }

    fun loadLocalCacheIfAvailable(context: Context) {
        runCatching {
            val (wCount, sCount) = db(context).getStats()
            if (wCount > 0 || sCount > 0) {
                _syncStatus.value = "✅ مخزّن في SQLite: $wCount كلمة مصفّاة و $sCount جملة حقيقية"
            }
        }
    }

    suspend fun syncNextBatch(context: Context, vocabBatch: Int = 3, sentenceBatch: Int = 3) = withContext(Dispatchers.IO) {
        runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            var vOffset = prefs.getInt("vocab_offset", 0)
            var sOffset = prefs.getInt("sent_offset", 0)

            _syncStatus.value = "جاري جلب فهرس الحزم السحابية..."
            _syncProgress.value = 0.05f

            val manifest = JSONObject(fetchText(MANIFEST_URL))
            val baseUrl = manifest.optString("base_url", "https://raw.githubusercontent.com/yousefatef485/FluentPath-data/main/")
            val vocabArr = manifest.getJSONArray("vocab_chunks")
            val sentArr = manifest.getJSONArray("sentence_chunks")

            val vEnd = minOf(vOffset + vocabBatch, vocabArr.length())
            val sEnd = minOf(sOffset + sentenceBatch, sentArr.length())
            val totalSteps = ((vEnd - vOffset) + (sEnd - sOffset)).coerceAtLeast(1)
            var done = 0

            val helper = db(context)

            for (i in vOffset until vEnd) {
                _syncStatus.value = "استيراد وتنقية حزمة المفردات (${i + 1}/${vocabArr.length()})..."
                val rawJson = downloadAndDecompressGzip(baseUrl + vocabArr.getString(i))
                helper.insertFilteredVocabJson(rawJson)
                vOffset = i + 1
                prefs.edit().putInt("vocab_offset", vOffset).apply()
                done++
                _syncProgress.value = done.toFloat() / totalSteps
            }

            for (i in sOffset until sEnd) {
                _syncStatus.value = "استيراد وتنقية حزمة الجمل (${i + 1}/${sentArr.length()})..."
                val rawJson = downloadAndDecompressGzip(baseUrl + sentArr.getString(i))
                helper.insertFilteredSentencesJson(rawJson)
                sOffset = i + 1
                prefs.edit().putInt("sent_offset", sOffset).apply()
                done++
                _syncProgress.value = done.toFloat() / totalSteps
            }

            val (wCount, sCount) = helper.getStats()
            _syncProgress.value = 1f
            _syncStatus.value = "✅ تم الحفظ في SQLite: $wCount كلمة مصفّاة و $sCount جملة حقيقية"
        }.onFailure { e ->
            _syncStatus.value = "⚠️ تعذر الاتصال: ${e.localizedMessage ?: "تأكد من الإنترنت"}"
        }
    }

    fun searchWords(context: Context, query: String, limit: Int = 30): List<LexiconItem> {
        return runCatching { db(context).searchWords(query, limit) }.getOrDefault(emptyList())
    }

    fun searchSentences(context: Context, query: String, limit: Int = 20): List<BilingualSentence> {
        return runCatching { db(context).searchSentences(query, limit) }.getOrDefault(emptyList())
    }

    fun hasData(context: Context): Boolean {
        val (w, s) = runCatching { db(context).getStats() }.getOrDefault(Pair(0, 0))
        return (w + s) > 0
    }

    private fun fetchText(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 20000
        }
        return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    private fun downloadAndDecompressGzip(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 20000
            readTimeout = 30000
        }
        return GZIPInputStream(conn.inputStream).use { gz ->
            BufferedReader(InputStreamReader(gz, Charsets.UTF_8)).readText()
        }
    }
}
