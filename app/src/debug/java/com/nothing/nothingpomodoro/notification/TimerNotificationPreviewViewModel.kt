package com.nothing.nothingpomodoro.notification

/**
 * Sample timer-notification states for Android Studio previews and debug tooling.
 * Not included in release APK behavior.
 */
object TimerNotificationPreviewViewModel {

    val activityRunningCollapsed: TimerNotificationModel
        get() = activityRunning

    val activityRunningExpanded: TimerNotificationModel
        get() = activityRunning

    val activityPaused: TimerNotificationModel
        get() = activityRunning.copy(running = false)

    val breakRunning: TimerNotificationModel
        get() = TimerNotificationModel(
            visible = true,
            running = true,
            activityName = "Study",
            activityIconSvg = null,
            modeLabel = "Break",
            sessionLabel = "2/4",
            remainingSeconds = 4 * 60 + 12,
            totalSeconds = 5 * 60
        )

    val restRunning: TimerNotificationModel
        get() = TimerNotificationModel(
            visible = true,
            running = true,
            activityName = "Rest",
            activityIconSvg = null,
            modeLabel = "Rest",
            sessionLabel = null,
            remainingSeconds = 14 * 60 + 30,
            totalSeconds = 15 * 60
        )

    val allSetsComplete: TimerNotificationModel
        get() = TimerNotificationModel(
            visible = true,
            running = false,
            activityName = "Study",
            activityIconSvg = null,
            modeLabel = "Activity",
            sessionLabel = "All sets complete",
            remainingSeconds = 30 * 60,
            totalSeconds = 30 * 60
        )

    private val activityRunning: TimerNotificationModel
        get() = TimerNotificationModel(
            visible = true,
            running = true,
            activityName = "Study",
            activityIconSvg = null,
            modeLabel = "Activity",
            sessionLabel = "1/4",
            remainingSeconds = 29 * 60 + 53,
            totalSeconds = 30 * 60
        )
}
