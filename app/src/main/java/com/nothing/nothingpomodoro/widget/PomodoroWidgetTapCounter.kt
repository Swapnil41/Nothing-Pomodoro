package com.nothing.nothingpomodoro.widget

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.nothing.nothingpomodoro.PomodoroApplication

/**
 * In-process multi-tap counter for the home-screen widget.
 * 1 tap = play/pause, 2 = skip, 3+ = restart.
 */
internal object PomodoroWidgetTapCounter {
    private val handler = Handler(Looper.getMainLooper())
    private val lock = Any()
    private var tapCount = 0
    private var lastTapElapsed = 0L
    private var finalizeRunnable: Runnable? = null

    fun registerTap(context: Context) {
        val app = context.applicationContext
        val now = SystemClock.elapsedRealtime()
        val count: Int
        synchronized(lock) {
            tapCount = if (now - lastTapElapsed <= PomodoroWidgetLayoutConstants.TAP_GAP_MS) {
                tapCount + 1
            } else {
                1
            }
            lastTapElapsed = now
            count = tapCount
        }

        finalizeRunnable?.let { handler.removeCallbacks(it) }

        if (count >= 3) {
            synchronized(lock) {
                tapCount = 0
                lastTapElapsed = 0L
            }
            executeTapAction(app, count)
            return
        }

        // After tap 2, wait the full inter-tap window so a 3rd tap can upgrade to restart
        // instead of skip firing first (320 ms was too short for typical triple-tap rhythm).
        val delayMs = if (count >= 2) {
            PomodoroWidgetLayoutConstants.TAP_GAP_MS
        } else {
            PomodoroWidgetLayoutConstants.TAP_FINALIZE_SINGLE_MS
        }

        finalizeRunnable = Runnable {
            val resolved = synchronized(lock) {
                val c = tapCount
                tapCount = 0
                lastTapElapsed = 0L
                c
            }
            executeTapAction(app, resolved)
        }
        handler.postDelayed(finalizeRunnable!!, delayMs)
    }

    private fun executeTapAction(context: Context, tapCount: Int) {
        when (tapCount) {
            1 -> (context as PomodoroApplication).frontPageViewModel.togglePlayPause()
            2 -> (context as PomodoroApplication).frontPageViewModel.skip()
            in 3..Int.MAX_VALUE -> (context as PomodoroApplication).frontPageViewModel.restart()
        }
    }
}
