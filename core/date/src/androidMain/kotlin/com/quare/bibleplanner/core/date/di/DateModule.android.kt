package com.quare.bibleplanner.core.date.di

import com.quare.bibleplanner.core.date.AndroidObserveSystemTimeZone
import com.quare.bibleplanner.core.date.AndroidTrustedTimestampProvider
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.date.DeviceClockTimestampProvider
import com.quare.bibleplanner.core.date.NetworkTimeTimestampProvider
import com.quare.bibleplanner.core.date.ObserveSystemTimeZone
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

internal actual val platformDateModule: Module = module {
    singleOf(::DeviceClockTimestampProvider)
    singleOf(::NetworkTimeTimestampProvider)
    singleOf(::AndroidTrustedTimestampProvider).bind<CurrentTimestampProvider>()
    factoryOf(::AndroidObserveSystemTimeZone).bind<ObserveSystemTimeZone>()
}
