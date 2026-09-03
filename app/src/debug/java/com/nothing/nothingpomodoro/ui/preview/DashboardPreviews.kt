package com.nothing.nothingpomodoro.ui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.nothing.nothingpomodoro.DashboardGraph
import com.nothing.nothingpomodoro.DashboardScreenContent
import com.nothing.nothingpomodoro.DateNavigation
import com.nothing.nothingpomodoro.TaskSummaryCards
import com.nothing.nothingpomodoro.domain.dashboard.DashboardGraphEngine
import com.nothing.nothingpomodoro.domain.dashboard.WeekDayDurations
import com.nothing.nothingpomodoro.ui.dashboard.DashboardDaySnapshot
import com.nothing.nothingpomodoro.ui.dashboard.weekStartFor
import com.nothing.nothingpomodoro.ui.layout.adp
import com.nothing.nothingpomodoro.ui.viewmodel.DashboardTaskSummary
import com.nothing.nothingpomodoro.ui.viewmodel.DashboardUiState
import com.nothing.nothingpomodoro.ui.theme.Black
import com.nothing.nothingpomodoro.ui.theme.NothingPomodoroTheme
import java.time.LocalDate

/** Sample data for Android Studio previews only — not included in release APK logic. */
private val previewDashboardGraphModel = DashboardGraphEngine.build(
    listOf(
        WeekDayDurations(0, 0),
        WeekDayDurations(0, 0),
        WeekDayDurations(0, 0),
        WeekDayDurations(3 * 3600, 2 * 3600),
        WeekDayDurations(10 * 3600, 7 * 3600),
        WeekDayDurations(5 * 3600, 4 * 3600),
        WeekDayDurations(8 * 3600, 5 * 3600)
    )
)

private val previewDashboardUiState = DashboardUiState(
    graphModel = previewDashboardGraphModel,
    selectedDayTotalActivityLine = "Total Activity : 6 Hrs, 15 Mins",
    selectedDayBreakRestLine = "Break & Rest : 2 Hour, 15 mins",
    selectedDayHeading = "Saturday",
    dateLabel = "Sat 11 Jul",
    taskSummaries = listOf(
        DashboardTaskSummary("1", "Study", null, "1 Hour, 15 mins", "40 mins"),
        DashboardTaskSummary("2", "Work", null, "50 mins", "25 mins"),
        DashboardTaskSummary("3", "Design", null, "50 mins", "25 mins")
    )
)

private val previewSelectedDay = LocalDate.of(2026, 7, 11)

private val previewDaySnapshot = DashboardDaySnapshot(
    day = previewSelectedDay,
    totalActivityLine = previewDashboardUiState.selectedDayTotalActivityLine,
    breakRestLine = previewDashboardUiState.selectedDayBreakRestLine,
    heading = previewDashboardUiState.selectedDayHeading,
    dateLabel = previewDashboardUiState.dateLabel,
    summaries = previewDashboardUiState.taskSummaries
)

@Preview(
    name = "Dashboard Screen (1080×2392)",
    showBackground = true,
    backgroundColor = 0xFF000000,
    device = PREVIEW_DEVICE_1080x2392,
    showSystemUi = true
)
@Composable
private fun DashboardScreenPreview() {
    NothingPomodoroTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = Black) {
            DashboardScreenContent(
                daySnapshot = previewDaySnapshot,
                weekStart = weekStartFor(previewSelectedDay),
                selectedDay = previewSelectedDay,
                buildGraphModel = { previewDashboardGraphModel },
                imageLoader = null
            )
        }
    }
}

@Preview(
    name = "Dashboard Graph (1080×2392 width)",
    showBackground = true,
    backgroundColor = 0xFF000000,
    device = PREVIEW_DEVICE_1080x2392
)
@Composable
private fun DashboardGraphPreview() {
    NothingPomodoroTheme {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .background(Black)
                .padding(horizontal = adp(16), vertical = adp(16)),
            color = Black
        ) {
            DashboardGraph(model = previewDashboardGraphModel)
        }
    }
}

@Preview(
    name = "Date Navigation (1080×2392 width)",
    showBackground = true,
    backgroundColor = 0xFF000000,
    widthDp = PREVIEW_WIDTH_DP
)
@Composable
private fun DateNavigationPreview() {
    NothingPomodoroTheme {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .background(Black)
                .padding(horizontal = adp(40)),
            color = Black
        ) {
            DateNavigation(dateLabel = "Sat 11 Jul")
        }
    }
}

@Preview(
    name = "Task summary list (1080×2392 width)",
    showBackground = true,
    backgroundColor = 0xFF000000,
    device = PREVIEW_DEVICE_1080x2392
)
@Composable
private fun TaskSummaryCardsPreview() {
    NothingPomodoroTheme {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .background(Black)
                .padding(start = adp(40), end = adp(40)),
            color = Black
        ) {
            TaskSummaryCards(summaries = previewDashboardUiState.taskSummaries, imageLoader = null)
        }
    }
}
