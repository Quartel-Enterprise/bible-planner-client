package com.quare.bibleplanner.windows.bridge.screen.account

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class RenameDeviceStateTest {
    @Test
    fun `GIVEN a device being renamed WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = RenameDeviceState(name = "PC")

        // When
        val json = Json.encodeToString(RenameDeviceState.serializer(), state)

        // Then
        assertEquals(readContractLines("rename-device-state.json").single(), json)
    }
}
