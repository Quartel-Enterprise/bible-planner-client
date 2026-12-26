package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ShareVerseEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("share-verse-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(ShareVerseEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                ShareVerseEvent.ShareText,
                ShareVerseEvent.ShareImage,
                ShareVerseEvent.Dismiss,
            ),
            events,
        )
    }
}
