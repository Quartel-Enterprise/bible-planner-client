package com.quare.bibleplanner.feature.login.presentation.model

import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount
import com.quare.bibleplanner.feature.login.domain.model.LoginProvider

data class LoginUiState(
    val enabledProviders: List<LoginProvider>,
    val loadingProvider: LoginProvider?,
    val testAccounts: List<TestAccount>,
    val loadingTestAccount: TestAccount?,
    val error: LoginError?,
    val showGoogleSignInUnavailableDialog: Boolean,
) {
    // Why: one sign-in at a time, whatever starts it: two would race for the session.
    val isSigningIn: Boolean
        get() = loadingProvider != null || loadingTestAccount != null
}
