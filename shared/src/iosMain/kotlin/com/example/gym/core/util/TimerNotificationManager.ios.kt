package com.example.gym.core.util

import platform.UserNotifications.UNUserNotificationCenter
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound

actual object TimerNotificationManager {
    private const val NOTIFICATION_ID = "timer_completion"

    actual fun showTimerNotification(title: String, durationSeconds: Int, endTimeMillis: Long) {

        LiveActivityBridge.listener?.onTimerStarted(title, durationSeconds, endTimeMillis)

        val center = UNUserNotificationCenter.currentNotificationCenter()

        center.requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { _, _ -> }

        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(if (getStringData("app_language") == "en") "Time completed" else "Tiempo completado")
            setSound(UNNotificationSound.defaultSound())
        }

        val remainingTimeSec = ((endTimeMillis - currentTimeMillis()) / 1000.0).coerceAtLeast(0.1)
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(remainingTimeSec, false)
        val request = UNNotificationRequest.requestWithIdentifier(NOTIFICATION_ID, content, trigger)

        center.removePendingNotificationRequestsWithIdentifiers(listOf(NOTIFICATION_ID))
        center.addNotificationRequest(request) { _ -> }
    }

    actual fun cancelTimerNotification() {

        LiveActivityBridge.listener?.onTimerCancelled()

        val center = UNUserNotificationCenter.currentNotificationCenter()
        center.removePendingNotificationRequestsWithIdentifiers(listOf(NOTIFICATION_ID))
        center.removeDeliveredNotificationsWithIdentifiers(listOf(NOTIFICATION_ID))
    }

    actual fun showTimerCompletedNotification(title: String) {
        cancelTimerNotification()
    }
}
