package com.quare.bibleplanner.feature.connectiontrouble.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.connection.domain.usecase.ObserveConnectionTrouble
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.ConnectionTroubleNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionNoticeUiEvent
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionNoticeUiState
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/*
 * Why: the root's discreet note, once per outage, since reading goes on without the server. A device with no internet
 * gets none: its own system already says so.
 */
class ConnectionNoticeViewModel internal constructor(
    private val memory: ConnectionNoticeMemory,
    private val navigator: Navigator,
    observeConnectionTrouble: ObserveConnectionTrouble,
    trackEvent: TrackEvent,
) : TrackedViewModel<ConnectionNoticeUiEvent>(trackEvent) {
    private val shownDuration: Duration = 10.seconds

    val uiState: StateFlow<ConnectionNoticeUiState>
        field = MutableStateFlow<ConnectionNoticeUiState>(ConnectionNoticeUiState(cause = null))

    val stateWatcher: FlowWatcher<ConnectionNoticeUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    init {
        viewModelScope.launch {
            observeConnectionTrouble()
                .map { trouble -> trouble?.cause }
                .distinctUntilChanged()
                .collectLatest(::onCauseChanged)
        }
    }

    override fun handleEvent(event: ConnectionNoticeUiEvent) {
        when (event) {
            ConnectionNoticeUiEvent.OnUnderstandClick -> openPage()
        }
    }

    private suspend fun onCauseChanged(cause: ConnectionFailureCause?) {
        show(null)
        if (cause == null) memory.hasToldTrouble = false
        if (cause == null || cause == ConnectionFailureCause.OFFLINE || memory.hasToldTrouble) return
        memory.hasToldTrouble = true
        track(
            name = AnalyticsEventNames.CONNECTION_TROUBLE_SHOWN,
            cause = cause,
        )
        show(cause)
        delay(shownDuration)
        show(null)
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
        uiState.value = ConnectionNoticeUiState(cause = cause)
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
