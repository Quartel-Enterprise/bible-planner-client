package com.quare.bibleplanner.windows.bridge.screen.editprofile

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class CropPhotoEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("crop-photo-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(CropPhotoEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf<CropPhotoEvent>(
                CropPhotoEvent.Measure(circleDiameter = 320f),
                CropPhotoEvent.Move(
                    x = 3.5f,
                    y = -2f,
                    zoomChange = 1f,
                ),
                CropPhotoEvent.Zoom(zoom = 2.5f),
                CropPhotoEvent.FlipHorizontal,
                CropPhotoEvent.FlipVertical,
                CropPhotoEvent.Rotate,
                CropPhotoEvent.FailToDecode,
                CropPhotoEvent.Confirm,
                CropPhotoEvent.Cancel,
            ),
            events,
        )
    }
}
