package com.nothing.nothingpomodoro.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nothing.nothingpomodoro.model.Task
import com.nothing.nothingpomodoro.model.TimerMode
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.workspaceDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "workspace_preferences"
)

data class WorkspaceSnapshot(
    val tasks: List<Task>,
    val selectedTaskId: String?,
    val timerSession: TimerSessionSnapshot? = null
)

/** Persisted countdown state so widgets/notifications match after process restart. */
@Serializable
data class TimerSessionSnapshot(
    val timeLeftSeconds: Int,
    val initialDuration: Int,
    val isTimerRunning: Boolean,
    val isTimerPaused: Boolean,
    val currentMode: TimerMode,
    val currentSet: Int,
    val timerMinutes: Int,
    val timerSeconds: Int
)

class WorkspaceDataStore(private val context: Context) {

    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    private val taskListSerializer = ListSerializer(Task.serializer())

    suspend fun loadSnapshot(): WorkspaceSnapshot? {
        val prefs = context.workspaceDataStore.data.first()
        val tasksJson = prefs[Keys.TASKS_JSON] ?: return null
        val tasks = json.decodeFromString(taskListSerializer, tasksJson)
        if (tasks.isEmpty()) return null
        val timerJson = prefs[Keys.TIMER_SESSION_JSON]
        val timerSession = timerJson?.let {
            runCatching { json.decodeFromString(TimerSessionSnapshot.serializer(), it) }.getOrNull()
        }
        return WorkspaceSnapshot(
            tasks = tasks,
            selectedTaskId = prefs[Keys.SELECTED_TASK_ID],
            timerSession = timerSession
        )
    }

    suspend fun saveSnapshot(snapshot: WorkspaceSnapshot) {
        context.workspaceDataStore.edit { prefs ->
            prefs[Keys.TASKS_JSON] = json.encodeToString(taskListSerializer, snapshot.tasks)
            if (snapshot.selectedTaskId != null) {
                prefs[Keys.SELECTED_TASK_ID] = snapshot.selectedTaskId
            } else {
                prefs.remove(Keys.SELECTED_TASK_ID)
            }
            if (snapshot.timerSession != null) {
                prefs[Keys.TIMER_SESSION_JSON] = json.encodeToString(
                    TimerSessionSnapshot.serializer(),
                    snapshot.timerSession
                )
            } else {
                prefs.remove(Keys.TIMER_SESSION_JSON)
            }
        }
    }

    suspend fun saveTimerSession(session: TimerSessionSnapshot?) {
        context.workspaceDataStore.edit { prefs ->
            if (session != null) {
                prefs[Keys.TIMER_SESSION_JSON] = json.encodeToString(
                    TimerSessionSnapshot.serializer(),
                    session
                )
            } else {
                prefs.remove(Keys.TIMER_SESSION_JSON)
            }
        }
    }

    private object Keys {
        val TASKS_JSON = stringPreferencesKey("tasks_json")
        val SELECTED_TASK_ID = stringPreferencesKey("selected_task_id")
        val TIMER_SESSION_JSON = stringPreferencesKey("timer_session_json")
    }
}
