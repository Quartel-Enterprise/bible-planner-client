package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.provider.appcheck.domain.service.AppCheckTokenProvider
import com.quare.bibleplanner.windows.bridge.appcheck.AppCheckDebugConfig
import com.quare.bibleplanner.windows.bridge.appcheck.CachedAppCheckTokenProvider
import com.quare.bibleplanner.windows.bridge.appcheck.FirebaseExchangeDebugToken
import com.quare.bibleplanner.windows.bridge.appcheck.LoadStoreAppCheckToken
import com.quare.bibleplanner.windows.bridge.appcheck.StoreKeyQueue
import com.quare.bibleplanner.windows.bridge.appcheck.WindowsAppCheckDataSourceImpl
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeSource

/*
 * Why: the Microsoft Store only answers for the app it installed. A development build has the debug token instead or,
 * without its file, the shared provider, which sends no token.
 */
internal fun createWindowsAppCheckModule(
    debugConfig: AppCheckDebugConfig?,
    isDevelopment: Boolean,
): Module = module {
    singleOf(::StoreKeyQueue)
    if (debugConfig != null) {
        single<AppCheckTokenProvider> {
            CachedAppCheckTokenProvider(
                loadToken = FirebaseExchangeDebugToken(
                    config = debugConfig,
                    httpClient = get(),
                    json = get(),
                ),
                retryDelay = Duration.ZERO,
                timeSource = TimeSource.Monotonic,
                applicationScope = get(),
            )
        }
    } else if (!isDevelopment) {
        single<AppCheckTokenProvider> {
            CachedAppCheckTokenProvider(
                loadToken = LoadStoreAppCheckToken(
                    dataSource = WindowsAppCheckDataSourceImpl(
                        // Why: the Supabase client itself needs this provider to be created.
                        functions = inject(),
                        json = get(),
                    ),
                    requestStoreKey = get<StoreKeyQueue>()::request,
                ),
                retryDelay = 1.minutes,
                timeSource = TimeSource.Monotonic,
                applicationScope = get(),
            )
        }
    }
}
