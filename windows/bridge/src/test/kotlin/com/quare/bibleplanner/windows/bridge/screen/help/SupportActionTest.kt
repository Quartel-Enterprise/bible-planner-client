package com.quare.bibleplanner.windows.bridge.screen.help

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class SupportActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf(
            SupportAction.Write(url = "mailto:support@example.com"),
            SupportAction.WhatsApp(url = "https://wa.me/5500000000000?text=Hi"),
            SupportAction.Copy(text = "support@example.com"),
        )

        // When
        val lines = actions.map { action -> Json.encodeToString(SupportAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("support-actions.jsonl"), lines)
    }
}
