package com.nothing.nothingpomodoro.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nothing.nothingpomodoro.data.repository.SessionRepository
import com.nothing.nothingpomodoro.domain.dashboard.DashboardGraphEngine
import com.nothing.nothingpomodoro.domain.dashboard.DashboardGraphModel
import com.nothing.nothingpomodoro.domain.dashboard.DashboardStatsMapper
import com.nothing.nothingpomodoro.domain.dashboard.WeekDayDurations
import com.nothing.nothingpomodoro.model.SessionRecord
import com.nothing.nothingpomodoro.model.Task
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class DashboardTaskSummary(
    val taskId: String,
    val name: String,
    val iconSvg: String?,
    val activityTime: String,
    val breakTime: String
)

data class DashboardUiState(
    val graphModel: DashboardGraphModel = DashboardGraphModel.emptyWeek(),
    /** Prefixed total activity line for the selected day, e.g. "Total Activity : 1 Hrs, 5 Mins". */
    val selectedDayTotalActivityLine: String = "Total Activity : 0 Mins",
    /** Prefixed break/rest line for the selected day, e.g. "Break & Rest : 50 mins". */
    val selectedDayBreakRestLine: String = "Break & Rest : 0 mins",
    /** "Today", "Yesterday", or weekday name under the activity total. */
    val selectedDayHeading: String = "Today",
    val dateLabel: String = "",
    val taskSummaries: List<DashboardTaskSummary> = emptyList()
)

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionRepository = SessionRepository(application)

    private val _selectedDay = MutableStateFlow(LocalDate.now())
    val selectedDay: StateFlow<LocalDate> = _selectedDay.asStateFlow()

    fun updateSelectedDay(day: LocalDate) {
        _selectedDay.value = day
    }

    val sessions: StateFlow<List<SessionRecord>> =
        sessionRepository.observeAllSessions()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = emptyList()
            )

    val graphModel: StateFlow<DashboardGraphModel> =
        sessionRepository.observeCurrentWeekDurations()
            .map { week -> DashboardGraphEngine.build(week) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = DashboardGraphModel.emptyWeek()
            )

    fun weekDurationsForSessions(
        sessions: List<SessionRecord>,
        containingDay: LocalDate
    ): List<WeekDayDurations> =
        sessionRepository.weekDurationsForSessions(sessions, containingDay)

    fun computeUiState(
        tasks: List<Task>,
        sessions: List<SessionRecord>,
        graphModel: DashboardGraphModel,
        selectedDay: LocalDate = LocalDate.now()
    ): DashboardUiState {
        val dayKey = selectedDay.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val tasksOnDay = DashboardStatsMapper.tasksExistingOnDay(tasks, selectedDay)
        val knownTaskIds = tasksOnDay.map { it.id }.toSet()
        val sessionsForTasks = sessions.filter { it.taskId in knownTaskIds }
        val totalsByTask = DashboardStatsMapper.totalsByTaskIdOnDay(sessionsForTasks, dayKey)

        val summaries = DashboardStatsMapper.tasksSortedByActivityOnDay(tasksOnDay, totalsByTask).map { task ->
            val totals = totalsByTask[task.id]
            DashboardTaskSummary(
                taskId = task.id,
                name = task.name,
                iconSvg = task.iconSvg,
                activityTime = DashboardStatsMapper.formatShortDuration(
                    totals?.activitySeconds ?: 0
                ),
                breakTime = DashboardStatsMapper.formatShortDuration(
                    totals?.breakSeconds ?: 0
                )
            )
        }
        val totalActivitySeconds =
            DashboardStatsMapper.sumActivitySecondsForTasks(totalsByTask, tasksOnDay)
        val totalBreakRestSeconds = DashboardStatsMapper.sumBreakRestSecondsForDay(
            sessions = sessions,
            dayKey = dayKey,
            tasksOnDay = tasksOnDay
        )
        val today = LocalDate.now()

        return DashboardUiState(
            graphModel = graphModel,
            selectedDayTotalActivityLine = DashboardStatsMapper.formatTotalActivityLine(
                totalActivitySeconds
            ),
            selectedDayBreakRestLine = DashboardStatsMapper.formatBreakRestLine(
                totalBreakRestSeconds
            ),
            selectedDayHeading = DashboardStatsMapper.selectedDayHeading(selectedDay, today),
            dateLabel = DashboardStatsMapper.formatDateLabel(selectedDay),
            taskSummaries = summaries
        )
    }

}
