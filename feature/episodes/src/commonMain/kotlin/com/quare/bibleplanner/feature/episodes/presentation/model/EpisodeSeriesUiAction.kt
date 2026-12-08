package com.quare.bibleplanner.feature.episodes.presentation.model

sealed interface EpisodeSeriesUiAction {
    data object ShowPlaybackFailure : EpisodeSeriesUiAction
}
