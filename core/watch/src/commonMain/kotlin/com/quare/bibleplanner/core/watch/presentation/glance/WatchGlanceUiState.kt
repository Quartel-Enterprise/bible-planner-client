package com.quare.bibleplanner.core.watch.presentation.glance

import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiState

sealed interface WatchGlanceUiState {
    data object NotConnected : WatchGlanceUiState

    data class Connected(
        val today: WatchTodayUiState,
    ) : WatchGlanceUiState
}
