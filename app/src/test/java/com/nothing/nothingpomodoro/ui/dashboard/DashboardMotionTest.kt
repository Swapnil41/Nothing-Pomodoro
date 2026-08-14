package com.nothing.nothingpomodoro.ui.dashboard

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DashboardMotionTest {

    private val today = LocalDate.of(2026, 8, 13) // Thursday

    @Test
    fun nextWeekDayOrNull_sameWeekdayWhenNotFuture() {
        val previousThursday = LocalDate.of(2026, 8, 6)

        assertEquals(today, nextWeekDayOrNull(previousThursday, today))
    }

    @Test
    fun nextWeekDayOrNull_jumpsToTodayWhenSameWeekdayWouldBeFuture() {
        val previousSaturday = LocalDate.of(2026, 8, 8)

        assertEquals(today, nextWeekDayOrNull(previousSaturday, today))
    }

    @Test
    fun nextWeekDayOrNull_blocksWhenEntireNextWeekIsFuture() {
        assertNull(nextWeekDayOrNull(today, today))
    }
}
