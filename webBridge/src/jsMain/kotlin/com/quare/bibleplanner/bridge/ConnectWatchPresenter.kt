@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchUiAction
import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchUiEvent
import com.quare.bibleplanner.feature.connectwatch.presentation.model.toWatchCode
import com.quare.bibleplanner.feature.connectwatch.presentation.viewmodel.ConnectWatchViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use the status enum, so the sheet crosses as plain values: status is "typing", "sending",
 * "connected", "invalid_code", "too_many_attempts", "account_without_email", "failed" or "offline".
 */
class JsConnectWatchState internal constructor(
    val code: String,
    val status: String,
    val isBusy: Boolean,
    val isConnectEnabled: Boolean,
)

/*
 * Why: the connect watch sheet, a dialog route. Its ViewModel sends the typed code and closes the route once the watch
 * is connected, telling its name as it closes.
 */
class ConnectWatchPresenter {
    private val holder = ViewModelHolder(ConnectWatchViewModel::class) { KoinPlatform.getKoin().get() }

    fun observeState(onChange: (JsConnectWatchState) -> Unit): JsWatch =
        holder.viewModel.stateWatcher.observeJs { state -> onChange(state.toJs()) }

    // Why: called with the name of the watch that was connected.
    fun observeConnected(onConnected: (String) -> Unit): JsWatch = holder.viewModel.actionWatcher.observeJs { action ->
        when (action) {
            is ConnectWatchUiAction.NotifyConnected -> onConnected(action.deviceName)
        }
    }

    // Why: what the field shows for a typed or pasted text, before the ViewModel's state comes back with it.
    fun toCode(text: String): String = text.toWatchCode()

    fun handleCodeChange(text: String) {
        send(ConnectWatchUiEvent.OnCodeChange(text))
    }

    fun handleConnect() {
        send(ConnectWatchUiEvent.OnConnectClick)
    }

    fun handleDismiss() {
        send(ConnectWatchUiEvent.OnDismiss)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: ConnectWatchUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
