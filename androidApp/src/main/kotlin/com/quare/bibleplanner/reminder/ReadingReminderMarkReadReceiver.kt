package com.quare.bibleplanner.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.quare.bibleplanner.core.readingreminder.domain.usecase.MarkReminderDayRead
import com.quare.bibleplanner.notification.getReminderDayOrNull
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

internal class ReadingReminderMarkReadReceiver :
    BroadcastReceiver(),
    KoinComponent {
    private val markReminderDayRead: MarkReminderDayRead by inject()
    private val notifier: AndroidReadingReminderNotifier by inject()

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val location = intent.getReminderDayOrNull() ?: return
        launchAsync {
            markReminderDayRead(location)
            // Why: only once it is saved, so a notification that stays says the mark didn't go through.
            notifier.dismiss()
        }
    }
}
