package com.quare.bibleplanner.windows.bridge.screen.signin

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LoginNudgeEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("login-nudge-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(LoginNudgeEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                LoginNudgeEvent.Login,
                LoginNudgeEvent.Dismiss,
                LoginNudgeEvent.SetDontShowAgain(isOn = true),
            ),
            events,
        )
    }
}
