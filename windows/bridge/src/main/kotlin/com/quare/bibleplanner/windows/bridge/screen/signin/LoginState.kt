package com.quare.bibleplanner.windows.bridge.screen.signin

import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import com.quare.bibleplanner.feature.login.presentation.model.LoginError
import kotlinx.serialization.Serializable

// Why: loadingProvider is the one whose page is open in the browser, and error is null unless the last try failed.
@Serializable
internal data class LoginState(
    val providers: List<LoginProvider>,
    val loadingProvider: LoginProvider?,
    val error: LoginError?,
    val privacyUrl: String,
    val termsUrl: String,
)
