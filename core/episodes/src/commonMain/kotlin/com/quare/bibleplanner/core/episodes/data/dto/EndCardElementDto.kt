package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@SerialName("endCard")
internal data class EndCardElementDto(
    @SerialName("title") val title: String,
    @SerialName("subtitle") val subtitle: String?,
    @SerialName("from") override val from: AnchorDto,
    @SerialName("to") override val to: AnchorDto,
) : ElementDto
