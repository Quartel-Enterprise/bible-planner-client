package com.quare.bibleplanner.notification

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.PlannedReadingReminderScheduler
import com.quare.bibleplanner.core.readingreminder.domain.usecase.MarkReminderDayRead
import com.quare.bibleplanner.core.readingreminder.domain.usecase.OpenReminderDay
import com.quare.bibleplanner.core.readingreminder.domain.usecase.SnoozeReadingReminder
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform
import platform.UserNotifications.UNNotificationDefaultActionIdentifier
import platform.UserNotifications.UNNotificationResponse

// Why: what was pressed in a reading reminder; the system may have launched the app only for this, with no screen.
object ReadingReminderResponses {
    private val scope = CoroutineScope(Dispatchers.Main)
    private val openingActionIds = setOf(
        AppleReadingReminderNotifications.ACTION_READ_NOW,
        UNNotificationDefaultActionIdentifier,
    )

    fun isReadingReminder(response: UNNotificationResponse): Boolean =
        AppleReadingReminderNotifications.isReadingReminder(response.notification.request.identifier)

    // Why: a Mac app can be running with its window in the Dock, which whoever goes on to read needs back.
    fun isOpeningApp(response: UNNotificationResponse): Boolean = response.actionIdentifier in openingActionIds

    // Why: iOS suspends the app again as soon as onComplete is called, so it waits for the mark to be saved.
    fun handle(
        response: UNNotificationResponse,
        onComplete: () -> Unit,
    ) {
        val koin = KoinPlatform.getKoinOrNull()
        val location = response.notification.request.content.userInfo
            .toReminderDayOrNull()
        if (koin == null || location == null) {
            onComplete()
            return
        }
        scope.launch {
            suspendRunCatching {
                when (response.actionIdentifier) {
                    AppleReadingReminderNotifications.ACTION_MARK_READ -> {
                        koin.get<MarkReminderDayRead>().invoke(location)
                        koin.get<PlannedReadingReminderScheduler>().planAgain()
                    }

                    AppleReadingReminderNotifications.ACTION_SNOOZE -> koin.get<SnoozeReadingReminder>().invoke(
                        location,
                    )

                    in openingActionIds -> koin.get<OpenReminderDay>().invoke(location)
                }
            }.onFailure { error -> Logger.e(error) { "The reading reminder failed" } }
            onComplete()
        }
    }
}
