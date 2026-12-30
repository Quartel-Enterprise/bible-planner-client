package com.quare.bibleplanner.core.devsignin.domain.repository

import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount

internal fun interface DevSignInRepository {
    suspend fun signIn(
        account: TestAccount,
        secret: String,
    )
}
