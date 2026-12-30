package com.quare.bibleplanner.core.provider.appcheck.di

import com.quare.bibleplanner.core.provider.appcheck.domain.service.AppCheckTokenProvider
import com.quare.bibleplanner.core.provider.appcheck.exchange.AppCheckDebugConfig
import com.quare.bibleplanner.core.provider.appcheck.exchange.CachedAppCheckTokenProvider
import com.quare.bibleplanner.core.provider.appcheck.exchange.FirebaseExchangeDebugToken
import org.koin.core.module.Module
import org.koin.dsl.module
import kotlin.time.Duration
import kotlin.time.TimeSource

/*
 * Why: Firebase has no App Check SDK for the JVM, so a development build there (the Windows app's process, the agent
 * CLI) trades the debug token for an App Check token itself. Loaded over the shared provider, which sends no token.
 */
fun createDebugTokenAppCheckModule(config: AppCheckDebugConfig): Module = module {
    single<AppCheckTokenProvider> {
        CachedAppCheckTokenProvider(
            loadToken = FirebaseExchangeDebugToken(
                config = config,
                httpClient = get(),
                json = get(),
            ),
            retryDelay = Duration.ZERO,
            timeSource = TimeSource.Monotonic,
            applicationScope = get(),
        )
    }
}
