package com.nothing.nothingpomodoro

import android.net.Uri
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import coil.ImageLoader
import com.nothing.nothingpomodoro.ui.KeepScreenAwakeEffect
import com.nothing.nothingpomodoro.ui.navigation.IconRevealHost
import com.nothing.nothingpomodoro.ui.navigation.RevealTarget
import com.nothing.nothingpomodoro.ui.navigation.rememberIconRevealController
import com.nothing.nothingpomodoro.ui.splash.HourglassOpenSplash
import com.nothing.nothingpomodoro.ui.theme.NothingPomodoroTheme
import com.nothing.nothingpomodoro.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.flow.map

object Routes {
    /** The only destination: the dashboard and settings are revealed over it from their icons. */
    const val FRONT = "front"
}

@Composable
fun NothingPomodoroApp(
    onPickIcon: () -> Unit = {},
    getSelectedIconUri: () -> Uri? = { null },
    clearSelectedIconUri: () -> Unit = {},
    imageLoader: ImageLoader? = null,
    onPickWorkAudio: (onResult: (Uri?) -> Unit) -> Unit = {},
    onPickBreakAudio: (onResult: (Uri?) -> Unit) -> Unit = {},
    onImportBackup: () -> Unit = {},
    onExportBackup: () -> Unit = {},
    getImportedBackupUri: () -> Uri? = { null },
    clearImportedBackupUri: () -> Unit = {},
    getExportBackupUri: () -> Uri? = { null },
    clearExportBackupUri: () -> Unit = {},
    onEnsureNotificationPermission: (onGrantedOrSkipped: () -> Unit) -> Unit = { it() }
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val frontPageViewModel = (context.applicationContext as PomodoroApplication).frontPageViewModel
    val settingsViewModel: SettingsViewModel = viewModel()
    
    Log.d("NothingPomodoroApp", "SettingsViewModel instance: ${settingsViewModel.hashCode()}")

    val isTimerRunning by frontPageViewModel.uiState
        .map { it.isTimerRunning }
        .collectAsStateWithLifecycle(initialValue = false)
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()

    LaunchedEffect(settings) {
        frontPageViewModel.updateSettings(
            autoStart = settings.autoStartSession,
            skip = settings.skipBreak,
            keepAwake = settings.keepScreenAwake,
            alwaysOnDisplay = settings.alwaysOnDisplay,
            beepSound = settings.beepSound,
            timerEndReminder = settings.timerEndReminder,
            hapticFeedback = settings.hapticFeedback,
            timerTicking = settings.timerTicking,
            backgroundMusic = settings.backgroundMusic,
            workAudioUri = settings.workAudioUri,
            breakAudioUri = settings.breakAudioUri
        )
    }

    KeepScreenAwakeEffect(
        keepScreenAwake = settings.keepScreenAwake,
        isTimerRunning = isTimerRunning
    )

    LaunchedEffect(getImportedBackupUri()) {
        val importedBackupUri = getImportedBackupUri()
        Log.d("NothingPomodoroApp", "LaunchedEffect(importedBackupUri) with uri = $importedBackupUri")
        if (importedBackupUri != null) {
            Log.d("NothingPomodoroApp", "Calling importBackupFromUri with uri = $importedBackupUri")
            settingsViewModel.importBackupFromUri(importedBackupUri)
            Log.d("NothingPomodoroApp", "Calling clearImportedBackupUri()")
            clearImportedBackupUri()
        }
    }

    LaunchedEffect(getExportBackupUri()) {
        val exportBackupUri = getExportBackupUri()
        Log.d("NothingPomodoroApp", "LaunchedEffect(exportBackupUri) with uri = $exportBackupUri")
        if (exportBackupUri != null) {
            Log.d("NothingPomodoroApp", "Calling exportBackupToUri with uri = $exportBackupUri")
            settingsViewModel.exportBackupToUri(exportBackupUri, frontPageViewModel)
            Log.d("NothingPomodoroApp", "Calling clearExportBackupUri()")
            clearExportBackupUri()
        }
    }

    NothingPomodoroTheme {
        var showOpenSplash by rememberSaveable { mutableStateOf(true) }
        Box(modifier = Modifier.fillMaxSize()) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                NavHost(
                    navController = navController,
                    startDestination = Routes.FRONT,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable(Routes.FRONT) {
                        val reveal = rememberIconRevealController()

                        IconRevealHost(
                            controller = reveal,
                            frontPage = {
                                FrontPageScreen(
                                    viewModel = frontPageViewModel,
                                    onNavigateToDashboard = { reveal.open(RevealTarget.DASHBOARD) },
                                    onNavigateToSettings = { reveal.open(RevealTarget.SETTINGS) },
                                    onDashboardIconPositioned = {
                                        reveal.updateAnchor(RevealTarget.DASHBOARD, it)
                                    },
                                    onSettingsIconPositioned = {
                                        reveal.updateAnchor(RevealTarget.SETTINGS, it)
                                    },
                                    onPickIcon = onPickIcon,
                                    getSelectedIconUri = getSelectedIconUri,
                                    clearSelectedIconUri = clearSelectedIconUri,
                                    imageLoader = imageLoader,
                                    onEnsureNotificationPermission = onEnsureNotificationPermission
                                )
                            }
                        ) { target ->
                            when (target) {
                                RevealTarget.DASHBOARD -> DashboardScreen(
                                    onBack = { reveal.close() },
                                    frontPageViewModel = frontPageViewModel,
                                    imageLoader = imageLoader
                                )

                                RevealTarget.SETTINGS -> SettingsScreen(
                                    viewModel = settingsViewModel,
                                    onBack = { reveal.close() },
                                    onPickWorkAudio = onPickWorkAudio,
                                    onPickBreakAudio = onPickBreakAudio,
                                    onImportBackup = onImportBackup,
                                    onExportBackup = onExportBackup,
                                    frontPageViewModel = frontPageViewModel
                                )
                            }
                        }
                    }
                }
            }
            if (showOpenSplash) {
                HourglassOpenSplash(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(1f),
                    onFinished = { showOpenSplash = false }
                )
            }
        }
    }
}
