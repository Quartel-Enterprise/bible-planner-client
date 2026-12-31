package com.quare.bibleplanner.core.covers.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class CoversAccessResponseDto(
    @SerialName("base_url") val baseUrl: String,
    @SerialName("grant") val grant: String?,
    @SerialName("expires_at") val expiresAt: String?,
)
