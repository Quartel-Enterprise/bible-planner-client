package com.quare.bibleplanner.feature.episodes.presentation.model

sealed interface EpisodesUiState {
    data object Loading : EpisodesUiState

    /*
     * Why: continueListening is null while searching, so the results start right under the search field.
     * hasFailedSeries shows a row to try again the series that couldn't be loaded beside the ones that did.
     */
    data class Loaded(
        val searchQuery: String,
        val continueListening: EpisodesContinueUiModel?,
        val groups: List<EpisodeBookGroupUiModel>,
        val isSearchEmpty: Boolean,
        val hasFailedSeries: Boolean,
    ) : EpisodesUiState

    // Why: App Check refusing the app needs its own message, since checking the connection won't help.
    data class Failed(
        val isAppCheckRejected: Boolean,
    ) : EpisodesUiState
}
