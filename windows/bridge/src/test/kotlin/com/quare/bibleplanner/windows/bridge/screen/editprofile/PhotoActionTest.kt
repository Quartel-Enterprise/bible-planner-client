package com.quare.bibleplanner.windows.bridge.screen.editprofile

import com.quare.bibleplanner.feature.editprofile.presentation.model.EditProfileMessage
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class PhotoActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf<PhotoAction>(
            PhotoAction.Notify(message = EditProfileMessage.PHOTO_REMOVED),
        )

        // When
        val lines = actions.map { action -> Json.encodeToString(PhotoAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("photo-actions.jsonl"), lines)
    }
}
