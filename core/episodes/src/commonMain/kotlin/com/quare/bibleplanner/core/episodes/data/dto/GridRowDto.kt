package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class GridRowDto(
    @SerialName("label") val label: String?,
    @SerialName("at") val at: AnchorDto?,
    @SerialName("cells") val cells: List<GridCellDto>,
)
