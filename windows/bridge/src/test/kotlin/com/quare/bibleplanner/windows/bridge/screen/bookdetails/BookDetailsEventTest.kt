package com.quare.bibleplanner.windows.bridge.screen.bookdetails

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BookDetailsEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event`() {
        // Given
        val lines = readContractLines("book-details-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(BookDetailsEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                BookDetailsEvent.ToggleFavorite,
                BookDetailsEvent.ToggleSynopsis,
                BookDetailsEvent.ToggleAllChapters,
                BookDetailsEvent.ConfirmUnmarkAll,
                BookDetailsEvent.DismissUnmarkAll,
                BookDetailsEvent.Back,
                BookDetailsEvent.OpenChapter(chapterNumber = 3),
                BookDetailsEvent.OpenCoverPassage(reference = "1:10–14"),
                BookDetailsEvent.EndFinale,
                BookDetailsEvent.FailCover,
                BookDetailsEvent.ReplayFinale,
            ),
            events,
        )
    }
}
