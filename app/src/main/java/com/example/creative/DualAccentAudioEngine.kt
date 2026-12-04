package com.example.creative

import android.content.Context
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

object DualAccentAudioEngine {
    private var tts: TextToSpeech? = null
    private var isReady = false
    var activeAccent by mutableStateOf("en-US") // "en-US" or "en-GB"
    var speechRate by mutableFloatStateOf(1.0f)

    fun init(context: Context) {
        if (tts != null) return
        tts = TextToSpeech(context.applicationContext) { status ->
            isReady = (status == TextToSpeech.SUCCESS)
        }
    }

    fun speak(context: Context, text: String, accent: String = activeAccent, isArabic: Boolean = false) {
        init(context)
        val clean = text.trim()
        if (clean.isEmpty()) return

        // محاولة التشغيل أوفلاين أولاً عبر محرك النطق العصبي
        if (isReady && tts != null) {
            runCatching {
                val locale = when {
                    isArabic -> Locale("ar")
                    accent == "en-GB" -> Locale.UK
                    else -> Locale.US
                }
                tts?.language = locale
                tts?.setSpeechRate(speechRate)
                tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "fp_${System.currentTimeMillis()}")
            }
        }

        // تخزين وتشغيل البث الصوتي الطبيعي عند توفر الإنترنت للكلمات القصيرة
        if (!isArabic && clean.length <= 60) {
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    val type = if (accent == "en-GB") "1" else "2"
                    val encoded = URLEncoder.encode(clean, "UTF-8")
                    val url = "https://dict.youdao.com/dictvoice?audio=$encoded&type=$type"
                    val cacheDir = File(context.cacheDir, "audio_cache").apply { mkdirs() }
                    val file = File(cacheDir, "${accent}_${clean.hashCode()}.mp3")
                    if (!file.exists() || file.length() < 200) {
                        URL(url).openStream().use { input ->
                            file.outputStream().use { output -> input.copyTo(output) }
                        }
                    }
                    if (file.exists() && file.length() > 200) {
                        MediaPlayer().apply {
                            setDataSource(file.absolutePath)
                            prepare()
                            start()
                            setOnCompletionListener { release() }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AccentSelectorBar() {
    val palette = CustomThemeStore.currentPalette
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = DualAccentAudioEngine.activeAccent == "en-US",
            onClick = { DualAccentAudioEngine.activeAccent = "en-US" },
            label = { Text("🇺🇸 أمريكي (US)") }
        )
        FilterChip(
            selected = DualAccentAudioEngine.activeAccent == "en-GB",
            onClick = { DualAccentAudioEngine.activeAccent = "en-GB" },
            label = { Text("🇬🇧 بريطاني (UK)") }
        )
        Spacer(Modifier.weight(1f))
        TextButton(onClick = {
            DualAccentAudioEngine.speechRate = if (DualAccentAudioEngine.speechRate == 1.0f) 0.7f else 1.0f
        }) {
            Text(
                if (DualAccentAudioEngine.speechRate < 1.0f) "بطيء 0.7x" else "عادي 1.0x",
                color = palette.primaryColor()
            )
        }
    }
}
