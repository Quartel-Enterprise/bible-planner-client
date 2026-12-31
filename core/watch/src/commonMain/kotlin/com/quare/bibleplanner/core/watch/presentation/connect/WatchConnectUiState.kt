package com.quare.bibleplanner.core.watch.presentation.connect

import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount

sealed interface WatchConnectUiState {
    data object Loading : WatchConnectUiState

    // Why: the test accounts are empty in every build but a debug one made with the secret (docs/getting-started.md).
    data class Welcome(
        val testAccounts: List<TestAccount>,
    ) : WatchConnectUiState

    data class SessionEnded(
        val testAccounts: List<TestAccount>,
    ) : WatchConnectUiState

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
