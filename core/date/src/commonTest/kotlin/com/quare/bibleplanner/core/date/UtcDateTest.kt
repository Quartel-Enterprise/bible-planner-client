package com.quare.bibleplanner.core.date

import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days

internal class UtcDateTest {
    private val date = LocalDate(
        year = 2026,
        month = Month.DECEMBER,
        day = 25,
    )

    @Test
    fun `GIVEN the first and last millisecond of a UTC day WHEN reading the date THEN gets that day`() {
        // Given
        val midnight = date.toTimestampUTC()
        val lastMillisecond = midnight + 1.days.inWholeMilliseconds - 1

        // When
        val dates = listOf(midnight, lastMillisecond).map(Long::toUtcDate)

        // Then
        assertEquals(listOf(date, date), dates)
    }
}
