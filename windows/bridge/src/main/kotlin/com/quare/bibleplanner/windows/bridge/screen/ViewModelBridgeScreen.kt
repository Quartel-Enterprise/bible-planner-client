package com.quare.bibleplanner.windows.bridge.screen

import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import kotlinx.serialization.json.JsonElement

// Why: takes functions instead of a ViewModel, whose constructor is internal to its feature, so tests can build one.
internal class ViewModelBridgeScreen<State : Any>(
    private val stateWatcher: FlowWatcher<State>,
    private val encodeState: (State) -> JsonElement,
    private val watchActions: (onAction: (JsonElement) -> Unit) -> Unit,
    private val handleEvent: (JsonElement) -> Unit,
    private val clear: () -> Unit,
) : BridgeScreen {
    override fun observeState(
        onChange: (JsonElement) -> Unit,
        onError: (Throwable) -> Unit,
    ) {
        stateWatcher.observe { state ->
            // Why: the watcher only logs what its callback throws and stops, so the app would wait for a state forever.
            try {
                onChange(encodeState(state))
            } catch (exception: Exception) {
                onError(exception)
            }
        }
    }

    override fun observeActions(onAction: (JsonElement) -> Unit) {
        watchActions(onAction)
    }

    override fun send(event: JsonElement) {
        handleEvent(event)
    }

    override fun close() {
        clear()
    }
}
