package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Why: the last catalog the server sent, kept on the device with the origin its pictures' addresses are built from.
@Serializable
internal data class SavedEpisodeCatalogDto(
    @SerialName("catalog") val catalog: List<SeriesDto>,
    @SerialName("media_base_url") val mediaBaseUrl: String?,
)
