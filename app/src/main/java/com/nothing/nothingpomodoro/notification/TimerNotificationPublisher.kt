package com.nothing.nothingpomodoro.notification

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

object TimerNotificationPublisher {
    /** v2: DEFAULT importance + public lock screen (v1 LOW was hidden on many lock screens). */
    const val CHANNEL_ID = "pomodoro_timer_v2"
    const val NOTIFICATION_ID = 4101

    @Volatile
    internal var latestNotification: Notification? = null

    @Volatile
    internal var foregroundActive: Boolean = false

    fun publish(
        context: Context,
        model: TimerNotificationModel
    ) {
        val app = context.applicationContext
        ensureChannel(app)
        if (!model.visible || !hasPermission(app)) {
            hide(app)
            return
        }
        val notification = TimerNotificationRenderer.buildNotification(app, model)
        postNotification(app, model, notification, manageForeground = true)
    }

    private fun postNotification(
        context: Context,
        model: TimerNotificationModel,
        notification: Notification,
        manageForeground: Boolean
    ) {
        latestNotification = notification
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val keepForeground = model.running
        if (keepForeground) {
            if (manageForeground && !foregroundActive) {
                val start = Intent(context, TimerNotificationService::class.java).apply {
                    action = TimerNotificationService.ACTION_SHOW
                }
                ContextCompat.startForegroundService(context, start)
            }
            manager.notify(NOTIFICATION_ID, notification)
        } else {
            manager.notify(NOTIFICATION_ID, notification)
            if (manageForeground && foregroundActive) {
                val detach = Intent(context, TimerNotificationService::class.java).apply {
                    action = TimerNotificationService.ACTION_DETACH
                }
                try {
                    context.startService(detach)
                } catch (_: Exception) {
                    // Service may already be stopping.
                }
            }
        }
    }

    fun hide(context: Context) {
        latestNotification = null
        foregroundActive = false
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
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Ongoing pomodoro timer"
                setShowBadge(false)
                enableVibration(false)
                enableLights(false)
                setSound(null, null)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
        )
    }
}
