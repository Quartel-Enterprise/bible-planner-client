package com.quare.bibleplanner.core.provider.room.dao

import com.quare.bibleplanner.core.provider.room.createInMemoryDatabase
import com.quare.bibleplanner.core.provider.room.db.AppDatabase
import com.quare.bibleplanner.core.provider.room.entity.VerseHighlightEntity
import com.quare.bibleplanner.core.provider.room.relation.VerseHighlightRangeRow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class VerseHighlightDaoTest {
    private lateinit var database: AppDatabase
    private lateinit var dao: VerseHighlightDao
    private lateinit var rangeDao: VerseHighlightRangeDao

    @BeforeTest
    fun setUp() {
        database = createInMemoryDatabase()
        dao = database.verseHighlightDao()
        rangeDao = database.verseHighlightRangeDao()
    }

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `GIVEN a range on the same verse WHEN observing the chapter THEN lists only the whole verse`() = runTest {
        // Given
        val wholeVerse = wholeVerseHighlight()
        prepareScenario(
            highlights = listOf(wholeVerse),
            ranges = listOf(highlightRange()),
        )

        // When
        val highlights = dao
            .getChapterHighlightsFlow(
                bibleVersionId = HIGHLIGHT_VERSION_ID,
                bookId = HIGHLIGHT_BOOK_ID,
                chapterNumber = HIGHLIGHT_CHAPTER,
            ).first()

        // Then
        assertEquals(
            expected = listOf(wholeVerse),
            actual = highlights,
        )
    }

    @Test
    fun `GIVEN a range on the same verse WHEN observing the version THEN lists only the whole verse`() = runTest {
        // Given
        val wholeVerse = wholeVerseHighlight()
        prepareScenario(
            highlights = listOf(wholeVerse),
            ranges = listOf(highlightRange()),
        )

        // When
        val highlights = dao.getVersionHighlightsFlow(HIGHLIGHT_VERSION_ID).first()

        // Then
        assertEquals(
            expected = listOf(wholeVerse),
            actual = highlights,
        )
    }

    @Test
    fun `GIVEN a verse with only a range WHEN reading both verses THEN returns only the whole verse one`() = runTest {
        // Given
        val wholeVerse = wholeVerseHighlight()
        val otherVerse = HIGHLIGHT_VERSE + 1
        prepareScenario(
            highlights = listOf(wholeVerse),
            ranges = listOf(highlightRange(), highlightRange(verseNumber = otherVerse)),
        )

        // When
        val highlights = dao.getHighlights(
            bibleVersionId = HIGHLIGHT_VERSION_ID,
            bookId = HIGHLIGHT_BOOK_ID,
            chapterNumber = HIGHLIGHT_CHAPTER,
            verseNumbers = listOf(HIGHLIGHT_VERSE, otherVerse),
        )

        // Then
        assertEquals(
            expected = listOf(wholeVerse),
            actual = highlights,
        )
    }

    @Test
    fun `GIVEN a range of the same colour WHEN reading by colour THEN returns only the whole verse`() = runTest {
        // Given
        val wholeVerse = wholeVerseHighlight(color = "green")
        prepareScenario(
            highlights = listOf(wholeVerse),
            ranges = listOf(highlightRange(color = "green")),
        )

        // When
        val highlights = dao.getHighlightsByColor("green")

        // Then
        assertEquals(
            expected = listOf(wholeVerse),
            actual = highlights,
        )
    }

    @Test
    fun `GIVEN a pending range WHEN reading the pending highlights THEN returns only the whole verse`() = runTest {
        // Given
        val wholeVerse = wholeVerseHighlight(isPendingSync = true)
        prepareScenario(
            highlights = listOf(wholeVerse),
            ranges = listOf(highlightRange(isPendingSync = true)),
        )

        // When
        val highlights = dao.getPendingSyncHighlights()

        // Then
        assertEquals(
            expected = listOf(wholeVerse),
            actual = highlights,
        )
    }

    @Test
    fun `GIVEN a pending range WHEN observing the pending highlights THEN lists only the whole verse`() = runTest {
        // Given
        val wholeVerse = wholeVerseHighlight(isPendingSync = true)
        prepareScenario(
            highlights = listOf(wholeVerse),
            ranges = listOf(highlightRange(isPendingSync = true)),
        )

        // When
        val highlights = dao.getPendingSyncHighlightsFlow().first()

        // Then
        assertEquals(
            expected = listOf(wholeVerse),
            actual = highlights,
        )
    }

    @Test
    fun `GIVEN a range pending at the same time WHEN marking the verse synced THEN keeps the range pending`() =
        runTest {
            // Given
            val range = highlightRange(isPendingSync = true)
            prepareScenario(
                highlights = listOf(wholeVerseHighlight(isPendingSync = true)),
                ranges = listOf(range),
            )

            // When
            dao.markHighlightSynced(
                bibleVersionId = HIGHLIGHT_VERSION_ID,
                bookId = HIGHLIGHT_BOOK_ID,
                chapterNumber = HIGHLIGHT_CHAPTER,
                verseNumber = HIGHLIGHT_VERSE,
                syncedUpdatedAt = 10L,
            )

            // Then
            assertEquals(
                expected = emptyList(),
                actual = dao.getPendingSyncHighlights(),
            )
            assertEquals(
                expected = listOf(range),
                actual = rangeDao.getPendingSyncRanges(),
            )
        }

    @Test
    fun `GIVEN an older range on the verse WHEN applying a newer remote highlight THEN leaves the range as it was`() =
        runTest {
            // Given
            val range = highlightRange(updatedAt = 10L)
            val remote = wholeVerseHighlight(
                color = "green",
                updatedAt = 20L,
            )
            prepareScenario(
                highlights = listOf(wholeVerseHighlight(updatedAt = 10L)),
                ranges = listOf(range),
            )

            // When
            dao.applyRemoteHighlight(remote)

            // Then
            assertEquals(
                expected = listOf(remote),
                actual = readWholeVerse(),
            )
            assertEquals(
                expected = listOf(range),
                actual = rangeDao.getRangesByColor("yellow"),
            )
        }

    @Test
    fun `GIVEN a verse with only a range WHEN applying a remote highlight THEN stores it beside the range`() = runTest {
        // Given
        val range = highlightRange()
        val remote = wholeVerseHighlight(color = "green")
        prepareScenario(
            highlights = emptyList(),
            ranges = listOf(range),
        )

        // When
        dao.applyRemoteHighlight(remote)

        // Then
        assertEquals(
            expected = listOf(remote),
            actual = readWholeVerse(),
        )
        assertEquals(
            expected = listOf(range),
            actual = rangeDao.getRangesByColor("yellow"),
        )
    }

    @Test
    fun `GIVEN both kinds WHEN deleting every highlight THEN keeps the ranges`() = runTest {
        // Given
        val range = highlightRange()
        prepareScenario(
            highlights = listOf(wholeVerseHighlight()),
            ranges = listOf(range),
        )

        // When
        dao.deleteAllHighlights()

        // Then
        assertEquals(
            expected = emptyList(),
            actual = readWholeVerse(),
        )
        assertEquals(
            expected = listOf(range),
            actual = rangeDao.getRangesByColor("yellow"),
        )
    }

    private suspend fun readWholeVerse(): List<VerseHighlightEntity> = dao.getHighlights(
        bibleVersionId = HIGHLIGHT_VERSION_ID,
        bookId = HIGHLIGHT_BOOK_ID,
        chapterNumber = HIGHLIGHT_CHAPTER,
        verseNumbers = listOf(HIGHLIGHT_VERSE),
    )

    private suspend fun prepareScenario(
        highlights: List<VerseHighlightEntity>,
        ranges: List<VerseHighlightRangeRow>,
    ) {
        dao.upsertHighlights(highlights)
        rangeDao.upsertRanges(ranges)
    }
}
