package com.quare.bibleplanner.feature.testertools.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.TesterToolsNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.observe
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.user.domain.usecase.ObserveSettledUserId
import com.quare.bibleplanner.feature.testertools.domain.model.TesterAction
import com.quare.bibleplanner.feature.testertools.domain.model.TesterActionFailure
import com.quare.bibleplanner.feature.testertools.domain.model.TesterActionResult
import com.quare.bibleplanner.feature.testertools.domain.usecase.RunTesterAction
import com.quare.bibleplanner.feature.testertools.presentation.model.TesterToolsMessage
import com.quare.bibleplanner.feature.testertools.presentation.model.TesterToolsStatus
import com.quare.bibleplanner.feature.testertools.presentation.model.TesterToolsUiAction
import com.quare.bibleplanner.feature.testertools.presentation.model.TesterToolsUiEvent
import com.quare.bibleplanner.feature.testertools.presentation.model.TesterToolsUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import software.quare.connectivity.NetworkConnectivityObserver

class TesterToolsViewModel internal constructor(
    private val runTesterAction: RunTesterAction,
    private val navigator: Navigator,
    observeSettledUserId: ObserveSettledUserId,
    networkConnectivityObserver: NetworkConnectivityObserver,
    trackEvent: TrackEvent,
) : TrackedViewModel<TesterToolsUiEvent>(trackEvent) {
    private var isOnline = true

    // Why: what the screen says while online, so it is still there after the connection is lost and returns.
    private var onlineStatus = TesterToolsStatus.LOADING
    private var serverCall: Job? = null

    val uiState: StateFlow<TesterToolsUiState>
        field = MutableStateFlow<TesterToolsUiState>(
            TesterToolsUiState(
                status = TesterToolsStatus.LOADING,
                isProAccount = false,
                quotas = emptyList(),
            ),
        )

    val uiAction: SharedFlow<TesterToolsUiAction>
        field = MutableSharedFlow<TesterToolsUiAction>()

    init {
        observe(
            flow = networkConnectivityObserver.observe(),
            collector = ::updateConnectivity,
        )
        /*
         * Why: the first account is the one the opening load asks about. Every later one is another account, signed
         * in beside a screen that stays open on a wide window, and the allowances on screen aren't its own.
         */
        observe(
            flow = observeSettledUserId().distinctUntilChanged().drop(FIRST_ACCOUNT_COUNT),
            collector = { loadForAnotherAccount() },
        )
        load()
    }

    // Why: SwiftUI can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<TesterToolsUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<TesterToolsUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    override fun handleEvent(event: TesterToolsUiEvent) {
        when (event) {
            is TesterToolsUiEvent.OnResetClick -> change(
                action = TesterAction.Reset(event.quota),
                message = TesterToolsMessage.QUOTA_RESET,
            )

            is TesterToolsUiEvent.OnExhaustClick -> change(
                action = TesterAction.Exhaust(event.quota),
                message = TesterToolsMessage.QUOTA_EXHAUSTED,
            )

            TesterToolsUiEvent.OnResetAllClick -> change(
                action = TesterAction.ResetAll,
                message = TesterToolsMessage.ALL_QUOTAS_RESET,
            )

            TesterToolsUiEvent.OnRetryClick -> retry()

            TesterToolsUiEvent.OnDismiss -> navigator.navigateBackFrom(TesterToolsNavRoute)
        }
    }

    private fun updateConnectivity(isConnected: Boolean) {
        val wasOnline = isOnline
        isOnline = isConnected
        // Why: a load that failed for lack of a connection is tried again once the connection returns.
        if (isConnected && !wasOnline && onlineStatus == TesterToolsStatus.FAILED) {
            load()
        } else {
            showStatus(onlineStatus)
        }
    }

    private fun loadForAnotherAccount() {
        uiState.update {
            it.copy(
                isProAccount = false,
                quotas = emptyList(),
            )
        }
        load()
    }

    // Why: without a connection the load would only fail again, and it is tried by itself once the connection returns.
    private fun retry() {
        if (isOnline && onlineStatus == TesterToolsStatus.FAILED) load()
    }

    // Why: an answer still on its way is about the account or the allowances this call replaces.
    private fun load() {
        showStatus(TesterToolsStatus.LOADING)
        serverCall?.cancel()
        serverCall = viewModelScope.launch {
            when (val result = runTesterAction(TesterAction.ReadStatus)) {
                is TesterActionResult.Done -> showQuotas(result)

                is TesterActionResult.Refused ->
                    if (result.failure == TesterActionFailure.NOT_A_TEST_ACCOUNT) {
                        showNotATestAccount()
                    } else {
                        showStatus(TesterToolsStatus.FAILED)
                    }
            }
        }
    }

    private fun change(
        action: TesterAction,
        message: TesterToolsMessage,
    ) {
        // Why: the buttons only turn off a frame after the click, and two changes at once would answer out of order.
        if (!uiState.value.areActionsEnabled) return
        showStatus(TesterToolsStatus.WORKING)
        serverCall = viewModelScope.launch {
            when (val result = runTesterAction(action)) {
                is TesterActionResult.Done -> {
                    showQuotas(result)
                    uiAction.emit(TesterToolsUiAction.ShowMessage(message))
                }

                is TesterActionResult.Refused -> showChangeFailure(result.failure)
            }
        }
    }

    // Why: the allowances already on screen stay, since the server changed nothing or the answer didn't arrive.
    private suspend fun showChangeFailure(failure: TesterActionFailure) {
        if (failure == TesterActionFailure.NOT_A_TEST_ACCOUNT) {
            showNotATestAccount()
        } else {
            showStatus(TesterToolsStatus.READY)
            uiAction.emit(TesterToolsUiAction.ShowMessage(TesterToolsMessage.ACTION_FAILED))
        }
    }

    // Why: the allowances on screen were another account's, the test one signed in before.
    private fun showNotATestAccount() {
        onlineStatus = TesterToolsStatus.NOT_A_TEST_ACCOUNT
        uiState.update {
            it.copy(
                status = getVisibleStatus(),
                quotas = emptyList(),
            )
        }
    }

    private fun showQuotas(result: TesterActionResult.Done) {
        onlineStatus = TesterToolsStatus.READY
        uiState.update {
            it.copy(
                status = getVisibleStatus(),
                isProAccount = result.isProAccount,
                quotas = result.quotas,
            )
        }
    }

    private fun showStatus(status: TesterToolsStatus) {
        onlineStatus = status
        uiState.update { it.copy(status = getVisibleStatus()) }
    }

    // Why: a call already on its way keeps its own state; the missing connection shows once it answers.
    private fun getVisibleStatus(): TesterToolsStatus {
        val isBusy = onlineStatus == TesterToolsStatus.LOADING || onlineStatus == TesterToolsStatus.WORKING
        return if (isOnline || isBusy) onlineStatus else TesterToolsStatus.OFFLINE
    }

    private companion object {
        const val FIRST_ACCOUNT_COUNT = 1
    }
}
