package com.quare.bibleplanner.core.provider.room.db

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class Migration23To24SpecTest {
    private val spec = Migration23To24Spec()
    private lateinit var connection: SQLiteConnection

    @BeforeTest
    fun setUp() {
        connection = BundledSQLiteDriver().open(":memory:")
        connection.execSQL(
            "CREATE TABLE episode_progress (book TEXT NOT NULL, episode INTEGER NOT NULL, language TEXT NOT NULL, " +
                "positionSeconds REAL NOT NULL, isFinished INTEGER NOT NULL, updatedAtEpochMillis INTEGER NOT NULL, " +
                "finishedAtEpochMillis INTEGER, unfinishedAtEpochMillis INTEGER, isPendingSync INTEGER NOT NULL, " +
                "PRIMARY KEY(book, episode, language))",
        )
        connection.execSQL(
            "INSERT INTO episode_progress (book, episode, language, positionSeconds, isFinished, " +
                "updatedAtEpochMillis, isPendingSync) VALUES " +
                "('genesis', $FINISHED_EPISODE, 'pt-BR', 600.0, 1, $FINISHED_UPDATED_AT, 0), " +
                "('genesis', $UNFINISHED_EPISODE, 'pt-BR', 30.0, 0, 2000, 0)",
        )
    }

    @AfterTest
    fun tearDown() {
        connection.close()
    }

    @Test
    fun `GIVEN a finished row WHEN migrating THEN stamps it finished at its last update`() = runTest {
        // When
        spec.onPostMigrate(connection)

        // Then
        assertEquals(FINISHED_UPDATED_AT, finishedAt(episode = FINISHED_EPISODE))
    }

    @Test
    fun `GIVEN an unfinished row WHEN migrating THEN leaves it without a finished stamp`() = runTest {
        // When
        spec.onPostMigrate(connection)

        // Then
        assertNull(finishedAt(episode = UNFINISHED_EPISODE))
    }

    @Test
    fun `GIVEN rows WHEN migrating THEN leaves every unfinished stamp empty`() = runTest {
        // When
        spec.onPostMigrate(connection)

        // Then
        assertEquals(
            0,
            countRows("SELECT COUNT(*) FROM episode_progress WHERE unfinishedAtEpochMillis IS NOT NULL"),
        )
    }

    private fun finishedAt(episode: Int): Long? {
        val statement = connection.prepare("SELECT finishedAtEpochMillis FROM episode_progress WHERE episode = ?")
        statement.bindLong(
            index = 1,
            value = episode.toLong(),
        )
        statement.step()
        val value = if (statement.isNull(0)) null else statement.getLong(0)
        statement.close()
        return value
    }

    private fun countRows(sql: String): Int {
        val statement = connection.prepare(sql)
        statement.step()
        return statement.getLong(0).toInt().also { statement.close() }
    }

    private companion object {
        const val FINISHED_EPISODE = 1
        const val UNFINISHED_EPISODE = 2
        const val FINISHED_UPDATED_AT = 1_000L
    }
}
