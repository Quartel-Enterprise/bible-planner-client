package com.quare.bibleplanner.feature.connectwatch.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.ConnectWatchNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.observe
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
import com.quare.bibleplanner.feature.connectwatch.presentation.model.toWatchCode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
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

    // Why: what the sheet says while online, so a refusal is still there after the connection is lost and returns.
    private var onlineStatus = ConnectWatchStatus.TYPING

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
        observe(
            flow = networkConnectivityObserver.observe(),
            collector = ::updateConnectivity,
        )
    }

    // Why: SwiftUI can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<ConnectWatchUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<ConnectWatchUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    override fun handleEvent(event: ConnectWatchUiEvent) {
        when (event) {
            is ConnectWatchUiEvent.OnCodeChange -> updateCode(event.text)
            ConnectWatchUiEvent.OnConnectClick -> connect()
            ConnectWatchUiEvent.OnDismiss -> dismiss()
        }
    }

    private fun updateConnectivity(isConnected: Boolean) {
        isOnline = isConnected
        uiState.update { state ->
            if (state.isBusy) state else state.copy(status = getVisibleStatus())
        }
    }

    private fun getVisibleStatus(): ConnectWatchStatus = if (isOnline) onlineStatus else ConnectWatchStatus.OFFLINE

    // Why: the code the watch is showing is already on its way, so what is typed meanwhile can't change it.
    private fun updateCode(text: String) {
        val state = uiState.value
        val code = text.toWatchCode()
        if (state.isBusy || code == state.code) return
        onlineStatus = ConnectWatchStatus.TYPING
        uiState.value = ConnectWatchUiState(
            code = code,
            status = getVisibleStatus(),
        )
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
        // Why: a failure for lack of a connection is over once the connection returns.
        val isConnectionFailure = !isOnline && failure == WatchLinkApprovalFailure.NO_CONNECTION
        onlineStatus = if (isConnectionFailure) ConnectWatchStatus.TYPING else failure.toStatus()
        uiState.update { it.copy(status = getVisibleStatus()) }
    }

    // Why: the sheet is still closing for a moment after the watch connects, and leaving then is no drop-off.
    private fun dismiss() {
        if (uiState.value.status != ConnectWatchStatus.CONNECTED) {
            trackEvent(
                name = AnalyticsEventNames.WATCH_CONNECT_DISMISSED,
                params = emptyMap(),
            )
        }
        navigator.navigateBackFrom(ConnectWatchNavRoute)
    }

    private fun WatchLinkApprovalFailure.toStatus(): ConnectWatchStatus = when (this) {
        WatchLinkApprovalFailure.INVALID_CODE -> ConnectWatchStatus.INVALID_CODE
        WatchLinkApprovalFailure.TOO_MANY_ATTEMPTS -> ConnectWatchStatus.TOO_MANY_ATTEMPTS
        WatchLinkApprovalFailure.ACCOUNT_WITHOUT_EMAIL -> ConnectWatchStatus.ACCOUNT_WITHOUT_EMAIL
        WatchLinkApprovalFailure.NO_CONNECTION, WatchLinkApprovalFailure.UNAVAILABLE -> ConnectWatchStatus.FAILED
    }
}
