package com.nothing.nothingpomodoro.notification

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.os.Build
import android.os.IBinder
import com.nothing.nothingpomodoro.LauncherIconSync

class TimerNotificationService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        LauncherIconSync.sync(this, newConfig)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        LauncherIconSync.sync(this)
        when (intent?.action) {
            ACTION_DETACH -> {
                TimerNotificationPublisher.foregroundActive = false
                if (Build.VERSION.SDK_INT >= 24) {
                    stopForeground(STOP_FOREGROUND_DETACH)
                } else {
                    @Suppress("DEPRECATION")
                    stopForeground(false)
                }
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_STOP -> {
                TimerNotificationPublisher.foregroundActive = false
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }
        val notification = TimerNotificationPublisher.latestNotification
            ?: TimerNotificationRenderer.buildNotification(
                this,
                TimerNotificationModel(
                    visible = true,
                    running = true,
                    activityName = "Timer",
                    activityIconSvg = null,
                    modeLabel = "Activity",
                    sessionLabel = null,
                    remainingSeconds = 0,
                    totalSeconds = 1
                )
            )
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                TimerNotificationPublisher.NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(TimerNotificationPublisher.NOTIFICATION_ID, notification)
        }
        TimerNotificationPublisher.foregroundActive = true
        return START_STICKY
    }

    override fun onDestroy() {
        TimerNotificationPublisher.foregroundActive = false
        super.onDestroy()
    }

    companion object {
        const val ACTION_SHOW = "com.nothing.nothingpomodoro.timer.SHOW"
        const val ACTION_DETACH = "com.nothing.nothingpomodoro.timer.DETACH"
        const val ACTION_STOP = "com.nothing.nothingpomodoro.timer.STOP"
    }
}
