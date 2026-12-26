package com.quare.bibleplanner.windows.bridge.screen.signin

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LoginWarningStateTest {
    @Test
    fun `GIVEN a warning WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = LoginWarningState(reason = "preferences_theme")

        // When
        val json = Json.encodeToString(LoginWarningState.serializer(), state)

        // Then
        assertEquals(readContractLines("login-warning-state.json").single(), json)
    }
}
