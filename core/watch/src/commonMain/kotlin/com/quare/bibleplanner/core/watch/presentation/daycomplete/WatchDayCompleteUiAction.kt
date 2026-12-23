package com.quare.bibleplanner.core.watch.presentation.daycomplete

sealed interface WatchDayCompleteUiAction {
    data object Close : WatchDayCompleteUiAction
}
