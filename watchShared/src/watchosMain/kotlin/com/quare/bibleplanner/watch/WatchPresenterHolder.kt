package com.quare.bibleplanner.watch

import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow

/*
 * Why: SwiftUI can't give a presenter a coroutine scope nor collect its flows, so a screen keeps one of these and clears
 * it when it goes away, which ends the presenter's work.
 */
class WatchPresenterHolder<Presenter : Any, UiState : Any, UiAction : Any> internal constructor(
    val presenter: Presenter,
    private val coroutineScope: CoroutineScope,
    uiState: Flow<UiState>,
    uiAction: Flow<UiAction>,
) {
    val stateWatcher = FlowWatcher(
        flow = uiState,
        scope = coroutineScope,
    )
    val actionWatcher = FlowWatcher(
        flow = uiAction,
        scope = coroutineScope,
    )

    fun clear() {
        coroutineScope.cancel()
    }
}
