@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionTroubleUiEvent
import com.quare.bibleplanner.feature.connectiontrouble.presentation.viewmodel.ConnectionTroubleViewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/*
 * Why: the page that explains the connection's trouble, as plain values: cause is its key ("server", "offline",
 * "unconfirmed", "slow_network"), null once everything works again, and lastAttemptAtMillis null before the first try.
 */
class JsConnectionTroubleState internal constructor(
    val cause: String?,
    val isSignedIn: Boolean,
    val lastAttemptAtMillis: Double?,
    val isRetrying: Boolean,
)

// Why: the JS analogue of NativeViewModels.createConnectionTrouble(), a dialog route over the current screen.
class ConnectionTroublePresenter(
    route: JsConnectionTroubleRoute,
) {
    private val holder = ViewModelHolder(ConnectionTroubleViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    fun observeState(onChange: (JsConnectionTroubleState) -> Unit): JsWatch =
        holder.viewModel.stateWatcher.observeJs { state ->
            onChange(
                JsConnectionTroubleState(
                    cause = state.cause?.toJsKey(),
                    isSignedIn = state.isSignedIn,
                    lastAttemptAtMillis = state.lastAttemptAtMillis?.toDouble(),
                    isRetrying = state.isRetrying,
                ),
            )
        }

    fun handleRetryClick() {
        holder.viewModel.onEvent(ConnectionTroubleUiEvent.OnRetryClick)
    }

    fun handleDismiss() {
        holder.viewModel.onEvent(ConnectionTroubleUiEvent.OnDismiss)
    }

    fun dispose() {
        holder.clear()
    }
}
