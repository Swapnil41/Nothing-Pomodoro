package com.nothing.nothingpomodoro.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import com.nothing.nothingpomodoro.PomodoroApplication

/** Home-screen widget provider (1×2). Replaces the legacy 1×4 provider. */
class PomodoroHomeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        publish(context, appWidgetManager, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        publish(context, appWidgetManager, intArrayOf(appWidgetId))
    }

    override fun onEnabled(context: Context) {
        PomodoroWidgetSize.ensureAllOneByTwoSlots(context)
        val app = context.applicationContext
        val vm = (app as PomodoroApplication).frontPageViewModel
        PomodoroWidgetPublisher.update(app, vm.currentPomodoroWidgetModel())
    }

    private fun publish(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val app = context.applicationContext
        if (app !is PomodoroApplication) return

        val model = app.frontPageViewModel.currentPomodoroWidgetModel()
        appWidgetIds.forEach { id ->
            try {
                PomodoroWidgetSize.ensureOneByTwoSlot(context, appWidgetManager, id)
                appWidgetManager.updateAppWidget(
                    id,
                    PomodoroWidgetRenderer.buildRemoteViews(app, model, id, appWidgetManager)
                )
            } catch (e: Exception) {
                android.util.Log.e("PomodoroWidget", "Widget update failed for id=$id", e)
                try {
                    appWidgetManager.updateAppWidget(
                        id,
                        PomodoroWidgetRenderer.buildFallbackRemoteViews(app)
                    )
                } catch (_: Exception) {
                    // Last resort — launcher will keep showing the error placeholder.
                }
            }
        }
    }
}
