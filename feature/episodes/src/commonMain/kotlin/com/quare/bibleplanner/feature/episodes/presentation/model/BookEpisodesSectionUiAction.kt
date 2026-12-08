package com.quare.bibleplanner.feature.episodes.presentation.model

sealed interface BookEpisodesSectionUiAction {
    data object ShowPlaybackFailure : BookEpisodesSectionUiAction
}
