package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class CatalogResponseDto(
    @SerialName("catalog") val catalog: List<SeriesDto>,
)
