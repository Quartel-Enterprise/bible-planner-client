package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: Hidden while episodes are off, can't play here, or the book has no published series.
sealed interface BookEpisodesSectionUiState {
    data object Hidden : BookEpisodesSectionUiState

    data object Loading : BookEpisodesSectionUiState

    data class Loaded(
        val episodeCount: Int,
        val listenedCount: Int,
        val percent: Int,
        val isCompleted: Boolean,
        val continueAction: SeriesContinueUiModel?,
    ) : BookEpisodesSectionUiState
}
