package com.quare.bibleplanner.core.watch.presentation.reader

sealed interface WatchReaderUiEvent {
    data object OnReadToggle : WatchReaderUiEvent

    data object OnNextClick : WatchReaderUiEvent

    data object OnRetryClick : WatchReaderUiEvent
}
