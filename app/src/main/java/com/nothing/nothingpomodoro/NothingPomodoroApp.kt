package com.nothing.nothingpomodoro

import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import coil.ImageLoader
import com.nothing.nothingpomodoro.ui.KeepScreenAwakeEffect
import com.nothing.nothingpomodoro.ui.theme.Black
import com.nothing.nothingpomodoro.ui.theme.NothingPomodoroTheme
import com.nothing.nothingpomodoro.ui.viewmodel.SettingsViewModel
import com.nothing.nothingpomodoro.viewmodel.FrontPageViewModel

object Routes {
    const val FRONT = "front"
    const val DASHBOARD = "dashboard"
    const val SETTINGS = "settings"
}

@Composable
fun NothingPomodoroApp(
    onPickIcon: () -> Unit = {},
    getSelectedIconUri: () -> Uri? = { null },
    clearSelectedIconUri: () -> Unit = {},
    imageLoader: ImageLoader? = null,
    onPickWorkAudio: (onResult: (Uri?) -> Unit) -> Unit = {},
    onPickBreakAudio: (onResult: (Uri?) -> Unit) -> Unit = {},
    onImportBackup: (onResult: (Uri?) -> Unit) -> Unit = {}
) {
    val navController = rememberNavController()
    val context = androidx.compose.ui.platform.LocalContext.current
    val frontPageViewModel: FrontPageViewModel = viewModel { FrontPageViewModel(context) }
    val settingsViewModel: SettingsViewModel = viewModel()

    val frontState by frontPageViewModel.uiState.collectAsStateWithLifecycle()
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
        isTimerRunning = frontState.isTimerRunning
    )

    NothingPomodoroTheme {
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
                    FrontPageScreen(
                        viewModel = frontPageViewModel,
                        onNavigateToDashboard = { navController.navigate(Routes.DASHBOARD) },
                        onNavigateToSettings = { navController.navigate(Routes.SETTINGS) },
                        onPickIcon = onPickIcon,
                        getSelectedIconUri = getSelectedIconUri,
                        clearSelectedIconUri = clearSelectedIconUri,
                        imageLoader = imageLoader
                    )
                }
                composable(Routes.DASHBOARD) {
                    DashboardScreen(onBack = { navController.popBackStack() })
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        onBack = { navController.popBackStack() },
                        onPickWorkAudio = onPickWorkAudio,
                        onPickBreakAudio = onPickBreakAudio,
                        onImportBackup = onImportBackup
                    )
                }
            }
        }
    }
}
