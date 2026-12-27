package com.quare.bibleplanner.windows.bridge.screen.reminder

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ReadingReminderActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf(ReadingReminderAction.OpenSettings)

        // When
        val lines = actions.map { action -> Json.encodeToString(ReadingReminderAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("reading-reminder-actions.jsonl"), lines)
    }
}
