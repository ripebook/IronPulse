package com.example.gym.core.util

enum class SoundType {
    COUNTDOWN,
    COMPLETION
}

expect object SoundPlayer {
    fun playSound(type: SoundType)
}
