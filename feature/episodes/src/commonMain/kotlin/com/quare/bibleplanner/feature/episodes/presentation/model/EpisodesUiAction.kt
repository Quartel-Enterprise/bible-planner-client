package com.quare.bibleplanner.feature.episodes.presentation.model

sealed interface EpisodesUiAction {
    data object ShowPlaybackFailure : EpisodesUiAction
}
