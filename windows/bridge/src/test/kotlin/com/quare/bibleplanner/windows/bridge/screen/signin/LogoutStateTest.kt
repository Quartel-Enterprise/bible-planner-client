package com.quare.bibleplanner.windows.bridge.screen.signin

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LogoutStateTest {
    @Test
    fun `GIVEN a logout that syncs WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = LogoutState(status = LogoutStatus.Syncing)

        // When
        val json = Json.encodeToString(LogoutState.serializer(), state)

        // Then
        assertEquals(readContractLines("logout-state.json").single(), json)
    }
}
