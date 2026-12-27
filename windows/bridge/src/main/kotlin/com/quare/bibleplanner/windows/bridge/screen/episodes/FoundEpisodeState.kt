package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

@Serializable
internal data class FoundEpisodeState(
    val bookId: String,
    val bookName: String,
    val episode: EpisodeState,
)
