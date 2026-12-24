package com.quare.bibleplanner.storescreenshots

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.quare.bibleplanner.core.datastore.DataStoreFactory
import com.quare.bibleplanner.core.datastore.createCommonDataStore
import com.quare.bibleplanner.core.provider.room.db.AppDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory

private const val DIRECTORY_NAME = "store-screenshots"
private const val DATABASE_FILE_NAME = "store-screenshots.db"

/*
 * Why: every Apple device's capture runs on a database and a DataStore of its own, in a folder made fresh on each launch,
 * so it never reads or changes the app's. Compiled into :shared and :watchShared alike.
 */
@OptIn(ExperimentalForeignApi::class)
internal fun createFreshStoreScreenshotsDirectory(): String {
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

internal fun createStoreScreenshotsStorageModule(directory: String): Module = module {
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
