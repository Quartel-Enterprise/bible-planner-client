package com.quare.bibleplanner.core.provider.appcheck.di

import com.quare.bibleplanner.core.provider.appcheck.NoAppCheckTokenProvider
import com.quare.bibleplanner.core.provider.appcheck.domain.service.AppCheckTokenProvider
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.bind
import org.koin.dsl.module

val appCheckModule = module {
    // Why: each platform with App Check replaces this in its own module, loaded after this one.
    factoryOf(::NoAppCheckTokenProvider).bind<AppCheckTokenProvider>()
}
