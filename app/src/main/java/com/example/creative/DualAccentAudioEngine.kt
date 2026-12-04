package com.example.creative
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import java.util.Locale

object DualAccentAudioEngine {
    @Volatile
    private var tts: TextToSpeech? = null
    @Volatile
    private var isReady = false
    var speechRate: Float = 1.0f

    fun init(context: Context) {
        if (tts != null) return
        val appCtx = context.applicationContext
        tts = TextToSpeech(appCtx) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isReady = true
            }
        }
    }

    fun speak(context: Context, text: String, accentTag: String = "en-US") {
        val clean = text.trim()
        if (clean.isEmpty()) return
        if (tts == null) {
            init(context)
        }
        val engine = tts ?: return
        val locale = when (accentTag.lowercase()) {
            "en-gb", "uk" -> Locale.UK
            "ar", "ar-eg", "ar-sa" -> Locale("ar")
            else -> Locale.US
        }
        runCatching {
            engine.language = locale
            engine.setSpeechRate(speechRate)
            val params = Bundle()
            engine.speak(clean, TextToSpeech.QUEUE_FLUSH, params, "fp_${System.currentTimeMillis()}")
        }
    }

    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
            tts = null
            isReady = false
        }
    }
}

var currentAccentTag by androidx.compose.runtime.mutableStateOf("en-US")

@androidx.compose.runtime.Composable
fun AccentSelectorBar(
    selectedAccent: String = currentAccentTag,
    onAccentSelected: (String) -> Unit = { currentAccentTag = it }
) {
    val palette = CustomThemeStore.currentPalette
    androidx.compose.foundation.layout.Row(
        modifier = androidx.compose.ui.Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        androidx.compose.material3.FilterChip(
            selected = selectedAccent.equals("en-US", ignoreCase = true),
            onClick = { onAccentSelected("en-US") },
            label = { androidx.compose.material3.Text("🇺🇸 أمريكي (US)") }
        )
        androidx.compose.material3.FilterChip(
            selected = selectedAccent.equals("en-GB", ignoreCase = true),
            onClick = { onAccentSelected("en-GB") },
            label = { androidx.compose.material3.Text("🇬🇧 بريطاني (UK)") }
        )
        androidx.compose.material3.OutlinedButton(
            onClick = {
                DualAccentAudioEngine.speechRate =
                    if (DualAccentAudioEngine.speechRate < 0.9f) 1.0f else 0.7f
            }
        ) {
            androidx.compose.material3.Text(
                if (DualAccentAudioEngine.speechRate < 0.9f) "🐢 0.7x" else "⚡ 1.0x",
                color = palette.textColor()
            )
        }
    }
}
