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
import org.koin.dsl.bind
import org.koin.dsl.module

val syncModule = module {
    single { InitialSyncStatusHolder() } bind ObserveInitialSyncStatus::class
    single<ObserveSync> {
        SyncCoordinator(
            observeAuthenticatedSession = get(),
            synchronizers = getAll(),
            snapshotPuller = SnapshotPuller(
                synchronizers = getAll(),
                trackEvent = get(),
            ),
            realtime = get(),
            currentTimestampProvider = get(),
            appForegroundStateHolder = get(),
            initialSyncStatusHolder = get(),
            trackEvent = get(),
        )
    }
    single<PushAllPending> {
        PushAllPendingUseCase(synchronizers = getAll())
    }
    single<ClearAllSyncedLocalData> {
        ClearAllSyncedLocalDataUseCase(synchronizers = getAll())
    }
}
