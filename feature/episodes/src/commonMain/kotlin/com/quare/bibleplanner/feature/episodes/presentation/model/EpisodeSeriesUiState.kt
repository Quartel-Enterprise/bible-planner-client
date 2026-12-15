package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.model.book.BookId

sealed interface EpisodeSeriesUiState {
    data object Loading : EpisodeSeriesUiState

    data class Loaded(
        val bookId: BookId,
        val bookName: String,
        val coverUrl: String?,
        val listenedCount: Int,
        val episodeCount: Int,
        val percent: Int,
        val isCompleted: Boolean,
        // Why: the episode count to celebrate, kept until a screen reports it showed it (OnSeriesCompletedShown).
        val pendingCelebrationEpisodeCount: Int?,
        val continueAction: SeriesContinueUiModel?,
        val parts: List<EpisodePartUiModel>,
        // Why: null where the platform keeps no downloads, so the screen offers none.
        val downloads: EpisodeDownloadsUiModel?,
    ) : EpisodeSeriesUiState

    data object NotPublished : EpisodeSeriesUiState

    data object Failed : EpisodeSeriesUiState
}
