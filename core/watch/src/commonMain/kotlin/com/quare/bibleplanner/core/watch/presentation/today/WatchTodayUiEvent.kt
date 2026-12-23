package com.quare.bibleplanner.core.watch.presentation.today

sealed interface WatchTodayUiEvent {
    data object OnMarkAsReadClick : WatchTodayUiEvent
}
