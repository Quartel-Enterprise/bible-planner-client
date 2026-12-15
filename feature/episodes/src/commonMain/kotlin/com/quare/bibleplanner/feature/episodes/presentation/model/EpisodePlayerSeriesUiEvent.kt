package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: the player's download, completed and link events, for the episode on screen or a series row, handled together.
sealed interface EpisodePlayerSeriesUiEvent : EpisodePlayerUiEvent {
    val episodeNumber: Int
}
