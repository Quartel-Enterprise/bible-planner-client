package com.quare.bibleplanner.windows.bridge.screen.donation

import com.quare.bibleplanner.feature.donation.presentation.DonationType
import kotlinx.serialization.Serializable

// Why: copied is the address copied last, null for none.
@Serializable
internal data class DonationState(
    val sections: List<DonationSectionState>,
    val copied: DonationType?,
)
