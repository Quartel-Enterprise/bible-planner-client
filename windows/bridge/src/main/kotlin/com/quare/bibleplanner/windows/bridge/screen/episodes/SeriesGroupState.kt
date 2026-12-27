package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

@Serializable
internal data class SeriesGroupState(
    val key: String,
    val series: List<SeriesCardState>,
)
