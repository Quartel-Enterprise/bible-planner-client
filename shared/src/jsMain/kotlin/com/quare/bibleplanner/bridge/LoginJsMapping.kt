package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount
import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiEvent
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiState

/*
 * Why: the mapping of LoginPresenter lives in a file that isn't @JsExport, so its helpers stay out of the library's
 * exports (and their names can't clash there).
 */
internal fun LoginUiState.toJs(): JsLoginState = JsLoginState(
    providers = enabledProviders.map { provider -> provider.key }.toTypedArray(),
    loadingProvider = loadingProvider?.key,
    testAccounts = testAccounts.map { account -> account.key }.toTypedArray(),
    loadingTestAccount = loadingTestAccount?.key,
    isSigningIn = isSigningIn,
    error = error?.name?.lowercase(),
)

internal fun String.toSocialLoginClickOrNull(): LoginUiEvent.SocialLoginClick? = LoginProvider.entries
    .firstOrNull { provider -> provider.key == this }
    ?.let(LoginUiEvent::SocialLoginClick)

internal fun String.toTestAccountClickOrNull(): LoginUiEvent.TestAccountClick? = TestAccount.entries
    .firstOrNull { account -> account.key == this }
    ?.let(LoginUiEvent::TestAccountClick)

private val TestAccount.key: String
    get() = name.lowercase()

private val LoginProvider.key: String
    get() = name.lowercase()
