package com.quare.bibleplanner.windows.bridge.screen.versions

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DeleteVersionStateTest {
    @Test
    fun `GIVEN a deletion that runs WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = DeleteVersionState(isDeleting = true)

        // When
        val json = Json.encodeToString(DeleteVersionState.serializer(), state)

        // Then
        assertEquals(readContractLines("delete-version-state.json").single(), json)
    }
}
