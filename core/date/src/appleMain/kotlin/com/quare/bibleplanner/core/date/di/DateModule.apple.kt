package com.quare.bibleplanner.core.date.di

import com.quare.bibleplanner.core.date.AppleObserveTimeZoneChanges
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.date.DeviceClockTimestampProvider
import com.quare.bibleplanner.core.date.NetworkTimeTimestampProvider
import com.quare.bibleplanner.core.date.ObserveTimeZoneChanges
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

internal actual val platformDateModule: Module = module {
    singleOf(::DeviceClockTimestampProvider)
    singleOf(::NetworkTimeTimestampProvider).bind<CurrentTimestampProvider>()
    factoryOf(::AppleObserveTimeZoneChanges).bind<ObserveTimeZoneChanges>()
}
