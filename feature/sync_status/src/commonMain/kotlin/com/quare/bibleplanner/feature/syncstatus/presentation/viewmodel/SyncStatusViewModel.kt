package com.quare.bibleplanner.feature.syncstatus.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.sync.domain.model.InitialSyncStatus
import com.quare.bibleplanner.core.sync.domain.usecase.ObserveInitialSyncStatus
import com.quare.bibleplanner.feature.syncstatus.presentation.model.SyncStatusPhase
import com.quare.bibleplanner.feature.syncstatus.presentation.model.SyncStatusUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

/*
 * Why: the root's discreet note while the first sync after a sign-in brings the account's data. It waits a moment
 * before showing, so a quick sync (a new account with nothing on the server) never flashes it, says "All set" only
 * when it showed, and tells a failure once per sign-in instead of spinning: the next pull retries by itself.
 */
class SyncStatusViewModel internal constructor(
    private val memory: SyncStatusMemory,
    observeInitialSyncStatus: ObserveInitialSyncStatus,
) : ViewModel() {
    private val showDelay = 1.seconds
    private val allSetDuration = 2.seconds
    private val failedDuration = 5.seconds

    private var isIndicatorShown = false

    val uiState: StateFlow<SyncStatusUiState>
        field = MutableStateFlow(SyncStatusUiState(phase = SyncStatusPhase.HIDDEN))

    val stateWatcher: FlowWatcher<SyncStatusUiState> by lazy {
        FlowWatcher(
            flow = uiState,
            scope = viewModelScope,
        )
    }

    init {
        viewModelScope.launch {
            observeInitialSyncStatus().collectLatest(::onStatusChanged)
        }
    }

    private suspend fun onStatusChanged(status: InitialSyncStatus) {
        when (status) {
            InitialSyncStatus.IDLE -> onIdle()
            InitialSyncStatus.BRINGING_DATA -> onBringingData()
            InitialSyncStatus.COMPLETED -> onCompleted()
            InitialSyncStatus.FAILED -> onFailed()
        }
    }

    private fun onIdle() {
        memory.hasReportedFailure = false
        hide()
    }

    private suspend fun onBringingData() {
        if (!isIndicatorShown) {
            // Why: a retry clears the failure note at once rather than leaving it up through the wait.
            hide()
            delay(showDelay)
        }
        isIndicatorShown = true
        show(SyncStatusPhase.BRINGING_DATA)
    }

    private suspend fun onCompleted() {
        if (isIndicatorShown) {
            show(SyncStatusPhase.ALL_SET)
            delay(allSetDuration)
        }
        hide()
    }

    private suspend fun onFailed() {
        if (!memory.hasReportedFailure) {
            show(SyncStatusPhase.FAILED)
            delay(failedDuration)
            // Why: only a note that stayed up counts; a retry queued right behind the failure cancels it before then.
            memory.hasReportedFailure = true
        }
        hide()
    }

    private fun show(phase: SyncStatusPhase) {
        uiState.value = SyncStatusUiState(phase = phase)
    }

    private fun hide() {
        isIndicatorShown = false
        show(SyncStatusPhase.HIDDEN)
    }
}
