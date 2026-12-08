package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class SeriesRequestDto(
    @SerialName("action") val action: String,
    @SerialName("book") val book: String,
)
