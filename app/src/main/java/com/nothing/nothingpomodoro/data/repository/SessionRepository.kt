package com.nothing.nothingpomodoro.data.repository

import android.content.Context
import com.nothing.nothingpomodoro.data.local.AppDatabase
import com.nothing.nothingpomodoro.data.local.SessionEntity
import com.nothing.nothingpomodoro.domain.dashboard.WeekDayDurations
import com.nothing.nothingpomodoro.model.SessionRecord
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SessionRepository(context: Context) {

    private val sessionDao = AppDatabase.getInstance(context.applicationContext).sessionDao()
    private val dayKeyFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    suspend fun insertSession(record: SessionRecord) {
        sessionDao.insert(SessionEntity.from(record))
    }

    suspend fun getAllSessions(): List<SessionRecord> =
        sessionDao.getAllSessions().map { it.toSessionRecord() }

    fun observeAllSessions(): Flow<List<SessionRecord>> =
        sessionDao.observeAllSessions().map { list -> list.map { it.toSessionRecord() } }

    /** Recomputes the current Sun–Sat week whenever any session row changes. */
    fun observeCurrentWeekDurations(): Flow<List<WeekDayDurations>> =
        observeAllSessions().map { sessions ->
            val weekStart = sundayStartOfWeek()
            aggregateWeekFromSessions(weekStart, sessions)
        }

    private fun aggregateWeekFromSessions(
        weekStartSunday: LocalDate,
        sessions: List<SessionRecord>
    ): List<WeekDayDurations> {
        val weekEnd = weekStartSunday.plusDays(6)
        val startKey = weekStartSunday.format(dayKeyFormatter)
        val endKey = weekEnd.format(dayKeyFormatter)
        val inWeek = sessions.filter { it.date.take(10) in startKey..endKey }
        val grouped = inWeek.groupBy { it.date.take(10) }
        return (0 until 7).map { offset ->
            val key = weekStartSunday.plusDays(offset.toLong()).format(dayKeyFormatter)
            val daySessions = grouped[key].orEmpty()
            WeekDayDurations(
                activitySeconds = daySessions.sumOf { it.workSeconds },
                breakSeconds = daySessions.sumOf { it.breakSeconds }
            )
        }
    }

    suspend fun replaceAllSessions(records: List<SessionRecord>) {
        sessionDao.replaceAll(records.map { SessionEntity.from(it) })
    }

    fun observeWeekDurations(weekStartSunday: LocalDate): Flow<List<WeekDayDurations>> =
        observeAllSessions().map { sessions ->
            aggregateWeekFromSessions(weekStartSunday, sessions)
        }

    suspend fun getWeekDurations(weekStartSunday: LocalDate): List<WeekDayDurations> =
        aggregateWeekFromSessions(weekStartSunday, getAllSessions())

    fun weekDurationsForSessions(
        sessions: List<SessionRecord>,
        containingDay: LocalDate = LocalDate.now()
    ): List<WeekDayDurations> =
        aggregateWeekFromSessions(sundayStartOfWeek(containingDay), sessions)

    companion object {
        fun sundayStartOfWeek(containing: LocalDate = LocalDate.now()): LocalDate {
            val daysFromSunday = containing.dayOfWeek.value % 7
            return containing.minusDays(daysFromSunday.toLong())
        }

        /** Room rows plus any in-memory rows not yet observed from the database. */
        fun mergeSessionLists(
            fromDatabase: List<SessionRecord>,
            inMemory: List<SessionRecord>
        ): List<SessionRecord> {
            if (inMemory.isEmpty()) return fromDatabase
            if (fromDatabase.isEmpty()) return inMemory
            val merged = fromDatabase.toMutableList()
            inMemory.forEach { candidate ->
                if (merged.none { it == candidate }) merged.add(candidate)
            }
            return merged
        }
    }
}
