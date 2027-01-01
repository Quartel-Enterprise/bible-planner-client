package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.model.book.BookId

// Why: Hidden where episodes can't play, or when the book's series couldn't be loaded; ComingSoon while it isn't published.
sealed interface BookEpisodesSectionUiState {
    data object Hidden : BookEpisodesSectionUiState

    data object Loading : BookEpisodesSectionUiState

    data object ComingSoon : BookEpisodesSectionUiState

    data class Loaded(
        val bookId: BookId,
        val coverUrl: String?,
        // Why: false until the setting is read too, when the series keeps the picture it has.
        val areCoverAnimationsEnabled: Boolean,
        val episodeCount: Int,
        val listenedCount: Int,
        val percent: Int,
        val isCompleted: Boolean,
        val continueAction: SeriesContinueUiModel?,
        // Why: the tap on the button waits for the store to say whether the person is Pro.
        val isContinueLoading: Boolean,
    ) : BookEpisodesSectionUiState
}
