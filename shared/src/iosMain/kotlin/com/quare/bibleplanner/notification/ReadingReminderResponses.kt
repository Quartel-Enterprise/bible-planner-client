package com.quare.bibleplanner.notification

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.PlannedReadingReminderScheduler
import com.quare.bibleplanner.core.readingreminder.domain.usecase.MarkReminderDayRead
import com.quare.bibleplanner.core.readingreminder.domain.usecase.OpenReminderDay
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform
import platform.UserNotifications.UNNotificationDefaultActionIdentifier
import platform.UserNotifications.UNNotificationResponse

// Why: what was pressed in a reading reminder; iOS may have launched the app only for this, with no screen.
object ReadingReminderResponses {
    private val scope = CoroutineScope(Dispatchers.Main)

    fun isReadingReminder(response: UNNotificationResponse): Boolean =
        IosReadingReminderNotifications.isReadingReminder(response.notification.request.identifier)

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
                    IosReadingReminderNotifications.ACTION_MARK_READ -> {
                        koin.get<MarkReminderDayRead>().invoke(location)
                        koin.get<PlannedReadingReminderScheduler>().planAgain()
                    }

                    IosReadingReminderNotifications.ACTION_READ_NOW,
                    UNNotificationDefaultActionIdentifier,
                    -> koin.get<OpenReminderDay>().invoke(location)
                }
            }.onFailure { error -> Logger.e(error) { "The reading reminder failed" } }
            onComplete()
        }
    }
}
