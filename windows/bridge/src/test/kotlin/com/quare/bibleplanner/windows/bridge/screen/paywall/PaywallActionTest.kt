package com.quare.bibleplanner.windows.bridge.screen.paywall

import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallError
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class PaywallActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf(
            PaywallAction.OpenLink(url = "https://example.com/checkout"),
            PaywallAction.ShowError(
                error = PaywallError.BROWSER_CHECKOUT_NOT_CONFIRMED,
                storeName = "Stripe",
            ),
        )

        // When
        val lines = actions.map { action -> Json.encodeToString(PaywallAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("paywall-actions.jsonl"), lines)
    }
}
