package com.quare.bibleplanner.windows.bridge.screen.editprofile

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EditNameStateTest {
    @Test
    fun `GIVEN a loaded name WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = EditNameState(
            isLoaded = true,
            name = "Ana",
        )

        // When
        val json = Json.encodeToString(EditNameState.serializer(), state)

        // Then
        assertEquals(readContractLines("edit-name-state.json").single(), json)
    }
}
