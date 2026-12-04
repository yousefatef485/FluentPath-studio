package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent
import com.example.R
import com.example.data.AppSettings
import com.example.data.InstinctMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class CuratedYouTubeChannel(
    val name: String,
    val subtitleEn: String,
    val subtitleAr: String,
    val levelRange: String,
    val group: String,
    val url: String
)

data class GeosciencePortal(
    val name: String,
    val subtitleEn: String,
    val subtitleAr: String,
    val category: String,
    val url: String
)

object ExternalLinksHelper {

    val trustedYouTubeChannels = listOf(
        CuratedYouTubeChannel("ZAmericanEnglish", "Structured Arabic-led English Mastery", "أكبر كورس إنجليزي مجاني من الصفر", "A1–B2", "Arabic", "https://www.youtube.com/@ZAmericanEnglish"),
        CuratedYouTubeChannel("Droos Online", "Grammar, Pronunciation & Study Habits", "شرح مبسط للقواعد والنطق ونصائح المذاكرة", "A1–B2", "Arabic", "https://www.youtube.com/@DroosOnline4u"),
        CuratedYouTubeChannel("English with Sbeata", "Practical Conversation & Vocabulary", "محادثة عملية ومفردات يومية بأسلوب ممتع", "A1–B2", "Arabic", "https://www.youtube.com/@EnglishwithSbeata"),
        CuratedYouTubeChannel("BBC Learning English", "6-Minute English, News & British Accent", "برامج بي بي سي لتعليم الإنجليزية واللهجة البريطانية", "A1–C2", "Global", "https://www.youtube.com/@bbclearningenglish"),
        CuratedYouTubeChannel("English with Lucy", "Advanced British Pronunciation & Nuance", "إتقان النطق البريطاني والمفردات المتقدمة", "B1–C2", "Global", "https://www.youtube.com/@EnglishwithLucy"),
        CuratedYouTubeChannel("Rachel's English", "American Accent & Phonetics Mastery", "أسرار النطق الأمريكي ومخارج الحروف", "A2–C2", "Global", "https://www.youtube.com/@rachelsenglish"),
        CuratedYouTubeChannel("Speak English With Vanessa", "Natural American Conversation & Listening", "محادثات أمريكية طبيعية وتطوير الاستماع", "A2–C1", "Global", "https://www.youtube.com/@SpeakEnglishWithVanessa"),
        CuratedYouTubeChannel("TED-Ed", "Academic Listening & Critical Thinking", "مقاطع تعليمية متقدمة لتقوية الاستماع الأكاديمي", "B2–C2", "Global", "https://www.youtube.com/@TEDEd")
    )

    val geosciencePortals = listOf(
        GeosciencePortal("Mindat.org", "World's Largest Mineral & Locality Database", "أضخم موسوعة عالمية للمعادن وأماكن تواجدها وصورها", "Mineralogy", "https://www.mindat.org/"),
        GeosciencePortal("SEG Wiki", "Society of Exploration Geophysicists Encyclopedia", "موسوعة جمعية الجيوفيزيائيين الاستكشافيين للسيزميك والجاذبية", "Geophysics", "https://wiki.seg.org/"),
        GeosciencePortal("AAPG Wiki", "Petroleum Geology, Basins & Petrophysics", "موسوعة جيولوجيا البترول والأحواض والبتروفيزياء", "Petroleum", "https://wiki.aapg.org/"),
        GeosciencePortal("USGS", "Earthquakes, Mineral Resources & Geologic Maps", "هيئة المساحة الجيولوجية الأمريكية للزلازل والخرائط والخامات", "Earth Science", "https://www.usgs.gov/"),
        GeosciencePortal("British Geological Survey (BGS)", "Rocks, Fossils & Interactive 3D Geology", "المساحة الجيولوجية البريطانية للصخور والأحافير", "Geology", "https://www.bgs.ac.uk/"),
        GeosciencePortal("EarthScope / IRIS", "Seismology Animations & Waveform Education", "رسوم وتجارب تعليمية لعلم الزلازل والموجات", "Seismology", "https://www.iris.edu/hq/inclass/"),
        GeosciencePortal("OpenGeology", "Free Open University Mineralogy & Petrology Books", "كتب جامعية مفتوحة في المعادن والصخور والتركيبية", "Textbooks", "https://opengeology.org/")
    )

    fun openUrl(context: Context, url: String) {
        val safeUrl = url.trim().let {
            if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
        }
        val uri = Uri.parse(safeUrl)
        try {
            val customTabs = CustomTabsIntent.Builder()
                .setShowTitle(true)
                .build()
            customTabs.launchUrl(context, uri)
        } catch (_: Exception) {
            try {
                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            } catch (_: Exception) {
                Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun encode(raw: String): String = URLEncoder.encode(raw.trim(), "UTF-8")
    private fun slug(raw: String): String = raw.trim().lowercase().replace(Regex("[^a-z0-9-]+"), "-")

    fun cambridgeUrl(word: String) = "https://dictionary.cambridge.org/dictionary/english/${slug(word)}"
    fun oxfordUrl(word: String) = "https://www.oxfordlearnersdictionaries.com/definition/english/${slug(word)}"
    fun reversoUrl(query: String) = "https://context.reverso.net/translation/english-arabic/${encode(query)}"
    fun youglishUrl(query: String) = "https://youglish.com/pronounce/${encode(query)}/english"
    fun merriamUrl(word: String) = "https://www.merriam-webster.com/dictionary/${encode(word)}"
    fun youtubeGrammarUrl(topic: String) = "https://www.youtube.com/results?search_query=English+grammar+${encode(topic)}+explained"

    // Geoscience Deep Links
    fun mindatSearchUrl(term: String) = "https://www.mindat.org/search.php?search=${encode(term)}"
    fun segWikiSearchUrl(term: String) = "https://wiki.seg.org/index.php?search=${encode(term)}"
    fun aapgWikiSearchUrl(term: String) = "https://wiki.aapg.org/index.php?search=${encode(term)}"
    fun youtubeGeologyUrl(term: String) = "https://www.youtube.com/results?search_query=${encode(term)}+geology+geophysics+explained"

    fun askInstinct(
        context: Context,
        settings: AppSettings,
        topic: String,
        contextSnippet: String,
        levelCode: String
    ) {
        val prompt = buildString {
            appendLine("FluentPath ($levelCode) — Ask Instinct")
            appendLine("Topic: $topic")
            if (contextSnippet.isNotBlank()) {
                appendLine("Context: $contextSnippet")
            }
            append("Please explain this clearly in Arabic & English with practical examples and common pitfalls.")
        }
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("FluentPath Instinct Prompt", prompt))
        Toast.makeText(context, context.getString(R.string.instinct_copied_toast), Toast.LENGTH_LONG).show()

        val targetUrl = if (settings.instinctMode == InstinctMode.DIRECT_LINK) {
            settings.instinctDirectUrl.trim()
        } else {
            settings.instinctDirectUrl.trim().ifBlank { settings.instinctEndpointUrl.trim() }
        }

        if (targetUrl.startsWith("http://") || targetUrl.startsWith("https://")) {
            openUrl(context, targetUrl)
        } else {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "FluentPath · $topic")
                putExtra(Intent.EXTRA_TEXT, prompt)
            }
            context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.ask_instinct_button)))
        }
    }

    suspend fun testInstinctConnection(settings: AppSettings): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val urlStr = if (settings.instinctMode == InstinctMode.DIRECT_LINK) {
            settings.instinctDirectUrl.trim()
        } else {
            settings.instinctEndpointUrl.trim()
        }
        if (urlStr.isBlank() || (!urlStr.startsWith("http://") && !urlStr.startsWith("https://"))) {
            return@withContext Pair(false, "الرجاء إدخال رابط صحيح يبدأ بـ https://")
        }
        return@withContext try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 7000
                readTimeout = 7000
                requestMethod = if (settings.instinctMode == InstinctMode.CUSTOM_API) "GET" else "HEAD"
                if (settings.instinctApiKey.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer ${settings.instinctApiKey.trim()}")
                }
            }
            val code = conn.responseCode
            conn.disconnect()
            if (code in 200..405) {
                Pair(true, "✅ تم التحقق بنجاح! الخادم/الرابط يستجيب (HTTP $code)")
            } else {
                Pair(false, "⚠️ استجاب الرابط برمز HTTP $code — تأكد من صحة الإعدادات")
            }
        } catch (e: Exception) {
            Pair(false, "❌ تعذر الاتصال: ${e.localizedMessage ?: "تحقق من الإنترنت والرابط"}")
        }
    }

    fun shareTextContent(context: Context, subject: String, content: String, chooserTitle: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, content)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun sendEmailIntent(context: Context, recipient: String, subject: String, body: String) {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            if (recipient.isNotBlank()) {
                putExtra(Intent.EXTRA_EMAIL, arrayOf(recipient.trim()))
            }
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Send Email"))
        } catch (_: Exception) {
            shareTextContent(context, subject, body, "Share Report")
        }
    }

    suspend fun sendTelegramMessage(
        botToken: String,
        chatId: String,
        messageText: String
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val token = botToken.trim()
        val chat = chatId.trim()
        if (token.isBlank() || chat.isBlank()) {
            return@withContext Pair(false, "أدخل Bot Token و Chat ID أولاً")
        }
        return@withContext try {
            val url = URL("https://api.telegram.org/bot$token/sendMessage")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 9000
                readTimeout = 9000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            val payload = JSONObject().apply {
                put("chat_id", chat)
                put("text", messageText)
            }.toString()
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(payload) }
            val code = conn.responseCode
            val responseText = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.readText().orEmpty()
            conn.disconnect()
            if (code in 200..299) {
                Pair(true, "✅ تم إرسال رسالة تليجرام بنجاح!")
            } else {
                val desc = runCatching { JSONObject(responseText).optString("description") }.getOrDefault("")
                Pair(false, "❌ فشل الإرسال (HTTP $code): ${desc.ifBlank { "تحقق من Token و Chat ID" }}")
            }
        } catch (e: Exception) {
            Pair(false, "❌ تعذر الاتصال بتليجرام: ${e.localizedMessage ?: "لا يوجد اتصال"}")
        }
    }

    suspend fun sendTelegramDocumentBackup(
        botToken: String,
        chatId: String,
        fileName: String,
        jsonContent: String,
        caption: String
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val token = botToken.trim()
        val chat = chatId.trim()
        if (token.isBlank() || chat.isBlank()) {
            return@withContext Pair(false, "أدخل Bot Token و Chat ID أولاً")
        }
        val boundary = "----FluentPathBoundary${System.currentTimeMillis()}"
        return@withContext try {
            val url = URL("https://api.telegram.org/bot$token/sendDocument")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 12000
                readTimeout = 12000
                doOutput = true
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            }
            conn.outputStream.use { out ->
                fun writeField(name: String, value: String) {
                    out.write("--$boundary\r\n".toByteArray())
                    out.write("Content-Disposition: form-data; name=\"$name\"\r\n\r\n".toByteArray())
                    out.write("$value\r\n".toByteArray(Charsets.UTF_8))
                }
                writeField("chat_id", chat)
                writeField("caption", caption.take(900))
                out.write("--$boundary\r\n".toByteArray())
                out.write("Content-Disposition: form-data; name=\"document\"; filename=\"$fileName\"\r\n".toByteArray())
                out.write("Content-Type: application/json\r\n\r\n".toByteArray())
                out.write(jsonContent.toByteArray(Charsets.UTF_8))
                out.write("\r\n--$boundary--\r\n".toByteArray())
                out.flush()
            }
            val code = conn.responseCode
            conn.disconnect()
            if (code in 200..299) {
                Pair(true, "✅ تم إرسال التقرير والنسخة الاحتياطية (JSON) إلى تليجرام!")
            } else {
                Pair(false, "❌ فشل رفع الملف إلى تليجرام (HTTP $code)")
            }
        } catch (e: Exception) {
            Pair(false, "❌ تعذر رفع النسخة الاحتياطية: ${e.localizedMessage ?: "تحقق من الإنترنت"}")
        }
    }
}
