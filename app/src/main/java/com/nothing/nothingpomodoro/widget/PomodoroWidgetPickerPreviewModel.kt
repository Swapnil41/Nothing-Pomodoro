package com.nothing.nothingpomodoro.widget

import com.nothing.nothingpomodoro.model.TimerMode

/** Sample state used for the system widget-picker preview bitmap. */
internal object PomodoroWidgetPickerPreviewModel {
    private const val TOTAL_SECONDS = 25 * 60
    private const val ELAPSED_SECONDS =
        (TOTAL_SECONDS * PomodoroWidgetLayoutConstants.WIDGET_PICKER_PREVIEW_PROGRESS_FRACTION).toInt()

    /** Idle 25:00 with ~⅓ focus progress — matches the widget-picker preview asset. */
    val pickerPreview = PomodoroWidgetModel(
        minutes = 25,
        seconds = 0,
        mode = TimerMode.ACTIVITY,
        isRunning = true,
        isPaused = false,
        remainingSeconds = TOTAL_SECONDS - ELAPSED_SECONDS,
        totalSeconds = TOTAL_SECONDS
    )
}
