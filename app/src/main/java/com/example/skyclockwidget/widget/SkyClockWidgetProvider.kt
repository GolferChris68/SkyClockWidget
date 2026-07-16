package com.example.skyclockwidget.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import com.example.skyclockwidget.data.WidgetState
import com.example.skyclockwidget.data.WidgetStateStore
import com.example.skyclockwidget.work.WidgetUpdateScheduler

class SkyClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val store = WidgetStateStore(context)
        val state = store.load() ?: WidgetState.placeholder()
        val views = WidgetRenderer.buildRemoteViews(context, state)
        appWidgetIds.forEach { id -> appWidgetManager.updateAppWidget(id, views) }
        WidgetUpdateScheduler.ensurePeriodic(context)
        WidgetUpdateScheduler.enqueueImmediate(context)
    }

    override fun onEnabled(context: Context) {
        WidgetUpdateScheduler.ensurePeriodic(context)
        WidgetUpdateScheduler.enqueueImmediate(context)
    }

    override fun onDisabled(context: Context) {
        WidgetUpdateScheduler.cancelAll(context)
    }
}
