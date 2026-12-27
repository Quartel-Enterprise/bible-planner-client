package com.quare.bibleplanner.windows.bridge.screen.subscription

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class SubscriptionEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event`() {
        // Given
        val lines = readContractLines("subscription-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(SubscriptionEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                SubscriptionEvent.Manage,
                SubscriptionEvent.SwitchPlan,
                SubscriptionEvent.ConfirmSwitch,
                SubscriptionEvent.CancelSubscription,
                SubscriptionEvent.ConfirmCancel,
                SubscriptionEvent.KeepPro,
                SubscriptionEvent.DismissDialog,
                SubscriptionEvent.SeePro,
                SubscriptionEvent.Back,
            ),
            events,
        )
    }
}
