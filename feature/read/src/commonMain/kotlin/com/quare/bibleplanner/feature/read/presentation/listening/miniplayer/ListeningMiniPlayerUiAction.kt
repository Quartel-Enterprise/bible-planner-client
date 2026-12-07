package com.quare.bibleplanner.feature.read.presentation.listening.miniplayer

sealed interface ListeningMiniPlayerUiAction {
    // Why: the sleep timer can end on any screen now; the reader tells it itself while it shows.
    data object ShowSleepTimerEnded : ListeningMiniPlayerUiAction
}
