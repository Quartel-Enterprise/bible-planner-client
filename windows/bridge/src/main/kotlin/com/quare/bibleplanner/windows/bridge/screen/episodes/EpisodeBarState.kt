package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

// Why: playing is null while no episode does, which hides the bar.
@Serializable
internal data class EpisodeBarState(
    val playing: EpisodePlayingState?,
)
