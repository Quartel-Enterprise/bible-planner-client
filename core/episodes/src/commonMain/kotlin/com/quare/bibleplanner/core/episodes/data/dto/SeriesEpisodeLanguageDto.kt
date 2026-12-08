package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class SeriesEpisodeLanguageDto(
    @SerialName("title") val title: String,
    @SerialName("seconds") val seconds: Int,
)
