package com.quare.bibleplanner.core.date

import kotlinx.datetime.LocalDateTime
import java.util.TimeZone
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LocalDateTimeProviderImplTest {
    private val originalTimeZone = TimeZone.getDefault()
    private val timestamp = 1_800_007_200_000L

    @AfterTest
    fun tearDown() {
        TimeZone.setDefault(originalTimeZone)
    }

    @Test
    fun `GIVEN a provider created in one time zone WHEN the device moves to another THEN reads dates in the new one`() {
        // Given
        TimeZone.setDefault(TimeZone.getTimeZone("America/Sao_Paulo"))
        val provider = LocalDateTimeProviderImpl()
        val before = provider.getLocalDateTime(timestamp)

        // When
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))
        val after = provider.getLocalDateTime(timestamp)

        // Then
        assertEquals(
            expected = listOf(
                LocalDateTime.parse("2027-01-15T07:00"),
                LocalDateTime.parse("2027-01-15T19:00"),
            ),
            actual = listOf(before, after),
        )
    }
}
