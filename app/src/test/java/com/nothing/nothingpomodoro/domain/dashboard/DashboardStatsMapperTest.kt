package com.nothing.nothingpomodoro.domain.dashboard

import com.nothing.nothingpomodoro.model.Task
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardStatsMapperTest {

    @Test
    fun tasksExistingOnDay_hidesTasksAddedAfterSelectedDay() {
        val tasks = listOf(
            Task(
                id = "old",
                name = "Study",
                workDuration = 1800,
                breakDuration = 300,
                totalSets = 4,
                addedOnDayKey = "2026-08-01"
            ),
            Task(
                id = "new",
                name = "Design",
                workDuration = 3000,
                breakDuration = 600,
                totalSets = 3,
                addedOnDayKey = "2026-08-12"
            )
        )

        val visibleOnAug10 = DashboardStatsMapper.tasksExistingOnDay(
            tasks,
            LocalDate.parse("2026-08-10")
        )
        val visibleOnAug12 = DashboardStatsMapper.tasksExistingOnDay(
            tasks,
            LocalDate.parse("2026-08-12")
        )

        assertEquals(listOf("old"), visibleOnAug10.map { it.id })
        assertEquals(listOf("old", "new"), visibleOnAug12.map { it.id })
    }

    @Test
    fun tasksSortedByActivityOnDay_ordersByMostActivityFirst() {
        val tasks = listOf(
            Task(id = "a", name = "Study", workDuration = 1800, breakDuration = 300, totalSets = 4),
            Task(id = "b", name = "Work", workDuration = 1500, breakDuration = 300, totalSets = 2),
            Task(id = "c", name = "Design", workDuration = 3000, breakDuration = 600, totalSets = 3)
        )
        val totals = mapOf(
            "a" to DashboardStatsMapper.TaskActivityBreak(activitySeconds = 600, breakSeconds = 0),
            "b" to DashboardStatsMapper.TaskActivityBreak(activitySeconds = 3600, breakSeconds = 300),
            "c" to DashboardStatsMapper.TaskActivityBreak(activitySeconds = 1800, breakSeconds = 0)
        )

        val sorted = DashboardStatsMapper.tasksSortedByActivityOnDay(tasks, totals)

        assertEquals(listOf("b", "c", "a"), sorted.map { it.id })
    }

    @Test
    fun sumBreakRestSecondsForDay_includesTaskBreaksAndStandaloneRest() {
        val tasks = listOf(
            Task(id = "a", name = "Study", workDuration = 1800, breakDuration = 300, totalSets = 4)
        )
        val sessions = listOf(
            com.nothing.nothingpomodoro.model.SessionRecord(
                date = "2026-08-10T10:00:00",
                taskId = "a",
                workSeconds = 1800,
                breakSeconds = 300
            ),
            com.nothing.nothingpomodoro.model.SessionRecord(
                date = "2026-08-10T11:00:00",
                taskId = DashboardStatsMapper.REST_SESSION_TASK_ID,
                workSeconds = 0,
                breakSeconds = 600
            ),
            com.nothing.nothingpomodoro.model.SessionRecord(
                date = "2026-08-10T12:00:00",
                taskId = "deleted",
                workSeconds = 0,
                breakSeconds = 999
            )
        )

        val total = DashboardStatsMapper.sumBreakRestSecondsForDay(
            sessions = sessions,
            dayKey = "2026-08-10",
            tasksOnDay = tasks
        )

        assertEquals(900, total)
    }

    @Test
    fun formatBreakRestLine_usesShortDurationStyle() {
        assertEquals(
            "Break & Rest : 50 mins",
            DashboardStatsMapper.formatBreakRestLine(50 * 60)
        )
    }
}
