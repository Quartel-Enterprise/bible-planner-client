package com.quare.bibleplanner.core.watchlink.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class WatchLinkApproveResponseDto(
    @SerialName("device_name") val deviceName: String,
)
