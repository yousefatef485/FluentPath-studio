package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.translation.DocumentTranslationWorker
import com.example.translation.TranslationEngineType
import com.example.translation.TranslationLang
import com.example.ui.components.ArabicTextBlock
import kotlinx.coroutines.delay
import java.io.File
import java.util.UUID

@Composable
fun DocumentTranslatorScreen(
    defaultEngine: TranslationEngineType,
    onSelectDefaultEngine: (TranslationEngineType) -> Unit,
    onDownloadOfflinePack: (TranslationLang, TranslationLang) -> Unit,
    onOpenTranslatedInReader: (title: String, previewText: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var sourceLang by remember { mutableStateOf(TranslationLang.ENGLISH) }
    var targetLang by remember { mutableStateOf(TranslationLang.ARABIC) }
    var engineType by remember { mutableStateOf(defaultEngine) }

    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var pickedFileName by remember { mutableStateOf("") }

    var activeWorkId by remember { mutableStateOf<UUID?>(null) }
    var progressPct by remember { mutableIntStateOf(0) }
    var statusMessage by remember { mutableStateOf("") }
    var isRunning by remember { mutableStateOf(false) }

    var outputFilePath by remember { mutableStateOf("") }
    var outputFileName by remember { mutableStateOf("") }
    var previewText by remember { mutableStateOf("") }
    var segmentsCount by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            pickedUri = uri
            pickedFileName = resolveDisplayName(context, uri)
            errorMessage = null
            outputFilePath = ""
            previewText = ""
        }
    }

    // Poll WorkManager progress cleanly while work is running
    LaunchedEffect(activeWorkId) {
        val id = activeWorkId ?: return@LaunchedEffect
        val wm = WorkManager.getInstance(context)
        while (true) {
            val info = wm.getWorkInfoById(id).get()
            if (info != null) {
                val p = info.progress.getInt(DocumentTranslationWorker.KEY_PROGRESS, progressPct)
                val s = info.progress.getString(DocumentTranslationWorker.KEY_STATUS)
                if (p > 0) progressPct = p
                if (!s.isNullOrBlank()) statusMessage = s

                when (info.state) {
                    WorkInfo.State.SUCCEEDED -> {
                        isRunning = false
                        progressPct = 100
                        outputFilePath = info.outputData.getString(DocumentTranslationWorker.KEY_OUTPUT_PATH).orEmpty()
                        outputFileName = info.outputData.getString(DocumentTranslationWorker.KEY_OUTPUT_NAME).orEmpty()
                        previewText = info.outputData.getString(DocumentTranslationWorker.KEY_PREVIEW_TEXT).orEmpty()
                        segmentsCount = info.outputData.getInt(DocumentTranslationWorker.KEY_SEGMENTS_COUNT, 0)
                        statusMessage = "✅ تمت ترجمة الملف بنجاح ($segmentsCount مقطع) مع الحفاظ على التنسيق!"
                        break
                    }
                    WorkInfo.State.FAILED, WorkInfo.State.CANCELLED -> {
                        isRunning = false
                        errorMessage = info.outputData.getString(DocumentTranslationWorker.KEY_ERROR) ?: "تعذّرت ترجمة الملف"
                        break
                    }
                    else -> Unit
                }
            }
            delay(500L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("doc_trans_back_btn")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("📄 مترجم جميع الملفات بالتنسيق", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("PDF · DOCX · PPTX · XLSX · EPUB · SRT · TXT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }

        // Translation Engine Switcher
        Card(
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("⚙️ محرك الترجمة الهجين", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TranslationEngineType.entries.forEach { eng ->
                        FilterChip(
                            selected = engineType == eng,
                            onClick = {
                                engineType = eng
                                onSelectDefaultEngine(eng)
                            },
                            label = { Text(eng.labelAr) }
                        )
                    }
                }
                OutlinedButton(
                    onClick = { onDownloadOfflinePack(sourceLang, targetLang) },
                    modifier = Modifier.fillMaxWidth().testTag("doc_trans_download_pack_btn")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تحميل حزمة ML Kit الأوفلاين (${sourceLang.labelAr} ↔ ${targetLang.labelAr})")
                }
            }
        }

        // Language Pair Selector
        Card(
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("من: ${sourceLang.labelAr}", fontWeight = FontWeight.Bold)
                    IconButton(onClick = {
                        val tmp = sourceLang
                        sourceLang = targetLang
                        targetLang = tmp
                    }) {
                        Icon(Icons.Rounded.SwapHoriz, contentDescription = "عكس اللغات")
                    }
                    Text("إلى: ${targetLang.labelAr}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TranslationLang.entries.forEach { lang ->
                        FilterChip(
                            selected = targetLang == lang,
                            onClick = {
                                if (lang != sourceLang) targetLang = lang
                            },
                            label = { Text(lang.labelAr) }
                        )
                    }
                }
            }
        }

        // File Picker & Start Translation Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        filePicker.launch(
                            arrayOf(
                                "application/pdf",
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                "application/epub+zip",
                                "text/plain",
                                "application/x-subrip",
                                "*/*"
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("doc_trans_pick_file_btn")
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (pickedFileName.isBlank()) "اختر ملفاً (PDF / Word / PowerPoint / Excel / EPUB / SRT / TXT)" else "📎 $pickedFileName")
                }

                Button(
                    onClick = {
                        val uri = pickedUri ?: return@Button
                        isRunning = true
                        progressPct = 5
                        errorMessage = null
                        statusMessage = "جاري تجهيز مهمة الترجمة في الخلفية (WorkManager)..."
                        activeWorkId = DocumentTranslationWorker.enqueue(
                            context = context,
                            sourceUri = uri,
                            fileName = pickedFileName.ifBlank { "document.txt" },
                            sourceLang = sourceLang,
                            targetLang = targetLang,
                            engineType = engineType
                        )
                    },
                    enabled = pickedUri != null && !isRunning,
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("doc_trans_start_btn")
                ) {
                    Icon(Icons.Rounded.Translate, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isRunning) "جاري الترجمة في الخلفية ($progressPct%)..." else "ترجمة الملف مع الحفاظ على التنسيق")
                }

                if (isRunning || progressPct in 1..99) {
                    LinearProgressIndicator(
                        progress = { (progressPct / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (statusMessage.isNotBlank()) {
                    Text(statusMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                if (!errorMessage.isNullOrBlank()) {
                    Text("⚠️ $errorMessage", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }

        // Result Card: Share / Save + Open in Synchronized Audiobook Reader
        if (outputFilePath.isNotBlank()) {
            Card(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("🎉 الملف المترجم جاهز: $outputFileName", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                val file = File(outputFilePath)
                                if (file.exists()) {
                                    val shareUri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        file
                                    )
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "*/*"
                                        putExtra(Intent.EXTRA_STREAM, shareUri)
                                        putExtra(Intent.EXTRA_SUBJECT, outputFileName)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "مشاركة / حفظ الملف المترجم"))
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("doc_trans_share_btn")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("حفظ / مشاركة")
                        }

                        if (previewText.isNotBlank()) {
                            FilledTonalButton(
                                onClick = {
                                    onOpenTranslatedInReader(
                                        outputFileName.ifBlank { "مستند مترجم" },
                                        previewText
                                    )
                                },
                                modifier = Modifier.weight(1f).testTag("doc_trans_open_reader_btn")
                            ) {
                                Icon(Icons.Rounded.Headphones, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("القارئ الصوتي")
                            }
                        }
                    }

                    if (previewText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ArabicTextBlock(
                                text = previewText,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun resolveDisplayName(context: android.content.Context, uri: Uri): String {
    var name = "document.txt"
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) name = c.getString(idx) ?: name
            }
        }
    }
    return name
}
