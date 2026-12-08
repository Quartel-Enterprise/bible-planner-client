package com.quare.bibleplanner.feature.episodes.presentation.model

sealed interface EpisodesUiState {
    data object Loading : EpisodesUiState

    // Why: continueListening is null while searching, so the results start right under the search field.
    data class Loaded(
        val searchQuery: String,
        val continueListening: EpisodesContinueUiModel?,
        val groups: List<EpisodeBookGroupUiModel>,
        val isSearchEmpty: Boolean,
    ) : EpisodesUiState

    data object Failed : EpisodesUiState
}
