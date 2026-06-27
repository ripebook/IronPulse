package com.example.gym.core.util

import android.media.AudioManager
import android.media.ToneGenerator

actual object SoundPlayer {
    private val toneGenerator = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 100)
    } catch (e: Exception) {
        null
    }

    actual fun playSound(type: SoundType) {
        if (!GymContextInitProvider.isAppInForeground()) return

        val toneType = when (type) {
            SoundType.COUNTDOWN -> ToneGenerator.TONE_PROP_BEEP
            SoundType.COMPLETION -> ToneGenerator.TONE_PROP_ACK
        }
        val durationMs = when (type) {
            SoundType.COUNTDOWN -> 150
            SoundType.COMPLETION -> 400
        }
        try {
            toneGenerator?.startTone(toneType, durationMs)
        } catch (e: Exception) {

        }
    }
}
