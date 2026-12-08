package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class EpisodeAccessResponseDto(
    @SerialName("base_url") val baseUrl: String,
    @SerialName("grant") val grant: String,
    @SerialName("expires_at") val expiresAt: String,
)
