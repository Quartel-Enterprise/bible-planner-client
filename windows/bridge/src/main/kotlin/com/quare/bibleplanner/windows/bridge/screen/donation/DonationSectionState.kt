package com.quare.bibleplanner.windows.bridge.screen.donation

import com.quare.bibleplanner.feature.donation.presentation.DonationSection
import kotlinx.serialization.Serializable

// Why: addresses is empty for GitHub, whose page opens instead.
@Serializable
internal data class DonationSectionState(
    val kind: DonationSection,
    val isExpanded: Boolean,
    val addresses: List<DonationAddressState>,
)
