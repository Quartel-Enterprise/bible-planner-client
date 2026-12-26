package com.quare.bibleplanner.windows.bridge.screen.readingplan

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ReadingPlanActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf(ReadingPlanAction.NoProgressToDelete)

        // When
        val lines = actions.map { action -> Json.encodeToString(ReadingPlanAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("reading-plan-actions.jsonl"), lines)
    }
}
