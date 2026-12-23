package com.quare.bibleplanner.core.watch.presentation.day

sealed interface WatchDayUiEvent {
    data class OnPassageReadToggle(
        val row: WatchDayPassageModel,
    ) : WatchDayUiEvent

    data class OnPassageClick(
        val row: WatchDayPassageModel,
    ) : WatchDayUiEvent
}
