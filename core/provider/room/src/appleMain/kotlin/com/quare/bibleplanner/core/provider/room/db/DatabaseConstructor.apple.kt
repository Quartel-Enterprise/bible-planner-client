package com.quare.bibleplanner.core.provider.room.db

import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.quare.bibleplanner.core.provider.room.utils.DatabaseUtils
import com.quare.bibleplanner.core.utils.resolveUserDirectory
import platform.Foundation.NSDocumentDirectory

/*
 * Why: in Documents on every Apple device. The Mac app has the iOS app's bundle id, so on an Apple silicon Mac it takes
 * over the sandbox container of the iPhone and iPad app, and opens the database that app left there. The sandbox makes
 * Documents the container's own, not the user's.
 */
fun getDatabaseBuilder(): RoomDatabase.Builder<AppDatabase> = Room
    .databaseBuilder<AppDatabase>(
        name = "${resolveUserDirectory(NSDocumentDirectory)}/${DatabaseUtils.PATH}",
    ).setDriver(BundledSQLiteDriver())
