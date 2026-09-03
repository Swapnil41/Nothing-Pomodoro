package com.nothing.nothingpomodoro.ui.dashboard

import com.nothing.nothingpomodoro.ui.viewmodel.DashboardTaskSummary
import java.time.LocalDate

/** Frozen dashboard copy for one [day] — used to animate day-to-day transitions. */
data class DashboardDaySnapshot(
    val day: LocalDate,
    val totalActivityLine: String,
    val breakRestLine: String,
    val heading: String,
    val dateLabel: String,
    val summaries: List<DashboardTaskSummary>
)
