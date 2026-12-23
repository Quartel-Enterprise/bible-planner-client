package com.quare.bibleplanner.watch

import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.watch.sync.WatchSyncScheduler
import org.koin.mp.KoinPlatform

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
    suspend fun syncInBackground(): Boolean = koin.get<WatchSyncScheduler>().syncInBackground()
}
