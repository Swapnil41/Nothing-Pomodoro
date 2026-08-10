package com.nothing.nothingpomodoro.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.nothing.nothingpomodoro.model.SessionRecord

@Entity(
    tableName = "sessions",
    indices = [Index(value = ["dayKey"])]
)
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** ISO-8601 local timestamp from [SessionRecord.date]. */
    val date: String,
    /** yyyy-MM-dd for aggregation. */
    val dayKey: String,
    val taskId: String,
    val workSeconds: Int,
    val breakSeconds: Int
) {
    fun toSessionRecord(): SessionRecord = SessionRecord(
        date = date,
        taskId = taskId,
        workSeconds = workSeconds,
        breakSeconds = breakSeconds
    )

    companion object {
        fun from(record: SessionRecord): SessionEntity = SessionEntity(
            date = record.date,
            dayKey = record.date.take(10),
            taskId = record.taskId,
            workSeconds = record.workSeconds,
            breakSeconds = record.breakSeconds
        )
    }
}
