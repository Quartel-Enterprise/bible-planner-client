package com.quare.bibleplanner.windows.bridge.screen.connection

import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionNoticeUiState
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionTroubleUiAction
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionTroubleUiEvent
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionTroubleUiState

internal class ConnectionMapper {
    fun mapState(state: ConnectionNoticeUiState): ConnectionState = ConnectionState(
        cause = state.cause?.toState(),
        isSessionLost = state.isSessionLost,
    )

    fun mapTrouble(state: ConnectionTroubleUiState): ConnectionTroubleState = ConnectionTroubleState(
        cause = state.cause?.toState(),
        isSignedIn = state.isSignedIn,
        lastAttemptAtMillis = state.lastAttemptAtMillis,
        isRetrying = state.isRetrying,
    )

    fun mapTroubleEvent(event: ConnectionTroubleEvent): ConnectionTroubleUiEvent = when (event) {
        ConnectionTroubleEvent.Retry -> ConnectionTroubleUiEvent.OnRetryClick
        ConnectionTroubleEvent.Fix -> ConnectionTroubleUiEvent.OnFixClick
        ConnectionTroubleEvent.ReturnedFromFix -> ConnectionTroubleUiEvent.OnReturnFromFix
        ConnectionTroubleEvent.Dismiss -> ConnectionTroubleUiEvent.OnDismiss
    }

    fun mapTroubleAction(action: ConnectionTroubleUiAction): ConnectionTroubleAction = when (action) {
        is ConnectionTroubleUiAction.OpenFix -> ConnectionTroubleAction.OpenFix(action.cause.toState())
    }
}
