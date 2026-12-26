package com.quare.bibleplanner.windows.bridge.screen.help

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LinkActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf(
            LinkAction.OpenLink(url = "https://example.com"),
        )

        // When
        val lines = actions.map { action -> Json.encodeToString(LinkAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("link-actions.jsonl"), lines)
    }
}
