package com.example.gym.core.util

import kotlin.native.concurrent.ThreadLocal

interface LiveActivityListener {
    fun onTimerStarted(title: String, durationSeconds: Int, endTimeMillis: Long)
    fun onTimerCancelled()
}

@ThreadLocal
object LiveActivityBridge {
    var listener: LiveActivityListener? = null
}

expect object TimerNotificationManager {
    fun showTimerNotification(title: String, durationSeconds: Int, endTimeMillis: Long)
    fun cancelTimerNotification()
    fun showTimerCompletedNotification(title: String)
}
