package com.quare.bibleplanner.core.provider.room.db

import androidx.sqlite.execSQL
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class Migration27To28Test {
    private lateinit var migration: MigrationTestDatabase
    private lateinit var database: AppDatabase

    @BeforeTest
    fun setUp() {
        migration = MigrationTestDatabase(
            version = 27,
            insertRows = { connection ->
                connection.execSQL(
                    "INSERT INTO books (id, isRead, isFavorite, isFavoritePendingSync) VALUES ('GEN', 0, 0, 0)",
                )
                connection.execSQL(
                    "INSERT INTO chapters (id, number, bookId, isRead, isReadPendingSync) VALUES (1, 1, 'GEN', 0, 0)",
                )
                connection.execSQL(
                    "INSERT INTO verses (id, number, chapterId, isRead, isReadPendingSync) VALUES (11, 1, 1, 0, 0)",
                )
                connection.execSQL(
                    "INSERT INTO bible_versions (id, status, totalChapters, contentVersion) " +
                        "VALUES ('ACF', 'DONE', 1189, '1.0.0')",
                )
                connection.execSQL(
                    "INSERT INTO verse_texts (id, verseId, bibleVersionId, text) VALUES (1, 11, 'ACF', 'Stored')",
                )
            },
        )
        database = migration.database
    }

    @AfterTest
    fun tearDown() {
        migration.close()
    }

    @Test
    fun `GIVEN a version downloaded on version 27 WHEN migrating THEN keeps its text counted as downloaded`() =
        runTest {
            // When
            val downloadedChapters = database.verseDao().countChaptersWithVersesByVersion("ACF")

            // Then
            assertEquals(
                expected = 1,
                actual = downloadedChapters,
            )
            assertEquals(
                expected = listOf("Stored"),
                actual = database
                    .verseDao()
                    .getVersesWithTextsByChapterId(1L)
                    .flatMap { verse -> verse.texts.map { it.text } },
            )
        }
}
