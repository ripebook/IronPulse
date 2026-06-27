package com.example.gym.core.util

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

actual object TimerNotificationManager {
    const val CHANNEL_ID = "timer_active_channel"
    const val COMPLETED_CHANNEL_ID = "timer_completed_channel"
    const val NOTIFICATION_ID = 1001
    const val NOTIFICATION_COMPLETED_ID = 1002

    private var activeTimerTitle: String? = null
    private var activeTimerEndTimeMillis: Long = 0L
    private var isTimerActive = false

    private fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            
            // Canal para temporizador activo (baja importancia, sin sonido molesto en cada actualización)
            val activeChannel = NotificationChannel(
                CHANNEL_ID,
                "Temporizador de Entrenamiento (Activo)",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Muestra el progreso del temporizador de descanso o cardio en curso"
                setShowBadge(false)
            }
            manager.createNotificationChannel(activeChannel)

            // Canal para temporizador completado (alta importancia, con sonido y vibración)
            val completedChannel = NotificationChannel(
                COMPLETED_CHANNEL_ID,
                "Temporizador de Entrenamiento (Completado)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifica cuando finaliza el temporizador de descanso o cardio"
                setShowBadge(true)
                enableVibration(true)
            }
            manager.createNotificationChannel(completedChannel)
        }
    }

    private fun showActiveNotificationInternal(context: Context, title: String, endTimeMillis: Long) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val iconId = context.resources.getIdentifier("ic_notification", "drawable", context.packageName)
            .takeIf { it != 0 } ?: android.R.drawable.ic_media_play

        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val contentPendingIntent = PendingIntent.getActivity(context, 100, launchIntent, pendingIntentFlags)

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, CHANNEL_ID)
        } else {
            Notification.Builder(context)
        }

        builder.setSmallIcon(iconId)
            .setContentTitle(title)
            .setContentText("Temporizador en curso...")
            .setOngoing(true)
            .setUsesChronometer(true)
            .setWhen(endTimeMillis)
            .setContentIntent(contentPendingIntent)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            builder.setChronometerCountDown(true)
        }

        manager.cancel(NOTIFICATION_COMPLETED_ID)

        try {
            manager.notify(NOTIFICATION_ID, builder.build())
        } catch (e: Exception) {
        }
    }

    actual fun showTimerNotification(title: String, durationSeconds: Int, endTimeMillis: Long) {
        val context = GymContextInitProvider.appContext ?: return
        
        // Guardamos los detalles en memoria
        activeTimerTitle = title
        activeTimerEndTimeMillis = endTimeMillis
        isTimerActive = true

        createNotificationChannels(context)

        // Programar alarma para el momento de expiración exacta (siempre)
        scheduleAlarm(context, title, endTimeMillis)

        // Mostrar notificación solo si no está en primer plano
        if (!GymContextInitProvider.isAppInForeground()) {
            showActiveNotificationInternal(context, title, endTimeMillis)
        }
    }

    actual fun cancelTimerNotification() {
        val context = GymContextInitProvider.appContext ?: return
        
        isTimerActive = false
        activeTimerTitle = null
        activeTimerEndTimeMillis = 0L

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(NOTIFICATION_ID)

        cancelAlarm(context)
    }

    fun cancelActiveNotificationOnly() {
        val context = GymContextInitProvider.appContext ?: return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(NOTIFICATION_ID)
    }

    fun showActiveNotificationIfRunning() {
        val context = GymContextInitProvider.appContext ?: return
        val title = activeTimerTitle ?: return
        val endTimeMillis = activeTimerEndTimeMillis
        if (isTimerActive && endTimeMillis > currentTimeMillis()) {
            showActiveNotificationInternal(context, title, endTimeMillis)
        }
    }

    actual fun showTimerCompletedNotification(title: String) {
        val context = GymContextInitProvider.appContext ?: return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Cancelar alarma y la notificación activa en curso
        cancelTimerNotification()

        // Si la app ya está abierta en primer plano (foreground), no mostramos la notificación de completado
        if (GymContextInitProvider.isAppInForeground()) {
            return
        }

        val iconId = context.resources.getIdentifier("ic_splash_icon", "drawable", context.packageName)
            .takeIf { it != 0 } ?: android.R.drawable.ic_media_play

        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val contentPendingIntent = PendingIntent.getActivity(context, 101, launchIntent, pendingIntentFlags)

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, COMPLETED_CHANNEL_ID)
        } else {
            Notification.Builder(context)
        }

        builder.setSmallIcon(iconId)
            .setContentTitle(title)
            .setContentText("¡Tiempo completado!")
            .setAutoCancel(true)
            .setOngoing(false)
            .setContentIntent(contentPendingIntent)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            builder.setDefaults(Notification.DEFAULT_SOUND or Notification.DEFAULT_VIBRATE)
        }

        try {
            manager.notify(NOTIFICATION_COMPLETED_ID, builder.build())
        } catch (e: Exception) {
        }
    }

    private fun getAlarmIntent(context: Context, title: String): PendingIntent {
        val intent = Intent(context, TimerExpiredReceiver::class.java).apply {
            putExtra("title", title)
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return PendingIntent.getBroadcast(context, 0, intent, flags)
    }

    private fun scheduleAlarm(context: Context, title: String, endTimeMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = getAlarmIntent(context, title)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            endTimeMillis,
                            pendingIntent
                        )
                    } else {
                        alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            endTimeMillis,
                            pendingIntent
                        )
                    }
                } else {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        endTimeMillis,
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    endTimeMillis,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    endTimeMillis,
                    pendingIntent
                )
            } else {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    endTimeMillis,
                    pendingIntent
                )
            }
        }
    }

    private fun cancelAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = getAlarmIntent(context, "")
        alarmManager.cancel(pendingIntent)
    }
}
