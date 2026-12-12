package com.nothing.nothingpomodoro.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

data class WorkspaceSnapshot(
    val tasks: List<Task>,
    val selectedTaskId: String?,
    val timerSession: TimerSessionSnapshot? = null
)

/**
 * Persisted countdown state so widgets/notifications match after process restart.
 * [currentMode] is stored as the [TimerMode] enum name (e.g. "ACTIVITY").
 */
@Serializable
data class TimerSessionSnapshot(
    val timeLeftSeconds: Int,
    val initialDuration: Int,
    val isTimerRunning: Boolean,
    val isTimerPaused: Boolean,
    val currentMode: String,
    val currentSet: Int,
    val timerMinutes: Int,
    val timerSeconds: Int
) {
    fun timerMode(): TimerMode {
        return runCatching { TimerMode.valueOf(currentMode) }.getOrDefault(TimerMode.ACTIVITY)
    }
}

internal object WorkspaceJson {
    val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun encodeTasks(tasks: List<Task>): String = json.encodeToString(tasks)

    fun decodeTasks(raw: String): List<Task> = json.decodeFromString(raw)

    fun encodeSession(session: TimerSessionSnapshot): String = json.encodeToString(session)

    fun decodeSession(raw: String): TimerSessionSnapshot? {
        return runCatching { json.decodeFromString<TimerSessionSnapshot>(raw) }.getOrNull()
    }
}
