package com.quare.bibleplanner.feature.connectiontrouble.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.model.ConnectionTrouble
import com.quare.bibleplanner.core.connection.domain.usecase.CheckConnection
import com.quare.bibleplanner.core.connection.domain.usecase.ObserveConnectionFixed
import com.quare.bibleplanner.core.connection.domain.usecase.ObserveConnectionTrouble
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.ConnectionTroubleNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.user.domain.usecase.IsSignedOut
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionTroubleUiAction
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionTroubleUiEvent
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionTroubleUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ConnectionTroubleViewModel internal constructor(
    private val route: ConnectionTroubleNavRoute,
    private val checkConnection: CheckConnection,
    private val navigator: Navigator,
    isSignedOut: IsSignedOut,
    observeConnectionTrouble: ObserveConnectionTrouble,
    observeConnectionFixed: ObserveConnectionFixed,
    trackEvent: TrackEvent,
) : TrackedViewModel<ConnectionTroubleUiEvent>(trackEvent) {
    val uiState: StateFlow<ConnectionTroubleUiState>
        field = MutableStateFlow<ConnectionTroubleUiState>(
            ConnectionTroubleUiState(
                cause = ConnectionFailureCause.entries.firstOrNull { it.name == route.causeName },
                isSignedIn = false,
                lastAttemptAtMillis = null,
                isRetrying = false,
            ),
        )

    val uiAction: SharedFlow<ConnectionTroubleUiAction>
        field = MutableSharedFlow<ConnectionTroubleUiAction>()

    // Why: SwiftUI can't collect a Flow; it observes the page through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<ConnectionTroubleUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<ConnectionTroubleUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    private var hasSeenTrouble = false
    private var fixWatch: Job? = null

    init {
        viewModelScope.launch {
            val isSignedIn = !isSignedOut()
            uiState.update { it.copy(isSignedIn = isSignedIn) }
        }
        viewModelScope.launch { observeConnectionTrouble().collect(::onTroubleChanged) }
        fixWatch = uiState.value.cause?.let { cause ->
            viewModelScope.launch {
                /*
                 * Why: one function failing alone leaves the server answering, so the page waits to see it fail first. What
                 * it hears may be only the network, so the server confirms it.
                 */
                observeConnectionFixed(
                    cause = cause,
                    isRetryCostly = true,
                ).first { checkConnection().isSuccess }
                uiState.update { it.copy(cause = null) }
            }
        }
    }

    override fun handleEvent(event: ConnectionTroubleUiEvent) {
        when (event) {
            ConnectionTroubleUiEvent.OnRetryClick -> retry()
            ConnectionTroubleUiEvent.OnFixClick -> openFix()
            ConnectionTroubleUiEvent.OnReturnFromFix -> check()
            ConnectionTroubleUiEvent.OnDismiss -> navigator.close(route)
        }
    }

    // Why: one failed screen opens this before the app calls it an outage, so its cause stays until a check says more.
    private fun onTroubleChanged(trouble: ConnectionTrouble?) {
        if (trouble == null && !hasSeenTrouble) return
        hasSeenTrouble = true
        uiState.update {
            it.copy(
                cause = trouble?.cause,
                lastAttemptAtMillis = trouble?.lastAttemptAtMillis ?: it.lastAttemptAtMillis,
            )
        }
    }

    private fun retry() {
        if (uiState.value.isRetrying) return
        trackWithCause(AnalyticsEventNames.CONNECTION_RETRY_CLICKED)
        check()
    }

    private fun check() {
        if (uiState.value.isRetrying) return
        uiState.update { it.copy(isRetrying = true) }
        viewModelScope.launch {
            val isWorking = checkConnection().isSuccess
            if (isWorking) fixWatch?.cancel()
            uiState.update {
                it.copy(
                    cause = it.cause.takeUnless { isWorking },
                    isRetrying = false,
                )
            }
        }
    }

    private fun openFix() {
        val cause = uiState.value.cause ?: return
        trackWithCause(AnalyticsEventNames.CONNECTION_FIX_CLICKED)
        viewModelScope.launch { uiAction.emit(ConnectionTroubleUiAction.OpenFix(cause)) }
    }

    private fun trackWithCause(name: String) {
        trackEvent(
            name = name,
            params = mapOf(AnalyticsParams.REASON to (uiState.value.cause?.analyticsValue ?: NO_CAUSE)),
        )
    }

    private companion object {
        const val NO_CAUSE = "none"
    }
}
