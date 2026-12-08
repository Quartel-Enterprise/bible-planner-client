package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class SeriesDto(
    @SerialName("book") val book: String,
    @SerialName("parts") val parts: List<SeriesPartDto>,
    @SerialName("episodeCount") val episodeCount: Int,
    @SerialName("episodes") val episodes: List<SeriesEpisodeDto>,
)
