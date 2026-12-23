package com.quare.bibleplanner.core.watch.presentation.episodelist

import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUnavailableReason

sealed interface WatchEpisodeListUiState {
    data object Loading : WatchEpisodeListUiState

    data class Loaded(
        val series: List<WatchEpisodeSeriesModel>,
    ) : WatchEpisodeListUiState

    data class Unavailable(
        val reason: WatchEpisodesUnavailableReason,
    ) : WatchEpisodeListUiState
}
