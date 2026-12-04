package com.example.creative

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object HybridAIHub {
    private const val PREFS = "fluentpath_hybrid_ai"
    var provider by mutableStateOf("Gemini")
    var apiKey by mutableStateOf("")
    var customEndpoint by mutableStateOf("https://openrouter.ai/api/v1/chat/completions")
    var modelName by mutableStateOf("gemini-2.5-flash")
    var googleAccountEmail by mutableStateOf("")

    fun load(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        provider = p.getString("provider", "Gemini") ?: "Gemini"
        apiKey = p.getString("api_key", "") ?: ""
        customEndpoint = p.getString("endpoint", "https://openrouter.ai/api/v1/chat/completions") ?: "https://openrouter.ai/api/v1/chat/completions"
        modelName = p.getString("model", "gemini-2.5-flash") ?: "gemini-2.5-flash"
        googleAccountEmail = p.getString("google_email", "") ?: ""
    }

    fun save(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("provider", provider)
            .putString("api_key", apiKey)
            .putString("endpoint", customEndpoint)
            .putString("model", modelName)
            .putString("google_email", googleAccountEmail)
            .apply()
    }

    fun analyzeOffline(text: String): String {
        val clean = text.trim()
        if (clean.isEmpty()) return "الرجاء إدخال نص أو اختيار ملف للتحليل."
        val words = clean.split(" ", "\n", "\t", "\r").filter { it.isNotBlank() }
        val sentences = clean.split(".", "!", "?", "؟").filter { it.trim().isNotEmpty() }
        val counts = mutableMapOf<String, Int>()
        for (raw in words) {
            val w = raw.lowercase().trim(',', '.', '!', '?', ':', ';', '"', '\'', '(', ')')
            if (w.length > 2) {
                counts[w] = (counts[w] ?: 0) + 1
            }
        }
        val topWords = counts.entries
            .sortedByDescending { it.value }
            .take(8)
            .joinToString(", ") { entry -> "${entry.key} (${entry.value})" }

        return buildString {
            appendLine("📊 التحليل المحلي الفوري (Offline NLP Engine):")
            appendLine("• عدد الكلمات: ${words.size} كلمة")
            appendLine("• عدد الجمل: ${sentences.size} جملة")
            appendLine("• الكلمات الأكثر تكراراً: ${if (topWords.isEmpty()) "لا يوجد" else topWords}")
            appendLine("• الحالة: يعمل بدون إنترنت 100%.")
        }
    }

    suspend fun executeOnlinePrompt(prompt: String, content: String): String = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext analyzeOffline(content) + "\n💡 أضف مفتاح Gemini أو OpenCode لتفعيل التحليل العميق بالذكاء الاصطناعي."
        }
        runCatching {
            val fullPrompt = "$prompt\n\nالمحتوى:\n${content.take(12000)}"
            if (provider == "Gemini") {
                val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent?key=$apiKey")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json")
                    doOutput = true
                    connectTimeout = 20000
                    readTimeout = 30000
                }
                val body = JSONObject().put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", fullPrompt))
                        )
                    )
                )
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
                val resp = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
                JSONObject(resp).getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
            } else {
                val url = URL(customEndpoint)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Authorization", "Bearer $apiKey")
                    doOutput = true
                    connectTimeout = 20000
                    readTimeout = 30000
                }
                val body = JSONObject()
                    .put("model", modelName)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", fullPrompt)))
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
                val resp = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
                JSONObject(resp).getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content")
            }
        }.getOrElse { e ->
            analyzeOffline(content) + "\n⚠️ تعذر الاتصال بالذكاء الاصطناعي (${e.localizedMessage})، تم التحويل للتحليل المحلي تلقائياً."
        }
    }
}

@Composable
fun HybridAnalyzerAndHubSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = CustomThemeStore.currentPalette
    LaunchedEffect(Unit) {
        HybridAIHub.load(context)
        Cloud10MRepository.loadLocalCacheIfAvailable(context)
    }

    var searchQuery by remember { mutableStateOf("") }
    var inputText by remember { mutableStateOf("") }
    var customCommand by remember { mutableStateOf("حلل هذا النص واستخرج أهم المصطلحات والقواعد مع ترجمتها للعربية") }
    var analysisResult by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf("") }

    val syncProgress by Cloud10MRepository.syncProgress.collectAsState()
    val syncStatus by Cloud10MRepository.syncStatus.collectAsState()

    val matchedWords = remember(searchQuery, syncStatus) {
        Cloud10MRepository.searchWords(searchQuery, 15)
    }
    val matchedSentences = remember(searchQuery, syncStatus) {
        Cloud10MRepository.searchSentences(searchQuery, 10)
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        uri?.let {
            runCatching {
                context.contentResolver.openInputStream(it)?.bufferedReader(Charsets.UTF_8)?.use { r ->
                    inputText = r.readText().take(25000)
                }
                analysisResult = HybridAIHub.analyzeOffline(inputText)
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        // 1. بطاقة مزامنة والبحث في قاعدة الـ 10 ملايين سجل
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = palette.surfaceColor())
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("🗄️ قاعدة البيانات السحابية الضخمة (10,000,000 سجل)", fontWeight = FontWeight.Bold, color = palette.primaryColor())
                Spacer(Modifier.height(4.dp))
                Text(syncStatus, fontSize = 13.sp, color = palette.textColor())
                if (syncProgress > 0f && syncProgress < 1f) {
                    LinearProgressIndicator(progress = { syncProgress }, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { scope.launch { Cloud10MRepository.syncNextBatch(context, 2, 3) } }) {
                        Text(if (Cloud10MRepository.cachedWords.isEmpty()) "بدء المزامنة وحفظ الحزم" else "تحميل حزم إضافية (+)")
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("🔍 ابحث في القاموس والجمل (عربي أو إنجليزي)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                if (matchedWords.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("نتائج المفردات (${matchedWords.size}):", fontWeight = FontWeight.Bold, color = palette.secondaryColor(), fontSize = 14.sp)
                    matchedWords.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${item.word} [${item.level}]", fontWeight = FontWeight.Bold, color = palette.textColor())
                                Text(item.translation, fontSize = 13.sp, color = palette.textColor().copy(alpha = 0.8f))
                            }
                            TextButton(onClick = { DualAccentAudioEngine.speak(context, item.word, "en-US") }) { Text("🇺🇸") }
                            TextButton(onClick = { DualAccentAudioEngine.speak(context, item.word, "en-GB") }) { Text("🇬🇧") }
                        }
                    }
                }

                if (matchedSentences.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("نتائج الجمل السياقية (${matchedSentences.size}):", fontWeight = FontWeight.Bold, color = palette.highlightColor(), fontSize = 14.sp)
                    matchedSentences.forEach { s ->
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text(s.en, color = palette.textColor(), fontWeight = FontWeight.Medium, fontSize = 13.sp)
                            Text(s.ar, color = palette.textColor().copy(alpha = 0.75f), fontSize = 12.sp)
                            Row {
                                TextButton(onClick = { DualAccentAudioEngine.speak(context, s.en, "en-US") }) { Text("🔊 US", fontSize = 11.sp) }
                                TextButton(onClick = { DualAccentAudioEngine.speak(context, s.en, "en-GB") }) { Text("🔊 UK", fontSize = 11.sp) }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // 2. بطاقة محلل الملفات والنصوص الهجين (محلي + Gemini / OpenCode)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = palette.surfaceColor())
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("🤖 محلل الملفات والذكاء الاصطناعي الهجين", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = palette.secondaryColor())
                Spacer(Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = HybridAIHub.provider == "Gemini",
                        onClick = { HybridAIHub.provider = "Gemini"; HybridAIHub.modelName = "gemini-2.5-flash"; HybridAIHub.save(context) },
                        label = { Text("ربط مع Google Gemini") }
                    )
                    FilterChip(
                        selected = HybridAIHub.provider == "OpenCode",
                        onClick = { HybridAIHub.provider = "OpenCode"; HybridAIHub.save(context) },
                        label = { Text("ربط مع OpenCode / API") }
                    )
                }

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = HybridAIHub.googleAccountEmail,
                    onValueChange = { HybridAIHub.googleAccountEmail = it; HybridAIHub.save(context) },
                    label = { Text("حساب Google المرتبط (Email)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = HybridAIHub.apiKey,
                    onValueChange = { HybridAIHub.apiKey = it; HybridAIHub.save(context) },
                    label = { Text("مفتاح API (${HybridAIHub.provider})") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { filePicker.launch(arrayOf("text/*", "application/*")) }) {
                        Text("📂 استيراد ملف للتحليل")
                    }
                    Button(onClick = { analysisResult = HybridAIHub.analyzeOffline(inputText) }) {
                        Text("⚡ تحليل محلي فوري")
                    }
                }

                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    label = { Text("النص أو محتوى الملف") },
                    modifier = Modifier.fillMaxWidth().height(100.dp)
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = customCommand,
                    onValueChange = { customCommand = it },
                    label = { Text("اطلب أي أمر ينفذه الذكاء الاصطناعي") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    enabled = !isLoading,
                    onClick = {
                        isLoading = true
                        scope.launch {
                            analysisResult = HybridAIHub.executeOnlinePrompt(customCommand, inputText)
                            isLoading = false
                        }
                    }
                ) {
                    Text(if (isLoading) "جاري التنفيذ..." else "✨ تنفيذ الطلب بالذكاء الاصطناعي")
                }

                if (analysisResult.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = palette.backgroundColor(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(analysisResult, modifier = Modifier.padding(12.dp), color = palette.textColor(), fontSize = 14.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // 3. زر البحث اليدوي عن التحديثات داخل الإعدادات فقط
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = palette.surfaceColor())
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("التحديثات اليدوية للتطبيق", fontWeight = FontWeight.Bold, color = palette.textColor())
                    if (updateStatus.isNotBlank()) {
                        Text(updateStatus, fontSize = 12.sp, color = palette.secondaryColor())
                    }
                }
                IconButton(onClick = {
                    updateStatus = "تم فتح صفحة الإصدارات الرسمية على GitHub"
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/yousefatef485/FluentPath-studio/releases"))
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                    }
                }) {
                    Text("🔄", fontSize = 22.sp)
                }
            }
        }
    }
}
