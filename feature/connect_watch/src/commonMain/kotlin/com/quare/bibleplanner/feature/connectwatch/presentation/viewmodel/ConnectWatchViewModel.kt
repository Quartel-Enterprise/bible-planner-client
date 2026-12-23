package com.quare.bibleplanner.feature.connectwatch.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.ConnectWatchNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkApprovalFailure
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkApprovalResult
import com.quare.bibleplanner.core.watchlink.domain.usecase.ApproveWatchLink
import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchStatus
import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchUiAction
import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchUiEvent
import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchUiState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import software.quare.connectivity.NetworkConnectivityObserver

class ConnectWatchViewModel internal constructor(
    private val approveWatchLink: ApproveWatchLink,
    private val navigator: Navigator,
    networkConnectivityObserver: NetworkConnectivityObserver,
    trackEvent: TrackEvent,
) : TrackedViewModel<ConnectWatchUiEvent>(trackEvent) {
    private var isOnline = true

    val uiState: StateFlow<ConnectWatchUiState>
        field = MutableStateFlow<ConnectWatchUiState>(
            ConnectWatchUiState(
                code = "",
                status = ConnectWatchStatus.TYPING,
            ),
        )

    val uiAction: SharedFlow<ConnectWatchUiAction>
        field = MutableSharedFlow<ConnectWatchUiAction>()

    init {
        networkConnectivityObserver
            .observe()
            .onEach(::updateConnectivity)
            .launchIn(viewModelScope)
    }

    // Why: SwiftUI can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<ConnectWatchUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<ConnectWatchUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    override fun handleEvent(event: ConnectWatchUiEvent) {
        when (event) {
            is ConnectWatchUiEvent.OnCodeChange -> updateCode(event.text)
            ConnectWatchUiEvent.OnConnectClick -> connect()
            ConnectWatchUiEvent.OnDismiss -> navigator.navigateBackFrom(ConnectWatchNavRoute)
        }
    }

    private fun updateConnectivity(isConnected: Boolean) {
        isOnline = isConnected
        uiState.update { state ->
            when {
                state.isBusy -> state
                !isConnected -> state.copy(status = ConnectWatchStatus.OFFLINE)
                state.status == ConnectWatchStatus.OFFLINE -> state.copy(status = ConnectWatchStatus.TYPING)
                else -> state
            }
        }
    }

    // Why: the code the watch is showing is already on its way, so what is typed meanwhile can't change it.
    private fun updateCode(text: String) {
        uiState.update { state ->
            val code = text.toCode()
            if (state.isBusy || code == state.code) {
                state
            } else {
                ConnectWatchUiState(
                    code = code,
                    status = if (isOnline) ConnectWatchStatus.TYPING else ConnectWatchStatus.OFFLINE,
                )
            }
        }
    }

    private fun connect() {
        val state = uiState.value
        if (!state.isConnectEnabled) return
        trackEvent(
            name = AnalyticsEventNames.WATCH_CONNECT_SUBMITTED,
            params = emptyMap(),
        )
        uiState.value = state.copy(status = ConnectWatchStatus.SENDING)
        viewModelScope.launch {
            when (val result = approveWatchLink(state.code)) {
                is WatchLinkApprovalResult.Approved -> notifyConnected(result.deviceName)
                is WatchLinkApprovalResult.Refused -> showFailure(result.failure)
            }
        }
    }

    private suspend fun notifyConnected(deviceName: String) {
        trackEvent(
            name = AnalyticsEventNames.WATCH_CONNECTED,
            params = emptyMap(),
        )
        uiState.update { it.copy(status = ConnectWatchStatus.CONNECTED) }
        uiAction.emit(ConnectWatchUiAction.NotifyConnected(deviceName))
        navigator.close(ConnectWatchNavRoute)
    }

    private fun showFailure(failure: WatchLinkApprovalFailure) {
        trackEvent(
            name = AnalyticsEventNames.WATCH_CONNECT_FAILED,
            params = mapOf(AnalyticsParams.REASON to failure.name.lowercase()),
        )
        uiState.update { it.copy(status = if (isOnline) failure.toStatus() else ConnectWatchStatus.OFFLINE) }
    }

    private fun WatchLinkApprovalFailure.toStatus(): ConnectWatchStatus = when (this) {
        WatchLinkApprovalFailure.INVALID_CODE -> ConnectWatchStatus.INVALID_CODE
        WatchLinkApprovalFailure.TOO_MANY_ATTEMPTS -> ConnectWatchStatus.TOO_MANY_ATTEMPTS
        WatchLinkApprovalFailure.ACCOUNT_WITHOUT_EMAIL -> ConnectWatchStatus.ACCOUNT_WITHOUT_EMAIL
        WatchLinkApprovalFailure.NO_CONNECTION, WatchLinkApprovalFailure.UNAVAILABLE -> ConnectWatchStatus.FAILED
    }

    private val ConnectWatchUiState.isBusy: Boolean
        get() = status == ConnectWatchStatus.SENDING || status == ConnectWatchStatus.CONNECTED

    // Why: the watch shows the code as "K7M 2QD", and it may be typed in lowercase or pasted with the space.
    private fun String.toCode(): String = uppercase()
        .filter { character -> character in 'A'..'Z' || character in '0'..'9' }
        .take(ConnectWatchUiState.CODE_LENGTH)
}
