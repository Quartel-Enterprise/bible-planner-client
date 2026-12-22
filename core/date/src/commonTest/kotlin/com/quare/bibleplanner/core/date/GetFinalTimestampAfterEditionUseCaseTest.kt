package com.quare.bibleplanner.core.date

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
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
    private lateinit var getFinalTimestampAfterEdition: GetFinalTimestampAfterEditionUseCase

    @Test
    fun `GIVEN the day daylight saving starts WHEN editing to a time after the change THEN lands on that local time`() {
        // Given
        prepareScenario(timeZoneProvider = { newYork })
        val springForward = LocalDate.parse("2026-03-08")

        // When
        val timestamp = getFinalTimestampAfterEdition(
            selectedLocalDate = springForward,
            eventDuration = halfPastNine,
        )

        // Then
        assertEquals(Instant.parse("2026-03-08T13:30:00Z").toEpochMilliseconds(), timestamp)
    }

    @Test
    fun `GIVEN the day daylight saving ends WHEN editing to a time after the change THEN lands on that local time`() {
        // Given
        prepareScenario(timeZoneProvider = { newYork })
        val fallBack = LocalDate.parse("2026-11-01")

        // When
        val timestamp = getFinalTimestampAfterEdition(
            selectedLocalDate = fallBack,
            eventDuration = halfPastNine,
        )

        // Then
        assertEquals(Instant.parse("2026-11-01T14:30:00Z").toEpochMilliseconds(), timestamp)
    }

    @Test
    fun `GIVEN a day without a clock change WHEN editing to a time THEN lands on that local time`() {
        // Given
        prepareScenario(timeZoneProvider = { newYork })
        val ordinaryDay = LocalDate.parse("2026-06-15")

        // When
        val timestamp = getFinalTimestampAfterEdition(
            selectedLocalDate = ordinaryDay,
            eventDuration = halfPastNine,
        )

        // Then
        assertEquals(Instant.parse("2026-06-15T13:30:00Z").toEpochMilliseconds(), timestamp)
    }

    @Test
    fun `GIVEN a day that starts after midnight WHEN editing only the date THEN lands on the start of that day`() {
        // Given
        prepareScenario(timeZoneProvider = { saoPaulo })
        val dayWithoutMidnight = LocalDate.parse("2018-11-04")

        // When
        val timestamp = getFinalTimestampAfterEdition(
            selectedLocalDate = dayWithoutMidnight,
            eventDuration = Duration.ZERO,
        )

        // Then
        assertEquals(Instant.parse("2018-11-04T03:00:00Z").toEpochMilliseconds(), timestamp)
        assertEquals(dayWithoutMidnight.atStartOfDayIn(saoPaulo).toEpochMilliseconds(), timestamp)
    }

    @Test
    fun `GIVEN the time zone of the device WHEN editing to a time THEN lands on that local time`() {
        // Given
        prepareScenario(timeZoneProvider = SystemTimeZoneProvider())
        val ordinaryDay = LocalDate.parse("2024-03-15")

        // When
        val timestamp = getFinalTimestampAfterEdition(
            selectedLocalDate = ordinaryDay,
            eventDuration = halfPastNine,
        )

        // Then
        assertEquals(
            LocalDateTime.parse("2024-03-15T09:30"),
            LocalDateTimeProviderImpl().getLocalDateTime(timestamp),
        )
    }

    @Test
    fun `GIVEN the time zone of the device WHEN editing only the date THEN lands on the start of that day`() {
        // Given
        prepareScenario(timeZoneProvider = SystemTimeZoneProvider())
        val ordinaryDay = LocalDate.parse("2024-03-15")

        // When
        val timestamp = getFinalTimestampAfterEdition(selectedLocalDate = ordinaryDay)

        // Then
        assertEquals(ordinaryDay.atStartOfDayIn(systemTimeZone).toEpochMilliseconds(), timestamp)
    }

    private fun prepareScenario(timeZoneProvider: TimeZoneProvider) {
        getFinalTimestampAfterEdition = GetFinalTimestampAfterEditionUseCase(timeZoneProvider)
    }
}
