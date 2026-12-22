package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: Hidden where episodes can't play, or when the book's series couldn't be loaded; ComingSoon while it isn't published.
sealed interface BookEpisodesSectionUiState {
    data object Hidden : BookEpisodesSectionUiState

    data object Loading : BookEpisodesSectionUiState

    data object ComingSoon : BookEpisodesSectionUiState

    data class Loaded(
        val coverUrl: String?,
        val episodeCount: Int,
        val listenedCount: Int,
        val percent: Int,
        val isCompleted: Boolean,
        val continueAction: SeriesContinueUiModel?,
        // Why: the tap on the button waits for the store to say whether the person is Pro.
        val isContinueLoading: Boolean,
    ) : BookEpisodesSectionUiState
}
