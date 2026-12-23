package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.provider.platform.notification.NotificationPermissionStatus
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ObserveActiveReadingReminderUseCaseTest {
    private val reminderOn = ReadingReminderSettingsModel(
        isEnabled = true,
        time = LocalTime(
            hour = 7,
            minute = 0,
        ),
    )
    private val reminderOff = reminderOn.copy(isEnabled = false)
    private val eveningTime = LocalTime(
        hour = 20,
        minute = 30,
    )
    private val foreground = AppForegroundStateHolder()
    private lateinit var status: NotificationPermissionStatus
    private lateinit var settings: MutableStateFlow<ReadingReminderSettingsModel>
    private lateinit var observed: MutableList<ReadingReminderSettingsModel>

    @Test
    fun `GIVEN notifications allowed WHEN observing THEN reports what the person chose`() = runTest {
        // Given
        prepareScenario(NotificationPermissionStatus.GRANTED)

        // When
        settings.value = reminderOff
        runCurrent()

        // Then
        assertEquals(listOf(reminderOn, reminderOff), observed)
    }

    @Test
    fun `GIVEN notifications not allowed WHEN choosing a time THEN reports a reminder left on as off`() = runTest {
        // Given
        prepareScenario(NotificationPermissionStatus.CAN_ASK)

        // When
        settings.value = reminderOn.copy(time = eveningTime)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(reminderOff, reminderOff.copy(time = eveningTime)),
            actual = observed,
        )
    }

    @Test
    fun `GIVEN a reminder on WHEN coming back with notifications turned off THEN reports it off`() = runTest {
        // Given
        prepareScenario(NotificationPermissionStatus.GRANTED)
        foreground.onBackgrounded()
        runCurrent()
        status = NotificationPermissionStatus.BLOCKED

        // When
        foreground.onForegrounded()
        runCurrent()

        // Then
        assertEquals(reminderOff, observed.last())
    }

    private fun TestScope.prepareScenario(initialStatus: NotificationPermissionStatus) {
        status = initialStatus
        settings = MutableStateFlow(reminderOn)
        foreground.onForegrounded()
        val useCase = ObserveActiveReadingReminderUseCase(
            observeReadingReminderSettings = { settings },
            getNotificationPermissionStatus = { status },
            appForegroundStateHolder = foreground,
        )
        observed = mutableListOf<ReadingReminderSettingsModel>().also { collected ->
            backgroundScope.launch { useCase().collect { collected += it } }
        }
        runCurrent()
    }
}
