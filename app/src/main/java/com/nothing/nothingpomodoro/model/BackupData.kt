package com.nothing.nothingpomodoro.model

data class SessionRecord(
    val date: String,
    val taskId: String,
    val workSeconds: Int,
    val breakSeconds: Int
)

data class BackupData(
    val tasks: List<Task>,
    val sessions: List<SessionRecord>
)
