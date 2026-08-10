package com.nothing.nothingpomodoro.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {

    @Query("SELECT * FROM sessions ORDER BY date ASC")
    fun observeAllSessions(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions ORDER BY date ASC")
    suspend fun getAllSessions(): List<SessionEntity>

    @Insert
    suspend fun insert(session: SessionEntity): Long

    @Insert
    suspend fun insertAll(sessions: List<SessionEntity>)

    @Query("DELETE FROM sessions")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(sessions: List<SessionEntity>) {
        deleteAll()
        if (sessions.isNotEmpty()) {
            insertAll(sessions)
        }
    }

    @Query(
        """
        SELECT * FROM sessions
        WHERE dayKey >= :weekStartKey AND dayKey <= :weekEndKey
        ORDER BY date ASC
        """
    )
    fun observeSessionsInWeek(weekStartKey: String, weekEndKey: String): Flow<List<SessionEntity>>

    @Query(
        """
        SELECT dayKey AS dayKey,
               COALESCE(SUM(workSeconds), 0) AS activitySeconds,
               COALESCE(SUM(breakSeconds), 0) AS breakSeconds
        FROM sessions
        WHERE dayKey >= :weekStartKey AND dayKey <= :weekEndKey
        GROUP BY dayKey
        """
    )
    suspend fun getDayTotalsBetween(weekStartKey: String, weekEndKey: String): List<DayTotalsRow>
}
