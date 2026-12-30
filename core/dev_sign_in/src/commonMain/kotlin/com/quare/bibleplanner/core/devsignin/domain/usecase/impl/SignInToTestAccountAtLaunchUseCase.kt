package com.quare.bibleplanner.core.devsignin.domain.usecase.impl

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount
import com.quare.bibleplanner.core.devsignin.domain.usecase.IsTestSignInAvailable
import com.quare.bibleplanner.core.devsignin.domain.usecase.SignInToTestAccount
import com.quare.bibleplanner.core.devsignin.domain.usecase.SignInToTestAccountAtLaunch
import com.quare.bibleplanner.core.user.domain.usecase.IsSignedOut
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class SignInToTestAccountAtLaunchUseCase(
    private val isTestSignInAvailable: IsTestSignInAvailable,
    private val signInToTestAccount: SignInToTestAccount,
    private val isSignedOut: IsSignedOut,
    private val applicationScope: ApplicationScope,
) : SignInToTestAccountAtLaunch {
    private val logger = Logger.withTag(LOG_TAG)

    // Why: a second launch waits for the first one's sign-in, and then finds its account signed in.
    private val mutex = Mutex()

    // Why: what launches the app names the account (an intent extra, a launch argument), and any app can send those.
    override fun invoke(accountName: String?) {
        val account = TestAccount.entries.firstOrNull { it.name.equals(accountName, ignoreCase = true) } ?: return
        if (!isTestSignInAvailable()) return
        applicationScope.launch {
            mutex.withLock {
                // Why: an account already signed in stays: only its own sign-out puts away what it keeps on the device.
                if (isSignedOut()) {
                    signInToTestAccount(account).onFailure { error ->
                        logger.w(error) { "The sign-in to the ${account.name} test account at launch failed" }
                    }
                }
            }
        }
    }

    private companion object {
        const val LOG_TAG = "DevSignIn"
    }
}
