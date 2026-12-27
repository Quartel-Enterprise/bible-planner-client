package com.quare.bibleplanner.windows.bridge.screen.donation

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DonationActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf(
            DonationAction.Copy(text = "a-key"),
            DonationAction.OpenLink(url = "https://example.com"),
        )

        // When
        val lines = actions.map { action -> Json.encodeToString(DonationAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("donation-actions.jsonl"), lines)
    }
}
