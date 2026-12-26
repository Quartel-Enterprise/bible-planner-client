package com.quare.bibleplanner.windows.bridge.screen.editprofile

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class CropPhotoStateTest {
    @Test
    fun `GIVEN a photo moved and turned and mirrored WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = CropPhotoState(
            path = "C:/photo.jpg",
            width = 800,
            height = 600,
            zoom = 1.5f,
            minZoom = 1f,
            maxZoom = 3f,
            offsetX = 10.5f,
            offsetY = -4f,
            rotation = 90,
            scaleX = -1f,
            scaleY = 1f,
        )

        // When
        val json = Json.encodeToString(CropPhotoState.serializer(), state)

        // Then
        assertEquals(readContractLines("crop-photo-state.json").single(), json)
    }
}
