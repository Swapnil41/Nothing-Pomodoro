package com.nothing.nothingpomodoro.domain.dashboard

import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Graph mathematics only — reusable for weekly / monthly / yearly / per-task dashboards.
 */
object DashboardGraphEngine {

    private const val SECONDS_PER_MINUTE = 60
    private const val SECONDS_PER_HOUR = 3600

    private const val MIN_GUIDE_LINES = 3
    private const val MIN_HOUR_GUIDE_LINES = 4
    private const val MAX_HOUR_GUIDE_LINES = 5
    private const val BASE_DOT_SLOTS_AT_MIN_SCALE = 8
    private const val MIN_DOT_SLOTS = 8
    private const val MAX_DOT_SLOTS = 40

    /** Default empty-week scale (30 minutes). */
    private const val DEFAULT_EMPTY_TOP_SECONDS = 30 * SECONDS_PER_MINUTE

    private const val ONE_HOUR_SECONDS = SECONDS_PER_HOUR

    fun build(weekDays: List<WeekDayDurations>): DashboardGraphModel {
        require(weekDays.size == 7) { "Week graph requires exactly 7 days (Sun–Sat)." }

        val maxActivitySeconds = weekDays.maxOf { it.activitySeconds.coerceAtLeast(0) }
        val yAxis = computeYAxis(maxActivitySeconds)
        val totalDotSlots = computeTotalDotSlots(yAxis.maxScaleSeconds)

        val dayColumns = weekDays.map { day ->
            DayGraphColumn(
                activitySeconds = day.activitySeconds.coerceAtLeast(0),
                breakSeconds = day.breakSeconds.coerceAtLeast(0),
                activityActiveDots = durationToActiveDots(
                    day.activitySeconds,
                    yAxis.maxScaleSeconds,
                    totalDotSlots
                ),
                breakActiveDots = durationToActiveDots(
                    day.breakSeconds,
                    yAxis.maxScaleSeconds,
                    totalDotSlots
                )
            )
        }

        return DashboardGraphModel(
            yAxisLabels = yAxis.labels,
            guideLineSeconds = yAxis.guideLineSeconds,
            maxScaleSeconds = yAxis.maxScaleSeconds,
            totalDotSlots = totalDotSlots,
            dayColumns = dayColumns
        )
    }

    data class YAxisSpec(
        val labels: List<String>,
        /** Guide positions top → bottom, in seconds. */
        val guideLineSeconds: List<Int>,
        val maxScaleSeconds: Int
    )

    /**
     * Scales to the week's peak activity time:
     * - Minute ticks (e.g. 30m) when the peak is at most 1 hour.
     * - Hour ticks (4–5 lines, evenly spaced) when the peak exceeds 1 hour.
     */
    /** @visibleForTesting */
    fun computeYAxis(maxActivitySeconds: Int): YAxisSpec {
        if (maxActivitySeconds <= 0) {
            return minuteAxisSpec(
                topMinutes = 30,
                lineCount = MIN_GUIDE_LINES
            )
        }

        if (maxActivitySeconds <= ONE_HOUR_SECONDS) {
            val maxMinutes = ceil(maxActivitySeconds.toDouble() / SECONDS_PER_MINUTE).toInt()
            val topMinutes = niceTopMinutes(maxMinutes)
            return minuteAxisSpec(topMinutes = topMinutes, lineCount = MIN_GUIDE_LINES)
        }

        return hourAxisSpec(maxActivitySeconds)
    }

    private fun minuteAxisSpec(topMinutes: Int, lineCount: Int): YAxisSpec {
        val topSeconds = topMinutes * SECONDS_PER_MINUTE
        val guideLineSeconds = when (lineCount) {
            MIN_GUIDE_LINES -> threeLineGuideSeconds(topSeconds)
            else -> fiveMinuteGuides(topMinutes).map { it * SECONDS_PER_MINUTE }
        }
        val labels = guideLineSeconds.map { formatMinuteAxisLabel(it) }
        return YAxisSpec(
            labels = labels,
            guideLineSeconds = guideLineSeconds,
            maxScaleSeconds = topSeconds
        )
    }

    private val NICE_HOUR_INTERVALS = listOf(1, 2, 3, 4, 5, 6, 8, 10, 12, 15, 20, 24)

    /**
     * 4–5 evenly spaced hour guides (max 5 lines). Uses 1hr steps for modest peaks,
     * then widens the interval (2hr, 3hr, …) so the scale fits inside the plot.
     */
    private fun hourAxisSpec(maxActivitySeconds: Int): YAxisSpec {
        val paddedTopHours = paddedTopHoursForActivity(maxActivitySeconds)
        val lineCount = if (paddedTopHours <= 3) {
            MIN_HOUR_GUIDE_LINES
        } else {
            MAX_HOUR_GUIDE_LINES
        }
        val span = lineCount - 1
        val intervalHours = NICE_HOUR_INTERVALS.first { it * span >= paddedTopHours }
        val topHour = intervalHours * span
        val guideHours = (0 until lineCount).map { (span - it) * intervalHours }
        val guideLineSeconds = guideHours.map { it * SECONDS_PER_HOUR }
        val labels = guideHours.map { formatHourAxisLabel(it) }
        return YAxisSpec(
            labels = labels,
            guideLineSeconds = guideLineSeconds,
            maxScaleSeconds = topHour * SECONDS_PER_HOUR
        )
    }

    /** Headroom above the week's peak in whole hours. */
    internal fun paddedTopHoursForActivity(maxActivitySeconds: Int): Int {
        val maxHours = wholeHoursCeil(maxActivitySeconds)
        return maxOf(
            maxHours + 1,
            ceil(maxActivitySeconds * 1.125 / SECONDS_PER_HOUR).toInt()
        ).coerceAtLeast(2)
    }

    /** Top tick in minutes, with headroom above [maxMinutes]. */
    internal fun niceTopMinutes(maxMinutes: Int): Int {
        if (maxMinutes <= 0) return 30
        val padded = maxOf(maxMinutes + 5, (maxMinutes * 1.125f).toInt())
        val candidates = listOf(15, 20, 30, 45, 60, 90, 120)
        return candidates.firstOrNull { it >= padded }
            ?: (((padded + 14) / 15) * 15)
    }

    /** Top, half, and baseline in seconds — evenly spaced on a proportional Y axis. */
    private fun threeLineGuideSeconds(topSeconds: Int): List<Int> =
        listOf(topSeconds, topSeconds / 2, 0)

    private fun fiveMinuteGuides(topMinutes: Int): List<Int> {
        val step = when {
            topMinutes <= 60 -> 15
            topMinutes <= 90 -> 15
            topMinutes <= 120 -> 30
            else -> ((topMinutes / 4 + 4) / 5) * 5
        }
        val top = maxOf(topMinutes, step * 4)
        val actualStep = top / 4
        return (0..4).map { (4 - it) * actualStep }
    }

    internal fun formatMinuteAxisLabel(seconds: Int): String {
        if (seconds <= 0) return "0m"
        val minutes = seconds / SECONDS_PER_MINUTE
        return "${minutes}m"
    }

    internal fun formatHourAxisLabel(hours: Int): String = "${hours}hr"

    internal fun computeTotalDotSlots(maxScaleSeconds: Int): Int {
        val minScaleSeconds = DEFAULT_EMPTY_TOP_SECONDS
        val scaled = (
            BASE_DOT_SLOTS_AT_MIN_SCALE.toFloat() * maxScaleSeconds / minScaleSeconds
            ).toInt()
        return scaled.coerceIn(MIN_DOT_SLOTS, MAX_DOT_SLOTS)
    }

    fun durationToActiveDots(
        durationSeconds: Int,
        maxScaleSeconds: Int,
        totalDotSlots: Int
    ): Int {
        if (durationSeconds <= 0 || maxScaleSeconds <= 0) return 0
        val ratio = durationSeconds.toFloat() / maxScaleSeconds.toFloat()
        return ceil(ratio * totalDotSlots).toInt().coerceIn(0, totalDotSlots)
    }

    /**
     * Maps duration to a dot count so the column top aligns with
     * [durationSeconds] / [maxScaleSeconds] of [chartHeightPx] (fixed dot radius).
     */
    fun proportionalDotCount(
        durationSeconds: Int,
        maxScaleSeconds: Int,
        chartHeightPx: Float,
        dotRadiusPx: Float
    ): Int {
        if (durationSeconds <= 0 || maxScaleSeconds <= 0 || chartHeightPx <= 0f || dotRadiusPx <= 0f) {
            return 0
        }
        val fraction = durationSeconds.toFloat() / maxScaleSeconds.toFloat()
        val stackHeightPx = fraction * chartHeightPx
        return (stackHeightPx / (2f * dotRadiusPx)).roundToInt().coerceAtLeast(0)
    }

    private fun wholeHoursCeil(seconds: Int): Int {
        if (seconds <= 0) return 0
        return ceil(seconds.toDouble() / SECONDS_PER_HOUR).toInt()
    }
}
