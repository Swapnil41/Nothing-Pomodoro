package com.nothing.nothingpomodoro.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings_preferences"
)

data class SettingsState(
    val autoStartSession: Boolean = false,
    val skipBreak: Boolean = false,
    val alwaysOnDisplay: Boolean = false,
    val keepScreenAwake: Boolean = false,
    val timerTicking: Boolean = false,
    val beepSound: Boolean = true,
    val timerEndReminder: Boolean = true,
    val hapticFeedback: Boolean = false,
    val backgroundMusic: Boolean = false,
    val workAudioUri: String? = null,
    val breakAudioUri: String? = null,
    val audioFilename: String? = null,
    val totalFocusMinutes: Int = 0,
    val totalSessions: Int = 0
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val AUTO_START_SESSION = booleanPreferencesKey("auto_start_session")
        val SKIP_BREAK = booleanPreferencesKey("skip_break")
        val ALWAYS_ON_DISPLAY = booleanPreferencesKey("always_on_display")
        val KEEP_SCREEN_AWAKE = booleanPreferencesKey("keep_screen_awake")
        val TIMER_TICKING = booleanPreferencesKey("timer_ticking")
        val BEEP_SOUND = booleanPreferencesKey("beep_sound")
        val TIMER_END_REMINDER = booleanPreferencesKey("timer_end_reminder")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val BACKGROUND_MUSIC = booleanPreferencesKey("background_music")
        val WORK_AUDIO_URI = stringPreferencesKey("work_audio_uri")
        val BREAK_AUDIO_URI = stringPreferencesKey("break_audio_uri")
        val AUDIO_FILENAME = stringPreferencesKey("audio_filename")
        val TOTAL_FOCUS_MINUTES = intPreferencesKey("total_focus_minutes")
        val TOTAL_SESSIONS = intPreferencesKey("total_sessions")
    }

    val settingsFlow: Flow<SettingsState> = context.settingsDataStore.data.map { prefs ->
        SettingsState(
            autoStartSession = prefs[Keys.AUTO_START_SESSION] ?: false,
            skipBreak = prefs[Keys.SKIP_BREAK] ?: false,
            alwaysOnDisplay = prefs[Keys.ALWAYS_ON_DISPLAY] ?: false,
            keepScreenAwake = prefs[Keys.KEEP_SCREEN_AWAKE] ?: false,
            timerTicking = prefs[Keys.TIMER_TICKING] ?: false,
            beepSound = prefs[Keys.BEEP_SOUND] ?: true,
            timerEndReminder = prefs[Keys.TIMER_END_REMINDER] ?: true,
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: false,
            backgroundMusic = prefs[Keys.BACKGROUND_MUSIC] ?: false,
            workAudioUri = prefs[Keys.WORK_AUDIO_URI],
            breakAudioUri = prefs[Keys.BREAK_AUDIO_URI],
            audioFilename = prefs[Keys.AUDIO_FILENAME],
            totalFocusMinutes = prefs[Keys.TOTAL_FOCUS_MINUTES] ?: 0,
            totalSessions = prefs[Keys.TOTAL_SESSIONS] ?: 0
        )
    }

    suspend fun setAutoStartSession(value: Boolean) = edit(Keys.AUTO_START_SESSION, value)
    suspend fun setSkipBreak(value: Boolean) = edit(Keys.SKIP_BREAK, value)
    suspend fun setAlwaysOnDisplay(value: Boolean) = edit(Keys.ALWAYS_ON_DISPLAY, value)
    suspend fun setKeepScreenAwake(value: Boolean) = edit(Keys.KEEP_SCREEN_AWAKE, value)
    suspend fun setTimerTicking(value: Boolean) = edit(Keys.TIMER_TICKING, value)
    suspend fun setBeepSound(value: Boolean) = edit(Keys.BEEP_SOUND, value)
    suspend fun setTimerEndReminder(value: Boolean) = edit(Keys.TIMER_END_REMINDER, value)
    suspend fun setHapticFeedback(value: Boolean) = edit(Keys.HAPTIC_FEEDBACK, value)
    suspend fun setBackgroundMusic(value: Boolean) = edit(Keys.BACKGROUND_MUSIC, value)
    suspend fun setWorkAudioUri(uri: String?) = editString(Keys.WORK_AUDIO_URI, uri)
    suspend fun setBreakAudioUri(uri: String?) = editString(Keys.BREAK_AUDIO_URI, uri)
    suspend fun setAudioFilename(filename: String?) = editString(Keys.AUDIO_FILENAME, filename)
    suspend fun setTotalFocusMinutes(value: Int) = editInt(Keys.TOTAL_FOCUS_MINUTES, value)
    suspend fun setTotalSessions(value: Int) = editInt(Keys.TOTAL_SESSIONS, value)

    private suspend fun edit(key: Preferences.Key<Boolean>, value: Boolean) {
        context.settingsDataStore.edit { prefs -> prefs[key] = value }
    }

    private suspend fun editInt(key: Preferences.Key<Int>, value: Int) {
        context.settingsDataStore.edit { prefs -> prefs[key] = value }
    }

    private suspend fun editString(key: Preferences.Key<String>, value: String?) {
        context.settingsDataStore.edit { prefs ->
            if (value == null) {
                prefs.remove(key)
            } else {
                prefs[key] = value
            }
        }
    }
}
