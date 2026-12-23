package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchStatus
import com.quare.bibleplanner.feature.connectwatch.presentation.model.ConnectWatchUiState

// Why: apart from the @JsExport file, so the mapping stays out of the library's exports.
internal fun ConnectWatchUiState.toJs(): JsConnectWatchState = JsConnectWatchState(
    code = code,
    status = status.toKey(),
    isBusy = isBusy,
    isConnectEnabled = isConnectEnabled,
)

// Why: the keys the web translates, spelled out so renaming an entry can't change them.
private fun ConnectWatchStatus.toKey(): String = when (this) {
    ConnectWatchStatus.TYPING -> "typing"
    ConnectWatchStatus.SENDING -> "sending"
    ConnectWatchStatus.CONNECTED -> "connected"
    ConnectWatchStatus.INVALID_CODE -> "invalid_code"
    ConnectWatchStatus.TOO_MANY_ATTEMPTS -> "too_many_attempts"
    ConnectWatchStatus.ACCOUNT_WITHOUT_EMAIL -> "account_without_email"
    ConnectWatchStatus.FAILED -> "failed"
    ConnectWatchStatus.OFFLINE -> "offline"
}
