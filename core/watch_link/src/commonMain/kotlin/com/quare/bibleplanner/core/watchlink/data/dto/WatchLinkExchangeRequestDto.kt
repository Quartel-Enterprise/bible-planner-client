package com.quare.bibleplanner.core.watchlink.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class WatchLinkExchangeRequestDto(
    @SerialName("poll_token") val pollToken: String,
)
