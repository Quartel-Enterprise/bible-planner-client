package com.quare.bibleplanner.core.date

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

internal class LocalDateTimeConversionsTest {
    private val date = LocalDate(
        year = 2024,
        month = 3,
        day = 15,
    )
    private val newYork = getTimeZone("America/New_York")

    @Test
    fun `GIVEN a timestamp WHEN converting it to local date time THEN converts back to the same instant`() {
        // Given
        val timestamp = 1_710_504_000_000L

        // When
        val localDateTime = LocalDateTimeProviderImpl().getLocalDateTime(timestamp)

        // Then
        assertEquals(timestamp, localDateTime.toTimestampIn(getSystemTimeZone()))
    }

    @Test
    fun `GIVEN a local date time WHEN keeping only the date THEN drops the time`() {
        // Given
        val localDateTime = LocalDateTime(
            date = date,
            time = LocalTime(
                hour = 23,
                minute = 59,
            ),
        )

        // When
        val result = localDateTime.toLocalDate()

        // Then
        assertEquals(date, result)
    }

    @Test
    fun `GIVEN a date WHEN converting it to a UTC timestamp THEN points to its UTC midnight`() {
        // Given
        val selectedDate = date

        // When
        val timestamp = selectedDate.toTimestampUTC()

        // Then
        assertEquals(1_710_460_800_000L, timestamp)
    }

    @Test
    fun `GIVEN an edited date and time WHEN computing the final timestamp THEN lands on that local time`() {
        // Given
        val eventDuration = 9.hours + 30.minutes

        // When
        val timestamp = GetFinalTimestampAfterEditionUseCase()(
            selectedLocalDate = date,
            eventDuration = eventDuration,
        )

        // Then
        assertEquals(
            LocalDateTime(
                date = date,
                time = LocalTime(
                    hour = 9,
                    minute = 30,
                ),
            ),
            LocalDateTimeProviderImpl().getLocalDateTime(timestamp),
        )
    }

    @Test
    fun `GIVEN only an edited date WHEN computing the final timestamp THEN lands on its local midnight`() {
        // Given
        val getFinalTimestampAfterEdition = GetFinalTimestampAfterEditionUseCase()

        // When
        val timestamp = getFinalTimestampAfterEdition(selectedLocalDate = date)

        // Then
        assertEquals(
            LocalDateTime(
                date = date,
                time = LocalTime(
                    hour = 0,
                    minute = 0,
                ),
            ),
            LocalDateTimeProviderImpl().getLocalDateTime(timestamp),
        )
    }

    @Test
    fun `GIVEN a time skipped by daylight saving WHEN converting it to a timestamp THEN moves it past the gap`() {
        // Given
        val skipped = LocalDateTime.parse("2026-03-08T02:30")

        // When
        val timestamp = skipped.toTimestampIn(newYork)

        // Then
        assertEquals(Instant.parse("2026-03-08T07:30:00Z").toEpochMilliseconds(), timestamp)
    }

    @Test
    fun `GIVEN a time repeated by daylight saving WHEN converting it to a timestamp THEN takes the first one`() {
        // Given
        val repeated = LocalDateTime.parse("2026-11-01T01:30")

        // When
        val timestamp = repeated.toTimestampIn(newYork)

        // Then
        assertEquals(Instant.parse("2026-11-01T05:30:00Z").toEpochMilliseconds(), timestamp)
    }

    @Test
    fun `GIVEN a time zone WHEN reading its id THEN is the id it was asked by`() {
        // Given
        val id = "America/New_York"

        // When
        val timeZone = getTimeZone(id)

        // Then
        assertEquals(id, timeZone.id)
    }
}
