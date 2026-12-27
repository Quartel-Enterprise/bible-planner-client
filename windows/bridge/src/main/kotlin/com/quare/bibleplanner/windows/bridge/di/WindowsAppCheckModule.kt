package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.provider.appcheck.domain.service.AppCheckTokenProvider
import com.quare.bibleplanner.windows.bridge.appcheck.AppCheckDebugConfig
import com.quare.bibleplanner.windows.bridge.appcheck.DebugAppCheckTokenProvider
import com.quare.bibleplanner.windows.bridge.appcheck.FirebaseExchangeDebugToken
import org.koin.core.module.Module
import org.koin.dsl.module
import kotlin.time.TimeSource

// Why: only for a development build; without its file the shared provider stays, which sends no token.
internal fun createWindowsAppCheckModule(config: AppCheckDebugConfig?): Module = module {
    if (config != null) {
        single<AppCheckTokenProvider> {
            DebugAppCheckTokenProvider(
                exchangeToken = FirebaseExchangeDebugToken(
                    config = config,
                    httpClient = get(),
                    json = get(),
                ),
                timeSource = TimeSource.Monotonic,
            )
        }
    }
}
