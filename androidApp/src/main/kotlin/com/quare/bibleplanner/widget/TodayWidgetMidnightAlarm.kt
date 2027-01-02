package com.quare.bibleplanner.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.time.ZonedDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/*
 * Why: it doesn't wake the phone: nobody looks at a widget with the screen off, and the system sends a late alarm as
 * soon as the phone wakes up. The window is the shortest Android gives without the exact alarm permission.
 */
internal class TodayWidgetMidnightAlarm(
    private val context: Context,
) {
    private val window: Duration = 10.minutes
    private val alarmManager: AlarmManager
        get() = context.getSystemService(AlarmManager::class.java)

    fun set() {
        alarmManager.setWindow(
            AlarmManager.RTC,
            getNextMidnightMillis(),
            window.inWholeMilliseconds,
            createPendingIntent(),
        )
    }

    fun cancel() {
        alarmManager.cancel(createPendingIntent())
    }

    private fun getNextMidnightMillis(): Long {
        val now = ZonedDateTime.now()
        return now
            .toLocalDate()
            .plusDays(1)
            .atStartOfDay(now.zone)
            .toInstant()
            .toEpochMilli()
    }

    private fun createPendingIntent(): PendingIntent = PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        Intent(context, TodayWidgetDateReceiver::class.java).setAction(TodayWidgetDateReceiver.ACTION_MIDNIGHT),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val REQUEST_CODE = 0
    }
}
