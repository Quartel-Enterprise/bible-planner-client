package com.quare.bibleplanner.windows.bridge.screen.signin

import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount
import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import com.quare.bibleplanner.feature.login.presentation.model.LoginError
import kotlinx.serialization.Serializable

/*
 * Why: loadingProvider is the one whose page is open in the browser, and error is null unless the last try failed.
 * testAccounts is empty unless the app runs from a checkout that has their secret, and loadingTestAccount is the one
 * signing in. Whether any sign-in runs is the app's to tell from the two loading ones, so the state can't contradict them.
 */
@Serializable
internal data class LoginState(
    val providers: List<LoginProvider>,
    val loadingProvider: LoginProvider?,
    val testAccounts: List<TestAccount>,
    val loadingTestAccount: TestAccount?,
    val error: LoginError?,
    val privacyUrl: String,
    val termsUrl: String,
)
