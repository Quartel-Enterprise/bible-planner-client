package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.provider.platform.notification.GetNotificationPermissionStatus
import com.quare.bibleplanner.core.readingreminder.di.plannedReadingReminderModule
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.PlannedReadingNotifications
import com.quare.bibleplanner.core.readingreminder.domain.usecase.ObserveActiveReadingReminder
import com.quare.bibleplanner.windows.bridge.screen.reminder.ObserveWindowsReadingReminder
import com.quare.bibleplanner.windows.bridge.screen.reminder.WindowsNotificationPermission
import com.quare.bibleplanner.windows.bridge.screen.reminder.WindowsReadingNotifications
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

// Why: Windows shows a notification at its hour with the app closed, so the days are planned ahead, as on iOS.
internal val windowsRemindersModule = module {
    includes(plannedReadingReminderModule)
    singleOf(::WindowsNotificationPermission).bind<GetNotificationPermissionStatus>()
    singleOf(::WindowsReadingNotifications).bind<PlannedReadingNotifications>()
    factoryOf(::ObserveWindowsReadingReminder).bind<ObserveActiveReadingReminder>()
}
