package com.quare.bibleplanner.core.devsignin.di

import com.quare.bibleplanner.core.devsignin.data.datasource.DevSignInRemoteDataSource
import com.quare.bibleplanner.core.devsignin.data.datasource.DevSignInRemoteDataSourceImpl
import com.quare.bibleplanner.core.devsignin.data.repository.DevSignInRepositoryImpl
import com.quare.bibleplanner.core.devsignin.domain.provider.DevSignInSecretProvider
import com.quare.bibleplanner.core.devsignin.domain.repository.DevSignInRepository
import com.quare.bibleplanner.core.devsignin.domain.usecase.IsTestSignInAvailable
import com.quare.bibleplanner.core.devsignin.domain.usecase.SignInToTestAccount
import com.quare.bibleplanner.core.devsignin.domain.usecase.SignInToTestAccountAtLaunch
import com.quare.bibleplanner.core.devsignin.domain.usecase.SignInToTestAccountIfSignedOut
import com.quare.bibleplanner.core.devsignin.domain.usecase.impl.IsTestSignInAvailableUseCase
import com.quare.bibleplanner.core.devsignin.domain.usecase.impl.SignInToTestAccountAtLaunchUseCase
import com.quare.bibleplanner.core.devsignin.domain.usecase.impl.SignInToTestAccountUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

private const val NO_SECRET = ""

val devSignInModule = module {
    /*
     * Why: whoever has a build can read what is baked into it, so the shared code carries no secret. An app that offers
     * the test accounts binds its own provider over this one, which finds the secret only in a debug build made on a
     * developer's machine.
     */
    factory<DevSignInSecretProvider> { DevSignInSecretProvider { NO_SECRET } }
    factoryOf(::DevSignInRemoteDataSourceImpl).bind<DevSignInRemoteDataSource>()
    factoryOf(::DevSignInRepositoryImpl).bind<DevSignInRepository>()
    factoryOf(::IsTestSignInAvailableUseCase).bind<IsTestSignInAvailable>()
    // Why: one for the app, so the login's button and a launch share the lock that keeps their sign-ins apart.
    singleOf(::SignInToTestAccountUseCase).bind<SignInToTestAccount>()
    factory<SignInToTestAccountIfSignedOut> { get<SignInToTestAccountUseCase>().ifSignedOut }
    factoryOf(::SignInToTestAccountAtLaunchUseCase).bind<SignInToTestAccountAtLaunch>()
}
