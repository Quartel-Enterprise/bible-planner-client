package com.quare.bibleplanner.notification

import com.quare.bibleplanner.core.readingreminder.di.plannedReadingReminderModule
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.PlannedReadingNotifications
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

internal val appleReadingReminderModule = module {
    includes(plannedReadingReminderModule)
    singleOf(::AppleReadingReminderNotifications).bind<PlannedReadingNotifications>()
}
