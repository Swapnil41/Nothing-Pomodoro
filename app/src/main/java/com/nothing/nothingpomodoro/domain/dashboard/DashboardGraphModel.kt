package com.nothing.nothingpomodoro.domain.dashboard

/**
 * UI-ready graph model produced by [DashboardGraphEngine]. Compose renders this only — no math in UI.
 */
data class DashboardGraphModel(
    val yAxisLabels: List<String>,
    /** Durations in seconds for horizontal guides, top → bottom. Size is 3 or 5. */
    val guideLineSeconds: List<Int>,
    /** Maximum duration represented by the top of the plot (seconds). */
    val maxScaleSeconds: Int,
    /** Vertical resolution shared by every day/column. */
    val totalDotSlots: Int,
    /** Sun → Sat. */
    val dayColumns: List<DayGraphColumn>,
    val xAxisDayLabels: List<String> = DEFAULT_X_LABELS
) {
    val guideLineCount: Int get() = guideLineSeconds.size

    /** Stable key for graph grow animation (avoids resetting on equal content). */
    val renderSignature: String
        get() = buildString {
            append(maxScaleSeconds)
            append(':')
            append(totalDotSlots)
            append(':')
            dayColumns.forEach { col ->
                append(col.activitySeconds)
                append(',')
                append(col.breakSeconds)
                append('|')
            }
        }

    companion object {
        val DEFAULT_X_LABELS = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

        fun emptyWeek(): DashboardGraphModel =
            DashboardGraphEngine.build(
                List(7) { WeekDayDurations(activitySeconds = 0, breakSeconds = 0) }
            )
    }
}

data class DayGraphColumn(
    val activitySeconds: Int,
    val breakSeconds: Int,
    val activityActiveDots: Int,
    val breakActiveDots: Int
)

/** Raw durations for one calendar day (seconds). */
data class WeekDayDurations(
    val activitySeconds: Int,
    val breakSeconds: Int
)
