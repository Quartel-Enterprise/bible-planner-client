package com.quare.bibleplanner.windows.bridge.screen.donation

import com.quare.bibleplanner.feature.donation.presentation.DonationType
import kotlinx.serialization.Serializable

@Serializable
internal data class DonationAddressState(
    val type: DonationType,
    val address: String,
)
