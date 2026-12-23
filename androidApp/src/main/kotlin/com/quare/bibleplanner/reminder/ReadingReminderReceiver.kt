package com.quare.bibleplanner.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.AlarmReadingReminderScheduler
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

internal class ReadingReminderReceiver :
    BroadcastReceiver(),
    KoinComponent {
    private val scheduler: AlarmReadingReminderScheduler by inject()
    private val handledActions = setOf(
        ACTION_ALARM,
        Intent.ACTION_BOOT_COMPLETED,
        Intent.ACTION_MY_PACKAGE_REPLACED,
        Intent.ACTION_TIMEZONE_CHANGED,
        Intent.ACTION_TIME_CHANGED,
    )

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action in handledActions) launchAsync { scheduler.onWakeUp() }
    }

    companion object {
        const val ACTION_ALARM = "com.quare.bibleplanner.reminder.ALARM"
    }
}
