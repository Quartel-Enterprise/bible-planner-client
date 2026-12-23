package com.quare.bibleplanner.core.watch.di

import com.quare.bibleplanner.core.watch.data.repository.WatchAccountRepositoryImpl
import com.quare.bibleplanner.core.watch.data.repository.WatchSyncRepositoryImpl
import com.quare.bibleplanner.core.watch.domain.repository.WatchAccountRepository
import com.quare.bibleplanner.core.watch.domain.repository.WatchSyncRepository
import com.quare.bibleplanner.core.watch.domain.usecase.ClearWatchData
import com.quare.bibleplanner.core.watch.domain.usecase.ClearWatchDataUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.EndRevokedWatchSession
import com.quare.bibleplanner.core.watch.domain.usecase.EndRevokedWatchSessionUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.KeepWatchAccount
import com.quare.bibleplanner.core.watch.domain.usecase.KeepWatchAccountUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.KeepWatchSynced
import com.quare.bibleplanner.core.watch.domain.usecase.KeepWatchSyncedUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveQueuedMarks
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveQueuedMarksUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveWatchPlan
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveWatchPlanUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.RefreshWatchData
import com.quare.bibleplanner.core.watch.domain.usecase.RefreshWatchDataUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.SeedWatchContent
import com.quare.bibleplanner.core.watch.domain.usecase.SeedWatchContentUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.SyncConnectedAccount
import com.quare.bibleplanner.core.watch.domain.usecase.SyncConnectedAccountUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.SyncStaleWatchData
import com.quare.bibleplanner.core.watch.domain.usecase.SyncStaleWatchDataUseCase
import com.quare.bibleplanner.core.watch.domain.usecase.TrackWatchScreen
import com.quare.bibleplanner.core.watch.domain.usecase.TrackWatchScreenUseCase
import com.quare.bibleplanner.core.watch.presentation.connect.WatchConnectPresenter
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPassagesMapper
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPresenter
import com.quare.bibleplanner.core.watch.presentation.daycomplete.WatchDayCompletePresenter
import com.quare.bibleplanner.core.watch.presentation.glance.WatchGlancePresenter
import com.quare.bibleplanner.core.watch.presentation.glance.WatchGlanceTimelinePresenter
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayPresenter
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

// Why: a presenter takes the CoroutineScope of the screen showing it, and its day if any, as Koin parameters.
val watchModule = module {
    singleOf(::WatchSyncRepositoryImpl).bind<WatchSyncRepository>()
    singleOf(::WatchAccountRepositoryImpl).bind<WatchAccountRepository>()
    factoryOf(::ObserveWatchPlanUseCase).bind<ObserveWatchPlan>()
    factoryOf(::ObserveQueuedMarksUseCase).bind<ObserveQueuedMarks>()
    factoryOf(::RefreshWatchDataUseCase).bind<RefreshWatchData>()
    factoryOf(::TrackWatchScreenUseCase).bind<TrackWatchScreen>()
    factoryOf(::ClearWatchDataUseCase).bind<ClearWatchData>()
    factoryOf(::KeepWatchAccountUseCase).bind<KeepWatchAccount>()
    factoryOf(::SyncConnectedAccountUseCase).bind<SyncConnectedAccount>()
    factoryOf(::EndRevokedWatchSessionUseCase).bind<EndRevokedWatchSession>()
    factoryOf(::WatchConnectPresenter)
    factoryOf(::KeepWatchSyncedUseCase).bind<KeepWatchSynced>()
    factoryOf(::SeedWatchContentUseCase).bind<SeedWatchContent>()
    factoryOf(::SyncStaleWatchDataUseCase).bind<SyncStaleWatchData>()
    factoryOf(::WatchDayPassagesMapper)
    factoryOf(::WatchTodayPresenter)
    factoryOf(::WatchGlancePresenter)
    factoryOf(::WatchGlanceTimelinePresenter)
    factoryOf(::WatchDayPresenter)
    factoryOf(::WatchDayCompletePresenter)
}
