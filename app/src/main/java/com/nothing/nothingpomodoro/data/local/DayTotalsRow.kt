package com.nothing.nothingpomodoro.data.local

import androidx.room.ColumnInfo

data class DayTotalsRow(
    @ColumnInfo(name = "dayKey") val dayKey: String,
    @ColumnInfo(name = "activitySeconds") val activitySeconds: Int,
    @ColumnInfo(name = "breakSeconds") val breakSeconds: Int
)
