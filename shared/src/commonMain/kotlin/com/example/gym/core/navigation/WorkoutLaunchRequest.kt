package com.example.gym.core.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object WorkoutLaunchRequest {
    private val pendingSessionId = MutableStateFlow<String?>(null)
    val sessionId = pendingSessionId.asStateFlow()

    fun open(sessionId: String) {
        pendingSessionId.value = sessionId
    }

    fun consume(sessionId: String) {
        if (pendingSessionId.value == sessionId) pendingSessionId.value = null
    }
}
