package com.nothing.nothingpomodoro.data

import android.content.Context
import android.widget.Toast
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import com.nothing.nothingpomodoro.model.BackupData

class BackupManager(private val context: Context) {

    companion object {
        private const val CURRENT_BACKUP_VERSION = 1
    }

    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    fun exportBackup(data: BackupData): Result<String> = runCatching {
        json.encodeToString(data)
    }

    fun importBackup(jsonString: String): Result<BackupData> = runCatching {
        val backupData = json.decodeFromString<BackupData>(jsonString)
        
        // Validate backup version - accept current and older versions, reject newer
        if (backupData.backupVersion > CURRENT_BACKUP_VERSION) {
            throw BackupVersionUnsupportedException(
                "Unsupported backup version: ${backupData.backupVersion}. " +
                "This app supports backup versions up to $CURRENT_BACKUP_VERSION."
            )
        }
        
        backupData
    }.onFailure { exception ->
        when (exception) {
            is BackupVersionUnsupportedException -> {
                // Already has a readable message, re-throw as-is
                throw exception
            }
            is kotlinx.serialization.SerializationException -> {
                throw BackupImportException("Invalid backup format. The file may be corrupted or invalid.", exception)
            }
            else -> {
                throw BackupImportException("Backup file is corrupted or could not be read.", exception)
            }
        }
    }

    fun showToast(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
}

class BackupVersionUnsupportedException(message: String) : Exception(message)
class BackupImportException(message: String, cause: Throwable? = null) : Exception(message, cause)
