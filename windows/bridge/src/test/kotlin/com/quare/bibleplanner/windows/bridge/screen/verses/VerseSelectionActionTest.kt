package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class VerseSelectionActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf(VerseSelectionAction.Copy(text = "A verse"))

        // When
        val lines = actions.map { action -> Json.encodeToString(VerseSelectionAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("verse-selection-actions.jsonl"), lines)
    }
}
