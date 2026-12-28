package com.quare.bibleplanner.core.date.di

import com.quare.bibleplanner.core.date.DeviceClockTimestampProvider
import com.quare.bibleplanner.core.date.NetworkTimeTimestampProvider
import org.koin.core.definition.KoinDefinition
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import kotlin.time.TimeSource

/*
 * Why: each platform names the clock that goes on counting while its devices sleep. It is a definition of its own, and
 * not passed straight to the constructor, because the tests that verify the Koin graph look for each parameter there.
 */
internal fun Module.createNetworkTime(timeSource: TimeSource): KoinDefinition<NetworkTimeTimestampProvider> {
    single<TimeSource> { timeSource }
    singleOf(::DeviceClockTimestampProvider)
    return singleOf(::NetworkTimeTimestampProvider)
}
