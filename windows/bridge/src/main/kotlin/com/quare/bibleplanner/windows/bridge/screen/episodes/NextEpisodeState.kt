package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

@Serializable
internal data class NextEpisodeState(
    val number: Int,
    val title: String,
    val isLocked: Boolean,
)
