package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

data class GrammarChapter(
    val number: Int,
    val level: String,
    val title: String,
    val arabicTitle: String,
    val summary: String,
    val arabicExplanation: String,
    val tableHeaders: List<String>,
    val tableRows: List<List<String>>,
    val quizQuestion: String,
    val quizOptions: List<String>,
    val quizAnswerIndex: Int,
    val quizArabicTip: String
)

data class GrammarBook(
    val id: String,
    val title: String,
    val arabicTitle: String,
    val description: String,
    val chapters: List<GrammarChapter>
)

data class BilingualParagraph(
    val en: String,
    val ar: String
)

data class StoryChapter(
    val number: Int,
    val level: String,
    val title: String,
    val arabicTitle: String,
    val paragraphs: List<BilingualParagraph>,
    val keyWords: List<String>
)

data class StoryBook(
    val id: String,
    val title: String,
    val arabicTitle: String,
    val description: String,
    val chapters: List<StoryChapter>
)

data class ParsedDocumentContent(
    val title: String,
    val fileType: String,
    val chapters: List<Pair<String, String>>,
    val previewBitmaps: List<Bitmap> = emptyList()
)

object BookRepository {

    suspend fun loadGrammarHandbook(context: Context): GrammarBook = withContext(Dispatchers.IO) {
        val raw = context.assets.open("books/grammar_handbook.json").bufferedReader().use { it.readText() }
        val root = JSONObject(raw)
        val arr = root.getJSONArray("chapters")
        val chapters = (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val headersArr = obj.optJSONArray("tableHeaders") ?: JSONArray()
            val headers = (0 until headersArr.length()).map { headersArr.getString(it) }
            val rowsArr = obj.optJSONArray("tableRows") ?: JSONArray()
            val rows = (0 until rowsArr.length()).map { r ->
                val rowArr = rowsArr.getJSONArray(r)
                (0 until rowArr.length()).map { rowArr.getString(it) }
            }
            val optsArr = obj.optJSONArray("quizOptions") ?: JSONArray()
            val opts = (0 until optsArr.length()).map { optsArr.getString(it) }
            GrammarChapter(
                number = obj.optInt("number", i + 1),
                level = obj.optString("level", "B1"),
                title = obj.optString("title", ""),
                arabicTitle = obj.optString("arabicTitle", ""),
                summary = obj.optString("summary", ""),
                arabicExplanation = obj.optString("arabicExplanation", ""),
                tableHeaders = headers,
                tableRows = rows,
                quizQuestion = obj.optString("quizQuestion", ""),
                quizOptions = opts,
                quizAnswerIndex = obj.optInt("quizAnswerIndex", 0),
                quizArabicTip = obj.optString("quizArabicTip", "")
            )
        }
        GrammarBook(
            id = root.optString("id", "grammar_handbook"),
            title = root.optString("title", "English Grammar Handbook"),
            arabicTitle = root.optString("arabicTitle", "مرجع القواعد الشامل"),
            description = root.optString("description", ""),
            chapters = chapters
        )
    }

    suspend fun loadBilingualStories(context: Context): StoryBook = withContext(Dispatchers.IO) {
        val raw = context.assets.open("books/bilingual_stories.json").bufferedReader().use { it.readText() }
        val root = JSONObject(raw)
        val arr = root.getJSONArray("chapters")
        val chapters = (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val pArr = obj.optJSONArray("paragraphs") ?: JSONArray()
            val paragraphs = (0 until pArr.length()).map { p ->
                val po = pArr.getJSONObject(p)
                BilingualParagraph(po.optString("en", ""), po.optString("ar", ""))
            }
            val kwArr = obj.optJSONArray("keyWords") ?: JSONArray()
            val kws = (0 until kwArr.length()).map { kwArr.getString(it) }
            StoryChapter(
                number = obj.optInt("number", i + 1),
                level = obj.optString("level", "A1"),
                title = obj.optString("title", ""),
                arabicTitle = obj.optString("arabicTitle", ""),
                paragraphs = paragraphs,
                keyWords = kws
            )
        }
        StoryBook(
            id = root.optString("id", "bilingual_stories"),
            title = root.optString("title", "Bilingual Stories"),
            arabicTitle = root.optString("arabicTitle", "كتاب القصص ثنائية اللغة"),
            description = root.optString("description", ""),
            chapters = chapters
        )
    }

    fun getDisplayName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val name = c.getString(0)
                if (!name.isNullOrBlank()) return name
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "Imported Document"
    }

    suspend fun parseUriDocument(context: Context, uri: Uri, maxPdfRenderPages: Int = 5): ParsedDocumentContent =
        withContext(Dispatchers.IO) {
            val fileName = getDisplayName(context, uri)
            val lower = fileName.lowercase()
            val mime = context.contentResolver.getType(uri).orEmpty().lowercase()

            when {
                lower.endsWith(".epub") || mime.contains("epub") -> {
                    val chapters = extractEpubChapters(context, uri)
                    ParsedDocumentContent(
                        title = fileName.substringBeforeLast('.'),
                        fileType = "EPUB",
                        chapters = chapters.ifEmpty { listOf("Chapter 1" to "No readable XHTML text found in EPUB.") }
                    )
                }
                lower.endsWith(".pdf") || mime.contains("pdf") -> {
                    val bitmaps = renderPdfPages(context, uri, maxPdfRenderPages)
                    val extractedText = extractBasicPdfText(context, uri)
                    val chunks = if (extractedText.isNotBlank()) {
                        chunkText(extractedText, 3500).mapIndexed { idx, s -> "Section ${idx + 1}" to s }
                    } else {
                        listOf("PDF Pages (${bitmaps.size})" to "Rendered ${bitmaps.size} page(s) visually. Use Multimodal Geo-AI or Reader below.")
                    }
                    ParsedDocumentContent(
                        title = fileName.substringBeforeLast('.'),
                        fileType = "PDF",
                        chapters = chunks,
                        previewBitmaps = bitmaps
                    )
                }
                else -> {
                    val type = when {
                        lower.endsWith(".las") -> "LAS"
                        lower.endsWith(".csv") -> "CSV"
                        else -> "TXT"
                    }
                    val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                    val chunks = chunkText(text, 3500).mapIndexed { idx, s -> "Part ${idx + 1}" to s }
                    ParsedDocumentContent(
                        title = fileName.substringBeforeLast('.'),
                        fileType = type,
                        chapters = chunks.ifEmpty { listOf("Part 1" to text) }
                    )
                }
            }
        }

    fun chunkText(raw: String, maxChars: Int = 3500): List<String> {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return emptyList()
        val chunks = mutableListOf<String>()
        var start = 0
        while (start < cleaned.length) {
            var end = (start + maxChars).coerceAtMost(cleaned.length)
            if (end < cleaned.length) {
                val breakIdx = cleaned.lastIndexOf('\n', end).takeIf { it > start + maxChars / 2 }
                    ?: cleaned.lastIndexOf(' ', end).takeIf { it > start + maxChars / 2 }
                if (breakIdx != null) end = breakIdx
            }
            chunks.add(cleaned.substring(start, end).trim())
            start = end
        }
        return chunks.filter { it.isNotBlank() }
    }

    private fun extractEpubChapters(context: Context, uri: Uri): List<Pair<String, String>> {
        val chapters = mutableListOf<Pair<String, String>>()
        context.contentResolver.openInputStream(uri)?.use { input ->
            ZipInputStream(input).use { zis ->
                var entry = zis.nextEntry
                var index = 1
                while (entry != null) {
                    val name = entry.name.lowercase()
                    if (!entry.isDirectory && (name.endsWith(".xhtml") || name.endsWith(".html") || name.endsWith(".htm"))) {
                        val bos = ByteArrayOutputStream()
                        val buf = ByteArray(4096)
                        var len: Int
                        while (zis.read(buf).also { len = it } > 0) {
                            bos.write(buf, 0, len)
                        }
                        val html = bos.toString("UTF-8")
                        val plain = html
                            .replace(Regex("<script[\\s\\S]*?</script>", RegexOption.IGNORE_CASE), " ")
                            .replace(Regex("<style[\\s\\S]*?</style>", RegexOption.IGNORE_CASE), " ")
                            .replace(Regex("<[^>]+>"), " ")
                            .replace("&nbsp;", " ")
                            .replace("&amp;", "&")
                            .replace("&quot;", "\"")
                            .replace(Regex("\\s+"), " ")
                            .trim()
                        if (plain.length > 80) {
                            chapters.add("Chapter $index" to plain)
                            index++
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        return chapters
    }

    private fun renderPdfPages(context: Context, uri: Uri, maxPages: Int): List<Bitmap> {
        val bitmaps = mutableListOf<Bitmap>()
        try {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = renderer.pageCount.coerceAtMost(maxPages)
                    for (i in 0 until count) {
                        renderer.openPage(i).use { page ->
                            val scale = (1080f / page.width.coerceAtLeast(1)).coerceIn(0.8f, 1.8f)
                            val bmp = Bitmap.createBitmap(
                                (page.width * scale).toInt().coerceAtLeast(100),
                                (page.height * scale).toInt().coerceAtLeast(100),
                                Bitmap.Config.ARGB_8888
                            )
                            bmp.eraseColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmaps.add(bmp)
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }
        return bitmaps
    }

    private fun extractBasicPdfText(context: Context, uri: Uri): String {
        return try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return ""
            val raw = String(bytes, Charsets.ISO_8859_1)
            val sb = StringBuilder()
            val regex = Regex("\\(([^()]{3,200})\\)\\s*Tj")
            regex.findAll(raw).take(600).forEach { match ->
                val cleaned = match.groupValues[1]
                    .replace("\\n", " ")
                    .replace("\\r", " ")
                    .replace(Regex("[^\\x20-\\x7E]"), "")
                    .trim()
                if (cleaned.length >= 2) {
                    sb.append(cleaned).append(' ')
                }
            }
            sb.toString().replace(Regex("\\s+"), " ").trim()
        } catch (_: Exception) {
            ""
        }
    }

    fun encodeChaptersToJson(chapters: List<Pair<String, String>>): String {
        val arr = JSONArray()
        chapters.forEach { (title, body) ->
            arr.put(JSONObject().apply {
                put("title", title)
                put("body", body)
            })
        }
        return arr.toString()
    }

    fun decodeChaptersFromJson(json: String): List<Pair<String, String>> {
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                obj.optString("title", "Chapter ${i + 1}") to obj.optString("body", "")
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
