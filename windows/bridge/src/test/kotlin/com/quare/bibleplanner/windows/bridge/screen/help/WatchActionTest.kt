package com.quare.bibleplanner.windows.bridge.screen.help

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class WatchActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf(
            WatchAction.Connected(deviceName = "A watch"),
        )

        // When
        val lines = actions.map { action -> Json.encodeToString(WatchAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("watch-actions.jsonl"), lines)
    }
}
