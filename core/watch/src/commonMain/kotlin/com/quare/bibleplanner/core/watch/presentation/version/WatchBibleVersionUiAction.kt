package com.quare.bibleplanner.core.watch.presentation.version

sealed interface WatchBibleVersionUiAction {
    data object Close : WatchBibleVersionUiAction
}
