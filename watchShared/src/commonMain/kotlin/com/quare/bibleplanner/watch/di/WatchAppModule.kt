package com.quare.bibleplanner.watch.di

import com.quare.bibleplanner.core.watch.domain.usecase.ScheduleStaleWatchSync
import com.quare.bibleplanner.core.watch.domain.usecase.ScheduleWatchSync
import com.quare.bibleplanner.watch.startup.InitializeWatchContent
import com.quare.bibleplanner.watch.sync.WatchSyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.bind
import org.koin.dsl.module

internal val watchAppModule: Module = module {
    factoryOf(::InitializeWatchContent)
    single {
        WatchSyncScheduler(
            coroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
            refreshWatchData = get(),
            networkConnectivityObserver = get(),
        )
    }.bind<ScheduleWatchSync>()
    single<ScheduleStaleWatchSync> { ScheduleStaleWatchSync(get<WatchSyncScheduler>()::requestUnlessPending) }
}
