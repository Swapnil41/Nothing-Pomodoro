package com.nothing.nothingpomodoro.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nothing.nothingpomodoro.model.TimerSessionSnapshot
import com.nothing.nothingpomodoro.model.WorkspaceJson
import com.nothing.nothingpomodoro.model.WorkspaceSnapshot
import kotlinx.coroutines.flow.first

private val Context.workspaceDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "workspace_preferences"
)

class WorkspaceDataStore(private val context: Context) {

    suspend fun loadSnapshot(): WorkspaceSnapshot? {
        val prefs = context.workspaceDataStore.data.first()
        val tasksJson = prefs[Keys.TASKS_JSON] ?: return null
        val tasks = runCatching { WorkspaceJson.decodeTasks(tasksJson) }.getOrNull()
            ?: return null
        if (tasks.isEmpty()) return null
        return WorkspaceSnapshot(
            tasks = tasks,
            selectedTaskId = prefs[Keys.SELECTED_TASK_ID],
            timerSession = prefs[Keys.TIMER_SESSION_JSON]?.let(WorkspaceJson::decodeSession)
        )
    }

    suspend fun saveSnapshot(snapshot: WorkspaceSnapshot) {
        context.workspaceDataStore.edit { prefs ->
            prefs[Keys.TASKS_JSON] = WorkspaceJson.encodeTasks(snapshot.tasks)
            if (snapshot.selectedTaskId != null) {
                prefs[Keys.SELECTED_TASK_ID] = snapshot.selectedTaskId
            } else {
                prefs.remove(Keys.SELECTED_TASK_ID)
            }
            val session = snapshot.timerSession
            if (session != null) {
                prefs[Keys.TIMER_SESSION_JSON] = WorkspaceJson.encodeSession(session)
            } else {
                prefs.remove(Keys.TIMER_SESSION_JSON)
            }
        }
    }

    suspend fun saveTimerSession(session: TimerSessionSnapshot?) {
        context.workspaceDataStore.edit { prefs ->
            if (session != null) {
                prefs[Keys.TIMER_SESSION_JSON] = WorkspaceJson.encodeSession(session)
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
