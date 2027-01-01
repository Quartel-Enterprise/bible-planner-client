package com.quare.bibleplanner.core.sync.di

import com.quare.bibleplanner.core.sync.data.InitialSyncStatusHolder
import com.quare.bibleplanner.core.sync.data.SnapshotPuller
import com.quare.bibleplanner.core.sync.data.SyncCoordinator
import com.quare.bibleplanner.core.sync.domain.usecase.ClearAllSyncedLocalData
import com.quare.bibleplanner.core.sync.domain.usecase.ClearAllSyncedLocalDataUseCase
import com.quare.bibleplanner.core.sync.domain.usecase.ObserveInitialSyncStatus
import com.quare.bibleplanner.core.sync.domain.usecase.ObserveSync
import com.quare.bibleplanner.core.sync.domain.usecase.PushAllPending
import com.quare.bibleplanner.core.sync.domain.usecase.PushAllPendingUseCase
import com.quare.bibleplanner.core.sync.domain.usecase.SyncOnce
import com.quare.bibleplanner.core.sync.domain.usecase.SyncOnceUseCase
import org.koin.dsl.bind
import org.koin.dsl.module

val syncModule = module {
    single { InitialSyncStatusHolder() } bind ObserveInitialSyncStatus::class
    single {
        SnapshotPuller(
            synchronizers = getAll(),
            runInTransaction = get(),
            trackEvent = get(),
        )
    }
    single<ObserveSync> {
        SyncCoordinator(
            observeAuthenticatedSession = get(),
            backgroundSession = get(),
            synchronizers = getAll(),
            snapshotPuller = get(),
            realtime = get(),
            currentTimestampProvider = get(),
            appForegroundStateHolder = get(),
            initialSyncStatusHolder = get(),
            trackEvent = get(),
        )
    }
    factory<SyncOnce> {
        SyncOnceUseCase(
            observeAuthenticatedSession = get(),
            isSignedOut = get(),
            backgroundSession = get(),
            synchronizers = getAll(),
            snapshotPuller = get(),
        )
    }
    single<PushAllPending> {
        PushAllPendingUseCase(
            backgroundSession = get(),
            synchronizers = getAll(),
        )
    }
    single<ClearAllSyncedLocalData> {
        ClearAllSyncedLocalDataUseCase(synchronizers = getAll())
    }
}
