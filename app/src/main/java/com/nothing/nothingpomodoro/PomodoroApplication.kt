package com.nothing.nothingpomodoro

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.content.ComponentCallbacks2
import android.os.Build
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import android.os.Handler
import android.os.Looper
import com.nothing.nothingpomodoro.viewmodel.FrontPageViewModel
import com.nothing.nothingpomodoro.widget.PomodoroWidgetPublisher
import com.nothing.nothingpomodoro.widget.PomodoroWidgetSize

class PomodoroApplication : Application(), ComponentCallbacks2, ViewModelStoreOwner {
    override val viewModelStore = ViewModelStore()

    val frontPageViewModel: FrontPageViewModel by lazy {
        ViewModelProvider(
            this,
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return FrontPageViewModel(this@PomodoroApplication) as T
                }
            }
        )[FrontPageViewModel::class.java]
    }

    private val configurationReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            LauncherIconSync.sync(context)
        }
    }

    override fun onCreate() {
        super.onCreate()
        registerComponentCallbacks(this)
        registerConfigurationReceiver()
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) {
                    LauncherIconSync.sync(this@PomodoroApplication)
                }
            }
        )
        LauncherIconSync.sync(this)
        syncWidgetSlots()
    }

    private fun syncWidgetSlots() {
        PomodoroWidgetSize.ensureAllOneByTwoSlots(this)
        Handler(Looper.getMainLooper()).postDelayed({
            PomodoroWidgetSize.ensureAllOneByTwoSlots(this)
            PomodoroWidgetPublisher.update(this, frontPageViewModel.currentPomodoroWidgetModel())
        }, 400L)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        LauncherIconSync.sync(this, newConfig)
    }

    override fun onLowMemory() = Unit

    override fun onTrimMemory(level: Int) = Unit

    private fun registerConfigurationReceiver() {
        val filter = IntentFilter(Intent.ACTION_CONFIGURATION_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(configurationReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(configurationReceiver, filter)
        }
    }
}
