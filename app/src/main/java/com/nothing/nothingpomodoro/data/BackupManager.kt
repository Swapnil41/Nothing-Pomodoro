package com.nothing.nothingpomodoro.data

import android.content.Context
import android.os.Environment
import android.widget.Toast
import com.nothing.nothingpomodoro.model.BackupData
import com.nothing.nothingpomodoro.model.SessionRecord
import com.nothing.nothingpomodoro.model.Task
import java.io.BufferedReader
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

class BackupManager(private val context: Context) {

    fun exportBackup(data: BackupData): Result<String> = runCatching {
        val root = JSONObject()
        val tasksArray = JSONArray()
        data.tasks.forEach { task ->
            tasksArray.put(
                JSONObject().apply {
                    put("id", task.id)
                    put("name", task.name)
                    put("iconSvg", task.iconSvg)
                    put("workDuration", task.workDuration)
                    put("breakDuration", task.breakDuration)
                    put("totalSets", task.totalSets)
                    put("currentSet", task.currentSet)
                    put("totalSecondsCompleted", task.totalSecondsCompleted)
                }
            )
        }
        val sessionsArray = JSONArray()
        data.sessions.forEach { session ->
            sessionsArray.put(
                JSONObject().apply {
                    put("date", session.date)
                    put("taskId", session.taskId)
                    put("workSeconds", session.workSeconds)
                    put("breakSeconds", session.breakSeconds)
                }
            )
        }
        root.put("tasks", tasksArray)
        root.put("sessions", sessionsArray)

        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val fileName = "pomodoro_backup_$date.json"
        val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!downloads.exists()) downloads.mkdirs()
        val file = File(downloads, fileName)
        file.writeText(root.toString(2))
        file.absolutePath
    }

    fun importBackup(uriString: String): Result<BackupData> = runCatching {
        val uri = android.net.Uri.parse(uriString)
        val content = context.contentResolver.openInputStream(uri)
            ?.bufferedReader()
            ?.use(BufferedReader::readText)
            ?: throw IllegalArgumentException("Could not read file")

        val root = JSONObject(content)
        if (!root.has("tasks")) throw IllegalArgumentException("Invalid backup file")

        val tasksArray = root.getJSONArray("tasks")
        val tasks = buildList {
            for (i in 0 until tasksArray.length()) {
                val obj = tasksArray.getJSONObject(i)
                add(
                    Task(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        iconSvg = obj.optString("iconSvg", null).takeIf { it.isNotBlank() },
                        workDuration = obj.getInt("workDuration"),
                        breakDuration = obj.getInt("breakDuration"),
                        totalSets = obj.getInt("totalSets"),
                        currentSet = obj.getInt("currentSet"),
                        totalSecondsCompleted = obj.optInt("totalSecondsCompleted", 0)
                    )
                )
            }
        }

        val sessions = if (root.has("sessions")) {
            val sessionsArray = root.getJSONArray("sessions")
            buildList {
                for (i in 0 until sessionsArray.length()) {
                    val obj = sessionsArray.getJSONObject(i)
                    add(
                        SessionRecord(
                            date = obj.getString("date"),
                            taskId = obj.getString("taskId"),
                            workSeconds = obj.getInt("workSeconds"),
                            breakSeconds = obj.getInt("breakSeconds")
                        )
                    )
                }
            }
        } else {
            emptyList()
        }

        BackupData(tasks = tasks, sessions = sessions)
    }

    fun showToast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
}
