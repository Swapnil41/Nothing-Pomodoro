package com.nothing.nothingpomodoro.domain.dashboard

import com.nothing.nothingpomodoro.model.SessionRecord
import com.nothing.nothingpomodoro.model.Task
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object DashboardStatsMapper {

    private val dayKeyFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun todayDayKey(): String = LocalDate.now().format(dayKeyFormatter)

    /** "Today", "Yesterday", or full weekday name (e.g. "Friday") for the selected date. */
    fun selectedDayHeading(selectedDay: LocalDate, today: LocalDate = LocalDate.now()): String =
        when {
            selectedDay == today -> "Today"
            selectedDay == today.minusDays(1) -> "Yesterday"
            else -> selectedDay.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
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

    fun tasksInDisplayOrder(tasks: List<Task>): List<Task> = tasks
}
