package com.quare.bibleplanner.windows.bridge.screen.editprofile

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class PhotoSourceEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("photo-source-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(PhotoSourceEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf<PhotoSourceEvent>(
                PhotoSourceEvent.UseProvider,
                PhotoSourceEvent.Remove,
                PhotoSourceEvent.OpenPicker,
                PhotoSourceEvent.Pick(path = "C:/photo.jpg"),
                PhotoSourceEvent.Close,
            ),
            events,
        )
    }
}
