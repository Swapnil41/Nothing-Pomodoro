package com.nothing.nothingpomodoro

import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Handler
import android.os.Looper

internal object LauncherIconSync {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingRetry: Runnable? = null

    fun sync(context: Context, configuration: Configuration = context.resources.configuration) {
        mainHandler.post { applySync(context, configuration) }
    }

    private fun applySync(context: Context, configuration: Configuration) {
        val appContext = context.applicationContext
        if (appContext.isDebuggable()) return
        val useDarkIcon = (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val pm = appContext.packageManager
        val light = lightAlias(appContext)
        val dark = darkAlias(appContext)

        if (isEnabled(pm, light, defaultEnabled = true) == !useDarkIcon &&
            isEnabled(pm, dark, defaultEnabled = false) == useDarkIcon
        ) {
            cancelRetry()
            return
        }

        if (useDarkIcon) {
            pm.setComponentEnabledSetting(
                dark,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            pm.setComponentEnabledSetting(
                light,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        } else {
            pm.setComponentEnabledSetting(
                light,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            pm.setComponentEnabledSetting(
                dark,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }

        scheduleRetry(appContext, configuration)
    }

    private fun scheduleRetry(context: Context, configuration: Configuration) {
        cancelRetry()
        pendingRetry = Runnable {
            applySync(context, context.resources.configuration)
        }
        mainHandler.postDelayed(pendingRetry!!, RETRY_DELAY_MS)
    }

    private fun cancelRetry() {
        pendingRetry?.let(mainHandler::removeCallbacks)
        pendingRetry = null
    }

    private fun lightAlias(context: Context): ComponentName =
        ComponentName(context, "${context.packageName}.LauncherIconLight")

    private fun darkAlias(context: Context): ComponentName =
        ComponentName(context, "${context.packageName}.LauncherIconDark")

    private fun isEnabled(
        pm: PackageManager,
        component: ComponentName,
        defaultEnabled: Boolean
    ): Boolean {
        return when (pm.getComponentEnabledSetting(component)) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED -> false
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> defaultEnabled
            else -> defaultEnabled
        }
    }

    private const val RETRY_DELAY_MS = 300L

    private fun Context.isDebuggable(): Boolean {
        return (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }
}
