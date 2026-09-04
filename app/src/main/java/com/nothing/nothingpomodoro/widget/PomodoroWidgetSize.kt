package com.nothing.nothingpomodoro.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper

/** Keeps the home-screen slot at 1×2 (57×130 dp — one icon wide, two rows tall). */
internal object PomodoroWidgetSize {
    private val handler = Handler(Looper.getMainLooper())
    private val retryCounts = mutableMapOf<Int, Int>()

    fun ensureAllOneByTwoSlots(context: Context) {
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app)
        val component = ComponentName(app, PomodoroHomeWidgetProvider::class.java)
        manager.getAppWidgetIds(component).forEach { id ->
            ensureOneByTwoSlot(app, manager, id)
        }
    }

    fun ensureOneByTwoSlot(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
        manager.updateAppWidgetOptions(appWidgetId, oneByTwoOptions())
        scheduleResizeRetryIfNeeded(context, manager, appWidgetId)
    }

    fun bindNewWidget(context: Context, appWidgetId: Int) {
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app)
        retryCounts.remove(appWidgetId)
        ensureOneByTwoSlot(app, manager, appWidgetId)
    }

    private fun oneByTwoOptions(): Bundle {
        val width = PomodoroWidgetLayoutConstants.WIDGET_SLOT_WIDTH_DP.toInt()
        val height = PomodoroWidgetLayoutConstants.WIDGET_SLOT_HEIGHT_DP.toInt()
        return Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, width)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, width)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, height)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, height)
        }
    }

    private fun slotHeightDp(manager: AppWidgetManager, appWidgetId: Int): Int {
        val options = manager.getAppWidgetOptions(appWidgetId)
        return options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
            .takeIf { it > 0 }
            ?: options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
    }

    private fun isOversizedSlot(manager: AppWidgetManager, appWidgetId: Int): Boolean {
        val slotHeight = slotHeightDp(manager, appWidgetId)
        if (slotHeight <= 0) return false
        val target = PomodoroWidgetLayoutConstants.WIDGET_SLOT_HEIGHT_DP
        return slotHeight > target * 1.35f
    }

    private fun scheduleResizeRetryIfNeeded(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int
    ) {
        if (!isOversizedSlot(manager, appWidgetId)) {
            retryCounts.remove(appWidgetId)
            return
        }

        val attempts = retryCounts.getOrDefault(appWidgetId, 0)
        if (attempts >= 3) return
        retryCounts[appWidgetId] = attempts + 1

        handler.postDelayed({
            manager.updateAppWidgetOptions(appWidgetId, oneByTwoOptions())
            if (isOversizedSlot(manager, appWidgetId)) {
                scheduleResizeRetryIfNeeded(context, manager, appWidgetId)
            } else {
                retryCounts.remove(appWidgetId)
            }
            PomodoroWidgetPublisher.refreshWidget(context, appWidgetId)
        }, 350L)
    }
}
