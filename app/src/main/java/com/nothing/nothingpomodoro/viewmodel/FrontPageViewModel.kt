package com.nothing.nothingpomodoro.viewmodel

import android.content.Context
import android.net.Uri
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nothing.nothingpomodoro.data.WorkspaceDataStore
import com.nothing.nothingpomodoro.data.repository.SessionRepository
import com.nothing.nothingpomodoro.model.SessionRecord
import com.nothing.nothingpomodoro.model.Task
import com.nothing.nothingpomodoro.model.TimerMode
import com.nothing.nothingpomodoro.model.TimerSessionSnapshot
import com.nothing.nothingpomodoro.model.WorkspaceSnapshot
import com.nothing.nothingpomodoro.notification.TimerNotificationModel
import com.nothing.nothingpomodoro.notification.TimerNotificationPublisher
import com.nothing.nothingpomodoro.widget.PomodoroWidgetModel
import com.nothing.nothingpomodoro.widget.PomodoroWidgetPublisher
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val TAG = "NothingPomodoro"
/** Sessions for rest time when no task is selected (not shown in the task list). */
private const val REST_SESSION_TASK_ID = "__rest__"

/** HUM preset haptic rhythm (~922 ms total): strong pulse, silence, short tail. */
private val HUM_REMINDER_HAPTIC_TIMINGS_MS = longArrayOf(0, 730, 189, 3)
private val HUM_REMINDER_HAPTIC_AMPLITUDES = intArrayOf(0, 95, 0, 4)

data class FrontPageUiState(
    val tasks: List<Task> = emptyList(),
    val selectedTaskId: String? = null,
    val currentMode: TimerMode = TimerMode.ACTIVITY,
    val currentSet: Int = 1,
    val timerMinutes: Int = 30,
    val timerSeconds: Int = 0,
    val isTimerRunning: Boolean = false,
    val isTimerPaused: Boolean = false,
    val restMinutes: Int = 0,
    val restSeconds: Int = 0,
    val keepScreenAwake: Boolean = false,
    val alwaysOnDisplay: Boolean = false,
    val isFocusMode: Boolean = false,
    val isMinutesScrolling: Boolean = false,
    val previousModeBeforeRest: TimerMode = TimerMode.ACTIVITY,
    val showTaskDialog: Boolean = false,
    val editingTaskId: String? = null,
    val allSetsComplete: Boolean = false,
    val selectedIconSvg: String? = null,
    val isAodVisible: Boolean = false
) {
    val selectedTask: Task?
        get() = tasks.find { it.id == selectedTaskId }

    val canAccessRest: Boolean
        get() = !isTimerRunning

    val showNavigationDots: Boolean
        get() = !isTimerRunning

    val showTaskList: Boolean
        get() = currentMode != TimerMode.REST && !isTimerRunning

    val pillLabel: String
        get() = when (currentMode) {
            TimerMode.ACTIVITY -> "Activity"
            TimerMode.SHORT_BREAK -> "Break"
            TimerMode.REST -> "Rest"
        }

    /** Activity and break durations live on the task, so there is nothing to edit without one. */
    val canScrollMinutes: Boolean
        get() = !isTimerRunning && selectedTask != null

    /** Minutes the picker is currently showing, for whichever mode owns the value. */
    val scrollMinutes: Int
        get() = when (currentMode) {
            TimerMode.ACTIVITY -> (selectedTask?.workDuration ?: 30 * 60) / 60
            TimerMode.SHORT_BREAK -> (selectedTask?.breakDuration ?: 5 * 60) / 60
            TimerMode.REST -> restMinutes
        }

    /** Neighbouring values shown either side of the picker, cycling 1..59 like the picker does. */
    val scrollMinutesPrev: Int
        get() = if (scrollMinutes <= 1) 59 else scrollMinutes - 1

    val scrollMinutesNext: Int
        get() = if (scrollMinutes >= 59) 1 else scrollMinutes + 1

    val scrollHintLabel: String
        get() = when (currentMode) {
            TimerMode.ACTIVITY -> "activity"
            TimerMode.SHORT_BREAK -> "break"
            TimerMode.REST -> "rest"
        }
}

class FrontPageViewModel(private val context: Context) : ViewModel() {

    private val sessionRepository = SessionRepository(context)
    private val workspaceDataStore = WorkspaceDataStore(context)

    private val _uiState = MutableStateFlow(FrontPageUiState())
    val uiState: StateFlow<FrontPageUiState> = _uiState.asStateFlow()

    val sessions: StateFlow<List<SessionRecord>> =
        sessionRepository.observeAllSessions()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = emptyList()
            )

    var autoStartSession: Boolean = false
        private set
    var skipBreak: Boolean = false
        private set
    var beepSound: Boolean = true
        private set
    var timerEndReminder: Boolean = true
        private set
    var hapticFeedback: Boolean = false
        private set
    var timerTicking: Boolean = false
        private set
    private var backgroundMusicEnabled: Boolean = false
    private var workAudioUri: String? = null
    private var breakAudioUri: String? = null

    fun updateSettings(
        autoStart: Boolean,
        skip: Boolean,
        keepAwake: Boolean,
        alwaysOnDisplay: Boolean = false,
        beepSound: Boolean = true,
        timerEndReminder: Boolean = true,
        hapticFeedback: Boolean = false,
        timerTicking: Boolean = false,
        backgroundMusic: Boolean = false,
        workAudioUri: String? = null,
        breakAudioUri: String? = null
    ) {
        autoStartSession = autoStart
        skipBreak = skip
        this.beepSound = beepSound
        this.timerEndReminder = timerEndReminder
        this.hapticFeedback = hapticFeedback
        this.timerTicking = timerTicking
        backgroundMusicEnabled = backgroundMusic
        this.workAudioUri = workAudioUri
        this.breakAudioUri = breakAudioUri
        if (!backgroundMusicEnabled) {
            releaseBackgroundMediaPlayer()
        } else {
            val currentUri = audioUriForCurrentMode()
            if (currentUri != backgroundMediaPlayerUri) {
                releaseBackgroundMediaPlayer()
            }
        }
        if (_uiState.value.isTimerRunning) {
            syncBackgroundMusicPlayback()
        }
        _uiState.update { it.copy(keepScreenAwake = keepAwake, alwaysOnDisplay = alwaysOnDisplay) }
    }

    fun getBackupData(): com.nothing.nothingpomodoro.model.BackupData {
        return com.nothing.nothingpomodoro.model.BackupData(
            backupVersion = 1,
            appVersion = "1.0", // TODO: Get from BuildConfig
            createdAt = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).format(java.util.Date()),
            tasks = _uiState.value.tasks,
            statistics = com.nothing.nothingpomodoro.model.BackupStatistics(
                totalFocusMinutes = 0, // TODO: Calculate from sessions
                totalSessions = sessions.value.size
            ),
            sessions = sessions.value,
            settings = com.nothing.nothingpomodoro.model.BackupSettings(
                autoStartSession = autoStartSession,
                skipBreak = skipBreak,
                alwaysOnDisplay = _uiState.value.alwaysOnDisplay,
                keepScreenAwake = _uiState.value.keepScreenAwake,
                timerTicking = timerTicking,
                beepSound = beepSound,
                timerEndReminder = timerEndReminder,
                hapticFeedback = hapticFeedback,
                backgroundMusic = backgroundMusicEnabled
            ),
            workspace = com.nothing.nothingpomodoro.model.BackupWorkspace(
                selectedTaskId = _uiState.value.selectedTaskId,
                currentMode = _uiState.value.currentMode,
                currentSet = _uiState.value.currentSet
            )
        )
    }

    fun restoreBackup(data: com.nothing.nothingpomodoro.model.BackupData) {
        timerJob?.cancel()
        releaseBackgroundMediaPlayer()
        
        // Restore sessions (session history)
        viewModelScope.launch(Dispatchers.IO) {
            sessionRepository.replaceAllSessions(data.sessions)
        }
        
        // Restore workspace
        val selectedTask = data.tasks.find { it.id == data.workspace.selectedTaskId }
        val currentMode = data.workspace.currentMode
        val currentSet = data.workspace.currentSet
        
        // Calculate fresh timer duration based on restored mode and task
        val freshDuration = when (currentMode) {
            TimerMode.ACTIVITY -> selectedTask?.workDuration ?: 30 * 60
            TimerMode.SHORT_BREAK -> selectedTask?.breakDuration ?: 5 * 60
            TimerMode.REST -> selectedTask?.restDuration ?: 5 * 60
        }
        
        // Update UI state with restored data and fresh timer
        _uiState.update {
            it.copy(
                tasks = data.tasks,
                selectedTaskId = data.workspace.selectedTaskId,
                currentMode = currentMode,
                currentSet = currentSet,
                isTimerRunning = false,
                isTimerPaused = false,
                allSetsComplete = false,
                isMinutesScrolling = false,
                timerMinutes = freshDuration / 60,
                timerSeconds = freshDuration % 60,
                restMinutes = (selectedTask?.restDuration ?: 5 * 60) / 60,
                restSeconds = 0
            )
        }
        
        // Reset timer state
        timeLeftSeconds = freshDuration
        initialDuration = freshDuration
        startReminderPlayed = false
        startReminderSecondsPlayed = mutableSetOf()
        isInStartReminderPeriod = false
        isInEndReminderPeriod = false
        persistWorkspace()
    }

    private fun defaultTasks(): List<Task> {
        val addedToday = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val study = Task(
            id = UUID.randomUUID().toString(),
            name = "Study",
            iconSvg = null,
            workDuration = 30 * 60,
            breakDuration = 5 * 60,
            totalSets = 4,
            addedOnDayKey = addedToday
        )
        val work = Task(
            id = UUID.randomUUID().toString(),
            name = "Work",
            iconSvg = null,
            workDuration = 25 * 60,
            breakDuration = 5 * 60,
            totalSets = 2,
            addedOnDayKey = addedToday
        )
        return listOf(study, work)
    }

    private fun persistWorkspace() {
        val state = _uiState.value
        viewModelScope.launch(Dispatchers.IO) {
            workspaceDataStore.saveSnapshot(
                WorkspaceSnapshot(
                    tasks = state.tasks,
                    selectedTaskId = state.selectedTaskId,
                    timerSession = currentTimerSessionSnapshotOrNull()
                )
            )
        }
    }

    private fun persistTimerSession() {
        viewModelScope.launch(Dispatchers.IO) {
            workspaceDataStore.saveTimerSession(currentTimerSessionSnapshotOrNull())
        }
    }

    private fun currentTimerSessionSnapshotOrNull(): TimerSessionSnapshot? {
        val state = _uiState.value
        if (!state.isTimerRunning && !state.isTimerPaused) return null
        return TimerSessionSnapshot(
            timeLeftSeconds = timeLeftSeconds,
            initialDuration = initialDuration,
            isTimerRunning = state.isTimerRunning,
            isTimerPaused = state.isTimerPaused,
            currentMode = state.currentMode.name,
            currentSet = state.currentSet,
            timerMinutes = state.timerMinutes,
            timerSeconds = state.timerSeconds
        )
    }

    private fun applyLoadedWorkspace(tasks: List<Task>, selectedTaskId: String?) {
        val state = _uiState.value
        if (state.isTimerRunning || state.isTimerPaused) return

        val selected = tasks.find { it.id == selectedTaskId } ?: tasks.firstOrNull()
        if (selected != null) {
            timeLeftSeconds = selected.workDuration
            initialDuration = selected.workDuration
        }
        _uiState.update {
            it.copy(
                tasks = tasks,
                selectedTaskId = selected?.id,
                timerMinutes = (selected?.workDuration ?: 30 * 60) / 60,
                timerSeconds = (selected?.workDuration ?: 30 * 60) % 60,
                restMinutes = (selected?.restDuration ?: 5 * 60) / 60,
                restSeconds = 0
            )
        }
    }

    private fun applyTimerSession(session: TimerSessionSnapshot) {
        timeLeftSeconds = session.timeLeftSeconds
        initialDuration = session.initialDuration.coerceAtLeast(session.timeLeftSeconds)
        _uiState.update {
            it.copy(
                currentMode = session.timerMode(),
                currentSet = session.currentSet,
                isTimerRunning = session.isTimerRunning,
                isTimerPaused = session.isTimerPaused,
                timerMinutes = session.timerMinutes,
                timerSeconds = session.timerSeconds
            )
        }
        if (session.isTimerRunning) {
            startCountdown(isResume = true, publishNotification = false)
        }
    }

    /** Total length of the active countdown segment (for progress bars). */
    private fun activeSegmentTotalSeconds(state: FrontPageUiState): Int {
        if (!state.isTimerRunning && !state.isTimerPaused) {
            return fullDurationForCurrentMode().coerceAtLeast(1)
        }
        return maxOf(
            initialDuration,
            timeLeftSeconds,
            fullDurationForCurrentMode()
        ).coerceAtLeast(1)
    }

    private var timeLeftSeconds: Int = 30 * 60
    private var timerJob: Job? = null
    private val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    private var startReminderPlayed: Boolean = false
    private var currentMediaPlayer: MediaPlayer? = null
    private var audioPlaybackJob: Job? = null
    private var startReminderSecondsPlayed: MutableSet<Int> = mutableSetOf()
    private var initialDuration: Int = 30 * 60
    private var tickingSoundPool: SoundPool? = null
    private var tickingSoundId: Int = 0
    private var isInStartReminderPeriod: Boolean = false
    private var isInEndReminderPeriod: Boolean = false
    private var backgroundMediaPlayer: MediaPlayer? = null
    private var backgroundMediaPlayerUri: String? = null
    private var backgroundMusicPausedForTimer: Boolean = false
    private var timerNotificationVisible: Boolean = false

    private fun audioUriForCurrentMode(): String? {
        if (!backgroundMusicEnabled) return null
        return when (_uiState.value.currentMode) {
            TimerMode.ACTIVITY -> workAudioUri
            TimerMode.SHORT_BREAK -> breakAudioUri ?: workAudioUri
            TimerMode.REST -> workAudioUri
        }
    }

    private fun shouldPlayBackgroundMusicNow(): Boolean {
        if (!backgroundMusicEnabled) return false
        if (!_uiState.value.isTimerRunning) return false
        if (audioUriForCurrentMode().isNullOrBlank()) return false
        if (isInEndReminderPeriod) return false
        if (beepSound && !startReminderPlayed && isInStartReminderPeriod) return false
        return true
    }

    private fun releaseBackgroundMediaPlayer() {
        try {
            backgroundMediaPlayer?.release()
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing background music player: ${e.message}")
        }
        backgroundMediaPlayer = null
        backgroundMediaPlayerUri = null
        backgroundMusicPausedForTimer = false
    }

    private fun pauseBackgroundMusicForTimer() {
        val player = backgroundMediaPlayer ?: return
        try {
            if (player.isPlaying) {
                player.pause()
            }
            backgroundMusicPausedForTimer = true
        } catch (e: Exception) {
            Log.e(TAG, "Error pausing background music: ${e.message}")
        }
    }

    private fun ensureBackgroundMediaPlayer(uri: String): MediaPlayer? {
        if (backgroundMediaPlayerUri == uri) {
            backgroundMediaPlayer?.let { return it }
        }
        releaseBackgroundMediaPlayer()
        return try {
            val player = MediaPlayer()
            player.setDataSource(context, Uri.parse(uri))
            player.isLooping = true
            player.prepare()
            backgroundMediaPlayer = player
            backgroundMediaPlayerUri = uri
            player
        } catch (e: Exception) {
            Log.e(TAG, "Error preparing background music: ${e.message}")
            releaseBackgroundMediaPlayer()
            null
        }
    }

    private fun syncBackgroundMusicPlayback() {
        if (!shouldPlayBackgroundMusicNow()) {
            if (_uiState.value.isTimerRunning && backgroundMusicEnabled && audioUriForCurrentMode() != null) {
                pauseBackgroundMusicForTimer()
            }
            return
        }

        val uri = audioUriForCurrentMode() ?: return
        val player = ensureBackgroundMediaPlayer(uri) ?: return
        try {
            if (!player.isPlaying) {
                player.start()
                backgroundMusicPausedForTimer = false
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error starting background music: ${e.message}")
            releaseBackgroundMediaPlayer()
        }
    }

    private fun playDefaultReminderAudio(resourceId: Int, repeatCount: Int = 3) {
        audioPlaybackJob?.cancel()
        stopReminderVibration()
        currentMediaPlayer?.release()
        currentMediaPlayer = null
        
        audioPlaybackJob = viewModelScope.launch {
            repeat(repeatCount) {
                try {
                    val mediaPlayer = MediaPlayer.create(context, resourceId)
                    currentMediaPlayer = mediaPlayer
                    mediaPlayer?.start()
                    if (hapticFeedback) {
                        playReminderVibration()
                    }
                    mediaPlayer?.setOnCompletionListener {
                        mediaPlayer.release()
                        if (currentMediaPlayer == mediaPlayer) {
                            currentMediaPlayer = null
                        }
                    }
                    delay(1000) // 1 second between repetitions
                } catch (e: Exception) {
                    Log.e(TAG, "Error playing default audio: ${e.message}")
                }
            }
        }
    }

    private fun playSingleReminderAudio(resourceId: Int) {
        audioPlaybackJob?.cancel()
        currentMediaPlayer?.release()
        currentMediaPlayer = null
        
        try {
            val mediaPlayer = MediaPlayer.create(context, resourceId)
            currentMediaPlayer = mediaPlayer
            mediaPlayer?.start()
            mediaPlayer?.setOnCompletionListener {
                mediaPlayer.release()
                if (currentMediaPlayer == mediaPlayer) {
                    currentMediaPlayer = null
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error playing single audio: ${e.message}")
        }
    }

    private fun playTickingSound() {
        try {
            tickingSoundPool?.play(tickingSoundId, 1.0f, 1.0f, 0, 0, 1.0f)
        } catch (e: Exception) {
            Log.e(TAG, "Error playing ticking sound: ${e.message}")
        }
    }

    private fun stopAudioPlayback() {
        audioPlaybackJob?.cancel()
        audioPlaybackJob = null
        stopReminderVibration()
        currentMediaPlayer?.release()
        currentMediaPlayer = null
    }

    private fun stopReminderVibration() {
        try {
            vibrator?.cancel()
        } catch (e: Exception) {
            Log.e(TAG, "Error cancelling reminder vibration: ${e.message}")
        }
    }

    private fun playReminderVibration() {
        if (!hapticFeedback) return

        val vibrator = vibrator ?: return
        if (!vibrator.hasVibrator()) return

        Log.d(TAG, "VIBRATE CALLED")

        vibrator.vibrate(
            VibrationEffect.createWaveform(
                HUM_REMINDER_HAPTIC_TIMINGS_MS,
                HUM_REMINDER_HAPTIC_AMPLITUDES,
                -1
            )
        )
    }

    init {
        // Initialize SoundPool for timer ticking sound
        val maxStreams = 1
        val audioAttributes = android.media.AudioAttributes.Builder()
            .setUsage(android.media.AudioAttributes.USAGE_ALARM)
            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        tickingSoundPool = SoundPool.Builder()
            .setMaxStreams(maxStreams)
            .setAudioAttributes(audioAttributes)
            .build()
        
        // Preload the ticking sound
        tickingSoundId = tickingSoundPool?.load(context, com.nothing.nothingpomodoro.R.raw.timer_ticking, 1) ?: 0

        val defaults = defaultTasks()
        applyLoadedWorkspace(defaults, defaults.first().id)

        viewModelScope.launch {
            val snapshot = withContext(Dispatchers.IO) { workspaceDataStore.loadSnapshot() }
            if (snapshot != null) {
                applyLoadedWorkspace(snapshot.tasks, snapshot.selectedTaskId)
                snapshot.timerSession?.let { applyTimerSession(it) }
            } else {
                withContext(Dispatchers.IO) {
                    workspaceDataStore.saveSnapshot(
                        WorkspaceSnapshot(tasks = defaults, selectedTaskId = defaults.first().id)
                    )
                }
            }
            PomodoroWidgetPublisher.update(
                context.applicationContext,
                currentPomodoroWidgetModel()
            )
        }
    }

    /** Refreshes widget/notifications from persisted session (e.g. when a widget is first placed). */
    fun syncWidgetFromPersistedSession() {
        viewModelScope.launch {
            val session = withContext(Dispatchers.IO) {
                workspaceDataStore.loadSnapshot()?.timerSession
            } ?: return@launch
            val state = _uiState.value
            if (!state.isTimerRunning && !state.isTimerPaused) {
                applyTimerSession(session)
            }
            PomodoroWidgetPublisher.update(
                context.applicationContext,
                currentPomodoroWidgetModel()
            )
        }
    }

    fun togglePlayPause() {
        val state = _uiState.value
        if (state.allSetsComplete) return

        if (state.isTimerRunning) {
            saveProgress("paused")
            stopCountdown(paused = true)
            _uiState.update { it.copy(isAodVisible = false) }
            return
        }

        if (state.currentMode == TimerMode.REST) {
            _uiState.update { it.copy(isMinutesScrolling = false) }
            startReminderPlayed = false
            startReminderSecondsPlayed.clear()
            isInStartReminderPeriod = false
            isInEndReminderPeriod = false
            initialDuration = timeLeftSeconds
            startCountdown()
            return
        }

        if (state.currentMode != TimerMode.REST) {
            _uiState.update {
                it.copy(
                    isTimerPaused = false,
                    isFocusMode = false,
                    allSetsComplete = false,
                    isMinutesScrolling = false
                )
            }
            startCountdown(isResume = state.isTimerPaused)
        }
    }

    fun currentPomodoroWidgetModel(): PomodoroWidgetModel {
        val state = _uiState.value
        return PomodoroWidgetModel(
            minutes = state.timerMinutes,
            seconds = state.timerSeconds,
            mode = state.currentMode,
            isRunning = state.isTimerRunning,
            isPaused = state.isTimerPaused,
            remainingSeconds = timeLeftSeconds,
            totalSeconds = activeSegmentTotalSeconds(state)
        )
    }

    private fun currentTimerNotificationModel(): TimerNotificationModel {
        val state = _uiState.value
        val task = state.selectedTask
        return TimerNotificationModel(
            visible = true,
            running = state.isTimerRunning,
            activityName = task?.name ?: "Rest",
            activityIconSvg = task?.iconSvg,
            modeLabel = state.pillLabel,
            sessionLabel = when {
                state.currentMode == TimerMode.REST -> null
                state.allSetsComplete -> "All sets complete"
                else -> "${state.currentSet}/${task?.totalSets ?: 1}"
            },
            remainingSeconds = timeLeftSeconds,
            totalSeconds = activeSegmentTotalSeconds(state)
        )
    }

    fun restart() {
        timerJob?.cancel()
        stopAudioPlayback()
        releaseBackgroundMediaPlayer()
        startReminderPlayed = false
        startReminderSecondsPlayed.clear()
        isInStartReminderPeriod = false
        isInEndReminderPeriod = false
        val duration = fullDurationForCurrentMode()
        timeLeftSeconds = duration
        initialDuration = duration
        _uiState.update {
            it.copy(
                isTimerRunning = false,
                isTimerPaused = false,
                timerMinutes = duration / 60,
                timerSeconds = duration % 60,
                isAodVisible = false
            )
        }
        publishTimerNotification()
    }

    fun skip() {
        val state = _uiState.value
        saveProgress("skipped")

        when (state.currentMode) {
            TimerMode.ACTIVITY -> {
                stopCountdown(paused = false)
                _uiState.update { it.copy(isAodVisible = false) }
                enterShortBreak(autoStart = false)
            }
            TimerMode.SHORT_BREAK -> {
                stopCountdown(paused = false)
                _uiState.update { it.copy(isAodVisible = false) }
                advanceToNextWorkSet(autoStart = false)
            }
            TimerMode.REST -> {
                stopCountdown(paused = false)
                _uiState.update { it.copy(isAodVisible = false) }
                exitRestToFreshActivity()
            }
        }
        publishTimerNotification()
    }

    fun selectTask(taskId: String) {
        val task = _uiState.value.tasks.find { it.id == taskId } ?: return
        timerJob?.cancel()
        stopAudioPlayback()
        releaseBackgroundMediaPlayer()
        startReminderPlayed = false
        startReminderSecondsPlayed.clear()
        isInStartReminderPeriod = false
        isInEndReminderPeriod = false

        val resetTask = task.copy(currentSet = 1)
        updateTask(resetTask)

        timeLeftSeconds = resetTask.workDuration
        initialDuration = resetTask.workDuration
        _uiState.update {
            it.copy(
                selectedTaskId = taskId,
                currentSet = 1,
                currentMode = TimerMode.ACTIVITY,
                isTimerRunning = false,
                isTimerPaused = false,
                isFocusMode = false,
                allSetsComplete = false,
                isMinutesScrolling = false,
                timerMinutes = resetTask.workDuration / 60,
                timerSeconds = resetTask.workDuration % 60,
                restMinutes = resetTask.restDuration / 60,
                restSeconds = 0
            )
        }
        publishTimerNotification()
    }

    fun setKeepScreenAwake(enabled: Boolean) {
        _uiState.update { it.copy(keepScreenAwake = enabled) }
    }

    fun setAodVisible(visible: Boolean) {
        _uiState.update { it.copy(isAodVisible = visible) }
    }

    fun toggleFocusMode() {
        if (!_uiState.value.keepScreenAwake) return
        _uiState.update { it.copy(isFocusMode = !it.isFocusMode) }
    }

    fun onPillSwipeLeft() {
        val state = _uiState.value
        if (!state.canAccessRest || state.currentMode == TimerMode.REST) return

        timerJob?.cancel()
        stopAudioPlayback()
        releaseBackgroundMediaPlayer()
        startReminderPlayed = false
        startReminderSecondsPlayed.clear()
        isInStartReminderPeriod = false
        isInEndReminderPeriod = false
        // Each task remembers its own rest length; fall back to 5 minutes when none is selected.
        val restDuration = state.selectedTask?.restDuration ?: 5 * 60
        timeLeftSeconds = restDuration
        initialDuration = restDuration

        _uiState.update {
            it.copy(
                previousModeBeforeRest = state.currentMode,
                currentMode = TimerMode.REST,
                isTimerRunning = false,
                isTimerPaused = false,
                isMinutesScrolling = false,
                timerMinutes = restDuration / 60,
                timerSeconds = restDuration % 60,
                restMinutes = restDuration / 60,
                restSeconds = 0
            )
        }
        publishTimerNotification()
    }

    fun onPillSwipeRight() {
        val state = _uiState.value
        if (!state.canAccessRest || state.currentMode != TimerMode.REST) return

        timerJob?.cancel()
        releaseBackgroundMediaPlayer()
        val mode = state.previousModeBeforeRest
        val duration = durationForMode(mode)
        timeLeftSeconds = duration
        initialDuration = duration

        _uiState.update {
            it.copy(
                currentMode = mode,
                isTimerRunning = false,
                isTimerPaused = false,
                timerMinutes = duration / 60,
                timerSeconds = duration % 60,
                isMinutesScrolling = false
            )
        }
        publishTimerNotification()
    }

    fun onMinutesDoubleTap() {
        if (!_uiState.value.canScrollMinutes) return
        _uiState.update { it.copy(isMinutesScrolling = !it.isMinutesScrolling) }
    }

    /**
     * Cycles [current] through 1..59. Zero is excluded because every mode now writes its value to
     * [Task], which rejects a duration below one second.
     */
    private fun wrapMinutes(current: Int, delta: Int): Int =
        ((current.coerceIn(1, 59) - 1 + delta + 59) % 59) + 1

    fun adjustScrollMinutes(delta: Int) {
        val state = _uiState.value
        if (!state.canScrollMinutes) return
        val task = state.selectedTask ?: return

        val newMinutes = wrapMinutes(state.scrollMinutes, delta)
        val newDuration = newMinutes * 60
        timeLeftSeconds = newDuration
        initialDuration = newDuration

        updateTask(
            when (state.currentMode) {
                TimerMode.ACTIVITY -> task.copy(workDuration = newDuration)
                TimerMode.SHORT_BREAK -> task.copy(breakDuration = newDuration)
                TimerMode.REST -> task.copy(restDuration = newDuration)
            }
        )
        _uiState.update {
            it.copy(
                timerMinutes = newMinutes,
                timerSeconds = 0,
                restMinutes = if (it.currentMode == TimerMode.REST) newMinutes else it.restMinutes,
                restSeconds = if (it.currentMode == TimerMode.REST) 0 else it.restSeconds
            )
        }
        publishTimerNotification()
    }

    fun onMinutesScrollDrag(totalDrag: Float) {
        if (!_uiState.value.isMinutesScrolling) return
        when {
            totalDrag < -80f -> {
                adjustScrollMinutes(1)
            }
            totalDrag > 80f -> {
                adjustScrollMinutes(-1)
            }
        }
    }

    fun showAddTaskDialog() {
        _uiState.update { it.copy(showTaskDialog = true, editingTaskId = null) }
    }

    fun showEditTaskDialog(taskId: String) {
        Log.d(TAG, "showEditTaskDialog called with taskId: $taskId")
        _uiState.update { it.copy(showTaskDialog = true, editingTaskId = taskId) }
    }

    fun dismissTaskDialog() {
        _uiState.update { it.copy(showTaskDialog = false, editingTaskId = null) }
    }

    fun pickIcon() {
        // This function will be called when the user clicks the icon picker button
        // The actual file picker implementation needs to be done in the Activity/Fragment
        // using ActivityResultContracts.GetContent() to select SVG files
        // For now, this is a placeholder that will be connected to the Activity
    }

    fun setSelectedIconSvg(svgContent: String?) {
        _uiState.update { it.copy(selectedIconSvg = svgContent) }
    }

    fun saveTask(
        name: String,
        iconSvg: String?,
        workMinutes: Int,
        breakMinutes: Int,
        totalSets: Int
    ) {
        val workDuration = (workMinutes * 60).coerceIn(1, 3599)
        val breakDuration = (breakMinutes * 60).coerceIn(1, 3599)
        val sets = totalSets.coerceIn(1, 10)

        val state = _uiState.value
        if (state.editingTaskId != null) {
            val existing = state.tasks.find { it.id == state.editingTaskId } ?: return
            val updated = existing.copy(
                name = name,
                iconSvg = iconSvg,
                workDuration = workDuration,
                breakDuration = breakDuration,
                totalSets = sets,
                currentSet = existing.currentSet.coerceAtMost(sets)
            )
            updateTask(updated)
            if (state.selectedTaskId == updated.id && !state.isTimerRunning) {
                selectTask(updated.id)
            }
        } else {
            val newTask = Task(
                id = UUID.randomUUID().toString(),
                name = name,
                iconSvg = iconSvg,
                workDuration = workDuration,
                breakDuration = breakDuration,
                totalSets = sets,
                addedOnDayKey = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
            )
            _uiState.update { it.copy(tasks = it.tasks + newTask) }
        }
        dismissTaskDialog()
        persistWorkspace()
    }

    fun deleteTask(taskId: String) {
        val state = _uiState.value
        val taskToDelete = state.tasks.find { it.id == taskId } ?: return

        Log.d(TAG, "Deleting task: ${taskToDelete.name}, id: $taskId")

        // Remove the task from the list
        val remainingTasks = state.tasks.filter { it.id != taskId }

        // If the deleted task was selected, handle selection
        if (state.selectedTaskId == taskId) {
            timerJob?.cancel()
            releaseBackgroundMediaPlayer()
            if (remainingTasks.isNotEmpty()) {
                // Select the first remaining task without resetting it
                val newSelectedTask = remainingTasks.first()
                timeLeftSeconds = newSelectedTask.workDuration
                _uiState.update {
                    it.copy(
                        selectedTaskId = newSelectedTask.id,
                        tasks = remainingTasks,
                        currentSet = newSelectedTask.currentSet,
                        currentMode = TimerMode.ACTIVITY,
                        isTimerRunning = false,
                        isTimerPaused = false,
                        isFocusMode = false,
                        allSetsComplete = false,
                        timerMinutes = newSelectedTask.workDuration / 60,
                        timerSeconds = newSelectedTask.workDuration % 60,
                        restMinutes = 0,
                        restSeconds = 0
                    )
                }
                Log.d(TAG, "Selected new task: ${newSelectedTask.name}, id: ${newSelectedTask.id}")
            } else {
                // No tasks left, clear everything
                _uiState.update {
                    it.copy(
                        selectedTaskId = null,
                        tasks = remainingTasks,
                        isTimerRunning = false,
                        isTimerPaused = false,
                        timerMinutes = 30,
                        timerSeconds = 0
                    )
                }
                Log.d(TAG, "No tasks left, cleared selection")
            }
        } else {
            // Task was not selected, just remove it
            _uiState.update { it.copy(tasks = remainingTasks) }
            Log.d(TAG, "Task was not selected, just removed from list")
        }

        dismissTaskDialog()
        persistWorkspace()
    }

    private fun startCountdown(isResume: Boolean = false, publishNotification: Boolean = true) {
        timerJob?.cancel()
        timerNotificationVisible = true
        if (!isResume) {
            initialDuration = timeLeftSeconds
            isInStartReminderPeriod = false
            isInEndReminderPeriod = false
        }
        _uiState.update { it.copy(isTimerRunning = true, isTimerPaused = false) }

        timerJob = viewModelScope.launch {
            while (_uiState.value.isTimerRunning && timeLeftSeconds > 0) {
                delay(1000)
                timeLeftSeconds -= 1
                emitTime()
            }
            if (_uiState.value.isTimerRunning && timeLeftSeconds <= 0) {
                onTimerCompleted()
            }
        }
        if (!beepSound || startReminderPlayed) {
            syncBackgroundMusicPlayback()
        }
        if (publishNotification) {
            publishTimerNotification()
        }
    }

    private fun stopCountdown(paused: Boolean, publishNotification: Boolean = true) {
        timerJob?.cancel()
        stopAudioPlayback()
        if (paused) {
            pauseBackgroundMusicForTimer()
        } else {
            releaseBackgroundMediaPlayer()
        }
        _uiState.update {
            it.copy(
                isTimerRunning = false,
                isTimerPaused = paused
            )
        }
        if (publishNotification) {
            publishTimerNotification()
        }
    }

    private fun onTimerCompleted() {
        saveProgress("completed")
        stopAudioPlayback()
        releaseBackgroundMediaPlayer()
        val autoStart = autoStartSession
        val task = _uiState.value.selectedTask
        val isLastSet = task?.let { it.currentSet >= it.totalSets } ?: false

        // Only exit AOD if autoStart is disabled OR if this is the last set
        if (!autoStart || isLastSet) {
            _uiState.update { it.copy(isAodVisible = false) }
        }

        when (_uiState.value.currentMode) {
            TimerMode.ACTIVITY -> {
                if (skipBreak) {
                    advanceToNextWorkSet(autoStart = autoStart)
                } else {
                    enterShortBreak(autoStart = autoStart)
                }
            }
            TimerMode.SHORT_BREAK -> advanceToNextWorkSet(autoStart = autoStart)
            TimerMode.REST -> {
                stopCountdown(paused = false)
                exitRestToFreshActivity()
            }
        }
    }

    private fun enterShortBreak(autoStart: Boolean) {
        val task = _uiState.value.selectedTask ?: return
        timeLeftSeconds = task.breakDuration
        initialDuration = task.breakDuration
        stopAudioPlayback()
        releaseBackgroundMediaPlayer()
        startReminderPlayed = false
        startReminderSecondsPlayed.clear()
        isInStartReminderPeriod = false
        isInEndReminderPeriod = false
        _uiState.update {
            it.copy(
                currentMode = TimerMode.SHORT_BREAK,
                timerMinutes = task.breakDuration / 60,
                timerSeconds = task.breakDuration % 60,
                isTimerRunning = false,
                isTimerPaused = false,
                isMinutesScrolling = false
            )
        }
        if (autoStart) {
            startCountdown()
        } else {
            publishTimerNotification()
        }
    }

    private fun advanceToNextWorkSet(autoStart: Boolean) {
        val task = _uiState.value.selectedTask ?: return
        if (task.currentSet >= task.totalSets) {
            stopCountdown(paused = false)
            timeLeftSeconds = task.workDuration
            initialDuration = task.workDuration
            _uiState.update {
                it.copy(
                    allSetsComplete = true,
                    currentMode = TimerMode.ACTIVITY,
                    timerMinutes = task.workDuration / 60,
                    timerSeconds = task.workDuration % 60,
                    isTimerRunning = false,
                    isTimerPaused = false,
                    isMinutesScrolling = false
                )
            }
            publishTimerNotification()
            return
        }

        val nextSet = task.currentSet + 1
        val updated = task.copy(currentSet = nextSet)
        updateTask(updated)

        timeLeftSeconds = updated.workDuration
        initialDuration = updated.workDuration
        stopAudioPlayback()
        releaseBackgroundMediaPlayer()
        startReminderPlayed = false
        startReminderSecondsPlayed.clear()
        isInStartReminderPeriod = false
        isInEndReminderPeriod = false
        _uiState.update {
            it.copy(
                currentMode = TimerMode.ACTIVITY,
                timerMinutes = updated.workDuration / 60,
                timerSeconds = updated.workDuration % 60,
                isTimerRunning = false,
                isTimerPaused = false,
                allSetsComplete = false,
                isMinutesScrolling = false,
                currentSet = nextSet
            )
        }
        if (autoStart) {
            startCountdown()
        } else {
            publishTimerNotification()
        }
    }

    private fun exitRestToFreshActivity() {
        val task = _uiState.value.selectedTask
        val resetTask = task?.copy(currentSet = 1)
        if (resetTask != null) updateTask(resetTask)

        val duration = resetTask?.workDuration ?: (_uiState.value.selectedTask?.workDuration ?: 30 * 60)
        timeLeftSeconds = duration
        initialDuration = duration
        stopAudioPlayback()
        releaseBackgroundMediaPlayer()
        startReminderPlayed = false
        startReminderSecondsPlayed.clear()
        isInStartReminderPeriod = false
        isInEndReminderPeriod = false

        _uiState.update {
            it.copy(
                currentMode = TimerMode.ACTIVITY,
                restMinutes = (resetTask?.restDuration ?: 5 * 60) / 60,
                restSeconds = 0,
                isMinutesScrolling = false,
                allSetsComplete = false,
                timerMinutes = duration / 60,
                timerSeconds = duration % 60,
                isTimerRunning = false,
                isTimerPaused = false
            )
        }
        publishTimerNotification()
    }

    private fun fullDurationForCurrentMode(): Int = durationForMode(_uiState.value.currentMode)

    private fun durationForMode(mode: TimerMode): Int {
        val state = _uiState.value
        val task = state.selectedTask
        return when (mode) {
            TimerMode.ACTIVITY -> task?.workDuration ?: 30 * 60
            TimerMode.SHORT_BREAK -> task?.breakDuration ?: 5 * 60
            TimerMode.REST -> state.restMinutes * 60 + state.restSeconds
        }
    }

    private fun saveProgress(reason: String) {
        val state = _uiState.value
        val fullDuration = when (state.currentMode) {
            TimerMode.ACTIVITY -> state.selectedTask?.workDuration ?: return
            TimerMode.SHORT_BREAK -> state.selectedTask?.breakDuration ?: return
            TimerMode.REST -> state.restMinutes * 60 + state.restSeconds
        }
        val completed = when (reason) {
            "completed" -> fullDuration
            else -> (fullDuration - timeLeftSeconds).coerceAtLeast(0)
        }
        if (completed <= 0) return

        when (state.currentMode) {
            TimerMode.ACTIVITY -> {
                val task = state.selectedTask ?: return
                updateTask(task.copy(totalSecondsCompleted = task.totalSecondsCompleted + completed))
                persistSession(task.id, completed, 0)
                Log.d(TAG, "reason=$reason mode=ACTIVITY task=${task.name} completedSeconds=$completed")
            }
            TimerMode.SHORT_BREAK -> {
                val task = state.selectedTask ?: return
                persistSession(task.id, 0, completed)
                Log.d(TAG, "reason=$reason mode=SHORT_BREAK task=${task.name} completedSeconds=$completed")
            }
            TimerMode.REST -> {
                val taskId = state.selectedTaskId ?: REST_SESSION_TASK_ID
                persistSession(taskId, 0, completed)
                val label = state.selectedTask?.name ?: "Rest"
                Log.d(TAG, "reason=$reason mode=REST task=$label completedSeconds=$completed")
            }
        }
    }

    private fun persistSession(taskId: String, workSeconds: Int, breakSeconds: Int) {
        if (workSeconds == 0 && breakSeconds == 0) return
        val session = SessionRecord(
            date = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US)
                .format(java.util.Date()),
            taskId = taskId,
            workSeconds = workSeconds,
            breakSeconds = breakSeconds
        )
        viewModelScope.launch(Dispatchers.IO) {
            sessionRepository.insertSession(session)
        }
    }

    private fun updateTask(task: Task) {
        _uiState.update { state ->
            state.copy(tasks = state.tasks.map { if (it.id == task.id) task else it })
        }
        persistWorkspace()
    }

    fun resetAfterCompletion() {
        val task = _uiState.value.selectedTask ?: return
        val resetTask = task.copy(currentSet = 1)
        updateTask(resetTask)

        timeLeftSeconds = resetTask.workDuration
        initialDuration = resetTask.workDuration
        _uiState.update {
            it.copy(
                currentSet = 1,
                currentMode = TimerMode.ACTIVITY,
                timerMinutes = resetTask.workDuration / 60,
                timerSeconds = resetTask.workDuration % 60,
                allSetsComplete = false,
                isTimerRunning = false,
                isMinutesScrolling = false,
                restMinutes = resetTask.restDuration / 60,
                restSeconds = 0
            )
        }
        publishTimerNotification()
    }

    private fun emitTime() {
        // Exit AOD when 3 seconds or less remaining
        // If Auto Start Session or Skip Break is enabled, only exit AOD on the last set
        val isLastSet = _uiState.value.selectedTask?.let { it.currentSet >= it.totalSets } ?: false
        val shouldExitAod = if (autoStartSession || skipBreak) {
            // Only exit AOD on the last set when auto-start is enabled
            isLastSet
        } else {
            // Exit AOD on any timer when auto-start is disabled
            true
        }

        if (timeLeftSeconds <= 3 && _uiState.value.isAodVisible && shouldExitAod) {
            _uiState.update { it.copy(isAodVisible = false) }
        }
        
        // Calculate seconds from start and check reminder periods
        val secondsFromStart = initialDuration - timeLeftSeconds
        val isStartReminderPeriod = beepSound && !startReminderPlayed && secondsFromStart in 0..3
        val isEndReminderPeriod = timerEndReminder && timeLeftSeconds <= 3
        
        // Update period flags
        isInStartReminderPeriod = isStartReminderPeriod
        isInEndReminderPeriod = isEndReminderPeriod

        _uiState.update {
            it.copy(
                timerMinutes = timeLeftSeconds / 60,
                timerSeconds = timeLeftSeconds % 60
            )
        }
        publishTimerNotification()

        // Play timer ticking sound every second if enabled and not in reminder periods
        if (timerTicking && _uiState.value.isTimerRunning && !isInStartReminderPeriod && !isInEndReminderPeriod) {
            playTickingSound()
        }

        // Play timer start reminder during first 3 seconds
        if (beepSound && !startReminderPlayed) {
            if (secondsFromStart in 1..3 && !startReminderSecondsPlayed.contains(secondsFromStart)) {
                Log.d(TAG, "START REMINDER second=$secondsFromStart")
                playSingleReminderAudio(com.nothing.nothingpomodoro.R.raw.hum_phone)
                playReminderVibration()
                startReminderSecondsPlayed.add(secondsFromStart)

                // Mark as played after 3 seconds
                if (secondsFromStart == 3) {
                    startReminderPlayed = true
                }
            }
        }

        // Play timer end reminder when 3 seconds remaining
        if (timeLeftSeconds == 3 && timerEndReminder) {
            playDefaultReminderAudio(com.nothing.nothingpomodoro.R.raw.hum_phone, repeatCount = 3)
        }

        syncBackgroundMusicPlayback()
    }

    fun dismissTimerNotification() {
        timerNotificationVisible = false
        TimerNotificationPublisher.hide(context.applicationContext)
    }

    private fun publishTimerNotification() {
        persistTimerSession()
        PomodoroWidgetPublisher.update(
            context.applicationContext,
            currentPomodoroWidgetModel()
        )
        if (!timerNotificationVisible) {
            TimerNotificationPublisher.hide(context.applicationContext)
            return
        }
        TimerNotificationPublisher.publish(
            context.applicationContext,
            currentTimerNotificationModel()
        )
    }

    override fun onCleared() {
        timerJob?.cancel()
        stopAudioPlayback()
        releaseBackgroundMediaPlayer()
        tickingSoundPool?.release()
        tickingSoundPool = null
        super.onCleared()
    }
}
