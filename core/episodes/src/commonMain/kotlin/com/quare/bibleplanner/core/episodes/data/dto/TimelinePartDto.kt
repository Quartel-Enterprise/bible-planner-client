package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class TimelinePartDto(
    @SerialName("title") val title: String,
    @SerialName("from") val from: AnchorDto,
)
