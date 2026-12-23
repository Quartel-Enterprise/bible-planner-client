package com.quare.bibleplanner.core.watch.presentation.day

sealed interface WatchDayUiEvent {
    data class OnPassageReadToggle(
        val row: WatchDayPassageModel,
    ) : WatchDayUiEvent
}
