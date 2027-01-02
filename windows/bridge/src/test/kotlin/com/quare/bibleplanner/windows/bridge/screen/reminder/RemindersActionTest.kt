package com.quare.bibleplanner.windows.bridge.screen.reminder

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class RemindersActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf(RemindersAction.Answered)

        // When
        val lines = actions.map { action -> Json.encodeToString(RemindersAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("reminders-actions.jsonl"), lines)
    }
}
