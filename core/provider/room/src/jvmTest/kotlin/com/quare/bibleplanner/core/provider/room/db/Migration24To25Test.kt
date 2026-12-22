package com.quare.bibleplanner.core.provider.room.db

import androidx.room3.Room
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import com.quare.bibleplanner.core.provider.room.dao.HIGHLIGHT_BOOK_ID
import com.quare.bibleplanner.core.provider.room.dao.HIGHLIGHT_CHAPTER
import com.quare.bibleplanner.core.provider.room.dao.HIGHLIGHT_VERSION_ID
import com.quare.bibleplanner.core.provider.room.dao.highlightRange
import com.quare.bibleplanner.core.provider.room.dao.wholeVerseHighlight
import com.quare.bibleplanner.core.provider.room.entity.VerseHighlightEntity
import kotlinx.coroutines.test.runTest
import java.io.File
import kotlin.io.path.createTempDirectory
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

    private lateinit var directory: File
    private lateinit var database: AppDatabase

    @BeforeTest
    fun setUp() {
        directory = createTempDirectory("migration-24-to-25").toFile()
        val file = File(directory, "version24.db")
        createVersion24Database(file)
        database = Room
            .databaseBuilder<AppDatabase>(name = file.absolutePath)
            .setDriver(BundledSQLiteDriver())
            .build()
    }

    @AfterTest
    fun tearDown() {
        database.close()
        directory.deleteRecursively()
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

    private fun createVersion24Database(file: File) {
        val connection = BundledSQLiteDriver().open(file.absolutePath)
        version24Statements().forEach(connection::execSQL)
        stored.forEach { highlight -> connection.insertVersion24Highlight(highlight) }
        connection.execSQL("PRAGMA user_version = 24")
        connection.close()
    }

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

    /*
     * The tables and indices of the exported schema, then Room's own setup queries. Gradle runs the tests from the
     * module's folder. Read with a regex because no JSON library is on this test classpath.
     */
    private fun version24Statements(): List<String> {
        val schema = File(SCHEMA_PATH).readText()
        var tableName = ""
        val createStatements = Regex("\"(tableName|createSql)\": \"([^\"]*)\"").findAll(schema).mapNotNull { match ->
            val (key, value) = match.destructured
            if (key == "tableName") {
                tableName = value
                null
            } else {
                value.replace(
                    oldValue = "\${TABLE_NAME}",
                    newValue = tableName,
                )
            }
        }
        val setupQueries = Regex("\"([^\"]+)\"")
            .findAll(schema.substringAfter("\"setupQueries\":"))
            .map { it.groupValues[1] }
        return createStatements.toList() + setupQueries
    }

    private companion object {
        const val SCHEMA_PATH = "schemas/com.quare.bibleplanner.core.provider.room.db.AppDatabase/24.json"
    }
}
