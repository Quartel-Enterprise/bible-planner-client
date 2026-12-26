package com.quare.bibleplanner.windows.bridge.screen.dialog

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ErrorActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf(ErrorAction.Failed)

        // When
        val lines = actions.map { action -> Json.encodeToString(ErrorAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("delete-progress-actions.jsonl"), lines)
    }
}
