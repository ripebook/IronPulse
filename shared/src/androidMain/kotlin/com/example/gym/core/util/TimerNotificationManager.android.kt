package com.example.gym.core.util

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.example.gym.domain.model.ActiveWorkoutSnapshot
import com.example.gym.domain.model.TimerState
import com.example.gym.domain.model.TimerStatus

actual object TimerNotificationManager {
    const val ACTIVE_CHANNEL_ID = "workout_timer_active"
    const val COMPLETED_CHANNEL_ID = "workout_timer_completed"
    const val ACTIVE_NOTIFICATION_ID = 4101
    const val COMPLETED_NOTIFICATION_ID = 4102
    const val EXTRA_SESSION_ID = "active_workout_session_id"
    private const val ACTIVE_CONTENT_REQUEST_CODE = 4201
    private const val COMPLETED_CONTENT_REQUEST_CODE = 4202

    actual fun showTimerNotification(title: String, durationSeconds: Int, endTimeMillis: Long) {
        val context = GymContextInitProvider.appContext ?: return
        if (GymContextInitProvider.isAppInForeground()) return
        val language = getStringData("app_language") ?: "es"
        createChannels(context, language)
        notifySafely(
            context,
            ACTIVE_NOTIFICATION_ID,
            buildLegacyActive(context, title, endTimeMillis, language)
        )
    }

    actual fun cancelTimerNotification() {
        val context = GymContextInitProvider.appContext ?: return
        notificationManager(context).cancel(ACTIVE_NOTIFICATION_ID)
    }

    actual fun showTimerCompletedNotification(title: String) {
        val context = GymContextInitProvider.appContext ?: return
        if (GymContextInitProvider.isAppInForeground()) return
        showCompleted(context, null, title, getStringData("app_language") ?: "es")
    }

    fun buildActive(
        context: Context,
        snapshot: ActiveWorkoutSnapshot,
        timer: TimerState,
        language: String
    ): Notification {
        createChannels(context, language)
        val phaseTitle = timer.currentPhase?.title?.resolve(language) ?: snapshot.routineName
        val content = when {
            timer.status == TimerStatus.PAUSED && language == "en" -> "Timer paused"
            timer.status == TimerStatus.PAUSED -> "Temporizador pausado"
            language == "en" -> "Workout timer in progress"
            else -> "Temporizador de entrenamiento en curso"
        }
        val builder = notificationBuilder(context, ACTIVE_CHANNEL_ID)
            .setSmallIcon(notificationIcon(context))
            .setContentTitle(phaseTitle)
            .setContentText(content)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(Notification.CATEGORY_STOPWATCH)
            .setContentIntent(contentIntent(context, snapshot.sessionId, ACTIVE_CONTENT_REQUEST_CODE))

        if (timer.status == TimerStatus.RUNNING) {
            builder
                .setUsesChronometer(true)
                .setWhen(timer.deadlineMillis)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                builder.setChronometerCountDown(true)
            }
        } else {
            builder.setUsesChronometer(false)
        }
        notificationManager(context).cancel(COMPLETED_NOTIFICATION_ID)
        return builder.build()
    }

    fun showCompleted(
        context: Context,
        sessionId: String?,
        title: String,
        language: String
    ) {
        createChannels(context, language)
        notificationManager(context).cancel(ACTIVE_NOTIFICATION_ID)
        val content = if (language == "en") "Time completed" else "Tiempo completado"
        val notification = notificationBuilder(context, COMPLETED_CHANNEL_ID)
            .setSmallIcon(notificationIcon(context))
            .setContentTitle(title)
            .setContentText(content)
            .setAutoCancel(true)
            .setOngoing(false)
            .setCategory(Notification.CATEGORY_ALARM)
            .setContentIntent(contentIntent(context, sessionId, COMPLETED_CONTENT_REQUEST_CODE))
            .apply {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                    setDefaults(Notification.DEFAULT_SOUND or Notification.DEFAULT_VIBRATE)
                }
            }
            .build()
        notifySafely(context, COMPLETED_NOTIFICATION_ID, notification)
    }

    fun cancelAll(context: Context) {
        notificationManager(context).cancel(ACTIVE_NOTIFICATION_ID)
        notificationManager(context).cancel(COMPLETED_NOTIFICATION_ID)
    }

    private fun buildLegacyActive(
        context: Context,
        title: String,
        endTimeMillis: Long,
        language: String
    ): Notification {
        return notificationBuilder(context, ACTIVE_CHANNEL_ID)
            .setSmallIcon(notificationIcon(context))
            .setContentTitle(title)
            .setContentText(
                if (language == "en") "Workout timer in progress" else "Temporizador de entrenamiento en curso"
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setUsesChronometer(true)
            .setWhen(endTimeMillis)
            .apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) setChronometerCountDown(true)
            }
            .setContentIntent(contentIntent(context, null, ACTIVE_CONTENT_REQUEST_CODE))
            .build()
    }

    private fun createChannels(context: Context, language: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val activeName = if (language == "en") "Active workout timer" else "Temporizador activo"
        val activeDescription = if (language == "en") {
            "Shows the current workout phase while IronPulse is in the background"
        } else {
            "Muestra la fase actual cuando IronPulse está en segundo plano"
        }
        val completedName = if (language == "en") "Completed workout timer" else "Temporizador completado"
        val completedDescription = if (language == "en") {
            "Notifies when a workout timer sequence finishes"
        } else {
            "Notifica cuando termina una secuencia del entrenamiento"
        }
        val active = NotificationChannel(
            ACTIVE_CHANNEL_ID,
            activeName,
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = activeDescription
            setShowBadge(false)
        }
        val completed = NotificationChannel(
            COMPLETED_CHANNEL_ID,
            completedName,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = completedDescription
            setShowBadge(true)
            enableVibration(true)
        }
        notificationManager(context).createNotificationChannels(listOf(active, completed))
    }

    private fun contentIntent(context: Context, sessionId: String?, requestCode: Int): PendingIntent {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            sessionId?.let { putExtra(EXTRA_SESSION_ID, it) }
        } ?: Intent()
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun notificationBuilder(context: Context, channelId: String): Notification.Builder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, channelId)
        } else {
            Notification.Builder(context)
        }

    private fun notificationIcon(context: Context): Int =
        context.resources.getIdentifier("ic_notification", "drawable", context.packageName)
            .takeIf { it != 0 } ?: android.R.drawable.ic_media_play

    private fun notificationManager(context: Context): NotificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun notifySafely(context: Context, id: Int, notification: Notification) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        try {
            notificationManager(context).notify(id, notification)
        } catch (error: SecurityException) {
            println("IronPulse notification permission error: ${error.message}")
        } catch (error: RuntimeException) {
            println("IronPulse notification error: ${error.message}")
        }
    }
}
