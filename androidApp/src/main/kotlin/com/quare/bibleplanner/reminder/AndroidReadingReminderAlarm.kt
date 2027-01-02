package com.quare.bibleplanner.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.ReadingReminderAlarm
import kotlin.time.Duration.Companion.minutes

/*
 * Why: an inexact alarm that still goes off in Doze. The reminder is for an hour of the person's day, which
 * WorkManager doesn't promise (it waits for Doze's windows), and a few minutes late is fine, so it doesn't ask for
 * the exact alarm permission. Android may hold an inexact alarm for as long as an hour, though, so a second one with
 * the shortest window it takes brings the reminder close to its hour whenever the phone isn't in Doze. Whichever goes
 * off first shows it, and the scheduler sets both again.
 */
internal class AndroidReadingReminderAlarm(
    private val context: Context,
) : ReadingReminderAlarm {
    private val shortestWindow = 10.minutes
    private val alarmManager: AlarmManager
        get() = context.getSystemService(AlarmManager::class.java)

    override fun set(triggerAtMillis: Long) {
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            createPendingIntent(IN_DOZE_REQUEST_CODE),
        )
        alarmManager.setWindow(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            shortestWindow.inWholeMilliseconds,
            createPendingIntent(SHORT_WINDOW_REQUEST_CODE),
        )
    }

    override fun cancel() {
        alarmManager.cancel(createPendingIntent(IN_DOZE_REQUEST_CODE))
        alarmManager.cancel(createPendingIntent(SHORT_WINDOW_REQUEST_CODE))
    }

    private fun createPendingIntent(requestCode: Int): PendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode,
        Intent(context, ReadingReminderReceiver::class.java).setAction(ReadingReminderReceiver.ACTION_ALARM),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val IN_DOZE_REQUEST_CODE = 0
        const val SHORT_WINDOW_REQUEST_CODE = 1
    }
}
