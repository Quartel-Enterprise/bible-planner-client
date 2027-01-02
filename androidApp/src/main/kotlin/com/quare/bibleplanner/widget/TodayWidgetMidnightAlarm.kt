package com.quare.bibleplanner.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import java.time.Instant
import java.time.ZoneId
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.toKotlinDuration
import java.time.Duration as JavaDuration

/*
 * Why: it doesn't wake the phone: nobody looks at a widget with the screen off, and the system sends a late alarm as
 * soon as the phone wakes up. The window is the shortest Android gives without the exact alarm permission.
 */
internal class TodayWidgetMidnightAlarm(
    private val context: Context,
    private val currentTimestampProvider: CurrentTimestampProvider,
) {
    private val window: Duration = 10.minutes
    private val alarmManager: AlarmManager
        get() = context.getSystemService(AlarmManager::class.java)

    fun set() {
        alarmManager.setWindow(
            AlarmManager.RTC,
            System.currentTimeMillis() + getTimeUntilMidnight().inWholeMilliseconds,
            window.inWholeMilliseconds,
            createPendingIntent(),
        )
    }

    fun cancel() {
        alarmManager.cancel(createPendingIntent())
    }

    /*
     * Why: the widget's date is the one of the trusted clock, and the alarm goes off by the phone's, which may be ahead: at
     * the phone's midnight the widget would still be drawn for the day before, and then not again until the next one.
     */
    private fun getTimeUntilMidnight(): Duration {
        val now = Instant.ofEpochMilli(currentTimestampProvider.getCurrentTimestamp()).atZone(ZoneId.systemDefault())
        val midnight = now
            .toLocalDate()
            .plusDays(1)
            .atStartOfDay(now.zone)
        return JavaDuration.between(now, midnight).toKotlinDuration()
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
