package com.nothing.nothingpomodoro.domain.dashboard

import com.nothing.nothingpomodoro.model.SessionRecord
import com.nothing.nothingpomodoro.model.Task
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object DashboardStatsMapper {

    const val REST_SESSION_TASK_ID = "__rest__"

    private val dayKeyFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun todayDayKey(): String = LocalDate.now().format(dayKeyFormatter)

    /** "Today", "Yesterday", or full weekday name (e.g. "Friday") for the selected date. */
    fun selectedDayHeading(selectedDay: LocalDate, today: LocalDate = LocalDate.now()): String =
        when {
            selectedDay == today -> "Today"
            selectedDay == today.minusDays(1) -> "Yesterday"
            else -> selectedDay.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
        }

    fun formatDateLabel(day: LocalDate): String {
        val formatter = DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault())
        return day.format(formatter)
    }

    fun formatDurationLabel(totalSeconds: Int): String {
        if (totalSeconds <= 0) return "0 Mins"
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        return when {
            hours > 0 && minutes > 0 ->
                String.format(Locale.US, "%d Hrs, %d Mins", hours, minutes)
            hours > 0 -> String.format(Locale.US, "%d Hrs", hours)
            else -> String.format(Locale.US, "%d Mins", minutes)
        }
    }

    fun formatShortDuration(totalSeconds: Int): String {
        if (totalSeconds <= 0) return "0 mins"
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        return when {
            hours > 0 && minutes > 0 ->
                String.format(Locale.US, "%d Hour, %d mins", hours, minutes)
            hours > 0 -> String.format(Locale.US, "%d Hour", hours)
            else -> String.format(Locale.US, "%d mins", minutes)
        }
    }

    fun todayTotalSeconds(week: List<WeekDayDurations>, weekStartSunday: LocalDate): Int {
        val today = LocalDate.now()
        val index = java.time.temporal.ChronoUnit.DAYS.between(weekStartSunday, today).toInt()
        if (index !in 0..6) return 0
        val day = week[index]
        return day.activitySeconds + day.breakSeconds
    }

    data class TaskActivityBreak(
        val activitySeconds: Int,
        val breakSeconds: Int
    )

    /** Sums work (activity) seconds for every session on [dayKey] (yyyy-MM-dd). */
    fun totalActivitySecondsOnDay(sessions: List<SessionRecord>, dayKey: String): Int =
        sessions
            .filter { it.date.take(10) == dayKey }
            .sumOf { it.workSeconds }

    /** Per-task activity/break totals for sessions on a single calendar day. */
    fun totalsByTaskIdOnDay(sessions: List<SessionRecord>, dayKey: String): Map<String, TaskActivityBreak> {
        val map = mutableMapOf<String, TaskActivityBreak>()
        sessions
            .filter { it.date.take(10) == dayKey }
            .forEach { session ->
                val current = map[session.taskId] ?: TaskActivityBreak(0, 0)
                map[session.taskId] = TaskActivityBreak(
                    activitySeconds = current.activitySeconds + session.workSeconds,
                    breakSeconds = current.breakSeconds + session.breakSeconds
                )
            }
        return map
    }

    /** All-time totals from session history (matches front-page task progress when synced to Room). */
    fun totalsByTaskId(sessions: List<SessionRecord>): Map<String, TaskActivityBreak> {
        val map = mutableMapOf<String, TaskActivityBreak>()
        sessions.forEach { session ->
            val current = map[session.taskId] ?: TaskActivityBreak(0, 0)
            map[session.taskId] = TaskActivityBreak(
                activitySeconds = current.activitySeconds + session.workSeconds,
                breakSeconds = current.breakSeconds + session.breakSeconds
            )
        }
        return map
    }

    fun sumActivitySecondsForTasks(
        totalsByTaskId: Map<String, TaskActivityBreak>,
        tasks: List<Task>
    ): Int = tasks.sumOf { task -> totalsByTaskId[task.id]?.activitySeconds ?: 0 }

    /** Short breaks for visible tasks plus standalone rest sessions on [dayKey]. */
    fun sumBreakRestSecondsForDay(
        sessions: List<SessionRecord>,
        dayKey: String,
        tasksOnDay: List<Task>
    ): Int {
        val taskIds = tasksOnDay.map { it.id }.toSet()
        return sessions
            .filter { it.date.take(10) == dayKey }
            .filter { it.taskId in taskIds || it.taskId == REST_SESSION_TASK_ID }
            .sumOf { it.breakSeconds }
    }

    fun formatTotalActivityLine(totalSeconds: Int): String =
        "Total Activity : ${formatDurationLabel(totalSeconds)}"

    fun formatBreakRestLine(totalSeconds: Int): String =
        "Break & Rest : ${formatShortDuration(totalSeconds)}"

    fun tasksSortedByActivityOnDay(
        tasks: List<Task>,
        totalsByTaskId: Map<String, TaskActivityBreak>
    ): List<Task> =
        tasks.withIndex().sortedWith(
            compareByDescending<IndexedValue<Task>> {
                totalsByTaskId[it.value.id]?.activitySeconds ?: 0
            }.thenByDescending {
                totalsByTaskId[it.value.id]?.breakSeconds ?: 0
            }.thenBy { it.index }
        ).map { it.value }

    fun tasksInDisplayOrder(tasks: List<Task>): List<Task> = tasks

    /** First calendar day this task should appear on the dashboard (null = always visible). */
    fun taskAddedOnDay(task: Task): LocalDate? {
        val key = task.addedOnDayKey?.takeIf { it.isNotBlank() } ?: return null
        return runCatching { LocalDate.parse(key, dayKeyFormatter) }.getOrNull()
    }

    fun taskExistsOnDay(task: Task, day: LocalDate): Boolean {
        val addedOn = taskAddedOnDay(task) ?: return true
        return !day.isBefore(addedOn)
    }

    fun tasksExistingOnDay(tasks: List<Task>, day: LocalDate): List<Task> =
        tasks.filter { taskExistsOnDay(it, day) }

    fun sessionsForExistingTasksOnSessionDay(
        sessions: List<SessionRecord>,
        tasks: List<Task>
    ): List<SessionRecord> =
        sessions.filter { session ->
            val task = tasks.find { it.id == session.taskId } ?: return@filter false
            val sessionDay = runCatching {
                LocalDate.parse(session.date.take(10), dayKeyFormatter)
            }.getOrNull() ?: return@filter false
            taskExistsOnDay(task, sessionDay)
        }
}
