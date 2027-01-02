package com.quare.bibleplanner.notification

import com.quare.bibleplanner.core.readingreminder.domain.scheduler.PlannedReadingNotifications
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.PlannedReadingReminderScheduler
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.ReadingReminderScheduler
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import kotlin.time.Clock

internal val appleReadingReminderModule = module {
    singleOf(::AppleReadingReminderNotifications).bind<PlannedReadingNotifications>()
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
