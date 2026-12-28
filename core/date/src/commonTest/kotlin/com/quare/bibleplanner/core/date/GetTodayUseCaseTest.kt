package com.quare.bibleplanner.core.date

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.asTimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

internal class GetTodayUseCaseTest {
    private lateinit var now: Instant
    private lateinit var timeZone: TimeZone
    private lateinit var getToday: GetTodayUseCase

    @Test
    fun `GIVEN a time zone already on the next day WHEN getting today THEN returns the local date`() {
        // Given
        prepareScenario(timeZone = UtcOffset(hours = 9).asTimeZone())

        // When
        val today = getToday()

        // Then
        assertEquals(LocalDate.parse("2026-03-11"), today)
    }

    @Test
    fun `GIVEN a time zone still on the same day WHEN getting today THEN returns the local date`() {
        // Given
        prepareScenario(timeZone = UtcOffset(hours = -3).asTimeZone())

        // When
        val today = getToday()

        // Then
        assertEquals(LocalDate.parse("2026-03-10"), today)
    }

    @Test
    fun `GIVEN a date already read WHEN getting today on another day THEN returns the new date`() {
        // Given
        prepareScenario(timeZone = TimeZone.UTC)
        getToday()
        now = Instant.parse("2026-03-14T08:00:00Z")

        // When
        val today = getToday()

        // Then
        assertEquals(LocalDate.parse("2026-03-14"), today)
    }

    @Test
    fun `GIVEN a date already read WHEN getting today in another time zone THEN returns the date there`() {
        // Given
        prepareScenario(timeZone = TimeZone.UTC)
        getToday()
        timeZone = UtcOffset(hours = 9).asTimeZone()

        // When
        val today = getToday()

        // Then
        assertEquals(LocalDate.parse("2026-03-11"), today)
    }

    private fun prepareScenario(timeZone: TimeZone) {
        now = Instant.parse("2026-03-10T20:00:00Z")
        this.timeZone = timeZone
        getToday = GetTodayUseCase(
            currentTimestampProvider = { now.toEpochMilliseconds() },
            localDateTimeProvider = { timestamp ->
                Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(this.timeZone)
            },
        )
    }
}
