package com.quare.bibleplanner.core.watchlink.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class WatchLinkStartRequestDto(
    @SerialName("device_name") val deviceName: String,
    @SerialName("platform") val platform: String,
)
