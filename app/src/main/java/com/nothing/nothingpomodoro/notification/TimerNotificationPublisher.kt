package com.nothing.nothingpomodoro.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

object TimerNotificationPublisher {
    const val CHANNEL_ID = "pomodoro_timer"
    const val NOTIFICATION_ID = 4101

    @Volatile
    internal var latestNotification: android.app.Notification? = null

    fun publish(context: Context, model: TimerNotificationModel) {
        val app = context.applicationContext
        ensureChannel(app)
        if (!model.visible || !hasPermission(app)) {
            hide(app)
            return
        }
        val notification = TimerNotificationRenderer.buildNotification(app, model)
        latestNotification = notification
        val manager = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (model.running) {
            val start = Intent(app, TimerNotificationService::class.java).apply {
                action = TimerNotificationService.ACTION_SHOW
            }
            ContextCompat.startForegroundService(app, start)
            manager.notify(NOTIFICATION_ID, notification)
        } else {
            val detach = Intent(app, TimerNotificationService::class.java).apply {
                action = TimerNotificationService.ACTION_DETACH
            }
            try {
                app.startService(detach)
            } catch (_: Exception) {
                // Service may not be running yet when pausing immediately.
            }
            manager.notify(NOTIFICATION_ID, notification)
        }
    }

    fun hide(context: Context) {
        latestNotification = null
        val app = context.applicationContext
        app.stopService(Intent(app, TimerNotificationService::class.java))
        val manager = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(NOTIFICATION_ID)
    }

    fun hasPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 33) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun needsPermissionPrompt(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 33) return false
        if (hasPermission(context)) return false
        val prefs = context.getSharedPreferences("timer_notification", Context.MODE_PRIVATE)
        return !prefs.getBoolean("asked", false)
    }

    fun markPermissionAsked(context: Context) {
        context.getSharedPreferences("timer_notification", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("asked", true)
            .apply()
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "Timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Ongoing pomodoro timer"
                setShowBadge(false)
                enableVibration(false)
            }
        )
    }
}
