package com.quare.bibleplanner.windows.bridge.screen.paywall

import com.quare.bibleplanner.feature.paywall.domain.model.SubscriptionPlanType
import com.quare.bibleplanner.feature.paywall.presentation.model.PaywallBillingOperation
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class PaywallStateTest {
    @Test
    fun `GIVEN a paywall with its plans WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = PaywallState(
            content = PaywallContent.Loaded,
            plans = listOf(
                PaywallPlanState(
                    type = SubscriptionPlanType.Annual,
                    price = "$29.99",
                    savePercentage = 37,
                    isSelected = true,
                ),
                PaywallPlanState(
                    type = SubscriptionPlanType.Monthly,
                    price = "$3.99",
                    savePercentage = null,
                    isSelected = false,
                ),
            ),
            features = PaywallFeatureKind.entries,
            maxFreeNotes = 3,
            operation = PaywallBillingOperation.PURCHASE,
            storeName = "Stripe",
        )

        // When
        val json = Json.encodeToString(PaywallState.serializer(), state)

        // Then
        assertEquals(readContractLines("paywall-state.json").single(), json)
    }
}
