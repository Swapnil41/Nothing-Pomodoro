package com.nothing.nothingpomodoro.model

import kotlinx.serialization.Serializable

@Serializable
data class Task(
    val id: String,
    val name: String,
    val iconSvg: String? = null, // SVG path data or null if no icon
    val workDuration: Int,
    val breakDuration: Int,
    val totalSets: Int,
    /** Rest length last chosen for this task; defaulted for tasks saved before it existed. */
    val restDuration: Int = 5 * 60,
    val currentSet: Int = 1,
    val totalSecondsCompleted: Int = 0,
    /** yyyy-MM-dd when the task was added; null = legacy task, shown on all dates. */
    val addedOnDayKey: String? = null
) {
    init {
        require(workDuration in 1..3599) { "workDuration must be 1..3599 seconds" }
        require(breakDuration in 1..3599) { "breakDuration must be 1..3599 seconds" }
        require(restDuration in 1..3599) { "restDuration must be 1..3599 seconds" }
        require(totalSets in 1..10) { "totalSets must be 1..10" }
        require(currentSet in 1..totalSets) { "currentSet must be within totalSets" }
    }
}
