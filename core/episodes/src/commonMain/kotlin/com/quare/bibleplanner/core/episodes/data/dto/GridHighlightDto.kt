package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class GridHighlightDto(
    @SerialName("col") val column: Int,
    @SerialName("from") val from: AnchorDto,
    @SerialName("to") val to: AnchorDto,
)
