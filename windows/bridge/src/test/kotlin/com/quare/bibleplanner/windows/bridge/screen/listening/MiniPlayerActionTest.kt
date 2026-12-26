package com.quare.bibleplanner.windows.bridge.screen.listening

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class MiniPlayerActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf(MiniPlayerAction.SleepTimerEnded)

        // When
        val lines = actions.map { action -> Json.encodeToString(MiniPlayerAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("mini-player-actions.jsonl"), lines)
    }
}
