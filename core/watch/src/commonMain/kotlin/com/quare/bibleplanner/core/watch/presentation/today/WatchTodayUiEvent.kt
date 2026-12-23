package com.quare.bibleplanner.core.watch.presentation.today

sealed interface WatchTodayUiEvent {
    data object OnMarkAsReadClick : WatchTodayUiEvent

    data object OnDayClick : WatchTodayUiEvent

    data object OnReadAheadClick : WatchTodayUiEvent

    data object OnOpenOnPhoneClick : WatchTodayUiEvent
}
