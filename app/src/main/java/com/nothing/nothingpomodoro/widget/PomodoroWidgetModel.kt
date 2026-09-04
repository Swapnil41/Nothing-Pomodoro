package com.nothing.nothingpomodoro.widget

import com.nothing.nothingpomodoro.model.TimerMode

data class PomodoroWidgetModel(
    val minutes: Int,
    val seconds: Int,
    val mode: TimerMode,
    val isRunning: Boolean,
    val isPaused: Boolean,
    val remainingSeconds: Int,
    val totalSeconds: Int
) {
    val pillColor: Int
        get() = when (mode) {
            TimerMode.ACTIVITY -> PomodoroWidgetLayoutConstants.COLOR_RED
            TimerMode.SHORT_BREAK,
            TimerMode.REST -> PomodoroWidgetLayoutConstants.COLOR_BACKGROUND
        }

    val progressFraction: Float
        get() {
            if (totalSeconds <= 0) return 0f
            if (!isRunning && !isPaused) return 0f
            val elapsed = (totalSeconds - remainingSeconds).coerceIn(0, totalSeconds)
            return elapsed.toFloat() / totalSeconds.toFloat()
        }

    val showProgress: Boolean
        get() = progressFraction > 0f && (isRunning || isPaused)

    /** Focus: grey from top. Break/Rest: red from bottom. */
    val progressFillFromTop: Boolean
        get() = mode == TimerMode.ACTIVITY

    val progressFillColor: Int
        get() = if (mode == TimerMode.ACTIVITY) {
            PomodoroWidgetLayoutConstants.COLOR_BACKGROUND
        } else {
            PomodoroWidgetLayoutConstants.COLOR_RED
        }
}
