package com.quare.bibleplanner.windows.bridge.screen.donation

import com.quare.bibleplanner.feature.donation.presentation.DonationSection
import com.quare.bibleplanner.feature.donation.presentation.DonationType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface DonationEvent {
    // Why: shows a way's addresses or hides them again, and opens GitHub's page.
    @Serializable
    @SerialName("toggle")
    data class Toggle(
        val section: DonationSection,
    ) : DonationEvent

    @Serializable
    @SerialName("copy")
    data class Copy(
        val address: DonationType,
    ) : DonationEvent

    @Serializable
    @SerialName("openPixQr")
    data object OpenPixQr : DonationEvent

    @Serializable
    @SerialName("close")
    data object Close : DonationEvent
}
