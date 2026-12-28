package com.quare.bibleplanner.core.watch.presentation.connect

sealed interface WatchConnectUiState {
    data object Loading : WatchConnectUiState

    data object Welcome : WatchConnectUiState

    data object SessionEnded : WatchConnectUiState

    data object Connecting : WatchConnectUiState

    data object GettingCode : WatchConnectUiState

    data class PhoneSignedOut(
        val isOpenedOnPhone: Boolean,
    ) : WatchConnectUiState

    data object PhoneOutOfReach : WatchConnectUiState

    data class PhoneAppMissing(
        val isOpenedOnPhone: Boolean,
    ) : WatchConnectUiState

    data class Code(
        val code: String,
        val validMinutes: Int,
    ) : WatchConnectUiState

    data object CodeExpired : WatchConnectUiState

    data object AccountWithoutEmail : WatchConnectUiState

    data object NoConnection : WatchConnectUiState

    data object Failed : WatchConnectUiState

    data object DownloadingPlan : WatchConnectUiState

    data object SignedIn : WatchConnectUiState
}
