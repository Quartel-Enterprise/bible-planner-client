package com.quare.bibleplanner.core.devsignin.domain.usecase

import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount

fun interface SignInToTestAccount {
    suspend operator fun invoke(account: TestAccount): Result<Unit>
}
