package com.quare.bibleplanner.core.devsignin.domain.usecase.impl

import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount
import com.quare.bibleplanner.core.devsignin.domain.provider.DevSignInSecretProvider
import com.quare.bibleplanner.core.devsignin.domain.repository.DevSignInRepository
import com.quare.bibleplanner.core.devsignin.domain.usecase.IsTestSignInAvailable
import com.quare.bibleplanner.core.devsignin.domain.usecase.SignInToTestAccount
import com.quare.bibleplanner.core.devsignin.domain.usecase.SignInToTestAccountIfSignedOut
import com.quare.bibleplanner.core.user.domain.usecase.IsSignedOut
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class SignInToTestAccountUseCase(
    private val isTestSignInAvailable: IsTestSignInAvailable,
    private val secretProvider: DevSignInSecretProvider,
    private val repository: DevSignInRepository,
    private val isSignedOut: IsSignedOut,
    private val applicationScope: ApplicationScope,
) : SignInToTestAccount {
    // Why: the login's button and a launch may ask at once, and two sign-ins would race for the session.
    private val mutex = Mutex()

    // Why: the same lock as the sign-in below, which a launch asks for instead.
    val ifSignedOut: SignInToTestAccountIfSignedOut = SignInToTestAccountIfSignedOut { account ->
        signIn(
            account = account,
            keepsSignedInAccount = true,
        )
    }

    override suspend fun invoke(account: TestAccount): Result<Unit> = signIn(
        account = account,
        keepsSignedInAccount = false,
    )

    /*
     * Why: in the application's scope, so a login closed halfway doesn't stop it between the one-time token and the
     * session it buys.
     */
    private suspend fun signIn(
        account: TestAccount,
        keepsSignedInAccount: Boolean,
    ): Result<Unit> = applicationScope
        .async {
            mutex.withLock {
                suspendRunCatching {
                    check(
                        isTestSignInAvailable(),
                    ) { "This build can't sign in to a test account: it is no debug build, or has no secret" }
                    if (!keepsSignedInAccount || isSignedOut()) {
                        repository.signIn(
                            account = account,
                            secret = secretProvider(),
                        )
                    }
                }
            }
        }.await()
}
