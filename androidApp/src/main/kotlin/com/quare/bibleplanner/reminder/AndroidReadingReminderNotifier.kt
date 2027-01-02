package com.quare.bibleplanner.reminder

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.quare.bibleplanner.MainActivity
import com.quare.bibleplanner.R
import com.quare.bibleplanner.core.books.util.toReadingLabel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderMessage
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderModel
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.ReadingReminderNotifier
import com.quare.bibleplanner.notification.READING_REMINDER_NOTIFICATION_ID
import com.quare.bibleplanner.notification.withReminderDay
import com.quare.bibleplanner.withAppLanguage

internal class AndroidReadingReminderNotifier(
    private val context: Context,
) : ReadingReminderNotifier {
    private val notificationManager = NotificationManagerCompat.from(context)

    @SuppressLint("MissingPermission")
    override fun show(reminder: ReadingReminderModel) {
        if (!notificationManager.areNotificationsEnabled()) return
        // Why: read each time, since the language may have changed since the process started.
        val localizedContext = context.withAppLanguage()
        createChannel(localizedContext)
        val text = localizedContext.getString(
            R.string.notification_reading_reminder_text,
            reminder.passages.toReadingLabel(),
            reminder.dayIndex,
            reminder.totalDays,
        )
        val readNowIntent = createReadNowIntent(reminder.location)
        val notification = NotificationCompat
            .Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_reading_reminder_notification)
            .setContentTitle(localizedContext.getTitle(reminder.message))
            .setContentText(text)
            // Why: a day with passages of several books doesn't fit in one line.
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(readNowIntent)
            .setAutoCancel(true)
            .addAction(
                NO_ICON,
                localizedContext.getString(R.string.notification_reading_reminder_mark_read),
                createButtonIntent<ReadingReminderMarkReadReceiver>(reminder.location),
            ).addAction(
                NO_ICON,
                localizedContext.getString(R.string.notification_reading_reminder_read_now),
                readNowIntent,
            ).addAction(
                NO_ICON,
                localizedContext.getString(R.string.notification_reading_reminder_snooze),
                createButtonIntent<ReadingReminderSnoozeReceiver>(reminder.location),
            ).build()
        notificationManager.notify(READING_REMINDER_NOTIFICATION_ID, notification)
    }

    private fun Context.getTitle(message: ReadingReminderMessage): String = when (message) {
        ReadingReminderMessage.Today -> getString(R.string.notification_reading_reminder_title)

        is ReadingReminderMessage.KeepStreak -> getString(
            R.string.notification_reading_reminder_title_streak,
            message.days,
        )

        ReadingReminderMessage.CatchUp -> getString(R.string.notification_reading_reminder_title_catch_up)

        ReadingReminderMessage.ComeBack -> getString(R.string.notification_reading_reminder_title_come_back)
    }

    fun dismiss() {
        notificationManager.cancel(READING_REMINDER_NOTIFICATION_ID)
    }

    // Why: creating it again only updates its name, which follows the language of the app.
    private fun createChannel(localizedContext: Context) {
        notificationManager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                localizedContext.getString(R.string.notification_reading_reminder_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
    }

    private fun createReadNowIntent(location: PlanDayLocationModel): PendingIntent = PendingIntent.getActivity(
        context,
        REQUEST_CODE,
        Intent(context, MainActivity::class.java)
            .setAction(ACTION_READ_NOW)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .withReminderDay(location),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private inline fun <reified Receiver : BroadcastReceiver> createButtonIntent(
        location: PlanDayLocationModel,
    ): PendingIntent = PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        Intent(context, Receiver::class.java).withReminderDay(location),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val CHANNEL_ID = "reading_reminder_channel"
        const val REQUEST_CODE = 1003
        const val NO_ICON = 0
        const val ACTION_READ_NOW = "com.quare.bibleplanner.reminder.READ_NOW"
    }
}
