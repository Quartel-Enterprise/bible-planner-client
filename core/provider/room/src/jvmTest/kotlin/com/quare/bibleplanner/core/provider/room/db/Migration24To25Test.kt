package com.quare.bibleplanner.core.provider.room.db

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.quare.bibleplanner.core.provider.room.dao.HIGHLIGHT_BOOK_ID
import com.quare.bibleplanner.core.provider.room.dao.HIGHLIGHT_CHAPTER
import com.quare.bibleplanner.core.provider.room.dao.HIGHLIGHT_VERSION_ID
import com.quare.bibleplanner.core.provider.room.dao.highlightRange
import com.quare.bibleplanner.core.provider.room.dao.wholeVerseHighlight
import com.quare.bibleplanner.core.provider.room.entity.VerseHighlightEntity
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class Migration24To25Test {
    private val synced = wholeVerseHighlight(
        verseNumber = 1,
        color = "yellow",
        updatedAt = 10L,
        isPendingSync = false,
    )
    private val pending = wholeVerseHighlight(
        verseNumber = 2,
        color = "c:200:50",
        updatedAt = 20L,
        isPendingSync = true,
    )
    private val syncedRemoval = wholeVerseHighlight(
        verseNumber = 3,
        color = null,
        updatedAt = 30L,
        isPendingSync = false,
    )
    private val pendingRemoval = wholeVerseHighlight(
        verseNumber = 4,
        color = null,
        updatedAt = 40L,
        isPendingSync = true,
    )
    private val stored = listOf(synced, pending, syncedRemoval, pendingRemoval)

    private lateinit var migration: MigrationTestDatabase
    private lateinit var database: AppDatabase

    @BeforeTest
    fun setUp() {
        migration = MigrationTestDatabase(
            version = 24,
            insertRows = { connection -> stored.forEach { connection.insertVersion24Highlight(it) } },
        )
        database = migration.database
    }

    @AfterTest
    fun tearDown() {
        migration.close()
    }

    @Test
    fun `GIVEN highlights of version 24 WHEN migrating THEN keeps each one as a whole verse`() = runTest {
        // When
        val highlights = readHighlights()

        // Then
        assertEquals(
            expected = stored,
            actual = highlights,
        )
    }

    @Test
    fun `GIVEN pending highlights of version 24 WHEN migrating THEN still has them to sync`() = runTest {
        // When
        val highlights = database.verseHighlightDao().getPendingSyncHighlights()

        // Then
        assertEquals(
            expected = setOf(pending, pendingRemoval),
            actual = highlights.toSet(),
        )
    }

    @Test
    fun `GIVEN highlights of version 24 WHEN storing a range on one of the verses THEN keeps both`() = runTest {
        // Given
        val range = highlightRange(verseNumber = synced.verseNumber)

        // When
        database.verseHighlightRangeDao().upsertRanges(listOf(range))

        // Then
        assertEquals(
            expected = listOf(range),
            actual = database
                .verseHighlightRangeDao()
                .getRanges(
                    bibleVersionId = HIGHLIGHT_VERSION_ID,
                    bookId = HIGHLIGHT_BOOK_ID,
                    chapterNumber = HIGHLIGHT_CHAPTER,
                    verseNumbers = stored.map { it.verseNumber },
                ).map { it.range },
        )
        assertEquals(
            expected = stored,
            actual = readHighlights(),
        )
    }

    private suspend fun readHighlights(): List<VerseHighlightEntity> = database
        .verseHighlightDao()
        .getHighlights(
            bibleVersionId = HIGHLIGHT_VERSION_ID,
            bookId = HIGHLIGHT_BOOK_ID,
            chapterNumber = HIGHLIGHT_CHAPTER,
            verseNumbers = stored.map { it.verseNumber },
        ).sortedBy { it.verseNumber }

    private fun SQLiteConnection.insertVersion24Highlight(highlight: VerseHighlightEntity) {
        val color = highlight.color?.let { "'$it'" } ?: "NULL"
        val pendingFlag = if (highlight.isPendingSync) 1 else 0
        execSQL(
            "INSERT INTO verse_highlights (bibleVersionId, bookId, chapterNumber, verseNumber, color, " +
                "updatedAtEpochMillis, isPendingSync) VALUES ('${highlight.bibleVersionId}', " +
                "'${highlight.bookId}', ${highlight.chapterNumber}, ${highlight.verseNumber}, $color, " +
                "${highlight.updatedAtEpochMillis}, $pendingFlag)",
        )
    }
}
