package com.quare.bibleplanner.feature.connectiontrouble.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.usecase.ObserveConnectionTrouble
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.ConnectionTroubleNavRoute
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.user.domain.service.SessionLossRecorder
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionNoticeUiEvent
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionNoticeUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/*
 * Why: the root's discreet note, once per outage, since reading goes on without the server. A device with no internet
 * gets none: its own system already says so.
 */
class ConnectionNoticeViewModel internal constructor(
    private val memory: ConnectionNoticeMemory,
    private val navigator: Navigator,
    observeConnectionTrouble: ObserveConnectionTrouble,
    sessionLossRecorder: SessionLossRecorder,
    trackEvent: TrackEvent,
) : TrackedViewModel<ConnectionNoticeUiEvent>(trackEvent) {
    private val shownDuration: Duration = 10.seconds
    private val isFailureScreenShown = MutableStateFlow(false)

    val uiState: StateFlow<ConnectionNoticeUiState>
        field = MutableStateFlow<ConnectionNoticeUiState>(
            ConnectionNoticeUiState(
                cause = null,
                isSessionLost = false,
            ),
        )

    val stateWatcher: FlowWatcher<ConnectionNoticeUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    init {
        viewModelScope.launch {
            combine(
                observeConnectionTrouble().map { trouble -> trouble?.cause }.distinctUntilChanged(),
                isFailureScreenShown,
                ::Pair,
            ).collectLatest { (cause, isHidden) ->
                tell(
                    cause = cause,
                    isHidden = isHidden,
                )
            }
        }
        viewModelScope.launch { sessionLossRecorder.isSessionLost.collectLatest(::onSessionLostChanged) }
    }

    override fun handleEvent(event: ConnectionNoticeUiEvent) {
        when (event) {
            ConnectionNoticeUiEvent.OnUnderstandClick -> openPage()
            ConnectionNoticeUiEvent.OnLoginClick -> openLogin()
            is ConnectionNoticeUiEvent.OnFailureScreenChange -> isFailureScreenShown.value = event.isShown
        }
    }

    private suspend fun tell(
        cause: ConnectionFailureCause?,
        isHidden: Boolean,
    ) {
        show(null)
        if (cause == null) {
            memory.hasTrackedTrouble = false
            memory.hasToldTrouble = false
        }
        if (cause == null || cause == ConnectionFailureCause.OFFLINE) return
        if (!memory.hasTrackedTrouble) {
            memory.hasTrackedTrouble = true
            track(
                name = AnalyticsEventNames.CONNECTION_TROUBLE_SHOWN,
                cause = cause,
            )
        }
        if (isHidden || memory.hasToldTrouble) return
        memory.hasToldTrouble = true
        show(cause)
        delay(shownDuration)
        show(null)
    }

    private suspend fun onSessionLostChanged(isSessionLost: Boolean) {
        if (!isSessionLost) {
            memory.hasToldSessionLoss = false
            showSessionLost(false)
            return
        }
        if (memory.hasToldSessionLoss) return
        memory.hasToldSessionLoss = true
        showSessionLost(true)
        delay(shownDuration)
        showSessionLost(false)
    }

    private fun openLogin() {
        showSessionLost(false)
        navigator.navigate(LoginNavRoute(notifyResultViaSnackbar = true))
    }

    private fun openPage() {
        val cause = uiState.value.cause ?: return
        track(
            name = AnalyticsEventNames.CONNECTION_TROUBLE_OPENED,
            cause = cause,
        )
        show(null)
        navigator.navigate(ConnectionTroubleNavRoute(causeName = cause.name))
    }

    private fun show(cause: ConnectionFailureCause?) {
        uiState.update { it.copy(cause = cause) }
    }

    private fun showSessionLost(isSessionLost: Boolean) {
        uiState.update { it.copy(isSessionLost = isSessionLost) }
    }

    private fun track(
        name: String,
        cause: ConnectionFailureCause,
    ) {
        trackEvent(
            name = name,
            params = mapOf(AnalyticsParams.REASON to cause.analyticsValue),
        )
    }
}
