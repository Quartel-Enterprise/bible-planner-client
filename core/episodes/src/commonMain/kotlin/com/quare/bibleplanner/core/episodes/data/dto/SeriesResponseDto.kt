package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class SeriesResponseDto(
    @SerialName("series") val series: SeriesDto,
    @SerialName("media_base_url") val mediaBaseUrl: String?,
)
