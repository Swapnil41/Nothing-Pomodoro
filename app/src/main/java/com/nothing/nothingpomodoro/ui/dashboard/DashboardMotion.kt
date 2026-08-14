package com.nothing.nothingpomodoro.ui.dashboard

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset
import com.nothing.nothingpomodoro.data.repository.SessionRepository
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private const val DASHBOARD_SLIDE_MS = 280

private fun AnimatedContentTransitionScope<*>.slideTransition(forward: Boolean): ContentTransform {
    val slideSpec = tween<IntOffset>(
        durationMillis = DASHBOARD_SLIDE_MS,
        easing = FastOutSlowInEasing
    )
    val fadeSpec = tween<Float>(
        durationMillis = DASHBOARD_SLIDE_MS,
        easing = FastOutSlowInEasing
    )
    val enterDirection = if (forward) SlideDirection.Left else SlideDirection.Right
    val exitDirection = if (forward) SlideDirection.Left else SlideDirection.Right
    return slideIntoContainer(enterDirection, slideSpec) + fadeIn(fadeSpec) togetherWith
        slideOutOfContainer(exitDirection, slideSpec) + fadeOut(fadeSpec)
}

internal fun AnimatedContentTransitionScope<LocalDate>.dashboardDayTransition(): ContentTransform {
    val forward = targetState.isAfter(initialState)
    return slideTransition(forward)
}

internal fun AnimatedContentTransitionScope<DashboardDaySnapshot>.dashboardDaySnapshotTransition(): ContentTransform {
    val forward = targetState.day.isAfter(initialState.day)
    return slideTransition(forward)
}

internal fun AnimatedContentTransitionScope<LocalDate>.dashboardWeekTransition(): ContentTransform {
    val forward = targetState.isAfter(initialState)
    return slideTransition(forward)
}

/** Highlight index for [weekStartSunday] while [selectedDay] may already be in another week. */
internal fun selectedIndexInWeek(weekStartSunday: LocalDate, selectedDay: LocalDate): Int {
    val weekEnd = weekStartSunday.plusDays(6)
    if (selectedDay.isAfter(weekEnd)) return 6
    if (selectedDay.isBefore(weekStartSunday)) return 0
    return ChronoUnit.DAYS.between(weekStartSunday, selectedDay).toInt().coerceIn(0, 6)
}

internal fun weekStartFor(day: LocalDate): LocalDate =
    SessionRepository.sundayStartOfWeek(day)

internal fun previousWeekDay(day: LocalDate): LocalDate = day.minusDays(7)

/**
 * Selected day after swiping the graph forward one week.
 * Uses the same weekday when it is not in the future; otherwise [today] when the
 * next week contains today (e.g. Sat → current Thu without retapping Thu first).
 */
internal fun nextWeekDayOrNull(day: LocalDate, today: LocalDate = LocalDate.now()): LocalDate? {
    val nextWeekStart = weekStartFor(day).plusDays(7)
    if (nextWeekStart.isAfter(today)) return null

    val sameWeekday = day.plusDays(7)
    return if (!sameWeekday.isAfter(today)) sameWeekday else today
}
