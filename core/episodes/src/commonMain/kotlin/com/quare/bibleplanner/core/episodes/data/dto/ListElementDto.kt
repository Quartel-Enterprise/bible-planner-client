package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@SerialName("list")
internal data class ListElementDto(
    @SerialName("heading") val heading: String?,
    @SerialName("items") val items: List<ListItemDto>,
    @SerialName("from") override val from: AnchorDto,
    @SerialName("to") override val to: AnchorDto,
) : ElementDto
