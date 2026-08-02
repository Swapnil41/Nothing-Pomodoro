package com.nothing.nothingpomodoro.ui.viewmodel

import android.app.Application
import android.database.Cursor
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nothing.nothingpomodoro.data.BackupManager
import com.nothing.nothingpomodoro.model.BackupSettings
import com.nothing.nothingpomodoro.model.BackupStatistics
import com.nothing.nothingpomodoro.model.BackupWorkspace
import com.nothing.nothingpomodoro.data.SettingsDataStore
import com.nothing.nothingpomodoro.data.SettingsState
import com.nothing.nothingpomodoro.model.BackupData
import com.nothing.nothingpomodoro.model.TimerMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val dataStore = SettingsDataStore(application)
    private val backupManager = BackupManager(application)
    
    init {
        Log.d("SettingsViewModel", "SettingsViewModel instance created: ${this.hashCode()}")
    }

    val settings: StateFlow<SettingsState> = dataStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsState()
    )

    private val _loadedBackupData = MutableStateFlow<BackupData?>(null)
    val loadedBackupData: StateFlow<BackupData?> = _loadedBackupData.asStateFlow()

    private val _showRestoreDialog = MutableStateFlow(false)
    val showRestoreDialog: StateFlow<Boolean> = _showRestoreDialog.asStateFlow()

    fun setAutoStartSession(value: Boolean) = viewModelScope.launch {
        dataStore.setAutoStartSession(value)
    }

    fun setSkipBreak(value: Boolean) = viewModelScope.launch {
        dataStore.setSkipBreak(value)
    }

    fun setAlwaysOnDisplay(value: Boolean) = viewModelScope.launch {
        dataStore.setAlwaysOnDisplay(value)
    }

    fun setKeepScreenAwake(value: Boolean) = viewModelScope.launch {
        dataStore.setKeepScreenAwake(value)
    }

    fun setTimerTicking(value: Boolean) = viewModelScope.launch {
        if (value) {
            // If turning on Timer Ticking, turn off Background Music
            dataStore.setBackgroundMusic(false)
        }
        dataStore.setTimerTicking(value)
    }

    fun setBeepSound(value: Boolean) = viewModelScope.launch {
        dataStore.setBeepSound(value)
    }

    fun setTimerEndReminder(value: Boolean) = viewModelScope.launch {
        dataStore.setTimerEndReminder(value)
    }

    fun setHapticFeedback(value: Boolean) = viewModelScope.launch {
        dataStore.setHapticFeedback(value)
    }

    fun setBackgroundMusic(value: Boolean) = viewModelScope.launch {
        if (value) {
            // If turning on Background Music, turn off Timer Ticking
            dataStore.setTimerTicking(false)
        }
        dataStore.setBackgroundMusic(value)
    }

    fun setWorkAudioUri(uri: String?) = viewModelScope.launch {
        dataStore.setWorkAudioUri(uri)
    }

    fun setBreakAudioUri(uri: String?) = viewModelScope.launch {
        dataStore.setBreakAudioUri(uri)
    }

    fun setAudioFilename(filename: String?) = viewModelScope.launch {
        dataStore.setAudioFilename(filename)
    }

    fun setWorkAudioWithFilename(uri: String?, filename: String?) = viewModelScope.launch {
        dataStore.setWorkAudioUri(uri)
        dataStore.setAudioFilename(filename)
    }

    private fun getFilenameFromUri(uri: Uri): String? {
        return try {
            val contentResolver = getApplication<Application>().contentResolver
            val cursor: Cursor? = contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val nameIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1) {
                        return it.getString(nameIndex)
                    }
                }
            }
            null
        } catch (e: Exception) {
            null
        }
    }

    fun setWorkAudioUriWithFilenameExtraction(uri: Uri?) = viewModelScope.launch {
        val uriString = uri?.toString()
        val filename = uri?.let { getFilenameFromUri(it) }
        dataStore.setWorkAudioUri(uriString)
        dataStore.setAudioFilename(filename)
    }

    fun exportBackup(jsonString: String) {
        Log.d("SettingsViewModel", "exportBackup called")
        backupManager.showToast("Backup created successfully.")
    }

    fun exportBackupFailed(error: String) {
        Log.d("SettingsViewModel", "exportBackupFailed called with error: $error")
        backupManager.showToast(error)
    }

    fun importBackup(jsonString: String) {
        Log.d("SettingsViewModel", "importBackup called")
        viewModelScope.launch {
            backupManager.importBackup(jsonString)
                .onSuccess { data ->
                    Log.d("SettingsViewModel", "Backup parsed successfully")
                    _loadedBackupData.value = data
                    _showRestoreDialog.value = true
                    Log.d("SettingsViewModel", "showRestoreDialog=true")
                }
                .onFailure { exception ->
                    Log.d("SettingsViewModel", "Backup parse failed: ${exception.message}")
                    backupManager.showToast(exception.message ?: "Failed to load backup file.")
                }
        }
    }

    fun dismissRestoreDialog() {
        Log.d("SettingsViewModel", "dismissRestoreDialog called")
        _showRestoreDialog.value = false
        _loadedBackupData.value = null
    }

    /**
     * Reads a backup JSON file from [uri] and hands it to [importBackup] for
     * validation. All file I/O and ViewModel access stays here, on the
     * ViewModel that owns [backupManager] — callers (e.g. the Activity) only
     * need to supply the Uri.
     */
    fun importBackupFromUri(uri: Uri) {
        Log.d("SettingsViewModel", "Entered importBackupFromUri with uri = $uri")
        viewModelScope.launch(Dispatchers.IO) {
            try {
                Log.d("SettingsViewModel", "Reading file from uri = $uri")
                val jsonString = getApplication<Application>().contentResolver
                    .openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: throw Exception("Could not read file")

                Log.d("SettingsViewModel", "JSON read successfully, length = ${jsonString.length}")
                withContext(Dispatchers.Main) {
                    Log.d("SettingsViewModel", "Calling importBackup with JSON string")
                    importBackup(jsonString)
                }
            } catch (e: Exception) {
                Log.d("SettingsViewModel", "Exception in importBackupFromUri: ${e.message}")
                withContext(Dispatchers.Main) {
                    exportBackupFailed("Failed to load backup: ${e.message}")
                }
            }
        }
    }

    /**
     * Assembles a [BackupData] snapshot from this ViewModel's settings and
     * [frontPageViewModel]'s tasks/sessions/workspace, serializes it, and
     * writes it to [uri]. [frontPageViewModel] is passed in the same way
     * [restoreBackup] already does above, rather than this ViewModel or its
     * caller instantiating a second copy of it.
     */
    fun exportBackupToUri(
        uri: Uri,
        frontPageViewModel: com.nothing.nothingpomodoro.viewmodel.FrontPageViewModel
    ) {
        Log.d("SettingsViewModel", "Entered exportBackupToUri with uri = $uri")
        viewModelScope.launch(Dispatchers.IO) {
            try {
                Log.d("SettingsViewModel", "Collecting data for backup")
                val frontState = frontPageViewModel.uiState.value
                val currentSettings = settings.value
                val sessions = frontPageViewModel.getBackupData().sessions

                val backupData = BackupData(
                    backupVersion = 1,
                    appVersion = "1.0", // TODO: Get from BuildConfig
                    createdAt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date()),
                    tasks = frontState.tasks,
                    statistics = BackupStatistics(
                        totalFocusMinutes = 0, // TODO: Calculate from sessions
                        totalSessions = sessions.size
                    ),
                    sessions = sessions,
                    settings = BackupSettings(
                        autoStartSession = currentSettings.autoStartSession,
                        skipBreak = currentSettings.skipBreak,
                        alwaysOnDisplay = currentSettings.alwaysOnDisplay,
                        keepScreenAwake = currentSettings.keepScreenAwake,
                        timerTicking = currentSettings.timerTicking,
                        beepSound = currentSettings.beepSound,
                        timerEndReminder = currentSettings.timerEndReminder,
                        hapticFeedback = currentSettings.hapticFeedback,
                        backgroundMusic = currentSettings.backgroundMusic
                    ),
                    workspace = BackupWorkspace(
                        selectedTaskId = frontState.selectedTaskId,
                        currentMode = frontState.currentMode,
                        currentSet = frontState.currentSet
                    )
                )

                Log.d("SettingsViewModel", "Serializing backup data")
                val jsonString = backupManager.exportBackup(backupData).getOrThrow()
                Log.d("SettingsViewModel", "JSON serialized successfully, length = ${jsonString.length}")

                Log.d("SettingsViewModel", "Writing to uri = $uri")
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonString.toByteArray())
                    out.flush()
                } ?: throw Exception("Could not open output stream")

                Log.d("SettingsViewModel", "File written successfully")
                withContext(Dispatchers.Main) {
                    Log.d("SettingsViewModel", "Calling exportBackup")
                    exportBackup(jsonString)
                }
            } catch (e: Exception) {
                Log.d("SettingsViewModel", "Exception in exportBackupToUri: ${e.message}")
                withContext(Dispatchers.Main) {
                    exportBackupFailed("Failed to create backup: ${e.message}")
                }
            }
        }
    }

    fun restoreBackup(frontPageViewModel: com.nothing.nothingpomodoro.viewmodel.FrontPageViewModel) {
        viewModelScope.launch {
            val backupData = _loadedBackupData.value
            if (backupData == null) {
                backupManager.showToast("No backup loaded to restore.")
                return@launch
            }

            try {
                // Atomic restore: save current state for rollback
                val currentSettings = settings.value
                val currentBackupData = frontPageViewModel.getBackupData()

                // Try to restore settings (except audio URIs)
                try {
                    dataStore.setAutoStartSession(backupData.settings.autoStartSession)
                    dataStore.setSkipBreak(backupData.settings.skipBreak)
                    dataStore.setAlwaysOnDisplay(backupData.settings.alwaysOnDisplay)
                    dataStore.setKeepScreenAwake(backupData.settings.keepScreenAwake)
                    dataStore.setTimerTicking(backupData.settings.timerTicking)
                    dataStore.setBeepSound(backupData.settings.beepSound)
                    dataStore.setTimerEndReminder(backupData.settings.timerEndReminder)
                    dataStore.setHapticFeedback(backupData.settings.hapticFeedback)
                    // Always restore backgroundMusic as false since audio URIs are excluded from backups
                    dataStore.setBackgroundMusic(false)
                    dataStore.setTotalFocusMinutes(backupData.statistics.totalFocusMinutes)
                    dataStore.setTotalSessions(backupData.statistics.totalSessions)
                } catch (e: Exception) {
                    // Rollback settings
                    dataStore.setAutoStartSession(currentSettings.autoStartSession)
                    dataStore.setSkipBreak(currentSettings.skipBreak)
                    dataStore.setAlwaysOnDisplay(currentSettings.alwaysOnDisplay)
                    dataStore.setKeepScreenAwake(currentSettings.keepScreenAwake)
                    dataStore.setTimerTicking(currentSettings.timerTicking)
                    dataStore.setBeepSound(currentSettings.beepSound)
                    dataStore.setTimerEndReminder(currentSettings.timerEndReminder)
                    dataStore.setHapticFeedback(currentSettings.hapticFeedback)
                    dataStore.setBackgroundMusic(currentSettings.backgroundMusic)
                    dataStore.setTotalFocusMinutes(currentSettings.totalFocusMinutes)
                    dataStore.setTotalSessions(currentSettings.totalSessions)
                    throw Exception("Failed to restore settings: ${e.message}")
                }

                // Try to restore tasks, sessions, statistics, and workspace via FrontPageViewModel
                try {
                    frontPageViewModel.restoreBackup(backupData)
                } catch (e: Exception) {
                    // Rollback settings
                    dataStore.setAutoStartSession(currentSettings.autoStartSession)
                    dataStore.setSkipBreak(currentSettings.skipBreak)
                    dataStore.setAlwaysOnDisplay(currentSettings.alwaysOnDisplay)
                    dataStore.setKeepScreenAwake(currentSettings.keepScreenAwake)
                    dataStore.setTimerTicking(currentSettings.timerTicking)
                    dataStore.setBeepSound(currentSettings.beepSound)
                    dataStore.setTimerEndReminder(currentSettings.timerEndReminder)
                    dataStore.setHapticFeedback(currentSettings.hapticFeedback)
                    dataStore.setBackgroundMusic(currentSettings.backgroundMusic)
                    dataStore.setTotalFocusMinutes(currentSettings.totalFocusMinutes)
                    dataStore.setTotalSessions(currentSettings.totalSessions)
                    
                    // Rollback FrontPageViewModel
                    frontPageViewModel.restoreBackup(currentBackupData)
                    throw Exception("Failed to restore tasks and workspace: ${e.message}")
                }

                // All restores succeeded - clear loaded backup and close dialog
                _loadedBackupData.value = null
                _showRestoreDialog.value = false

                backupManager.showToast("Backup restored successfully.")
            } catch (e: Exception) {
                // Clear loaded backup and close dialog on failure
                _loadedBackupData.value = null
                _showRestoreDialog.value = false
                backupManager.showToast("Failed to restore backup: ${e.message}")
            }
        }
    }
}
