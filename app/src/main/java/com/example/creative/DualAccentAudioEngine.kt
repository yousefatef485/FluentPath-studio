package com.example.creative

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
