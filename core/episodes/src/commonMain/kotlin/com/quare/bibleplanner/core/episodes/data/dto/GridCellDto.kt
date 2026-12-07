package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class GridCellDto(
    @SerialName("kicker") val kicker: String?,
    @SerialName("text") val text: String,
)
