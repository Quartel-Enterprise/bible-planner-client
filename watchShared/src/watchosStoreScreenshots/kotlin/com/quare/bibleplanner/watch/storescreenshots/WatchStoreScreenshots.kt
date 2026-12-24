package com.quare.bibleplanner.watch.storescreenshots

import com.quare.bibleplanner.core.watch.domain.usecase.SeedWatchContent
import com.quare.bibleplanner.storescreenshots.StoreScreenshotsClock
import com.quare.bibleplanner.storescreenshots.StoreScreenshotsReader
import com.quare.bibleplanner.storescreenshots.StoreScreenshotsReading
import com.quare.bibleplanner.storescreenshots.createFreshStoreScreenshotsDirectory
import com.quare.bibleplanner.storescreenshots.createStoreScreenshotsAccountModule
import com.quare.bibleplanner.storescreenshots.createStoreScreenshotsStorageModule
import com.quare.bibleplanner.watch.di.watchModules
import com.quare.bibleplanner.watch.di.watchPlatformModule
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.koin.core.context.startKoin

/*
 * Why: the README's image shows the Apple Watch on the sample reading of the other devices
 * (docs/store-listing-screenshots.md#the-readme-image). Swift calls this in place of initializeKoinForWatch, so nothing
 * syncs and no account is needed: a database and a DataStore of its own, made fresh, a server that refuses every call,
 * and the plan's days read. Only a Debug Xcode build compiles this folder (-Pbibleplanner.storeScreenshots=true).
 */
object WatchStoreScreenshots {
    // Why: blocks the launch until the reading is there, off the main thread, so no seed step waits on it.
    @Throws(Exception::class)
    fun start() {
        val clock = StoreScreenshotsClock()
        val koin = startKoin {
            modules(
                watchModules + listOf(
                    watchPlatformModule,
                    createStoreScreenshotsStorageModule(createFreshStoreScreenshotsDirectory()),
                    createStoreScreenshotsAccountModule(
                        clock = clock,
                        createServerEngine = { MockEngine { respondError(HttpStatusCode.Unauthorized) } },
                    ),
                ),
            )
        }.koin
        runBlocking(Dispatchers.Default) {
            koin.get<SeedWatchContent>()()
            StoreScreenshotsReading(
                koin = koin,
                clock = clock,
                reader = StoreScreenshotsReader.WEEKS_IN,
            ).seed()
        }
    }
}
