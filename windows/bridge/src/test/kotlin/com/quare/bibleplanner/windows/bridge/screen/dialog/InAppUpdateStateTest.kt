package com.quare.bibleplanner.windows.bridge.screen.dialog

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class InAppUpdateStateTest {
    @Test
    fun `GIVEN an update with its version WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = InAppUpdateState(version = "2.18.0")

        // When
        val json = Json.encodeToString(InAppUpdateState.serializer(), state)

        // Then
        assertEquals(readContractLines("in-app-update-state.json").single(), json)
    }
}
