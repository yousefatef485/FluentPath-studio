package com.example.creative

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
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
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object SecureVault {
    private const val KEY_ALIAS = "FluentPathApiVaultKey"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private fun getOrCreateSecretKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (ks.containsAlias(KEY_ALIAS)) {
            return (ks.getEntry(KEY_ALIAS, null) as KeyStore.SecretKeyEntry).secretKey
        }
        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        keyGen.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return keyGen.generateKey()
    }

    fun encrypt(plainText: String): String {
        if (plainText.isBlank()) return ""
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            Base64.encodeToString(iv + encrypted, Base64.NO_WRAP)
        }.getOrDefault("")
    }

    fun decrypt(cipherBase64: String): String {
        if (cipherBase64.isBlank()) return ""
        return runCatching {
            val combined = Base64.decode(cipherBase64, Base64.NO_WRAP)
            if (combined.size <= 12) return ""
            val iv = combined.copyOfRange(0, 12)
            val data = combined.copyOfRange(12, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(data), Charsets.UTF_8)
        }.getOrDefault("")
    }
}

object HybridAIHub {
    private const val PREFS = "fluentpath_hybrid_ai_secure"
    var provider by mutableStateOf("Gemini")
    var apiKey by mutableStateOf("")
    var customEndpoint by mutableStateOf("https://openrouter.ai/api/v1/chat/completions")
    var modelName by mutableStateOf("gemini-2.5-flash")
    var googleAccountEmail by mutableStateOf("")

    fun load(context: Context) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        provider = p.getString("provider", "Gemini") ?: "Gemini"
        apiKey = SecureVault.decrypt(p.getString("api_key_enc", "") ?: "")
        customEndpoint = p.getString("endpoint", "https://openrouter.ai/api/v1/chat/completions")
            ?: "https://openrouter.ai/api/v1/chat/completions"
        modelName = p.getString("model", "gemini-2.5-flash") ?: "gemini-2.5-flash"
        googleAccountEmail = p.getString("google_email", "") ?: ""
    }

    fun save(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("provider", provider)
            .putString("api_key_enc", SecureVault.encrypt(apiKey))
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
            appendLine("• الحالة: يعمل محلياً بدون إنترنت 100%.")
        }
    }

    suspend fun executeOnlinePrompt(prompt: String, content: String): String = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext analyzeOffline(content) + "\n💡 أضف مفتاح Gemini أو OpenCode لتفعيل التحليل بالذكاء الاصطناعي."
        }
        runCatching {
            val fullPrompt = "$prompt\n\nالمحتوى:\n${content.take(12000)}"
            if (provider == "Gemini") {
                // إرسال المفتاح في الترويسة الأمنية x-goog-api-key بدلاً من الرابط
                val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("x-goog-api-key", apiKey.trim())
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
                val url = URL(customEndpoint.trim())
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Authorization", "Bearer ${apiKey.trim()}")
                    doOutput = true
                    connectTimeout = 20000
                    readTimeout = 30000
                }
                val body = JSONObject()
                    .put("model", modelName.trim())
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", fullPrompt)))
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
                val resp = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
                JSONObject(resp).getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content")
            }
        }.getOrElse { e ->
            analyzeOffline(content) + "\n⚠️ تعذر الاتصال بالذكاء الاصطناعي (${e.localizedMessage})، تم التحويل للتحليل المحلي."
        }
    }
}

@Composable
fun HybridAnalyzerAndHubSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = CustomThemeStore.currentPalette

    LaunchedEffect(Unit) {
        DualAccentAudioEngine.init(context)
        HybridAIHub.load(context)
        withContext(Dispatchers.IO) {
            Cloud10MRepository.loadLocalCacheIfAvailable(context)
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    var inputText by remember { mutableStateOf("") }
    var customCommand by remember { mutableStateOf("حلل هذا النص واستخرج أهم المصطلحات والقواعد مع ترجمتها للعربية") }
    var analysisResult by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf("") }

    val syncProgress by Cloud10MRepository.syncProgress.collectAsState()
    val syncStatus by Cloud10MRepository.syncStatus.collectAsState()

    var matchedWords by remember { mutableStateOf<List<LexiconItem>>(emptyList()) }
    var matchedSentences by remember { mutableStateOf<List<BilingualSentence>>(emptyList()) }

    LaunchedEffect(searchQuery, syncStatus) {
        withContext(Dispatchers.IO) {
            val w = Cloud10MRepository.searchWords(context, searchQuery, 15)
            val s = Cloud10MRepository.searchSentences(context, searchQuery, 10)
            matchedWords = w
            matchedSentences = s
        }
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
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = palette.surfaceColor())
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("🗄️ قاعدة البيانات المفهرسة (SQLite + تنقية البيانات)", fontWeight = FontWeight.Bold, color = palette.primaryColor())
                Spacer(Modifier.height(4.dp))
                Text(syncStatus, fontSize = 13.sp, color = palette.textColor())
                if (syncProgress > 0f && syncProgress < 1f) {
                    LinearProgressIndicator(progress = { syncProgress }, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
                }
                Spacer(Modifier.height(8.dp))
                Button(onClick = { scope.launch { Cloud10MRepository.syncNextBatch(context, 3, 3) } }) {
                    Text(if (!Cloud10MRepository.hasData(context)) "مزامنة وتنقية الحزم إلى SQLite" else "استيراد حزم إضافية مصفّاة (+)")
                }

                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("🔍 ابحث في SQLite (عربي أو إنجليزي)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                if (matchedWords.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text("المفردات المصفّاة (${matchedWords.size}):", fontWeight = FontWeight.Bold, color = palette.secondaryColor(), fontSize = 14.sp)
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
                    Text("الجمل السياقية المصفّاة (${matchedSentences.size}):", fontWeight = FontWeight.Bold, color = palette.highlightColor(), fontSize = 14.sp)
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

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = palette.surfaceColor())
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("🔐 محلل الملفات والذكاء الاصطناعي الهجين (AES-256)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = palette.secondaryColor())
                Spacer(Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = HybridAIHub.provider == "Gemini",
                        onClick = { HybridAIHub.provider = "Gemini"; HybridAIHub.modelName = "gemini-2.5-flash"; HybridAIHub.save(context) },
                        label = { Text("Google Gemini") }
                    )
                    FilterChip(
                        selected = HybridAIHub.provider == "OpenCode",
                        onClick = { HybridAIHub.provider = "OpenCode"; HybridAIHub.save(context) },
                        label = { Text("OpenCode / API") }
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
                    label = { Text("مفتاح API المشفّر (${HybridAIHub.provider})") },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { filePicker.launch(arrayOf("text/*", "application/*")) }) {
                        Text("📂 استيراد ملف")
                    }
                    Button(onClick = { analysisResult = HybridAIHub.analyzeOffline(inputText) }) {
                        Text("⚡ تحليل محلي")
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
                    Text(if (isLoading) "جاري التنفيذ..." else "✨ تنفيذ بالذكاء الاصطناعي")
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
