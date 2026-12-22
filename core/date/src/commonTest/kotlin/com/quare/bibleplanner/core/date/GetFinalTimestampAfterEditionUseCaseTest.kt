package com.quare.bibleplanner.core.date

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

internal class GetFinalTimestampAfterEditionUseCaseTest {
    private val newYork = TimeZoneContext.System.get("America/New_York")
    private val saoPaulo = TimeZoneContext.System.get("America/Sao_Paulo")
    private val halfPastNine = 9.hours + 30.minutes

    @Test
    fun `GIVEN the day daylight saving starts WHEN editing to a time after the change THEN lands on that local time`() {
        // Given
        val springForward = LocalDate.parse("2026-03-08")

        // When
        val timestamp = finalTimestamp(
            timeZone = newYork,
            selectedLocalDate = springForward,
            eventDuration = halfPastNine,
        )

        // Then
        assertEquals(Instant.parse("2026-03-08T13:30:00Z").toEpochMilliseconds(), timestamp)
    }

    @Test
    fun `GIVEN the day daylight saving ends WHEN editing to a time after the change THEN lands on that local time`() {
        // Given
        val fallBack = LocalDate.parse("2026-11-01")

        // When
        val timestamp = finalTimestamp(
            timeZone = newYork,
            selectedLocalDate = fallBack,
            eventDuration = halfPastNine,
        )

        // Then
        assertEquals(Instant.parse("2026-11-01T14:30:00Z").toEpochMilliseconds(), timestamp)
    }

    @Test
    fun `GIVEN a day without a clock change WHEN editing to a time THEN lands on that local time`() {
        // Given
        val ordinaryDay = LocalDate.parse("2026-06-15")

        // When
        val timestamp = finalTimestamp(
            timeZone = newYork,
            selectedLocalDate = ordinaryDay,
            eventDuration = halfPastNine,
        )

        // Then
        assertEquals(Instant.parse("2026-06-15T13:30:00Z").toEpochMilliseconds(), timestamp)
    }

    @Test
    fun `GIVEN a day that starts after midnight WHEN editing only the date THEN lands on the start of that day`() {
        // Given
        val dayWithoutMidnight = LocalDate.parse("2018-11-04")

        // When
        val timestamp = finalTimestamp(
            timeZone = saoPaulo,
            selectedLocalDate = dayWithoutMidnight,
            eventDuration = Duration.ZERO,
        )

        // Then
        assertEquals(Instant.parse("2018-11-04T03:00:00Z").toEpochMilliseconds(), timestamp)
        assertEquals(dayWithoutMidnight.atStartOfDayIn(saoPaulo).toEpochMilliseconds(), timestamp)
    }

    private fun finalTimestamp(
        timeZone: TimeZone,
        selectedLocalDate: LocalDate,
        eventDuration: Duration,
    ): Long = GetFinalTimestampAfterEditionUseCase { timeZone }(
        selectedLocalDate = selectedLocalDate,
        eventDuration = eventDuration,
    )
}
