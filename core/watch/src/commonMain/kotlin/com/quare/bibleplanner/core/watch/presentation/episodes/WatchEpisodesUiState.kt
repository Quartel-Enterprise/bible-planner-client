package com.quare.bibleplanner.core.watch.presentation.episodes

import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.model.book.BookId

sealed interface WatchEpisodesUiState {
    data object Loading : WatchEpisodesUiState

    data class Loaded(
        val bookId: BookId,
        val episodeNumber: Int,
        val title: String,
        val minutes: Int,
        val kind: ContinueEpisodeKind,
    ) : WatchEpisodesUiState

    data object NothingPublished : WatchEpisodesUiState

    data class Unavailable(
        val reason: WatchEpisodesUnavailableReason,
    ) : WatchEpisodesUiState
}
