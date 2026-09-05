package com.nothing.nothingpomodoro.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context

object PomodoroWidgetPublisher {
    fun update(context: Context, model: PomodoroWidgetModel) {
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app)
        val component = ComponentName(app, PomodoroHomeWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(component)
        if (ids.isEmpty()) return

        ids.forEach { id ->
            try {
                manager.updateAppWidget(
                    id,
                    PomodoroWidgetRenderer.buildRemoteViews(app, model, id, manager)
                )
            } catch (e: Exception) {
                android.util.Log.e("PomodoroWidget", "Publisher update failed for id=$id", e)
                try {
                    manager.updateAppWidget(id, PomodoroWidgetRenderer.buildFallbackRemoteViews(app))
                } catch (_: Exception) {
                }
            }
        }
    }

    fun refreshWidget(context: Context, appWidgetId: Int) {
        val app = context.applicationContext
        val vm = (app as com.nothing.nothingpomodoro.PomodoroApplication).frontPageViewModel
        val manager = AppWidgetManager.getInstance(app)
        manager.updateAppWidget(
            appWidgetId,
            PomodoroWidgetRenderer.buildRemoteViews(
                app,
                vm.currentPomodoroWidgetModel(),
                appWidgetId,
                manager
            )
        )
    }

    fun bindNewWidget(context: Context, appWidgetId: Int) {
        val app = context.applicationContext as com.nothing.nothingpomodoro.PomodoroApplication
        PomodoroWidgetSize.bindNewWidget(context, appWidgetId)
        refreshWidget(context, appWidgetId)
        app.frontPageViewModel.syncWidgetFromPersistedSession()
    }
}
