package com.example.gym.core.util

import platform.AudioToolbox.AudioServicesPlaySystemSound
import platform.AudioToolbox.SystemSoundID

actual object SoundPlayer {
    actual fun playSound(type: SoundType) {
        val soundId: SystemSoundID = when (type) {
            SoundType.COUNTDOWN -> 1052U 
            SoundType.COMPLETION -> 1005U 
        }
        AudioServicesPlaySystemSound(soundId)
    }
}
