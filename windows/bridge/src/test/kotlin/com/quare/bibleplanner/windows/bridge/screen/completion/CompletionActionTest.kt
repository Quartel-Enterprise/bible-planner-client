package com.quare.bibleplanner.windows.bridge.screen.completion

import com.quare.bibleplanner.feature.dayreadingcomplete.presentation.model.DayReadingCompleteMessage
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class CompletionActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = DayReadingCompleteMessage.entries.map(CompletionAction::Notify) + CompletionAction.Dismiss

        // When
        val lines = actions.map { action -> Json.encodeToString(CompletionAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("completion-actions.jsonl"), lines)
    }
}
