package com.quare.bibleplanner.core.devsignin.data.repository

import com.quare.bibleplanner.core.devsignin.data.datasource.DevSignInRemoteDataSource
import com.quare.bibleplanner.core.devsignin.data.dto.DevSignInRequestDto
import com.quare.bibleplanner.core.devsignin.domain.model.TestAccount
import com.quare.bibleplanner.core.devsignin.domain.repository.DevSignInRepository

internal class DevSignInRepositoryImpl(
    private val remoteDataSource: DevSignInRemoteDataSource,
) : DevSignInRepository {
    override suspend fun signIn(
        account: TestAccount,
        secret: String,
    ) {
        val response = remoteDataSource.fetchSignIn(
            DevSignInRequestDto(
                secret = secret,
                account = account.toName(),
            ),
        )
        remoteDataSource.signIn(response.tokenHash)
    }

    private fun TestAccount.toName(): String = when (this) {
        TestAccount.FREE -> FREE_ACCOUNT
        TestAccount.PRO -> PRO_ACCOUNT
    }

    private companion object {
        const val FREE_ACCOUNT = "free"
        const val PRO_ACCOUNT = "pro"
    }
}
