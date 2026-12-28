package com.quare.bibleplanner.core.watch.presentation.connect

internal enum class WatchConnectMethod(
    val analyticsValue: String,
    val waitingState: WatchConnectUiState,
) {
    PAIRED_PHONE(
        analyticsValue = "paired_phone",
        waitingState = WatchConnectUiState.Connecting,
    ),
    CODE(
        analyticsValue = "code",
        waitingState = WatchConnectUiState.GettingCode,
    ),
}
