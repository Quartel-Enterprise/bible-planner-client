package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class TimelineMediaDto(
    @SerialName("audio") val audio: String?,
    @SerialName("subtitles") val subtitles: String?,
    @SerialName("thumbnail") val thumbnail: String?,
    @SerialName("images") val images: String?,
    @SerialName("imageFormat") val imageFormat: String?,
)
