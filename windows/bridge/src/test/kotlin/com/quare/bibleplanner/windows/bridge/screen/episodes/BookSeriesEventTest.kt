package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BookSeriesEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("book-series-events.jsonl")

        // When
        val events = lines.map(::decode)

        // Then
        assertEquals(
            listOf(
                BookSeriesEvent.Open,
                BookSeriesEvent.Continue,
            ),
            events,
        )
    }

    private fun decode(line: String): BookSeriesEvent = Json.decodeFromString(BookSeriesEvent.serializer(), line)
}
