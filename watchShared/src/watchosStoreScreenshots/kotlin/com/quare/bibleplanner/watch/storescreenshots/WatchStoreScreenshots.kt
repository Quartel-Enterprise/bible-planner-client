package com.quare.bibleplanner.watch.storescreenshots

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.quare.bibleplanner.core.datastore.DataStoreFactory
import com.quare.bibleplanner.core.datastore.createCommonDataStore
import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.provider.room.db.AppDatabase
import com.quare.bibleplanner.core.provider.supabase.testing.createFakeSupabaseClient
import com.quare.bibleplanner.core.watch.domain.usecase.SeedWatchContent
import com.quare.bibleplanner.storescreenshots.StoreScreenshotsClock
import com.quare.bibleplanner.storescreenshots.StoreScreenshotsReader
import com.quare.bibleplanner.storescreenshots.StoreScreenshotsReading
import com.quare.bibleplanner.watch.di.watchModules
import com.quare.bibleplanner.watch.di.watchPlatformModule
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.SessionManager
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respondError
import io.ktor.http.HttpStatusCode
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory

/*
 * Why: the README's image shows the Apple Watch on the sample reading of the other devices
 * (docs/store-listing-screenshots.md#the-readme-image). Swift calls this in place of initializeKoinForWatch, so nothing
 * syncs and no account is needed: a database and a DataStore of its own, made fresh, a server that refuses every call,
 * and the plan's days read. Only a Debug Xcode build compiles this folder (-Pbibleplanner.storeScreenshots=true).
 */
object WatchStoreScreenshots {
    private const val DIRECTORY_NAME = "store-screenshots"
    private const val DATABASE_FILE_NAME = "store-screenshots.db"
    private const val SUPABASE_URL = "https://store-screenshots.supabase.co"
    private const val SUPABASE_KEY = "store-screenshots-anon-key"

    // Why: blocks the launch until the reading is there, off the main thread, so no seed step waits on it.
    @Throws(Exception::class)
    fun start() {
        val clock = StoreScreenshotsClock()
        val koin = startKoin {
            modules(
                watchModules + watchPlatformModule + createSampleModule(
                    directory = createFreshDirectory(),
                    clock = clock,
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

    private fun createSampleModule(
        directory: String,
        clock: StoreScreenshotsClock,
    ): Module = module {
        single<CurrentTimestampProvider> { clock }
        single<SessionManager> { MemorySessionManager() }
        single<SupabaseClient> {
            createFakeSupabaseClient(
                supabaseUrl = SUPABASE_URL,
                supabaseKey = SUPABASE_KEY,
                engine = MockEngine { respondError(HttpStatusCode.Unauthorized) },
                sessionManager = get(),
            )
        }
        single<RoomDatabase.Builder<AppDatabase>> {
            Room
                .databaseBuilder<AppDatabase>(name = "$directory/$DATABASE_FILE_NAME")
                .setDriver(BundledSQLiteDriver())
        }
        single<DataStoreFactory> {
            DataStoreFactory { name, _ ->
                createCommonDataStore(name) { fileName -> "$directory/$fileName" }
            }
        }
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun createFreshDirectory(): String {
        val directory = NSTemporaryDirectory() + DIRECTORY_NAME
        val fileManager = NSFileManager.defaultManager
        fileManager.removeItemAtPath(
            path = directory,
            error = null,
        )
        fileManager.createDirectoryAtPath(
            path = directory,
            withIntermediateDirectories = true,
            attributes = null,
            error = null,
        )
        return directory
    }
}
