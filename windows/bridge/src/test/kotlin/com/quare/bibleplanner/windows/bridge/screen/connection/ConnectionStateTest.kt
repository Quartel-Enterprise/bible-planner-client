package com.quare.bibleplanner.windows.bridge.screen.connection

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ConnectionStateTest {
    @Test
    fun `GIVEN a notice WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = ConnectionState(
            cause = ConnectionCause.SlowNetwork,
            isSessionLost = true,
        )

        // When
        val json = Json.encodeToString(ConnectionState.serializer(), state)

        // Then
        assertEquals(readContractLines("connection-state.json").single(), json)
    }
}
