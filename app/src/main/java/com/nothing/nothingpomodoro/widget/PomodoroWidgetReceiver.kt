package com.nothing.nothingpomodoro.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.nothing.nothingpomodoro.MainActivity

class PomodoroWidgetReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_WIDGET_TAP -> PomodoroWidgetTapCounter.registerTap(context.applicationContext)
            ACTION_OPEN_APP -> openApp(context.applicationContext)
        }
    }

    companion object {
        const val ACTION_WIDGET_TAP = "com.nothing.nothingpomodoro.widget.TAP"
        const val ACTION_OPEN_APP = "com.nothing.nothingpomodoro.widget.OPEN_APP"

        fun openApp(context: Context) {
            context.startActivity(
                Intent(context, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }
}
