package com.quare.bibleplanner.core.watchlink.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class WatchLinkStartResponseDto(
    @SerialName("code") val code: String,
    @SerialName("poll_token") val pollToken: String,
    @SerialName("expires_in_seconds") val expiresInSeconds: Int,
    @SerialName("poll_interval_seconds") val pollIntervalSeconds: Int,
)
