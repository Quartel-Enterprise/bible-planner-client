package com.quare.bibleplanner.feature.login.presentation.factory

import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount
import com.quare.bibleplanner.core.devsignin.domain.usecase.IsTestSignInAvailable
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.provider.platform.isApple
import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiState

internal class LoginUiStateFactory(
    private val isTestSignInAvailable: IsTestSignInAvailable,
    platform: Platform,
) {
    private val enabledProviders: List<LoginProvider> = if (platform.isApple()) {
        listOf(LoginProvider.APPLE, LoginProvider.GOOGLE)
    } else {
        listOf(LoginProvider.GOOGLE, LoginProvider.APPLE)
    }

    fun create(): LoginUiState = LoginUiState(
        enabledProviders = enabledProviders,
        loadingProvider = null,
        testAccounts = if (isTestSignInAvailable()) TestAccount.entries else emptyList(),
        loadingTestAccount = null,
        error = null,
        showGoogleSignInUnavailableDialog = false,
    )
}
