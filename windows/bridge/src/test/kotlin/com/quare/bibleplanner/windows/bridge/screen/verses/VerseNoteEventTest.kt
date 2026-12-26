package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class VerseNoteEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("verse-note-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(VerseNoteEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                VerseNoteEvent.ChangeText(text = "A note"),
                VerseNoteEvent.Save,
                VerseNoteEvent.Delete,
                VerseNoteEvent.ConfirmDelete,
                VerseNoteEvent.CancelDelete,
                VerseNoteEvent.Dismiss,
            ),
            events,
        )
    }
}
