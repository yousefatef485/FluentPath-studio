package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.CustomAiFeatureRow
import com.example.data.DictionaryEntry
import com.example.data.OfflineDictionaryHelper
import com.example.data.SpeechAccent
import com.example.ui.components.OfflineArabicBanner
import com.example.ui.theme.LocalFluentTypographyConfig
import com.example.util.ExternalLinksHelper

private data class FeatureStarterTemplate(
    val emoji: String,
    val title: String,
    val prompt: String
)

private val starterTemplates = listOf(
    FeatureStarterTemplate(
        "🧠",
        "Custom Quiz Generator",
        "Build a bilingual English Grammar & Vocabulary Quick Quiz mini-app with 10 interactive questions, instant Arabic tips, score counter, speak button via FluentPathBridge.speak, and XP rewards via FluentPathBridge.addXp."
    ),
    FeatureStarterTemplate(
        "🪨",
        "Geophysics Formula Calculator",
        "Build an interactive Geology & Geophysics Calculator for Archie's Water Saturation (Sw), Bouguer Gravity Correction, and Seismic Acoustic Impedance (Z = rho * Vp) with bilingual Arabic/English inputs, unit tips, and save history via FluentPathBridge.saveModuleData."
    ),
    FeatureStarterTemplate(
        "✅",
        "Daily Habit & Vocab Tracker",
        "Build a Daily English Study Habit & Vocabulary Streak Tracker where I can add custom daily tasks and new words, check them off, speak words using FluentPathBridge.speak, save words via FluentPathBridge.saveWord, and persist state offline with FluentPathBridge.saveModuleData."
    ),
    FeatureStarterTemplate(
        "💬",
        "Interactive Dialogue Simulator",
        "Build an interactive branching Job Interview & Tech Briefing English Dialogue Simulator with selectable responses, pronunciation playback via FluentPathBridge.speak, Arabic translation toggle, and Fahhemni deep-dive via FluentPathBridge.openFahhemni."
    )
)

@Composable
fun AiFeatureStudioScreen(
    features: List<CustomAiFeatureRow>,
    generating: Boolean,
    error: String?,
    isOnline: Boolean,
    onBack: () -> Unit,
    onGenerateOrRefine: (String, CustomAiFeatureRow?, Boolean, String, String, Boolean, (CustomAiFeatureRow) -> Unit) -> Unit,
    onRunFeature: (CustomAiFeatureRow) -> Unit,
    onTogglePin: (CustomAiFeatureRow) -> Unit,
    onDuplicate: (CustomAiFeatureRow) -> Unit,
    onDelete: (String) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val isAr = LocalFluentTypographyConfig.current.isArabicUi
    val primaryHex = String.format("#%06X", 0xFFFFFF and MaterialTheme.colorScheme.primary.toArgb())
    val bgHex = String.format("#%06X", 0xFFFFFF and MaterialTheme.colorScheme.background.toArgb())
    val isDark = MaterialTheme.colorScheme.background.toArgb().let {
        val r = AndroidColor.red(it)
        val g = AndroidColor.green(it)
        val b = AndroidColor.blue(it)
        (r * 0.299 + g * 0.587 + b * 0.114) < 128
    }

    var prompt by remember { mutableStateOf("") }
    var editingFeature by remember { mutableStateOf<CustomAiFeatureRow?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("feature_studio_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "✨ ${stringResource(R.string.feature_studio_title)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = stringResource(R.string.feature_studio_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OfflineArabicBanner(isOnline = isOnline)
            }

            // Starter Templates
            item {
                Text("⚡ Starter Templates", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    starterTemplates.forEach { tpl ->
                        FilledTonalButton(
                            onClick = {
                                editingFeature = null
                                prompt = tpl.prompt
                            }
                        ) {
                            Text("${tpl.emoji} ${tpl.title}")
                        }
                    }
                }
            }

            // Creation / Refinement Box
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (editingFeature != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "🛠️ Refining: ${editingFeature?.iconEmoji} ${editingFeature?.titleAr}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                OutlinedButton(onClick = { editingFeature = null }) {
                                    Text(stringResource(R.string.cancel))
                                }
                            }
                        }
                        OutlinedTextField(
                            value = prompt,
                            onValueChange = { prompt = it },
                            label = {
                                Text(
                                    if (editingFeature != null) "Describe what to improve or add…"
                                    else "Describe any tool, calculator, game, or study tracker in Arabic or English…"
                                )
                            },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth().testTag("feature_studio_prompt_input")
                        )

                        Button(
                            onClick = {
                                onGenerateOrRefine(
                                    prompt,
                                    editingFeature,
                                    isDark,
                                    primaryHex,
                                    bgHex,
                                    isAr
                                ) { created ->
                                    prompt = ""
                                    editingFeature = null
                                    onRunFeature(created)
                                }
                            },
                            enabled = !generating && prompt.isNotBlank() && isOnline,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("feature_studio_generate_btn")
                        ) {
                            if (generating) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    stringResource(
                                        if (editingFeature != null) R.string.feature_studio_refine
                                        else R.string.feature_studio_create
                                    )
                                )
                            }
                        }

                        if (error != null) {
                            Text(error, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // Saved Parallel Features List
            item {
                Text(
                    text = "🧩 ${stringResource(R.string.feature_studio_my_features)} (${features.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (features.isEmpty()) {
                item {
                    Text(
                        text = "لا توجد أدوات مخصصة بعد — اختر أحد القوالب بالأعلى أو اكتب فكرتك لتوليد وتشغيل ميزتك الموازية فوراً!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(features, key = { it.id }) { feat ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(feat.iconEmoji, style = MaterialTheme.typography.headlineSmall)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isAr) feat.titleAr else feat.titleEn,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${feat.category} · ${feat.descriptionAr}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { onRunFeature(feat) },
                                    modifier = Modifier.testTag("run_feature_${feat.id}")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Run")
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(onClick = { onTogglePin(feat) }) {
                                    Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(if (feat.isPinned) R.string.feature_studio_unpin else R.string.feature_studio_pin))
                                }
                                OutlinedButton(onClick = {
                                    editingFeature = feat
                                    prompt = ""
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.feature_studio_refine))
                                }
                                OutlinedButton(onClick = { onDuplicate(feat) }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.feature_studio_duplicate))
                                }
                                OutlinedButton(onClick = {
                                    ExternalLinksHelper.shareTextContent(
                                        context = context,
                                        subject = "${feat.titleEn}.html",
                                        content = feat.htmlBundle,
                                        chooserTitle = context.getString(R.string.feature_studio_export_html)
                                    )
                                }) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.feature_studio_export_html))
                                }
                                OutlinedButton(onClick = { onDelete(feat.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.feature_studio_delete))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private class FluentPathWebBridge(
    private val moduleId: String,
    private val offlineDb: OfflineDictionaryHelper,
    private val onSpeak: (String, SpeechAccent) -> Unit,
    private val onSaveWord: (DictionaryEntry) -> Unit,
    private val onAddXp: (Long) -> Unit,
    private val onOpenFahhemni: (String) -> Unit
) {
    @JavascriptInterface
    fun speak(text: String, accent: String?) {
        val acc = if (accent.equals("UK", true)) SpeechAccent.UK else SpeechAccent.US
        onSpeak(text, acc)
    }

    @JavascriptInterface
    fun saveWord(word: String, arabic: String, phonetic: String?) {
        onSaveWord(
            DictionaryEntry(
                word = word.trim(),
                phonetic = phonetic.orEmpty(),
                arabicMeaning = arabic.trim(),
                example = "",
                category = "AI Feature"
            )
        )
    }

    @JavascriptInterface
    fun addXp(amount: Int) {
        onAddXp(amount.coerceIn(1, 50).toLong())
    }

    @JavascriptInterface
    fun openFahhemni(topic: String) {
        onOpenFahhemni(topic)
    }

    @JavascriptInterface
    fun saveModuleData(json: String) {
        offlineDb.saveCustomFeatureModuleStateSync(moduleId, json.take(64_000))
    }

    @JavascriptInterface
    fun loadModuleData(): String {
        return offlineDb.loadCustomFeatureModuleStateSync(moduleId)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CustomAiFeatureRunnerScreen(
    feature: CustomAiFeatureRow,
    offlineDb: OfflineDictionaryHelper,
    onBack: () -> Unit,
    onSpeak: (String, SpeechAccent) -> Unit,
    onSaveWord: (DictionaryEntry) -> Unit,
    onAddXp: (Long) -> Unit,
    onOpenFahhemni: (String) -> Unit
) {
    BackHandler { onBack() }
    val isAr = LocalFluentTypographyConfig.current.isArabicUi

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("feature_runner_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
                Text(
                    text = "${feature.iconEmoji} ${if (isAr) feature.titleAr else feature.titleEn}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            val url = request?.url?.toString().orEmpty()
                            // Strictly block external navigation inside sandboxed mini-app
                            return !url.startsWith("file:///android_asset/") && !url.startsWith("about:blank")
                        }
                    }
                    addJavascriptInterface(
                        FluentPathWebBridge(
                            moduleId = feature.id,
                            offlineDb = offlineDb,
                            onSpeak = onSpeak,
                            onSaveWord = onSaveWord,
                            onAddXp = onAddXp,
                            onOpenFahhemni = onOpenFahhemni
                        ),
                        "FluentPathBridge"
                    )
                    loadDataWithBaseURL(
                        "file:///android_asset/",
                        feature.htmlBundle,
                        "text/html",
                        "UTF-8",
                        null
                    )
                }
            }
        )
    }
}
