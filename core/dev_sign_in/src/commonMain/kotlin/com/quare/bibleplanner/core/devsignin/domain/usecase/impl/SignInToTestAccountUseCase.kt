package com.quare.bibleplanner.core.devsignin.domain.usecase.impl

import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount
import com.quare.bibleplanner.core.devsignin.domain.provider.DevSignInSecretProvider
import com.quare.bibleplanner.core.devsignin.domain.repository.DevSignInRepository
import com.quare.bibleplanner.core.devsignin.domain.usecase.IsTestSignInAvailable
import com.quare.bibleplanner.core.devsignin.domain.usecase.SignInToTestAccount
import com.quare.bibleplanner.core.utils.suspendRunCatching

internal class SignInToTestAccountUseCase(
    private val isTestSignInAvailable: IsTestSignInAvailable,
    private val secretProvider: DevSignInSecretProvider,
    private val repository: DevSignInRepository,
) : SignInToTestAccount {
    override suspend fun invoke(account: TestAccount): Result<Unit> = suspendRunCatching {
        check(
            isTestSignInAvailable(),
        ) { "This build can't sign in to a test account: it is no debug build, or has no secret" }
        repository.signIn(
            account = account,
            secret = secretProvider(),
        )
    }
}
