package com.nothing.nothingpomodoro

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import com.nothing.nothingpomodoro.viewmodel.FrontPageViewModel

class PomodoroApplication : Application(), ViewModelStoreOwner {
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
}
