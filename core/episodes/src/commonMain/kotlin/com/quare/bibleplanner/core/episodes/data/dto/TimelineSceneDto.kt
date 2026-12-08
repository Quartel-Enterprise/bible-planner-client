package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class TimelineSceneDto(
    @SerialName("image") val image: String,
    @SerialName("motion") val motion: String,
    @SerialName("from") val from: AnchorDto,
    @SerialName("to") val to: AnchorDto,
)
