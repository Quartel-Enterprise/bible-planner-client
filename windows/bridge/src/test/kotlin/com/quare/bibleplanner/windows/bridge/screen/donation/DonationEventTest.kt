package com.quare.bibleplanner.windows.bridge.screen.donation

import com.quare.bibleplanner.feature.donation.presentation.DonationSection
import com.quare.bibleplanner.feature.donation.presentation.DonationType
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DonationEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("donation-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(DonationEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                DonationEvent.SetExpanded(
                    section = DonationSection.BITCOIN,
                    isExpanded = true,
                ),
                DonationEvent.OpenSponsors,
                DonationEvent.Copy(address = DonationType.BTC_LIGHTNING),
                DonationEvent.OpenPixQr,
                DonationEvent.Close,
            ),
            events,
        )
    }
}
