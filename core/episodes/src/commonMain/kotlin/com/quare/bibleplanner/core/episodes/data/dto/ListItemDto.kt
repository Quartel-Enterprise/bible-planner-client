package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class ListItemDto(
    @SerialName("text") val text: String,
    @SerialName("caption") val caption: String?,
    @SerialName("at") val at: AnchorDto?,
)
