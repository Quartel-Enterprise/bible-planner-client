package com.quare.bibleplanner.windows.bridge.screen.reminder

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.readingreminder.domain.usecase.MarkReminderDayRead
import com.quare.bibleplanner.core.readingreminder.domain.usecase.OpenReminderDay
import com.quare.bibleplanner.core.readingreminder.domain.usecase.SnoozeReadingReminder
import com.quare.bibleplanner.core.utils.suspendRunCatching

internal class HandleRemindersEvent(
    private val permission: WindowsNotificationPermission,
    private val openReminderDay: OpenReminderDay,
    private val markReminderDayRead: MarkReminderDayRead,
    private val snoozeReadingReminder: SnoozeReadingReminder,
    private val planAgain: suspend () -> Unit,
    private val onAnswered: (RemindersEvent) -> Unit,
) {
    suspend operator fun invoke(event: RemindersEvent) {
        when (event) {
            is RemindersEvent.SetAllowed -> permission.setAllowed(event.isAllowed)

            is RemindersEvent.OpenDay -> openReminderDay(event.location)

            is RemindersEvent.MarkRead -> answer(event) {
                markReminderDayRead(event.location)
                // Why: whoever follows the reading plans too, but at its own time, and the plan must be out before the answer.
                planAgain()
            }

            is RemindersEvent.Snooze -> answer(event) { snoozeReadingReminder(event.location) }
        }
    }

    // Why: told after a failure too, or an app started only for the button would wait for it.
    private suspend fun answer(
        press: RemindersEvent,
        action: suspend () -> Unit,
    ) {
        suspendRunCatching { action() }.onFailure { error ->
            Logger.e(error) { "The reading reminder's button failed" }
        }
        onAnswered(press)
    }
}
