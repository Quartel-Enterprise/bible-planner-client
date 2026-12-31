package com.quare.bibleplanner.windows.bridge.screen.subscription

import com.quare.bibleplanner.core.provider.billing.domain.model.ProPlanType
import com.quare.bibleplanner.core.provider.billing.domain.model.PurchaseStore
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.ProPerk
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionDetailsDialog
import com.quare.bibleplanner.feature.subscriptiondetails.presentation.model.SubscriptionManagement
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class SubscriptionStateTest {
    @Test
    fun `GIVEN a loaded subscription WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = SubscriptionState(
            content = SubscriptionContent.Loaded,
            loaded = LoadedSubscriptionState(
                plan = ProPlanType.MONTHLY,
                purchaseDate = LocalDate.parse("2026-12-01"),
                expirationDate = LocalDate.parse("2027-01-01"),
                isEndless = false,
                willRenew = true,
                store = PurchaseStore.WEB,
                management = SubscriptionManagement.PORTAL,
                hasManagePage = true,
                planSwitch = PlanSwitchState(
                    target = ProPlanType.ANNUAL,
                    price = "$29.99",
                    savingsPercent = 37,
                ),
                isOffline = false,
                dialog = SubscriptionDetailsDialog.CONFIRM_PLAN_SWITCH,
            ),
            perks = ProPerk.entries,
        )

        // When
        val json = Json.encodeToString(SubscriptionState.serializer(), state)

        // Then
        assertEquals(readContractLines("subscription-state.json").single(), json)
    }
}
