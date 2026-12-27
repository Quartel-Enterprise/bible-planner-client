package com.quare.bibleplanner.windows.bridge.screen.reminder

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.readingreminder.domain.usecase.OpenReminderDay

internal class HandleRemindersEvent(
    private val permission: WindowsNotificationPermission,
    private val openReminderDay: OpenReminderDay,
) {
    suspend operator fun invoke(event: RemindersEvent) {
        when (event) {
            is RemindersEvent.SetAllowed -> permission.setAllowed(event.isAllowed)

            is RemindersEvent.OpenDay -> openReminderDay(
                PlanDayLocationModel(
                    weekNumber = event.weekNumber,
                    dayNumber = event.dayNumber,
                    readingPlanType = event.plan,
                ),
            )
        }
    }
}
