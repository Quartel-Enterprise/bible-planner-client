package com.quare.bibleplanner.core.provider.room.db

import androidx.room3.migration.AutoMigrationSpec
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.async.executeSQL

// Why: "finished" now comes from finishedAtEpochMillis, so an episode finished before it keeps counting as listened.
class Migration23To24Spec : AutoMigrationSpec {
    override suspend fun onPostMigrate(connection: SQLiteConnection) {
        connection.executeSQL(
            "UPDATE episode_progress SET finishedAtEpochMillis = updatedAtEpochMillis WHERE isFinished = 1",
        )
    }
}
