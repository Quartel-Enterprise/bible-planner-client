package com.quare.bibleplanner.core.provider.appcheck.di

import com.quare.bibleplanner.core.provider.appcheck.CachedAppCheckTokenProvider
import com.quare.bibleplanner.core.provider.appcheck.data.datasource.FirebaseExchangeDebugToken
import com.quare.bibleplanner.core.provider.appcheck.domain.model.AppCheckDebugConfig
import com.quare.bibleplanner.core.provider.appcheck.domain.service.AppCheckTokenProvider
import org.koin.core.module.Module
import org.koin.dsl.module
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeSource

// Why: a token Firebase refuses (one not registered with the app) is asked for again after a while, not on every call.
private val retryDelay: Duration = 1.minutes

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
            retryDelay = retryDelay,
            timeSource = TimeSource.Monotonic,
            applicationScope = get(),
        )
    }
}
