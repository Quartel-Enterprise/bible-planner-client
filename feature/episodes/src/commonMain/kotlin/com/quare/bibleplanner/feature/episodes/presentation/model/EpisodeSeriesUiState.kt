package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.model.book.BookId

sealed interface EpisodeSeriesUiState {
    data object Loading : EpisodeSeriesUiState

    data class Loaded(
        val bookId: BookId,
        val bookName: String,
        val listenedCount: Int,
        val episodeCount: Int,
        val percent: Int,
        val continueAction: SeriesContinueUiModel?,
        val parts: List<EpisodePartUiModel>,
    ) : EpisodeSeriesUiState

    data object NotPublished : EpisodeSeriesUiState

    data object Failed : EpisodeSeriesUiState
}
