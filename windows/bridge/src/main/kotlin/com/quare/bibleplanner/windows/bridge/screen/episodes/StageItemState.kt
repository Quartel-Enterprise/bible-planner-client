package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

// Why: a cell of a grid, whose caption goes over it, or an item of a list, whose caption goes under it.
@Serializable
internal data class StageItemState(
    val text: String,
    val caption: String?,
)
