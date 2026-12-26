package com.quare.bibleplanner.windows.bridge.screen.dialog

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class StartDateEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("start-date-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(StartDateEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                StartDateEvent.Save(
                    LocalDate(
                        year = 2026,
                        month = Month.DECEMBER,
                        day = 25,
                    ),
                ),
                StartDateEvent.Cancel,
            ),
            events,
        )
    }
}
