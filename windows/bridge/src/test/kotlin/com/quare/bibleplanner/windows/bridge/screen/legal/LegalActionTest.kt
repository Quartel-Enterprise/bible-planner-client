package com.quare.bibleplanner.windows.bridge.screen.legal

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LegalActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf(
            LegalAction.OpenLink(url = "https://example.com"),
            LegalAction.ScrollTo(block = 2),
            LegalAction.ScrollTo(block = null),
        )

        // When
        val lines = actions.map { action -> Json.encodeToString(LegalAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("legal-actions.jsonl"), lines)
    }
}
