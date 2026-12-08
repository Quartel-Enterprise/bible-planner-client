package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class SeriesEpisodeDto(
    @SerialName("number") val number: Int,
    @SerialName("chapters") val chapters: List<Int>?,
    @SerialName("version") val version: Int,
    @SerialName("languages") val languages: Map<String, SeriesEpisodeLanguageDto>,
)
