package com.quare.bibleplanner.windows.bridge.screen.day

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DayActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf(
            DayAction.Message("NOTHING_TO_DELETE"),
            DayAction.Text("Something went wrong"),
            DayAction.ClearFocus,
        )

        // When
        val lines = actions.map { action -> Json.encodeToString(DayAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("day-actions.jsonl"), lines)
    }
}
