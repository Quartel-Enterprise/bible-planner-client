package com.quare.bibleplanner.windows.bridge.screen.donation

import com.quare.bibleplanner.feature.donation.presentation.DonationSection
import com.quare.bibleplanner.feature.donation.presentation.DonationType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface DonationEvent {
    // Why: says what the person sees, since a second click may come before the first one was answered.
    @Serializable
    @SerialName("setExpanded")
    data class SetExpanded(
        val section: DonationSection,
        val isExpanded: Boolean,
    ) : DonationEvent

    @Serializable
    @SerialName("openSponsors")
    data object OpenSponsors : DonationEvent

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
