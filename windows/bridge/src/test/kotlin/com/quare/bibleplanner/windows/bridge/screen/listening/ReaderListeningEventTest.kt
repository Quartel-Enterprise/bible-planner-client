package com.quare.bibleplanner.windows.bridge.screen.listening

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ReaderListeningEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("reader-listening-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(ReaderListeningEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                ReaderListeningEvent.Listen(
                    bookId = BookId.GEN,
                    chapterNumber = 3,
                ),
                ReaderListeningEvent.DismissFinished,
            ),
            events,
        )
    }
}
