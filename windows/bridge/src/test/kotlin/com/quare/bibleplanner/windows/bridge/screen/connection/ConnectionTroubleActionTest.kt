package com.quare.bibleplanner.windows.bridge.screen.connection

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ConnectionTroubleActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf<ConnectionTroubleAction>(ConnectionTroubleAction.OpenFix(ConnectionCause.WrongClock))

        // When
        val lines = actions.map { action -> Json.encodeToString(ConnectionTroubleAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("connection-trouble-actions.jsonl"), lines)
    }
}
