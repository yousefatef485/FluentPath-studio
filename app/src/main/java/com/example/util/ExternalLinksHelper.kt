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

    

    
}
