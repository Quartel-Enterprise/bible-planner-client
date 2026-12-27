package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DeleteColorActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf(DeleteColorAction.Deleted(keptHighlights = true))

        // When
        val lines = actions.map { action -> Json.encodeToString(DeleteColorAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("delete-color-actions.jsonl"), lines)
    }
}
