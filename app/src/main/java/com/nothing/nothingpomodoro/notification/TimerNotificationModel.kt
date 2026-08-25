package com.nothing.nothingpomodoro.notification

data class TimerNotificationModel(
    val visible: Boolean,
    val running: Boolean,
    val activityName: String,
    val activityIconSvg: String?,
    val modeLabel: String,
    val sessionLabel: String?,
    val remainingSeconds: Int,
    val totalSeconds: Int
)
