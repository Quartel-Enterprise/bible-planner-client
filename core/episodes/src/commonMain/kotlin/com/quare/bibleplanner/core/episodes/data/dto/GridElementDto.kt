package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@SerialName("grid")
internal data class GridElementDto(
    @SerialName("rows") val rows: List<GridRowDto>,
    @SerialName("highlights") val highlights: List<GridHighlightDto>?,
    @SerialName("from") override val from: AnchorDto,
    @SerialName("to") override val to: AnchorDto,
) : ElementDto
