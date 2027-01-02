package com.quare.bibleplanner.windows.bridge.screen.connection

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ConnectionActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf<ConnectionAction>(ConnectionAction.Fixed(watch = 3))

        // When
        val lines = actions.map { action -> Json.encodeToString(ConnectionAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("connection-actions.jsonl"), lines)
    }
}
