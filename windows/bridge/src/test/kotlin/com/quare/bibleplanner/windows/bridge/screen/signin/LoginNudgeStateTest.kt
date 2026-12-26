package com.quare.bibleplanner.windows.bridge.screen.signin

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LoginNudgeStateTest {
    @Test
    fun `GIVEN a nudge not to show again WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = LoginNudgeState(isDontShowAgainOn = true)

        // When
        val json = Json.encodeToString(LoginNudgeState.serializer(), state)

        // Then
        assertEquals(readContractLines("login-nudge-state.json").single(), json)
    }
}
