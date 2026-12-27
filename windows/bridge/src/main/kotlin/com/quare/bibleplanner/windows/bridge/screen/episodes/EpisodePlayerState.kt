package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

// Why: stopped and loaded are both null while the player loads. What moves with the episode goes in PlayerFrameState.
@Serializable
internal data class EpisodePlayerState(
    val stopped: StoppedEpisodeState?,
    val loaded: LoadedEpisodePlayerState?,
    val isTheaterOn: Boolean,
)
