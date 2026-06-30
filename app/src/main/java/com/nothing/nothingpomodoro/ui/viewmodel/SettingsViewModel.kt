package com.nothing.nothingpomodoro.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nothing.nothingpomodoro.data.BackupManager
import com.nothing.nothingpomodoro.data.SettingsDataStore
import com.nothing.nothingpomodoro.data.SettingsState
import com.nothing.nothingpomodoro.model.BackupData
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val dataStore = SettingsDataStore(application)
    private val backupManager = BackupManager(application)

    val settings: StateFlow<SettingsState> = dataStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsState()
    )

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

    fun setWorkAudioUri(uri: String?) = viewModelScope.launch {
        dataStore.setWorkAudioUri(uri)
    }

    fun setBreakAudioUri(uri: String?) = viewModelScope.launch {
        dataStore.setBreakAudioUri(uri)
    }

    fun exportBackup(data: BackupData) {
        backupManager.exportBackup(data)
            .onSuccess {
                backupManager.showToast("Backup saved to Downloads")
            }
            .onFailure {
                backupManager.showToast("Backup failed")
            }
    }

    fun importBackup(uriString: String, onSuccess: (BackupData) -> Unit) {
        backupManager.importBackup(uriString)
            .onSuccess { data ->
                backupManager.showToast("Data imported successfully")
                onSuccess(data)
            }
            .onFailure {
                backupManager.showToast("Invalid backup file")
            }
    }
}
