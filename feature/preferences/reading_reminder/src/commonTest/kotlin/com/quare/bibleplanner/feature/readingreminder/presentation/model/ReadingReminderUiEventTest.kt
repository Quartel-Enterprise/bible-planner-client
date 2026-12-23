package com.quare.bibleplanner.feature.readingreminder.presentation.model

import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ReadingReminderUiEventTest {
    @Test
    fun `GIVEN a tap on the switch WHEN reading its analytics THEN it is tracked by hand`() {
        // Given
        val event = ReadingReminderUiEvent.OnToggleClick(isNewValueOn = true)

        // When
        val analytics = event.analytics

        // Then
        assertEquals(
            expected = EventAnalytics.Track.Manual("reading_reminder_toggled"),
            actual = analytics,
        )
    }

    @Test
    fun `GIVEN a tap on the time WHEN reading its analytics THEN tracks the click`() {
        // Given
        val event = ReadingReminderUiEvent.OnTimeClick

        // When
        val analytics = event.analytics

        // Then
        assertEquals(
            expected = automatic("reading_reminder_time_clicked"),
            actual = analytics,
        )
    }

    @Test
    fun `GIVEN a time chosen WHEN reading its analytics THEN tracks only the hour`() {
        // Given
        val event = ReadingReminderUiEvent.OnTimeSelected(
            hour = 21,
            minute = 35,
        )

        // When
        val analytics = event.analytics

        // Then
        assertEquals(
            expected = EventAnalytics.Track.Automatic(
                name = "reading_reminder_time_changed",
                params = mapOf("hour" to 21),
            ),
            actual = analytics,
        )
    }

    @Test
    fun `GIVEN the time picker dismissed WHEN reading its analytics THEN tracks the dismissal`() {
        // Given
        val event = ReadingReminderUiEvent.OnTimePickerDismiss

        // When
        val analytics = event.analytics

        // Then
        assertEquals(
            expected = automatic("reading_reminder_time_dismissed"),
            actual = analytics,
        )
    }

    @Test
    fun `GIVEN a tap on open settings WHEN reading its analytics THEN tracks the click`() {
        // Given
        val event = ReadingReminderUiEvent.OnOpenSettingsClick

        // When
        val analytics = event.analytics

        // Then
        assertEquals(
            expected = automatic("reading_reminder_settings_clicked"),
            actual = analytics,
        )
    }

    @Test
    fun `GIVEN the app back in front WHEN reading its analytics THEN it is not tracked`() {
        // Given
        val event = ReadingReminderUiEvent.OnResume

        // When
        val analytics = event.analytics

        // Then
        assertEquals(
            expected = EventAnalytics.NotTracked,
            actual = analytics,
        )
    }

    @Test
    fun `GIVEN the sheet dismissed WHEN reading its analytics THEN tracks the dismissal`() {
        // Given
        val event = ReadingReminderUiEvent.OnDismiss

        // When
        val analytics = event.analytics

        // Then
        assertEquals(
            expected = automatic("reading_reminder_dismissed"),
            actual = analytics,
        )
    }

    private fun automatic(name: String): EventAnalytics = EventAnalytics.Track.Automatic(
        name = name,
        params = emptyMap(),
    )
}
