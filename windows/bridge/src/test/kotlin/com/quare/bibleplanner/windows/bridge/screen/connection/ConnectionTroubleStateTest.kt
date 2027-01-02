package com.quare.bibleplanner.windows.bridge.screen.connection

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ConnectionTroubleStateTest {
    @Test
    fun `GIVEN a trouble page WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = ConnectionTroubleState(
            cause = ConnectionCause.Unconfirmed,
            isSignedIn = true,
            lastAttemptAtMillis = 1_790_000_000_000,
            isRetrying = true,
        )

        // When
        val json = Json.encodeToString(ConnectionTroubleState.serializer(), state)

        // Then
        assertEquals(readContractLines("connection-trouble-state.json").single(), json)
    }
}
