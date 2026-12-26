package com.quare.bibleplanner.windows.bridge.screen.versions

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class PendingUpdatesStateTest {
    @Test
    fun `GIVEN a version with an update WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = PendingUpdatesState(
            versions = listOf(
                PendingUpdateState(
                    id = "NVI",
                    name = "A version",
                    sizeInBytes = 4_300_000,
                    isSelected = true,
                ),
            ),
        )

        // When
        val json = Json.encodeToString(PendingUpdatesState.serializer(), state)

        // Then
        assertEquals(readContractLines("pending-bible-updates-state.json").single(), json)
    }
}
