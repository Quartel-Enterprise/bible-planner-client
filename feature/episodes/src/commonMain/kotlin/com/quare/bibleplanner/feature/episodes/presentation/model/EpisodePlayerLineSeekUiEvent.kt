package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: the player's events that play from the start of a line, a transcript line's or a part's, handled together.
sealed interface EpisodePlayerLineSeekUiEvent : EpisodePlayerUiEvent {
    val lineNumber: Int
}
