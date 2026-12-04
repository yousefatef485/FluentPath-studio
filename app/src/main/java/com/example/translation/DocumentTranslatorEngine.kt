package com.example.translation

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.AppSettings
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import com.example.translation.awaitResult
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class TranslatedDocumentResult(
    val outputFilePath: String,
    val outputFileName: String,
    val extension: String,
    val translatedPreviewText: String,
    val translatedChapters: List<Pair<String, String>> = emptyList(),
    val segmentsTranslated: Int = 0
)

/**
 * Layout-preserving multi-format document translator supporting:
 * - Office XML (.docx, .pptx, .xlsx): translates text runs in-place without breaking tables/images/styles
 * - PDF (.pdf): PdfRenderer + ML Kit OCR bounding boxes -> rebuilt PdfDocument with RTL Arabic layout
 * - EPUB (.epub): translates XHTML chapters in-place while preserving spine/CSS & extracting audio chapters
 * - Subtitles (.srt): preserves sequence numbers & timestamps strictly
 * - Plain text (.txt): preserves paragraph & line formatting
 */
class DocumentTranslatorEngine(
    private val context: Context,
    private val engineManager: TranslationEngineManager = TranslationEngineManager()
) {
    suspend fun translateDocument(
        sourceUri: Uri,
        originalFileName: String,
        sourceLang: TranslationLang,
        targetLang: TranslationLang,
        engineType: TranslationEngineType,
        settings: AppSettings,
        onProgress: (percent: Int, status: String) -> Unit
    ): Result<TranslatedDocumentResult> = withContext(Dispatchers.IO) {
        try {
            val ext = originalFileName.substringAfterLast('.', "txt").lowercase(Locale.US)
            val baseName = originalFileName.substringBeforeLast('.').ifBlank { "document" }
            val outDir = File(context.filesDir, "translated_docs").apply { mkdirs() }
            val outName = "${baseName}_${targetLang.code}.$ext"
            val outFile = File(outDir, outName)

            onProgress(5, "جاري قراءة الملف ($ext)...")
            val result = when (ext) {
                "docx" -> translateOfficeZip(sourceUri, outFile, outName, ext, "word/", Regex("<w:t([^>]*)>(.*?)</w:t>", RegexOption.DOT_MATCHES_ALL), sourceLang, targetLang, engineType, settings, onProgress)
                "pptx" -> translateOfficeZip(sourceUri, outFile, outName, ext, "ppt/slides/", Regex("<a:t([^>]*)>(.*?)</a:t>", RegexOption.DOT_MATCHES_ALL), sourceLang, targetLang, engineType, settings, onProgress)
                "xlsx" -> translateOfficeZip(sourceUri, outFile, outName, ext, "xl/sharedStrings", Regex("<t([^>]*)>(.*?)</t>", RegexOption.DOT_MATCHES_ALL), sourceLang, targetLang, engineType, settings, onProgress)
                "epub" -> translateEpub(sourceUri, outFile, outName, sourceLang, targetLang, engineType, settings, onProgress)
                "pdf" -> translatePdfWithLayout(sourceUri, outFile, outName, sourceLang, targetLang, engineType, settings, onProgress)
                "srt" -> translateSrt(sourceUri, outFile, outName, sourceLang, targetLang, engineType, settings, onProgress)
                else -> translatePlainText(sourceUri, outFile, outName, sourceLang, targetLang, engineType, settings, onProgress)
            }
            onProgress(100, "✅ اكتملت ترجمة الملف بنجاح!")
            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun translateOfficeZip(
        sourceUri: Uri,
        outFile: File,
        outName: String,
        ext: String,
        targetPathPrefix: String,
        tagRegex: Regex,
        sourceLang: TranslationLang,
        targetLang: TranslationLang,
        engineType: TranslationEngineType,
        settings: AppSettings,
        onProgress: (Int, String) -> Unit
    ): TranslatedDocumentResult {
        val rawBytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Unable to read source file")
        val entries = linkedMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(rawBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    entries[entry.name] = zis.readBytes()
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val xmlTargets = entries.keys.filter {
            it.startsWith(targetPathPrefix, ignoreCase = true) && it.endsWith(".xml", ignoreCase = true)
        }
        val previewBuilder = StringBuilder()
        var totalSegments = 0

        xmlTargets.forEachIndexed { fileIdx, entryName ->
            val pct = 15 + ((fileIdx + 1) * 75 / xmlTargets.size.coerceAtLeast(1))
            onProgress(pct, "ترجمة تنسيق XML ($entryName)...")
            val xml = entries[entryName]?.toString(Charsets.UTF_8).orEmpty()
            val matches = tagRegex.findAll(xml).toList()
            val translatable = matches.mapNotNull { m ->
                val inner = unescapeXml(m.groupValues[2])
                if (inner.trim().length >= 2 && inner.any { it.isLetter() }) m to inner else null
            }
            if (translatable.isNotEmpty()) {
                val translatedMap = mutableMapOf<Int, String>()
                translatable.chunked(24).forEachIndexed { chunkIdx, chunk ->
                    val batchTexts = chunk.map { it.second }
                    val res = engineManager.translateBatch(batchTexts, sourceLang, targetLang, engineType, settings)
                    val outTexts = res.getOrDefault(batchTexts)
                    chunk.forEachIndexed { idxInChunk, _ ->
                        val globalIdx = chunkIdx * 24 + idxInChunk
                        translatedMap[globalIdx] = outTexts.getOrElse(idxInChunk) { batchTexts[idxInChunk] }
                    }
                }
                val rebuilt = StringBuilder()
                var lastCursor = 0
                translatable.forEachIndexed { idx, (match, _) ->
                    rebuilt.append(xml.substring(lastCursor, match.range.first))
                    val attrs = match.groupValues[1]
                    val translated = translatedMap[idx].orEmpty()
                    val tagName = match.value.substringAfter('<').substringBefore(' ').substringBefore('>')
                    rebuilt.append("<$tagName$attrs>${escapeXml(translated)}</$tagName>")
                    if (previewBuilder.length < 1800) previewBuilder.append(translated).append(" ")
                    lastCursor = match.range.last + 1
                    totalSegments++
                }
                rebuilt.append(xml.substring(lastCursor))
                entries[entryName] = rebuilt.toString().toByteArray(Charsets.UTF_8)
            }
        }

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            entries.forEach { (name, bytes) ->
                zos.putNextEntry(ZipEntry(name))
                zos.write(bytes)
                zos.closeEntry()
            }
        }
        return TranslatedDocumentResult(
            outputFilePath = outFile.absolutePath,
            outputFileName = outName,
            extension = ext,
            translatedPreviewText = previewBuilder.toString().trim().ifBlank { "تمت ترجمة ملف $ext مع الحفاظ على التنسيق الأصلي." },
            segmentsTranslated = totalSegments
        )
    }

    private suspend fun translateEpub(
        sourceUri: Uri,
        outFile: File,
        outName: String,
        sourceLang: TranslationLang,
        targetLang: TranslationLang,
        engineType: TranslationEngineType,
        settings: AppSettings,
        onProgress: (Int, String) -> Unit
    ): TranslatedDocumentResult {
        val rawBytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Unable to read EPUB file")
        val entries = linkedMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(rawBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) entries[entry.name] = zis.readBytes()
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val htmlRegex = Regex("<(p|h1|h2|h3|h4|li)([^>]*)>(.*?)</\\1>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
        val htmlFiles = entries.keys.filter {
            it.endsWith(".xhtml", true) || it.endsWith(".html", true) || it.endsWith(".htm", true)
        }.sorted()

        val chapters = mutableListOf<Pair<String, String>>()
        val preview = StringBuilder()
        var totalSegments = 0

        htmlFiles.forEachIndexed { fileIdx, name ->
            val pct = 15 + ((fileIdx + 1) * 75 / htmlFiles.size.coerceAtLeast(1))
            onProgress(pct, "ترجمة فصل EPUB ${fileIdx + 1}/${htmlFiles.size}...")
            val html = entries[name]?.toString(Charsets.UTF_8).orEmpty()
            val matches = htmlRegex.findAll(html).toList()
            val chapterText = StringBuilder()
            val translatable = matches.mapNotNull { m ->
                val plain = m.groupValues[3].replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
                if (plain.length >= 2) m to plain else null
            }
            if (translatable.isNotEmpty()) {
                val translatedList = mutableListOf<String>()
                translatable.chunked(18).forEach { chunk ->
                    val texts = chunk.map { it.second }
                    val res = engineManager.translateBatch(texts, sourceLang, targetLang, engineType, settings)
                    translatedList.addAll(res.getOrDefault(texts))
                }
                val rebuilt = StringBuilder()
                var last = 0
                translatable.forEachIndexed { idx, (m, _) ->
                    val tag = m.groupValues[1]
                    val attrs = m.groupValues[2]
                    val tr = translatedList.getOrElse(idx) { m.groupValues[3] }
                    rebuilt.append(html.substring(last, m.range.first))
                    val dirAttr = if (targetLang == TranslationLang.ARABIC && !attrs.contains("dir=")) " dir=\"rtl\"" else ""
                    rebuilt.append("<$tag$attrs$dirAttr>${escapeXml(tr)}</$tag>")
                    chapterText.append(tr).append("\n\n")
                    if (preview.length < 1600) preview.append(tr).append("\n")
                    last = m.range.last + 1
                    totalSegments++
                }
                rebuilt.append(html.substring(last))
                entries[name] = rebuilt.toString().toByteArray(Charsets.UTF_8)
                if (chapterText.isNotBlank()) {
                    chapters.add("Chapter ${chapters.size + 1}" to chapterText.toString().trim())
                }
            }
        }

        ZipOutputStream(FileOutputStream(outFile)).use { zos ->
            entries.forEach { (name, bytes) ->
                zos.putNextEntry(ZipEntry(name))
                zos.write(bytes)
                zos.closeEntry()
            }
        }

        return TranslatedDocumentResult(
            outputFilePath = outFile.absolutePath,
            outputFileName = outName,
            extension = "epub",
            translatedPreviewText = preview.toString().trim(),
            translatedChapters = chapters,
            segmentsTranslated = totalSegments
        )
    }

    private suspend fun translatePdfWithLayout(
        sourceUri: Uri,
        outFile: File,
        outName: String,
        sourceLang: TranslationLang,
        targetLang: TranslationLang,
        engineType: TranslationEngineType,
        settings: AppSettings,
        onProgress: (Int, String) -> Unit
    ): TranslatedDocumentResult {
        val pfd = context.contentResolver.openFileDescriptor(sourceUri, "r")
            ?: throw IllegalStateException("Unable to open PDF descriptor")
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val outPdf = PdfDocument()
        val preview = StringBuilder()
        var totalSegments = 0

        try {
            PdfRenderer(pfd).use { renderer ->
                val pageCount = renderer.pageCount.coerceAtMost(35)
                for (i in 0 until pageCount) {
                    val pct = 10 + ((i + 1) * 80 / pageCount.coerceAtLeast(1))
                    onProgress(pct, "تحليل وترجمة صفحة PDF ${i + 1}/$pageCount...")
                    renderer.openPage(i).use { page ->
                        val scale = 2
                        val width = (page.width * scale).coerceIn(400, 1800)
                        val height = (page.height * scale).coerceIn(500, 2400)
                        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                        val visionText = recognizer.process(InputImage.fromBitmap(bmp, 0)).awaitResult()
                        val blocks = visionText.textBlocks.filter { it.text.isNotBlank() && it.boundingBox != null }
                        val blockTexts = blocks.map { it.text.replace("\n", " ").trim() }
                        val translatedBlocks = if (blockTexts.isNotEmpty()) {
                            engineManager.translateBatch(blockTexts, sourceLang, targetLang, engineType, settings)
                                .getOrDefault(blockTexts)
                        } else emptyList()

                        val pageInfo = PdfDocument.PageInfo.Builder(width, height, i + 1).create()
                        val outPage = outPdf.startPage(pageInfo)
                        val canvas = outPage.canvas
                        // Draw original page backdrop (preserves charts, diagrams, figures, tables)
                        canvas.drawBitmap(bmp, 0f, 0f, null)

                        val coverPaint = Paint().apply {
                            color = Color.argb(242, 255, 255, 255)
                            style = Paint.Style.FILL
                        }
                        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = Color.rgb(15, 23, 42)
                        }

                        blocks.forEachIndexed { bIdx, block ->
                            val box = block.boundingBox ?: return@forEachIndexed
                            val translated = translatedBlocks.getOrElse(bIdx) { block.text }
                            val boxW = box.width().coerceAtLeast(80)
                            val estFontSize = (box.height().toFloat() / block.lines.size.coerceAtLeast(1) * 0.72f)
                                .coerceIn(14f, 38f)
                            textPaint.textSize = estFontSize
                            canvas.drawRect(
                                RectF(
                                    (box.left - 4).toFloat().coerceAtLeast(0f),
                                    (box.top - 4).toFloat().coerceAtLeast(0f),
                                    (box.right + 4).toFloat().coerceAtMost(width.toFloat()),
                                    (box.bottom + 4).toFloat().coerceAtMost(height.toFloat())
                                ),
                                coverPaint
                            )
                            val alignment = if (targetLang == TranslationLang.ARABIC) {
                                Layout.Alignment.ALIGN_OPPOSITE
                            } else {
                                Layout.Alignment.ALIGN_NORMAL
                            }
                            val layout = StaticLayout.Builder
                                .obtain(translated, 0, translated.length, textPaint, boxW)
                                .setAlignment(alignment)
                                .setIncludePad(false)
                                .build()
                            canvas.save()
                            canvas.translate(box.left.toFloat(), box.top.toFloat())
                            layout.draw(canvas)
                            canvas.restore()

                            if (preview.length < 1600) preview.append(translated).append("\n")
                            totalSegments++
                        }

                        outPdf.finishPage(outPage)
                        bmp.recycle()
                    }
                }
            }
            FileOutputStream(outFile).use { fos -> outPdf.writeTo(fos) }
        } finally {
            outPdf.close()
            recognizer.close()
            pfd.close()
        }

        return TranslatedDocumentResult(
            outputFilePath = outFile.absolutePath,
            outputFileName = outName,
            extension = "pdf",
            translatedPreviewText = preview.toString().trim().ifBlank { "تم إعادة بناء ملف PDF مترجماً مع الحفاظ على الإحداثيات والتخطيط." },
            segmentsTranslated = totalSegments
        )
    }

    private suspend fun translateSrt(
        sourceUri: Uri,
        outFile: File,
        outName: String,
        sourceLang: TranslationLang,
        targetLang: TranslationLang,
        engineType: TranslationEngineType,
        settings: AppSettings,
        onProgress: (Int, String) -> Unit
    ): TranslatedDocumentResult {
        val raw = context.contentResolver.openInputStream(sourceUri)?.bufferedReader()?.use { it.readText() }.orEmpty()
        val blocks = raw.replace("\r\n", "\n").split(Regex("\n{2,}")).filter { it.isNotBlank() }
        val textEntries = mutableListOf<Pair<Int, String>>()
        val parsedBlocks = blocks.mapIndexed { idx, block ->
            val lines = block.lines()
            if (lines.size >= 3 && lines[1].contains("-->")) {
                val dialogue = lines.drop(2).joinToString(" ").trim()
                textEntries.add(idx to dialogue)
                Triple(lines[0], lines[1], dialogue)
            } else {
                Triple(block, "", "")
            }
        }

        val translatedMap = mutableMapOf<Int, String>()
        val chunks = textEntries.chunked(25)
        chunks.forEachIndexed { cIdx, chunk ->
            val pct = 15 + ((cIdx + 1) * 75 / chunks.size.coerceAtLeast(1))
            onProgress(pct, "ترجمة ملف الترجمة SRT (${cIdx + 1}/${chunks.size})...")
            val batch = chunk.map { it.second }
            val res = engineManager.translateBatch(batch, sourceLang, targetLang, engineType, settings).getOrDefault(batch)
            chunk.forEachIndexed { i, (blockIdx, orig) ->
                translatedMap[blockIdx] = res.getOrElse(i) { orig }
            }
        }

        val rebuilt = StringBuilder()
        parsedBlocks.forEachIndexed { idx, (indexLine, timeLine, _) ->
            if (timeLine.isNotBlank()) {
                rebuilt.append(indexLine).append("\n")
                rebuilt.append(timeLine).append("\n")
                rebuilt.append(translatedMap[idx].orEmpty()).append("\n\n")
            } else {
                rebuilt.append(indexLine).append("\n\n")
            }
        }
        val finalSrt = rebuilt.toString().trim()
        outFile.writeText(finalSrt, Charsets.UTF_8)
        return TranslatedDocumentResult(
            outputFilePath = outFile.absolutePath,
            outputFileName = outName,
            extension = "srt",
            translatedPreviewText = finalSrt.take(1600),
            segmentsTranslated = textEntries.size
        )
    }

    private suspend fun translatePlainText(
        sourceUri: Uri,
        outFile: File,
        outName: String,
        sourceLang: TranslationLang,
        targetLang: TranslationLang,
        engineType: TranslationEngineType,
        settings: AppSettings,
        onProgress: (Int, String) -> Unit
    ): TranslatedDocumentResult {
        val raw = context.contentResolver.openInputStream(sourceUri)?.bufferedReader()?.use { it.readText() }.orEmpty()
        val paragraphs = raw.replace("\r\n", "\n").split(Regex("\n{2,}")).map { it.trim() }.filter { it.isNotBlank() }
        val translatedParagraphs = mutableListOf<String>()
        val chunks = paragraphs.chunked(12)
        chunks.forEachIndexed { idx, chunk ->
            val pct = 15 + ((idx + 1) * 75 / chunks.size.coerceAtLeast(1))
            onProgress(pct, "ترجمة فقرات النص (${idx + 1}/${chunks.size})...")
            val res = engineManager.translateBatch(chunk, sourceLang, targetLang, engineType, settings).getOrDefault(chunk)
            translatedParagraphs.addAll(res)
        }
        val fullTranslated = translatedParagraphs.joinToString("\n\n")
        outFile.writeText(fullTranslated, Charsets.UTF_8)
        val chapters = translatedParagraphs.chunked(8).mapIndexed { i, grp ->
            "Chapter ${i + 1}" to grp.joinToString("\n\n")
        }
        return TranslatedDocumentResult(
            outputFilePath = outFile.absolutePath,
            outputFileName = outName,
            extension = "txt",
            translatedPreviewText = fullTranslated.take(1800),
            translatedChapters = chapters,
            segmentsTranslated = translatedParagraphs.size
        )
    }

    private fun escapeXml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    private fun unescapeXml(input: String): String = input
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&amp;", "&")
}
