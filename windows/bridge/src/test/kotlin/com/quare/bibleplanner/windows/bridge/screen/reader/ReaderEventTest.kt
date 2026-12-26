package com.quare.bibleplanner.windows.bridge.screen.reader

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ReaderEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("reader-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(ReaderEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                ReaderEvent.Back,
                ReaderEvent.Retry,
                ReaderEvent.ToggleRead(
                    bookId = BookId.GEN,
                    chapterNumber = 2,
                ),
                ReaderEvent.OpenPrevious,
                ReaderEvent.OpenNext,
                ReaderEvent.OpenAppearance,
                ReaderEvent.OpenVersions,
                ReaderEvent.Download,
                ReaderEvent.ShowChapter(
                    bookId = BookId.GEN,
                    chapterNumber = 2,
                ),
                ReaderEvent.ReachStart,
                ReaderEvent.ReachEnd,
                ReaderEvent.FinishFocus,
            ),
            events,
        )
    }
}
