package com.quare.bibleplanner.feature.connectwatch.presentation.model

data class ConnectWatchUiState(
    val code: String,
    val status: ConnectWatchStatus,
) {
    val isConnectEnabled: Boolean
        get() = code.length == CODE_LENGTH && when (status) {
            ConnectWatchStatus.TYPING,
            ConnectWatchStatus.INVALID_CODE,
            ConnectWatchStatus.TOO_MANY_ATTEMPTS,
            ConnectWatchStatus.ACCOUNT_WITHOUT_EMAIL,
            ConnectWatchStatus.FAILED,
            -> true

            ConnectWatchStatus.SENDING,
            ConnectWatchStatus.CONNECTED,
            ConnectWatchStatus.OFFLINE,
            -> false
        }

    companion object {
        const val CODE_LENGTH = 6
    }
}
