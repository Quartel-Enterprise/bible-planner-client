package com.quare.bibleplanner.core.watch.presentation.version

sealed interface WatchBibleVersionUiState {
    data object Loading : WatchBibleVersionUiState

    data class Loaded(
        val groups: List<WatchBibleVersionGroupModel>,
        val isSyncEnabled: Boolean,
    ) : WatchBibleVersionUiState

    // Why: the list was never downloaded to this watch, which only happens before the app's first start online ends.
    sealed interface Unavailable : WatchBibleVersionUiState

    data object NoConnection : Unavailable

    data object Failed : Unavailable
}
