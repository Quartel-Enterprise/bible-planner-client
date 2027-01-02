package com.quare.bibleplanner.widget

import android.app.Application
import android.content.Intent
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingState
import com.quare.bibleplanner.notification.getReminderDayOrNull
import com.quare.bibleplanner.notification.withReminderDay
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [35],
    application = Application::class,
)
internal class TodayWidgetExtrasTest {
    @Test
    fun `GIVEN every state with a day WHEN reading the intent of the tap THEN has both`() {
        // Given
        val intents = TodayReadingState.entries.map { state ->
            Intent().withTodayWidgetClick(
                state = state,
                day = widgetDay,
            )
        }

        // When
        val clicks = intents.map { intent -> intent.getTodayWidgetStateOrNull() to intent.getTodayWidgetDayOrNull() }

        // Then
        assertEquals(
            expected = TodayReadingState.entries.map { state -> state to widgetDay },
            actual = clicks,
        )
    }

    @Test
    fun `GIVEN a tap with no day to read WHEN reading its intent THEN has the state alone`() {
        // Given
        val intent = Intent().withTodayWidgetClick(
            state = TodayReadingState.PLAN_DONE,
            day = null,
        )

        // When
        val click = intent.getTodayWidgetStateOrNull() to intent.getTodayWidgetDayOrNull()

        // Then
        assertEquals(
            expected = TodayReadingState.PLAN_DONE to null,
            actual = click,
        )
    }

    @Test
    fun `GIVEN an intent with nothing in it WHEN reading it THEN has no state`() {
        // Given
        val intent = Intent()

        // When
        val state = intent.getTodayWidgetStateOrNull()

        // Then
        assertNull(state)
    }

    @Test
    fun `GIVEN the intent of a reading reminder WHEN reading it THEN is no tap on the widget`() {
        // Given
        val intent = Intent().withReminderDay(widgetDay)

        // When
        val state = intent.getTodayWidgetStateOrNull()

        // Then
        assertNull(state)
    }

    @Test
    fun `GIVEN the intent of a tap WHEN reading it as a reading reminder THEN is not one`() {
        // Given
        val intent = Intent().withTodayWidgetClick(
            state = TodayReadingState.DUE,
            day = widgetDay,
        )

        // When
        val reminderDay = intent.getReminderDayOrNull()

        // Then
        assertNull(reminderDay)
    }
}
