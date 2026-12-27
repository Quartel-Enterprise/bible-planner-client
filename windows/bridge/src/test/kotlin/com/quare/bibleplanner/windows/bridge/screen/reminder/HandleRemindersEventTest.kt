package com.quare.bibleplanner.windows.bridge.screen.reminder

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionStatus
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class HandleRemindersEventTest {
    private val permission = WindowsNotificationPermission()
    private val openedDays = mutableListOf<PlanDayLocationModel>()
    private val handleEvent = HandleRemindersEvent(
        permission = permission,
        openReminderDay = { location -> openedDays += location },
    )

    @Test
    fun `GIVEN a clicked notification WHEN handling it THEN opens its day of its plan`() = runTest {
        // Given
        val event = RemindersEvent.OpenDay(
            plan = ReadingPlanType.CHRONOLOGICAL,
            weekNumber = 2,
            dayNumber = 5,
        )

        // When
        handleEvent(event)

        // Then
        assertEquals(
            listOf(
                PlanDayLocationModel(
                    weekNumber = 2,
                    dayNumber = 5,
                    readingPlanType = ReadingPlanType.CHRONOLOGICAL,
                ),
            ),
            openedDays,
        )
    }

    @Test
    fun `GIVEN notifications blocked WHEN handling it THEN the permission says so and no day opens`() = runTest {
        // Given
        val event = RemindersEvent.SetAllowed(isAllowed = false)

        // When
        handleEvent(event)

        // Then
        assertEquals(
            NotificationPermissionStatus.BLOCKED to emptyList(),
            permission.status.value to openedDays.toList(),
        )
    }
}
