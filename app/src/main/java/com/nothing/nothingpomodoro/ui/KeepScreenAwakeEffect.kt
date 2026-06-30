package com.nothing.nothingpomodoro.ui

import android.app.Activity
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

@Composable
fun KeepScreenAwakeEffect(
    keepScreenAwake: Boolean,
    isTimerRunning: Boolean
) {
    val context = LocalContext.current
    val activity = context as? Activity

    DisposableEffect(keepScreenAwake, isTimerRunning, activity) {
        if (activity != null && keepScreenAwake && isTimerRunning) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}
