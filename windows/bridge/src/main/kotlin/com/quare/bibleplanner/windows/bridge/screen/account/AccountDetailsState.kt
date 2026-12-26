package com.quare.bibleplanner.windows.bridge.screen.account

import kotlinx.serialization.Serializable

// Why: name, email and photoUrl are null while the profile loads, as info and devices are while they do.
@Serializable
internal data class AccountDetailsState(
    val name: String?,
    val email: String?,
    val photoUrl: String?,
    val info: AccountInfoState?,
    val devices: List<DeviceState>?,
    val isDevicesExpanded: Boolean,
)
