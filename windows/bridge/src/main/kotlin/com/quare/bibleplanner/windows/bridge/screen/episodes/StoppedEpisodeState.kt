package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

// Why: an episode that no longer plays, which the page offers to play again. title is null until its series loads.
@Serializable
internal data class StoppedEpisodeState(
    val bookName: String,
    val episodeNumber: Int,
    val title: String?,
)
