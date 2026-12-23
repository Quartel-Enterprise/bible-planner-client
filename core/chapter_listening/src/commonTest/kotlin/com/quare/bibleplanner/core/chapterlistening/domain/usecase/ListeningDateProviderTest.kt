package com.quare.bibleplanner.core.chapterlistening.domain.usecase

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

internal class ListeningDateProviderTest {
    private lateinit var dateProvider: ListeningDateProvider

    @Test
    fun `GIVEN a device in Sao Paulo WHEN reading its offset THEN it is three hours behind UTC`() {
        // Given
        prepareScenario(timeZone = TimeZone.of("America/Sao_Paulo"))

        // When
        val offset = dateProvider.utcOffsetMinutes

        // Then
        assertEquals(-180, offset)
    }

    @Test
    fun `GIVEN a device in India WHEN reading its offset THEN it is five hours and a half ahead of UTC`() {
        // Given
        prepareScenario(timeZone = TimeZone.of("Asia/Kolkata"))

        // When
        val offset = dateProvider.utcOffsetMinutes

        // Then
        assertEquals(330, offset)
    }

    @Test
    fun `GIVEN a device in UTC WHEN reading its offset THEN it is zero`() {
        // Given
        prepareScenario(timeZone = TimeZone.UTC)

        // When
        val offset = dateProvider.utcOffsetMinutes

        // Then
        assertEquals(0, offset)
    }

    @Test
    fun `GIVEN an evening in Sao Paulo already tomorrow in UTC WHEN reading today THEN it is the local date`() {
        // Given
        prepareScenario(timeZone = TimeZone.of("America/Sao_Paulo"))

        // When
        val today = dateProvider.today

        // Then
        assertEquals(
            LocalDate(
                year = 2026,
                month = 12,
                day = 23,
            ),
            today,
        )
    }

    private fun prepareScenario(timeZone: TimeZone) {
        // Not a whole minute, as the clock of a device never is.
        val now = Instant.parse("2026-12-24T01:30:12.345Z")
        dateProvider = ListeningDateProvider(
            currentTimestampProvider = now::toEpochMilliseconds,
            localDateTimeProvider = { timestamp ->
                Instant.fromEpochMilliseconds(timestamp).toLocalDateTime(timeZone)
            },
        )
    }
}
