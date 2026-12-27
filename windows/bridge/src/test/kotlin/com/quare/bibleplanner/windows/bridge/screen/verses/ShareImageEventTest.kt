package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.core.model.font.ShareCardFont
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ShareImageEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("share-image-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(ShareImageEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                ShareImageEvent.SelectBackground(key = "VIOLET"),
                ShareImageEvent.SelectFont(font = ShareCardFont.DM_SERIF),
                ShareImageEvent.ToggleStreak,
                ShareImageEvent.ToggleWatermark,
                ShareImageEvent.ToggleCustomColor,
                ShareImageEvent.ChangeCustomColor(
                    hue = 200,
                    lightness = 50,
                ),
                ShareImageEvent.OpenPhotos,
                ShareImageEvent.PickPhoto(path = "C:/photo.jpg"),
                ShareImageEvent.FailPhoto,
                ShareImageEvent.Shared,
                ShareImageEvent.Saved,
                ShareImageEvent.Dismiss,
            ),
            events,
        )
    }
}
