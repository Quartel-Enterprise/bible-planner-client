package com.quare.bibleplanner.windows.bridge.screen.donation

import com.quare.bibleplanner.feature.donation.presentation.DonationSection
import com.quare.bibleplanner.feature.donation.presentation.DonationType
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DonationStateTest {
    @Test
    fun `GIVEN the donations with an address copied WHEN encoding them THEN writes the names the app reads`() {
        // Given
        val state = DonationState(
            sections = listOf(
                DonationSectionState(
                    kind = DonationSection.PIX,
                    isExpanded = true,
                    addresses = listOf(
                        DonationAddressState(
                            type = DonationType.PIX,
                            address = "a-key",
                        ),
                    ),
                ),
                DonationSectionState(
                    kind = DonationSection.GITHUB,
                    isExpanded = false,
                    addresses = emptyList(),
                ),
            ),
            copied = DonationType.PIX,
        )

        // When
        val json = Json.encodeToString(DonationState.serializer(), state)

        // Then
        assertEquals(readContractLines("donation-state.json").single(), json)
    }
}
