package com.quare.bibleplanner.watch

import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.sync.domain.model.SyncOnceResult
import com.quare.bibleplanner.core.watch.domain.startup.InitializeWatchContent
import com.quare.bibleplanner.core.watch.domain.usecase.DownloadUpcomingChapters
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveUpcomingChapters
import com.quare.bibleplanner.watch.sync.WatchSyncScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.mp.KoinPlatform
import kotlin.time.Duration.Companion.seconds

object WatchLifecycle {
    private val koin get() = KoinPlatform.getKoin()

    @Throws(Exception::class)
    fun onForegrounded() {
        koin.get<AppForegroundStateHolder>().onForegrounded()
    }

    @Throws(Exception::class)
    fun onBackgrounded() {
        koin.get<AppForegroundStateHolder>().onBackgrounded()
    }

    @Throws(Exception::class)
    fun isSyncPending(): Boolean = koin.get<WatchSyncScheduler>().isPending

    @Throws(Exception::class)
    fun hasSentEverything(): Boolean = koin.get<WatchSyncScheduler>().hasSentEverything

    @Throws(Exception::class)
    suspend fun syncInBackground(): SyncOnceResult = koin.get<WatchSyncScheduler>().syncInBackground()

    // Why: the system may end an app that outlives its background refresh, so the rest is left for the next one.
    @Throws(Exception::class)
    suspend fun downloadUpcomingChapters(timeLimitSeconds: Double) {
        withTimeoutOrNull(timeLimitSeconds.seconds) {
            // Why: a version whose content changed drops the chapters that are already here.
            koin.get<InitializeWatchContent>().awaitBibleVersions()
            koin.get<DownloadUpcomingChapters>()(koin.get<ObserveUpcomingChapters>()().first())
        }
    }
}
