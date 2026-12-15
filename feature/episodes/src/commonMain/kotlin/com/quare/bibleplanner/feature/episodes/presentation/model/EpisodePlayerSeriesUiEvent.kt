package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: the player's download and completed events, for the episode on screen or a row of the series, handled together.
sealed interface EpisodePlayerSeriesUiEvent : EpisodePlayerUiEvent {
    val episodeNumber: Int
}
