package com.quare.bibleplanner.core.date

import kotlinx.datetime.LocalDateTime
import java.util.TimeZone
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LocalDateTimeProviderImplTest {
    private val deviceTimeZone = TimeZone.getDefault()
    private val timestamp = 1_710_504_000_000L

    @AfterTest
    fun tearDown() {
        TimeZone.setDefault(deviceTimeZone)
    }

    @Test
    fun `GIVEN a time zone changed after creation WHEN converting a timestamp THEN reads it in the new zone`() {
        // Given
        TimeZone.setDefault(TimeZone.getTimeZone("America/Sao_Paulo"))
        val provider = LocalDateTimeProviderImpl()
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))

        // When
        val localDateTime = provider.getLocalDateTime(timestamp)

        // Then
        assertEquals(LocalDateTime.parse("2024-03-15T21:00"), localDateTime)
    }
}
