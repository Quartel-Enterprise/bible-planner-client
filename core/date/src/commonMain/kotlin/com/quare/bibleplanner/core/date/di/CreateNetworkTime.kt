package com.quare.bibleplanner.core.date.di

import com.quare.bibleplanner.core.date.DeviceClockTimestampProvider
import com.quare.bibleplanner.core.date.NetworkTimeTimestampProvider
import org.koin.core.definition.KoinDefinition
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import kotlin.time.TimeSource

// Why: each platform names the clock that goes on counting while its devices sleep.
internal fun Module.createNetworkTime(timeSource: TimeSource): KoinDefinition<NetworkTimeTimestampProvider> {
    singleOf(::DeviceClockTimestampProvider)
    return single {
        NetworkTimeTimestampProvider(
            httpClient = get(),
            deviceClockTimestampProvider = get(),
            timeSource = timeSource,
            applicationScope = get(),
        )
    }
}
