package com.quare.bibleplanner.feature.connectwatch.presentation.model

sealed interface ConnectWatchUiAction {
    data class NotifyConnected(
        val deviceName: String,
    ) : ConnectWatchUiAction
}
