package com.quare.bibleplanner.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.ReadingReminderAlarm

/*
 * Why: an inexact alarm that still goes off in Doze. The reminder is for an hour of the person's day, which
 * WorkManager doesn't promise (it waits for Doze's windows), and a few minutes late is fine, so it doesn't ask for
 * the exact alarm permission.
 */
internal class AndroidReadingReminderAlarm(
    private val context: Context,
) : ReadingReminderAlarm {
    private val alarmManager: AlarmManager
        get() = context.getSystemService(AlarmManager::class.java)

    override fun set(triggerAtMillis: Long) {
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            createPendingIntent(),
        )
    }

    override fun cancel() {
        alarmManager.cancel(createPendingIntent())
    }

    private fun createPendingIntent(): PendingIntent = PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        Intent(context, ReadingReminderReceiver::class.java).setAction(ReadingReminderReceiver.ACTION_ALARM),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val REQUEST_CODE = 0
    }
}
