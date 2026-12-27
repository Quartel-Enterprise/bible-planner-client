package com.quare.bibleplanner.windows.bridge.screen.paywall

import com.quare.bibleplanner.feature.paywall.domain.model.SubscriptionPlanType
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallLegalLink
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class PaywallEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("paywall-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(PaywallEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                PaywallEvent.SelectPlan(plan = SubscriptionPlanType.Monthly),
                PaywallEvent.Subscribe,
                PaywallEvent.ReopenCheckout,
                PaywallEvent.Restore,
                PaywallEvent.Retry,
                PaywallEvent.OpenLegal(link = PaywallLegalLink.PRIVACY_POLICY),
                PaywallEvent.Back,
            ),
            events,
        )
    }
}
