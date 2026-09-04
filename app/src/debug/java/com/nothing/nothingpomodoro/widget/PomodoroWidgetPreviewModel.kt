package com.nothing.nothingpomodoro.widget

import com.nothing.nothingpomodoro.model.TimerMode

/** Sample widget states for Android Studio previews. */
object PomodoroWidgetPreviewModel {
    val idleActivity = PomodoroWidgetModel(
        minutes = 25,
        seconds = 0,
        mode = TimerMode.ACTIVITY,
        isRunning = false,
        isPaused = false,
        remainingSeconds = 25 * 60,
        totalSeconds = 25 * 60
    )

    val focusRunning = PomodoroWidgetModel(
        minutes = 18,
        seconds = 42,
        mode = TimerMode.ACTIVITY,
        isRunning = true,
        isPaused = false,
        remainingSeconds = 18 * 60 + 42,
        totalSeconds = 25 * 60
    )

    val focusPaused = PomodoroWidgetModel(
        minutes = 18,
        seconds = 42,
        mode = TimerMode.ACTIVITY,
        isRunning = false,
        isPaused = true,
        remainingSeconds = 18 * 60 + 42,
        totalSeconds = 25 * 60
    )

    val breakRunning = PomodoroWidgetModel(
        minutes = 2,
        seconds = 30,
        mode = TimerMode.SHORT_BREAK,
        isRunning = true,
        isPaused = false,
        remainingSeconds = 2 * 60 + 30,
        totalSeconds = 5 * 60
    )

    val breakPaused = PomodoroWidgetModel(
        minutes = 2,
        seconds = 30,
        mode = TimerMode.SHORT_BREAK,
        isRunning = false,
        isPaused = true,
        remainingSeconds = 2 * 60 + 30,
        totalSeconds = 5 * 60
    )

    val restRunning = PomodoroWidgetModel(
        minutes = 3,
        seconds = 0,
        mode = TimerMode.REST,
        isRunning = true,
        isPaused = false,
        remainingSeconds = 3 * 60,
        totalSeconds = 5 * 60
    )
}
