package com.quare.bibleplanner.windows.bridge.screen.account

import kotlinx.serialization.Serializable

// Why: isLoading tells an account still loading from one that is gone, since neither has anything else to show.
@Serializable
internal data class AccountDetailsState(
    val isLoading: Boolean,
    val name: String?,
    val email: String?,
    val photoUrl: String?,
    val info: AccountInfoState?,
    val devices: List<DeviceState>?,
    val isDevicesExpanded: Boolean,
)
