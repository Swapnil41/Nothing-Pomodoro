package com.nothing.nothingpomodoro.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nothing.nothingpomodoro.model.Task
import kotlinx.coroutines.flow.first
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.workspaceDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "workspace_preferences"
)

data class WorkspaceSnapshot(
    val tasks: List<Task>,
    val selectedTaskId: String?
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
        return WorkspaceSnapshot(
            tasks = tasks,
            selectedTaskId = prefs[Keys.SELECTED_TASK_ID]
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
        }
    }

    private object Keys {
        val TASKS_JSON = stringPreferencesKey("tasks_json")
        val SELECTED_TASK_ID = stringPreferencesKey("selected_task_id")
    }
}
