package com.quare.bibleplanner.core.provider.billing.domain.usecase

import com.quare.bibleplanner.core.prostatus.domain.usecase.IsProUserUseCase

internal class IsFreeUserUseCaseImpl(
    private val isProUser: IsProUserUseCase,
) : IsFreeUserUseCase {
    override suspend fun invoke(): Boolean = !isProUser()
}
