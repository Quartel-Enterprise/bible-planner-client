package com.quare.bibleplanner.windows.bridge.screen.editprofile

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class PhotoSourceStateTest {
    @Test
    fun `GIVEN a photo that can be replaced and removed WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = PhotoSourceState(
            name = "Ana",
            photoUrl = "https://example.com/ana.jpg",
            canUseProvider = true,
            canRemove = true,
        )

        // When
        val json = Json.encodeToString(PhotoSourceState.serializer(), state)

        // Then
        assertEquals(readContractLines("photo-source-state.json").single(), json)
    }
}
