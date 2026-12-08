package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class SeriesPartDto(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("episodes") val episodes: List<Int>,
)
