package com.quare.bibleplanner.windows.bridge.screen.reminder

import com.quare.bibleplanner.feature.readingreminder.presentation.model.ReadingReminderContentModel
import com.quare.bibleplanner.feature.readingreminder.presentation.model.ReadingReminderUiAction
import com.quare.bibleplanner.feature.readingreminder.presentation.model.ReadingReminderUiEvent
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ReminderMapperTest {
    private val mapper = ReminderMapper()
    private val time = LocalTime.parse("21:05")

    @Test
    fun `GIVEN a reminder that is on WHEN mapping it THEN is on at its time and not blocked`() {
        // Given
        val content = ReadingReminderContentModel(
            isOn = true,
            time = time,
            isBlockedBySystem = false,
        )

        // When
        val state = mapper.mapReminder(content)

        // Then
        assertEquals(
            ReadingReminderState(
                isOn = true,
                time = time,
                isBlocked = false,
            ),
            state,
        )
    }

    @Test
    fun `GIVEN a reminder Windows blocks WHEN mapping it THEN is off and blocked and keeps its time`() {
        // Given
        val content = ReadingReminderContentModel(
            isOn = false,
            time = time,
            isBlockedBySystem = true,
        )

        // When
        val state = mapper.mapReminder(content)

        // Then
        assertEquals(
            ReadingReminderState(
                isOn = false,
                time = time,
                isBlocked = true,
            ),
            state,
        )
    }

    @Test
    fun `GIVEN the switch turned on and off WHEN mapping the events THEN each asks for its new value`() {
        // Given
        val events = listOf(true, false).map(ReadingReminderEvent::SetOn)

        // When
        val mapped = events.map(mapper::mapEvent)

        // Then
        assertEquals(
            listOf<ReadingReminderUiEvent>(
                ReadingReminderUiEvent.OnToggleClick(isNewValueOn = true),
                ReadingReminderUiEvent.OnToggleClick(isNewValueOn = false),
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN a new time WHEN mapping the event THEN has its hour and its minute`() {
        // Given
        val event = ReadingReminderEvent.SetTime(time)

        // When
        val mapped = mapper.mapEvent(event)

        // Then
        assertEquals(
            ReadingReminderUiEvent.OnTimeSelected(
                hour = 21,
                minute = 5,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN the events without a value WHEN mapping them THEN each asks for its own`() {
        // Given
        val events = listOf(
            ReadingReminderEvent.OpenSettings,
            ReadingReminderEvent.Resume,
            ReadingReminderEvent.Dismiss,
        )

        // When
        val mapped = events.map(mapper::mapEvent)

        // Then
        assertEquals(
            listOf(
                ReadingReminderUiEvent.OnOpenSettingsClick,
                ReadingReminderUiEvent.OnResume,
                ReadingReminderUiEvent.OnDismiss,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN the action that opens the settings WHEN mapping it THEN crosses as its own`() {
        // Given
        val action = ReadingReminderUiAction.OpenNotificationSettings

        // When
        val mapped = mapper.mapAction(action)

        // Then
        assertEquals(ReadingReminderAction.OpenSettings, mapped)
    }
}
