package com.quare.bibleplanner.core.devsignin.domain.usecase.impl

import com.quare.bibleplanner.core.devsignin.domain.provider.DevSignInSecretProvider
import com.quare.bibleplanner.core.devsignin.domain.usecase.IsTestSignInAvailable
import com.quare.bibleplanner.core.utils.IsDebugBuild

internal class IsTestSignInAvailableUseCase(
    private val isDebugBuild: IsDebugBuild,
    private val secretProvider: DevSignInSecretProvider,
) : IsTestSignInAvailable {
    override fun invoke(): Boolean = isDebugBuild() && secretProvider().isNotBlank()
}
