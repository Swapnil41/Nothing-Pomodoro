package com.nothing.nothingpomodoro.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.nothing.nothingpomodoro.PomodoroApplication

class TimerNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val vm = (context.applicationContext as PomodoroApplication).frontPageViewModel
        when (intent.action) {
            ACTION_PLAY_PAUSE -> vm.togglePlayPause()
            ACTION_RESTART -> vm.restart()
            ACTION_SKIP -> vm.skip()
            ACTION_DISMISS -> TimerNotificationPublisher.hide(context)
        }
    }

    companion object {
        const val ACTION_PLAY_PAUSE = "com.nothing.nothingpomodoro.timer.PLAY_PAUSE"
        const val ACTION_RESTART = "com.nothing.nothingpomodoro.timer.RESTART"
        const val ACTION_SKIP = "com.nothing.nothingpomodoro.timer.SKIP"
        const val ACTION_DISMISS = "com.nothing.nothingpomodoro.timer.DISMISS"
    }
}
