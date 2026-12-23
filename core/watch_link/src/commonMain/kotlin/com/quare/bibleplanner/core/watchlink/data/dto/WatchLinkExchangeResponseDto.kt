package com.quare.bibleplanner.core.watchlink.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class WatchLinkExchangeResponseDto(
    @SerialName("token_hash") val tokenHash: String?,
)
