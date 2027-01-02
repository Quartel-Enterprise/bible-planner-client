package com.quare.bibleplanner.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context

internal class IsTodayWidgetPlaced(
    private val context: Context,
) {
    // Why: null on the devices without widgets.
    operator fun invoke(): Boolean = AppWidgetManager
        .getInstance(context)
        ?.getAppWidgetIds(ComponentName(context, TodayWidgetReceiver::class.java))
        ?.isNotEmpty() == true
}
