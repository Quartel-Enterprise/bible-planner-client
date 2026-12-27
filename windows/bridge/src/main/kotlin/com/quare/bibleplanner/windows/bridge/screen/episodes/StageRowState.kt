package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

@Serializable
internal data class StageRowState(
    val label: String?,
    val cells: List<StageItemState>,
)
