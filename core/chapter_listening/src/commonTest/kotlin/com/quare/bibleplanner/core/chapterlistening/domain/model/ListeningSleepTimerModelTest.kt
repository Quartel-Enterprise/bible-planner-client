package com.quare.bibleplanner.core.chapterlistening.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

internal class ListeningSleepTimerModelTest {
    @Test
    fun `GIVEN the timer off WHEN reading it THEN shows off with no time left`() {
        // Given
        val timer = ListeningSleepTimerModel.Off

        // When
        val shown = timer.selectedOption to timer.remainingOrNull

        // Then
        assertEquals(ListeningSleepTimerOption.OFF to null as Duration?, shown)
    }

    @Test
    fun `GIVEN a countdown WHEN reading it THEN shows its option and the time left`() {
        // Given
        val timer = ListeningSleepTimerModel.Countdown(
            option = ListeningSleepTimerOption.THIRTY_MINUTES,
            remaining = 12.minutes,
        )

        // When
        val shown = timer.selectedOption to timer.remainingOrNull

        // Then
        assertEquals(ListeningSleepTimerOption.THIRTY_MINUTES to 12.minutes as Duration?, shown)
    }

    @Test
    fun `GIVEN the end of chapter timer WHEN reading it THEN shows that option with no time left`() {
        // Given
        val timer = ListeningSleepTimerModel.EndOfChapter

        // When
        val shown = timer.selectedOption to timer.remainingOrNull

        // Then
        assertEquals(ListeningSleepTimerOption.END_OF_CHAPTER to null as Duration?, shown)
    }
}
