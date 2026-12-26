package com.quare.bibleplanner.windows.bridge.screen.study

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DayStudyEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("day-study-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(DayStudyEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf<DayStudyEvent>(
                DayStudyEvent.Open,
                DayStudyEvent.Retry,
                DayStudyEvent.Back,
                DayStudyEvent.AskAi,
            ),
            events,
        )
    }
}
