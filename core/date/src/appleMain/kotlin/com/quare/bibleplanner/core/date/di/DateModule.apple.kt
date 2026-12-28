package com.quare.bibleplanner.core.date.di

import com.quare.bibleplanner.core.date.AppleObserveSystemTimeZone
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.date.ObserveSystemTimeZone
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.bind
import org.koin.dsl.module
import kotlin.time.TimeSource

internal actual val platformDateModule: Module = module {
    createNetworkTime(TimeSource.Monotonic).bind<CurrentTimestampProvider>()
    factoryOf(::AppleObserveSystemTimeZone).bind<ObserveSystemTimeZone>()
}
