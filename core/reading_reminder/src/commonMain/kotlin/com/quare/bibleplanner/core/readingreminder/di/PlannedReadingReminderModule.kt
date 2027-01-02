package com.quare.bibleplanner.core.readingreminder.di

import com.quare.bibleplanner.core.readingreminder.domain.scheduler.PlannedReadingReminderScheduler
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.ReadingReminderScheduler
import org.koin.dsl.bind
import org.koin.dsl.module
import kotlin.time.Clock

// Why: for the platforms that plan the days ahead; each one binds its own PlannedReadingNotifications next to it.
val plannedReadingReminderModule = module {
    single {
        PlannedReadingReminderScheduler(
            repository = get(),
            observeActiveReadingReminder = get(),
            observeUnreadReadingReminders = get(),
            getAppLanguageFlow = get(),
            notifications = get(),
            appForegroundStateHolder = get(),
            timeZoneProvider = get(),
            clock = Clock.System,
        )
    }.bind<ReadingReminderScheduler>()
}
