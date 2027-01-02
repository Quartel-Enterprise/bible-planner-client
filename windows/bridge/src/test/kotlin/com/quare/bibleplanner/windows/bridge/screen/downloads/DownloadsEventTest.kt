package com.quare.bibleplanner.windows.bridge.screen.downloads

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DownloadsEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("downloads-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(DownloadsEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                DownloadsEvent.OpenVersions(isSuccess = false),
                DownloadsEvent.OpenSeries(bookId = BookId.GEN),
            ),
            events,
        )
    }
}
