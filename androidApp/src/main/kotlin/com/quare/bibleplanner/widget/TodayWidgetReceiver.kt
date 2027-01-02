package com.quare.bibleplanner.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

internal class TodayWidgetReceiver :
    GlanceAppWidgetReceiver(),
    KoinComponent {
    private val keepTodayWidgetCurrent: KeepTodayWidgetCurrent by inject()
    private val midnightAlarm: TodayWidgetMidnightAlarm by inject()

    override val glanceAppWidget: GlanceAppWidget = TodayWidget()

    // Why: the system also sends this after a restart and an update of the app, which drop the alarm.
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        super.onUpdate(
            context = context,
            appWidgetManager = appWidgetManager,
            appWidgetIds = appWidgetIds,
        )
        midnightAlarm.set()
        keepTodayWidgetCurrent.start()
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        midnightAlarm.cancel()
        keepTodayWidgetCurrent.stop()
    }
}
