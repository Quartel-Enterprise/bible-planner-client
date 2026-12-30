package com.quare.bibleplanner.core.devsignin.di

import com.quare.bibleplanner.core.devsignin.data.datasource.DevSignInRemoteDataSource
import com.quare.bibleplanner.core.devsignin.data.datasource.DevSignInRemoteDataSourceImpl
import com.quare.bibleplanner.core.devsignin.data.repository.DevSignInRepositoryImpl
import com.quare.bibleplanner.core.devsignin.domain.provider.DevSignInSecretProvider
import com.quare.bibleplanner.core.devsignin.domain.repository.DevSignInRepository
import com.quare.bibleplanner.core.devsignin.domain.usecase.IsTestSignInAvailable
import com.quare.bibleplanner.core.devsignin.domain.usecase.SignInToTestAccount
import com.quare.bibleplanner.core.devsignin.domain.usecase.impl.IsTestSignInAvailableUseCase
import com.quare.bibleplanner.core.devsignin.domain.usecase.impl.SignInToTestAccountUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.bind
import org.koin.dsl.module

private const val NO_SECRET = ""

val devSignInModule = module {
    /*
     * Why: whoever has a build can read what is baked into it, so the shared code carries no secret. A development
     * host that may sign in to a test account binds its own provider, which reads the secret when it runs.
     */
    factory<DevSignInSecretProvider> { DevSignInSecretProvider { NO_SECRET } }
    factoryOf(::DevSignInRemoteDataSourceImpl).bind<DevSignInRemoteDataSource>()
    factoryOf(::DevSignInRepositoryImpl).bind<DevSignInRepository>()
    factoryOf(::IsTestSignInAvailableUseCase).bind<IsTestSignInAvailable>()
    factoryOf(::SignInToTestAccountUseCase).bind<SignInToTestAccount>()
}
