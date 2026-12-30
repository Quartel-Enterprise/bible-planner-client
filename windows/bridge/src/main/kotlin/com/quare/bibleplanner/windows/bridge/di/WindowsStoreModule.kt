package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.inappupdate.domain.usecase.CheckForUpdate
import com.quare.bibleplanner.core.inappupdate.domain.usecase.StartUpdate
import com.quare.bibleplanner.core.provider.platform.domain.usecase.RequestInAppReview
import com.quare.bibleplanner.windows.bridge.reporting.ReportingConfig
import com.quare.bibleplanner.windows.bridge.store.CheckStoreForUpdate
import com.quare.bibleplanner.windows.bridge.store.RequestStoreKey
import com.quare.bibleplanner.windows.bridge.store.RequestStoreReview
import com.quare.bibleplanner.windows.bridge.store.StartStoreUpdate
import com.quare.bibleplanner.windows.bridge.store.StoreRequestQueue
import kotlinx.coroutines.MainScope
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

// Why: takes the place of the JVM's own, which has no store to ask.
internal val windowsStoreModule = module {
    singleOf(::StoreRequestQueue)
    factoryOf(::RequestStoreKey)
    singleOf(::RequestStoreReview).bind<RequestInAppReview>()
    factory<CheckForUpdate> {
        CheckStoreForUpdate(
            queue = get(),
            runningVersion = ReportingConfig.read().appVersion,
        )
    }
    single<StartUpdate> {
        StartStoreUpdate(
            queue = get(),
            isBackgroundWorkInProgress = get(),
            appForegroundStateHolder = get(),
            trackEvent = get(),
            scope = MainScope(),
        )
    }
}
