package com.example.audio

import android.media.AudioManager
import android.media.ToneGenerator
import android.view.HapticFeedbackConstants
import android.view.View

class SoundHapticsManager {
    private var toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    } catch (_: Exception) {
        null
    }

    fun playCorrect(enabled: Boolean, view: View? = null) {
        if (!enabled) return
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 120)
            view?.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
        } catch (_: Exception) {
        }
    }

    fun playError(enabled: Boolean, view: View? = null) {
        if (!enabled) return
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_NACK, 140)
            view?.performHapticFeedback(HapticFeedbackConstants.REJECT)
        } catch (_: Exception) {
        }
    }

    fun playCelebration(enabled: Boolean, view: View? = null) {
        if (!enabled) return
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 260)
            view?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        } catch (_: Exception) {
        }
    }

    fun release() {
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
        }
        toneGenerator = null
    }
}
