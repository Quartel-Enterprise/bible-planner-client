package com.quare.bibleplanner.windows.bridge.screen.annotations

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class AnnotationsActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf(AnnotationsAction.Removed)

        // When
        val lines = actions.map { action -> Json.encodeToString(AnnotationsAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("annotations-actions.jsonl"), lines)
    }
}
