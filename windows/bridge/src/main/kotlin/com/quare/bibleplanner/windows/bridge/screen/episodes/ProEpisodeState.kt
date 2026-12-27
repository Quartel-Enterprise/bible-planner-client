package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

// Why: an episode only Pro hears. Someone who turns out to be Pro, having signed in meanwhile, has nothing to be told.
@Serializable
internal data class ProEpisodeState(
    val isPro: Boolean,
)
