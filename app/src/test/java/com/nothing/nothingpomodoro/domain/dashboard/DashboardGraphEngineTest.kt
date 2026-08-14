package com.nothing.nothingpomodoro.domain.dashboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardGraphEngineTest {

    @Test
    fun yAxis_emptyWeek_usesThirtyMinuteScaleWithThreeLines() {
        val spec = DashboardGraphEngine.computeYAxis(0)
        assertEquals(3, spec.guideLineSeconds.size)
        assertEquals(30 * 60, spec.maxScaleSeconds)
        assertTrue(spec.labels.all { it.endsWith("m") || it.endsWith("hr") })
    }

    @Test
    fun yAxis_fortyMinutePeak_usesMinuteScaleWithHeadroom() {
        val spec = DashboardGraphEngine.computeYAxis(40 * 60)
        assertEquals(3, spec.guideLineSeconds.size)
        assertEquals(45 * 60, spec.maxScaleSeconds)
        assertEquals(listOf("45m", "22m", "0m"), spec.labels)
        assertEquals(
            listOf(45 * 60, 45 * 60 / 2, 0),
            spec.guideLineSeconds
        )
    }

    @Test
    fun yAxis_ninetyMinutePeak_usesFourHourGuidesWithOneHourSteps() {
        val spec = DashboardGraphEngine.computeYAxis(90 * 60)
        assertEquals(4, spec.guideLineSeconds.size)
        assertEquals(3 * 3600, spec.maxScaleSeconds)
        assertEquals(listOf("3hr", "2hr", "1hr", "0hr"), spec.labels)
    }

    @Test
    fun yAxis_threeHourPeak_usesFiveHourGuidesWithOneHourSteps() {
        val spec = DashboardGraphEngine.computeYAxis(3 * 3600)
        assertEquals(5, spec.guideLineSeconds.size)
        assertEquals(listOf("4hr", "3hr", "2hr", "1hr", "0hr"), spec.labels)
        assertEquals(4 * 3600, spec.maxScaleSeconds)
    }

    @Test
    fun yAxis_highPeak_widensHourIntervalToKeepFiveLines() {
        val spec = DashboardGraphEngine.computeYAxis(5 * 3600)
        assertEquals(5, spec.guideLineSeconds.size)
        assertEquals(listOf("8hr", "6hr", "4hr", "2hr", "0hr"), spec.labels)
        assertEquals(8 * 3600, spec.maxScaleSeconds)
    }

    @Test
    fun yAxis_hourGuides_neverExceedFiveLinesAndStayEvenlySpaced() {
        val spec = DashboardGraphEngine.computeYAxis(7 * 3600)
        assertTrue(spec.guideLineSeconds.size in 4..5)
        val steps = spec.guideLineSeconds.zipWithNext { upper, lower -> upper - lower }
        assertTrue(steps.all { it == steps.first() })
    }

    @Test
    fun build_emptyWeek_hasZeroDots() {
        val model = DashboardGraphEngine.build(
            List(7) { WeekDayDurations(0, 0) }
        )
        assertEquals(7, model.dayColumns.size)
        assertEquals(0, model.dayColumns.sumOf { it.activityActiveDots + it.breakActiveDots })
        assertEquals(30 * 60, model.maxScaleSeconds)
    }

    @Test
    fun build_fortyMinuteDay_usesMeaningfulDotCount() {
        val week = List(7) { WeekDayDurations(0, 0) }.toMutableList()
        week[3] = WeekDayDurations(activitySeconds = 40 * 60, breakSeconds = 0)
        val model = DashboardGraphEngine.build(week)
        assertTrue(model.dayColumns[3].activityActiveDots >= 1)
        assertEquals(45 * 60, model.maxScaleSeconds)
    }

    @Test
    fun durationToActiveDots_showsAtLeastOneDotForNonZeroDuration() {
        val dots = DashboardGraphEngine.durationToActiveDots(
            durationSeconds = 60,
            maxScaleSeconds = 45 * 60,
            totalDotSlots = 8
        )
        assertEquals(1, dots)
    }

    @Test
    fun durationToActiveDots_respectsCap() {
        val dots = DashboardGraphEngine.durationToActiveDots(
            durationSeconds = 10 * 3600,
            maxScaleSeconds = 4 * 3600,
            totalDotSlots = 16
        )
        assertEquals(16, dots)
    }

    @Test
    fun yAxis_threeLineScale_usesEvenlySpacedMinuteGuides() {
        val spec = DashboardGraphEngine.computeYAxis(25 * 60)
        assertEquals(3, spec.guideLineSeconds.size)
        assertEquals(
            listOf(30 * 60, 30 * 60 / 2, 0),
            spec.guideLineSeconds
        )
    }

    @Test
    fun proportionalDotCount_twentyFiveMinutesOnThirtyMinuteScale_exceedsMidLine() {
        val chartHeightPx = 400f
        val dotRadiusPx = 15f
        val maxScale = 30 * 60
        val dots25 = DashboardGraphEngine.proportionalDotCount(
            durationSeconds = 25 * 60,
            maxScaleSeconds = maxScale,
            chartHeightPx = chartHeightPx,
            dotRadiusPx = dotRadiusPx
        )
        val dots15 = DashboardGraphEngine.proportionalDotCount(
            durationSeconds = 15 * 60,
            maxScaleSeconds = maxScale,
            chartHeightPx = chartHeightPx,
            dotRadiusPx = dotRadiusPx
        )
        assertTrue(dots25 > dots15)
        val stack25 = dots25 * 2f * dotRadiusPx
        val line15Height = (15f / 30f) * chartHeightPx
        assertTrue(stack25 > line15Height)
    }

    @Test
    fun build_demoWeekPeakTwentyFiveMinutes_usesThirtyMinuteAxis() {
        val week = List(7) { WeekDayDurations(0, 0) }.toMutableList()
        week[1] = WeekDayDurations(activitySeconds = 25 * 60, breakSeconds = 0)
        val model = DashboardGraphEngine.build(week)
        assertEquals(30 * 60, model.maxScaleSeconds)
        assertEquals(listOf("30m", "15m", "0m"), model.yAxisLabels)
        assertEquals(25 * 60, model.dayColumns[1].activitySeconds)
    }

    @Test
    fun niceTopMinutes_addsHeadroomForSmallPeaks() {
        assertEquals(45, DashboardGraphEngine.niceTopMinutes(40))
        assertEquals(60, DashboardGraphEngine.niceTopMinutes(55))
    }
}
