package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class SeriesEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("series-events.jsonl")

        // When
        val events = lines.map(::decode)

        // Then
        assertEquals(
            listOf(
                SeriesEvent.OpenEpisode(2),
                SeriesEvent.Continue,
                SeriesEvent.SetFinished(
                    episodeNumber = 2,
                    isFinished = true,
                ),
                SeriesEvent.Download(2),
                SeriesEvent.CancelDownload(2),
                SeriesEvent.DeleteDownload(2),
                SeriesEvent.Celebrated(4),
                SeriesEvent.Retry,
                SeriesEvent.Back,
                SeriesEvent.DeleteListedDownload(
                    bookId = BookId.EXO,
                    episodeNumber = 3,
                    language = "pt-BR",
                ),
                SeriesEvent.DeleteAllDownloads,
                SeriesEvent.OpenDownloads,
            ),
            events,
        )
    }

    private fun decode(line: String): SeriesEvent = Json.decodeFromString(SeriesEvent.serializer(), line)
}
