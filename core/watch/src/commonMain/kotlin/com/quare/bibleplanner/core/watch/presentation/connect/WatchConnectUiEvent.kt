package com.quare.bibleplanner.core.watch.presentation.connect

sealed interface WatchConnectUiEvent {
    data object OnConnectClick : WatchConnectUiEvent

    data object OnUseCodeClick : WatchConnectUiEvent

    data object OnRetryClick : WatchConnectUiEvent

    data object OnLogInOnPhoneClick : WatchConnectUiEvent

    data object OnInstallOnPhoneClick : WatchConnectUiEvent

    data object OnBack : WatchConnectUiEvent
}
