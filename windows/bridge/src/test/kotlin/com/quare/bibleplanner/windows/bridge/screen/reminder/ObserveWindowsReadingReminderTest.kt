package com.quare.bibleplanner.windows.bridge.screen.reminder

import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveWindowsReadingReminderTest {
    private val settings = MutableStateFlow(
        ReadingReminderSettingsModel(
            isEnabled = true,
            time = LocalTime(
                hour = 7,
                minute = 0,
            ),
        ),
    )
    private val permission = WindowsNotificationPermission().apply { setAllowed(true) }
    private val observeReminder = ObserveWindowsReadingReminder(
        observeReadingReminderSettings = { settings },
        permission = permission,
    )

    @Test
    fun `GIVEN a reminder on WHEN Windows blocks and allows the notifications THEN it is off and on again`() = runTest {
        // Given
        val reminders = mutableListOf<ReadingReminderSettingsModel>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { observeReminder().toList(reminders) }

        // When
        permission.setAllowed(false)
        permission.setAllowed(true)

        // Then
        assertEquals(listOf(true, false, true), reminders.map { reminder -> reminder.isEnabled })
    }

    @Test
    fun `GIVEN a reminder off WHEN Windows allows the notifications THEN it stays off`() = runTest {
        // Given
        settings.value = settings.value.copy(isEnabled = false)
        val reminders = mutableListOf<ReadingReminderSettingsModel>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { observeReminder().toList(reminders) }

        // When
        permission.setAllowed(false)
        permission.setAllowed(true)

        // Then
        assertEquals(listOf(settings.value), reminders)
    }
}
