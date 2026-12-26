package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class VerseSelectionEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("verse-selection-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(VerseSelectionEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                VerseSelectionEvent.Close,
                VerseSelectionEvent.SelectWholeVerses,
                VerseSelectionEvent.Highlight(colorKey = "yellow"),
                VerseSelectionEvent.ToggleSaved,
                VerseSelectionEvent.OpenNote,
                VerseSelectionEvent.Share,
                VerseSelectionEvent.Copy,
            ),
            events,
        )
    }
}
