package com.quare.bibleplanner.watch.storescreenshots

import com.quare.bibleplanner.core.watch.domain.usecase.SeedWatchContent
import com.quare.bibleplanner.core.watch.presentation.daycomplete.WatchDayCompleteUiState
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerUiState
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUiState
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningUiState
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderUiState
import com.quare.bibleplanner.core.watch.storescreenshots.createSampleDayComplete
import com.quare.bibleplanner.core.watch.storescreenshots.createSampleEpisodePlayer
import com.quare.bibleplanner.core.watch.storescreenshots.createSampleFreeEpisode
import com.quare.bibleplanner.core.watch.storescreenshots.createSampleListening
import com.quare.bibleplanner.core.watch.storescreenshots.createSampleReader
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
 * Why: the App Store's listing (docs/store-listing-screenshots.md#apple-watch-captures) and the README's image show the
 * Apple Watch on the sample reading of the other devices. Swift calls start in place of initializeKoinForWatch, so
 * nothing syncs and no account is needed: a database and a DataStore of its own, made fresh, a server that refuses every
 * call, and the plan's days read. Only a Debug Xcode build compiles this folder (-Pbibleplanner.storeScreenshots=true).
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

    fun createReader(languageTag: String): WatchReaderUiState.Loaded = createSampleReader(languageTag)

    fun createListening(languageTag: String): WatchListeningUiState = createSampleListening(languageTag)

    fun createDayComplete(): WatchDayCompleteUiState.Loaded = createSampleDayComplete()

    fun createEpisodes(languageTag: String): WatchEpisodesUiState = createSampleFreeEpisode(languageTag)

    fun createEpisodePlayer(
        languageTag: String,
        coverUrl: String?,
    ): WatchEpisodePlayerUiState = createSampleEpisodePlayer(
        tag = languageTag,
        coverUrl = coverUrl,
    )
}
