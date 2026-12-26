package com.quare.bibleplanner.windows.bridge.screen.account

import com.quare.bibleplanner.core.devices.domain.model.DeviceFormFactor
import kotlinx.serialization.Serializable

// Why: location is null when it isn't known.
@Serializable
internal data class DeviceState(
    val id: String,
    val name: String,
    val formFactor: DeviceFormFactor,
    val isCurrent: Boolean,
    val location: String?,
    val lastActive: RelativeTimeState,
    val isSigningOut: Boolean,
)
