package com.quare.bibleplanner.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.quare.bibleplanner.core.readingreminder.domain.usecase.SnoozeReadingReminder
import com.quare.bibleplanner.notification.getReminderDayOrNull
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

internal class ReadingReminderSnoozeReceiver :
    BroadcastReceiver(),
    KoinComponent {
    private val snoozeReadingReminder: SnoozeReadingReminder by inject()
    private val notifier: AndroidReadingReminderNotifier by inject()

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val location = intent.getReminderDayOrNull() ?: return
        launchAsync {
            snoozeReadingReminder(location)
            // Why: only once it is saved, so a notification that stays says it won't come back.
            notifier.dismiss()
        }
    }
}
