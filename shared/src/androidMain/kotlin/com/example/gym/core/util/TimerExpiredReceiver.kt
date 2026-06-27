package com.example.gym.core.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class TimerExpiredReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        val ctx = context ?: GymContextInitProvider.appContext ?: return
        val manager = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Cancelar la notificación del temporizador activo en curso
        manager.cancel(TimerNotificationManager.NOTIFICATION_ID)

        val title = intent?.getStringExtra("title") ?: "Temporizador"
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                TimerNotificationManager.COMPLETED_CHANNEL_ID,
                "Temporizador de Entrenamiento (Completado)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifica cuando finaliza el temporizador de descanso o cardio"
                setShowBadge(true)
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }

        val iconId = ctx.resources.getIdentifier("ic_notification", "drawable", ctx.packageName)
            .takeIf { it != 0 } ?: android.R.drawable.ic_media_play

        val launchIntent = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val contentPendingIntent = PendingIntent.getActivity(ctx, 101, launchIntent, pendingIntentFlags)

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(ctx, TimerNotificationManager.COMPLETED_CHANNEL_ID)
        } else {
            Notification.Builder(ctx)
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
            manager.notify(TimerNotificationManager.NOTIFICATION_COMPLETED_ID, builder.build())
        } catch (e: Exception) {
        }
    }
}
