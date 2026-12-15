package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

// Why: each series is decoded on its own, so one published with a missing field hides only its book.
@Serializable
internal data class CatalogResponseDto(
    @SerialName("catalog") val catalog: List<JsonElement>,
    @SerialName("media_base_url") val mediaBaseUrl: String?,
)
