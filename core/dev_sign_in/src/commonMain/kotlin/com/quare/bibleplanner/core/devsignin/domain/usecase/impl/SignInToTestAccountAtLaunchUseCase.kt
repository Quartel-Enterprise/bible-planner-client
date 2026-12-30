package com.quare.bibleplanner.core.devsignin.domain.usecase.impl

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount
import com.quare.bibleplanner.core.devsignin.domain.usecase.IsTestSignInAvailable
import com.quare.bibleplanner.core.devsignin.domain.usecase.SignInToTestAccountAtLaunch
import com.quare.bibleplanner.core.devsignin.domain.usecase.SignInToTestAccountIfSignedOut
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import kotlinx.coroutines.launch

internal class SignInToTestAccountAtLaunchUseCase(
    private val isTestSignInAvailable: IsTestSignInAvailable,
    private val signInToTestAccountIfSignedOut: SignInToTestAccountIfSignedOut,
    private val applicationScope: ApplicationScope,
) : SignInToTestAccountAtLaunch {
    private val logger = Logger.withTag(LOG_TAG)

    // Why: what launches the app names the account (an intent extra, a launch argument), and any app can send those.
    override fun invoke(accountName: String?) {
        val account = TestAccount.fromNameOrNull(accountName) ?: return
        if (!isTestSignInAvailable()) return
        applicationScope.launch {
            signInToTestAccountIfSignedOut(account).onFailure { error ->
                logger.w(error) { "The sign-in to the ${account.name} test account at launch failed" }
            }
        }
    }

    private companion object {
        const val LOG_TAG = "DevSignIn"
    }
}
