package com.quare.bibleplanner.windows.bridge.screen.dialog

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DeleteProgressStateTest {
    @Test
    fun `GIVEN the question of a deletion WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = DeleteProgressState(
            status = DeleteProgressStatus.Asking,
            isSignedIn = true,
        )

        // When
        val json = Json.encodeToString(DeleteProgressState.serializer(), state)

        // Then
        assertEquals(readContractLines("delete-progress-state.json").single(), json)
    }
}
