package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class SeriesEpisodeDto(
    @SerialName("number") val number: Int,
    @SerialName("chapters") val chapters: List<Int>?,
    @SerialName("version") val version: Int,
    // Why: "<NN>/v<k>", the episode version's folder under the book's; older series.json files lack it.
    @SerialName("path") val path: String?,
    @SerialName("languages") val languages: Map<String, SeriesEpisodeLanguageDto>,
)
