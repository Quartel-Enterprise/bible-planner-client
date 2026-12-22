package com.quare.bibleplanner.core.provider.room.dao

import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatus
import com.quare.bibleplanner.core.provider.room.createInMemoryDatabase
import com.quare.bibleplanner.core.provider.room.db.AppDatabase
import com.quare.bibleplanner.core.provider.room.entity.BibleVersionEntity
import com.quare.bibleplanner.core.provider.room.entity.BookEntity
import com.quare.bibleplanner.core.provider.room.entity.ChapterEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseHighlightEntity
import com.quare.bibleplanner.core.provider.room.entity.VerseTextEntity
import com.quare.bibleplanner.core.provider.room.relation.NumberedVerseText
import com.quare.bibleplanner.core.provider.room.relation.VerseHighlightRangeRow
import com.quare.bibleplanner.core.provider.room.relation.VerseHighlightRangeWithText
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class VerseHighlightRangeDaoTest {
    private lateinit var database: AppDatabase
    private lateinit var dao: VerseHighlightRangeDao
    private lateinit var wholeVerseDao: VerseHighlightDao

    @BeforeTest
    fun setUp() {
        database = createInMemoryDatabase()
        dao = database.verseHighlightRangeDao()
        wholeVerseDao = database.verseHighlightDao()
    }

    @AfterTest
    fun tearDown() {
        database.close()
    }

    @Test
    fun `GIVEN every kind of mark WHEN observing the chapter THEN lists its live ranges by verse and start`() =
        runTest {
            // Given
            val second = highlightRange(startOffset = 20)
            val first = highlightRange(startOffset = 0)
            val earlierVerse = highlightRange(
                verseNumber = 2,
                startOffset = 30,
            )
            prepareScenario(
                ranges = listOf(
                    second,
                    first,
                    earlierVerse,
                    highlightRange(
                        startOffset = 40,
                        color = null,
                    ),
                    highlightRange(chapterNumber = 4),
                    highlightRange(bookId = "MRK"),
                    highlightRange(bibleVersionId = OTHER_VERSION_ID),
                ),
                highlights = listOf(wholeVerseHighlight()),
            )

            // When
            val ranges = chapterRangesFlow().first()

            // Then
            assertEquals(
                expected = listOf(earlierVerse, first, second),
                actual = ranges.map { it.range },
            )
        }

    @Test
    fun `GIVEN every kind of mark WHEN observing the version THEN lists the live ranges of all its chapters`() =
        runTest {
            // Given
            val laterChapter = highlightRange(chapterNumber = 4)
            val first = highlightRange(startOffset = 0)
            val second = highlightRange(startOffset = 20)
            prepareScenario(
                ranges = listOf(
                    laterChapter,
                    second,
                    first,
                    highlightRange(
                        startOffset = 40,
                        color = null,
                    ),
                    highlightRange(bibleVersionId = OTHER_VERSION_ID),
                ),
                highlights = listOf(wholeVerseHighlight()),
            )

            // When
            val ranges = dao.getVersionRangesFlow(HIGHLIGHT_VERSION_ID).first()

            // Then
            assertEquals(
                expected = listOf(first, second, laterChapter),
                actual = ranges.map { it.range },
            )
        }

    @Test
    fun `GIVEN every kind of mark WHEN reading some verses THEN returns only their live ranges`() = runTest {
        // Given
        val first = highlightRange(startOffset = 0)
        val second = highlightRange(startOffset = 20)
        prepareScenario(
            ranges = listOf(
                second,
                first,
                highlightRange(
                    startOffset = 40,
                    color = null,
                ),
                highlightRange(verseNumber = 17),
                highlightRange(chapterNumber = 4),
                highlightRange(bookId = "MRK"),
                highlightRange(bibleVersionId = OTHER_VERSION_ID),
            ),
            highlights = listOf(wholeVerseHighlight()),
        )

        // When
        val ranges = readVerseRanges()

        // Then
        assertEquals(
            expected = listOf(first, second),
            actual = ranges.map { it.range },
        )
    }

    @Test
    fun `GIVEN a verse stored in two versions WHEN reading each version THEN brings the text of that version`() =
        runTest {
            // Given
            val range = highlightRange()
            val otherVersionRange = highlightRange(bibleVersionId = OTHER_VERSION_ID)
            prepareScenario(ranges = listOf(range, otherVersionRange))
            seedVerses()
            storeText(TEXT)
            storeText(
                text = OTHER_VERSION_TEXT,
                bibleVersionId = OTHER_VERSION_ID,
            )

            // When
            val ranges = listOf(HIGHLIGHT_VERSION_ID, OTHER_VERSION_ID).flatMap { versionId ->
                dao.getVersionRangesFlow(versionId).first()
            }

            // Then
            assertEquals(
                expected = listOf(
                    VerseHighlightRangeWithText(
                        range = range,
                        verseText = TEXT,
                    ),
                    VerseHighlightRangeWithText(
                        range = otherVersionRange,
                        verseText = OTHER_VERSION_TEXT,
                    ),
                ),
                actual = ranges,
            )
        }

    @Test
    fun `GIVEN a downloaded version WHEN observing the chapter THEN brings the text of each verse`() = runTest {
        // Given
        prepareScenario(ranges = listOf(highlightRange(), highlightRange(verseNumber = 17)))
        seedVerses()
        storeText(TEXT)
        storeText(
            text = NEXT_TEXT,
            verseNumber = 17,
        )

        // When
        val ranges = chapterRangesFlow().first()

        // Then
        assertEquals(
            expected = listOf<String?>(TEXT, NEXT_TEXT),
            actual = ranges.map { it.verseText },
        )
    }

    @Test
    fun `GIVEN a downloaded version WHEN reading a verse THEN brings its text with every range`() = runTest {
        // Given
        prepareScenario(ranges = listOf(highlightRange(), highlightRange(startOffset = 20)))
        seedVerses()
        storeText(TEXT)

        // When
        val ranges = readVerseRanges()

        // Then
        assertEquals(
            expected = listOf<String?>(TEXT, TEXT),
            actual = ranges.map { it.verseText },
        )
    }

    @Test
    fun `GIVEN only another version downloaded WHEN reading the ranges THEN brings them without a text`() = runTest {
        // Given
        val range = highlightRange()
        prepareScenario(ranges = listOf(range))
        seedVerses()
        storeText(
            text = OTHER_VERSION_TEXT,
            bibleVersionId = OTHER_VERSION_ID,
        )

        // When
        val reads = listOf(
            chapterRangesFlow().first(),
            dao.getVersionRangesFlow(HIGHLIGHT_VERSION_ID).first(),
            readVerseRanges(),
        )

        // Then
        val withoutText = VerseHighlightRangeWithText(
            range = range,
            verseText = null,
        )
        assertEquals(
            expected = List(reads.size) { listOf(withoutText) },
            actual = reads,
        )
    }

    @Test
    fun `GIVEN an observed chapter WHEN the verse text changes THEN emits the range with the new text`() = runTest {
        // Given
        prepareScenario(ranges = listOf(highlightRange()))
        seedVerses()
        storeText(TEXT)
        val emissions = observe(chapterRangesFlow())

        // When
        storeText(NEXT_TEXT)

        // Then
        assertEquals(
            expected = NEXT_TEXT,
            actual = emissions.awaitTextOtherThan(TEXT),
        )
    }

    @Test
    fun `GIVEN an observed version not downloaded WHEN its text arrives THEN emits the range with the text`() =
        runTest {
            // Given
            prepareScenario(ranges = listOf(highlightRange()))
            seedVerses()
            val emissions = observe(dao.getVersionRangesFlow(HIGHLIGHT_VERSION_ID))

            // When
            storeText(TEXT)

            // Then
            assertEquals(
                expected = TEXT,
                actual = emissions.awaitTextOtherThan(null),
            )
        }

    @Test
    fun `GIVEN stored texts WHEN reading an interval THEN returns them untrimmed and in order`() = runTest {
        // Given
        val untrimmed = "  $TEXT \n"
        prepareScenario()
        seedVerses()
        storeText(
            text = NEXT_TEXT,
            verseNumber = 17,
        )
        storeText(untrimmed)
        storeText(
            text = "Before the interval",
            verseNumber = 15,
        )
        storeText(
            text = "After the interval",
            verseNumber = 18,
        )
        storeText(
            text = OTHER_VERSION_TEXT,
            bibleVersionId = OTHER_VERSION_ID,
        )

        // When
        val texts = readInterval()

        // Then
        assertEquals(
            expected = listOf(
                NumberedVerseText(
                    verseNumber = 16,
                    text = untrimmed,
                ),
                NumberedVerseText(
                    verseNumber = 17,
                    text = NEXT_TEXT,
                ),
            ),
            actual = texts,
        )
    }

    @Test
    fun `GIVEN a version not downloaded WHEN reading an interval THEN returns no text`() = runTest {
        // Given
        prepareScenario()
        seedVerses()

        // When
        val texts = readInterval()

        // Then
        assertEquals(
            expected = emptyList(),
            actual = texts,
        )
    }

    @Test
    fun `GIVEN marks of two colours WHEN reading by colour THEN returns the ranges of that colour in any version`() =
        runTest {
            // Given
            val range = highlightRange(color = "green")
            val otherVersionRange = highlightRange(
                bibleVersionId = OTHER_VERSION_ID,
                color = "green",
            )
            prepareScenario(
                ranges = listOf(
                    range,
                    otherVersionRange,
                    highlightRange(startOffset = 20),
                ),
                highlights = listOf(wholeVerseHighlight(color = "green")),
            )

            // When
            val ranges = dao.getRangesByColor("green")

            // Then
            assertEquals(
                expected = setOf(range, otherVersionRange),
                actual = ranges.toSet(),
            )
        }

    @Test
    fun `GIVEN a pending removal and a pending verse WHEN reading the pending ranges THEN returns only the removal`() =
        runTest {
            // Given
            val removal = highlightRange(
                color = null,
                isPendingSync = true,
            )
            prepareScenario(
                ranges = listOf(removal, highlightRange(startOffset = 20)),
                highlights = listOf(wholeVerseHighlight(isPendingSync = true)),
            )

            // When
            val pending = dao.getPendingSyncRanges()

            // Then
            assertEquals(
                expected = listOf(removal),
                actual = pending,
            )
        }

    @Test
    fun `GIVEN a pending removal and a pending verse WHEN observing the pending ranges THEN lists only the removal`() =
        runTest {
            // Given
            val removal = highlightRange(
                color = null,
                isPendingSync = true,
            )
            prepareScenario(
                ranges = listOf(removal, highlightRange(startOffset = 20)),
                highlights = listOf(wholeVerseHighlight(isPendingSync = true)),
            )

            // When
            val pending = dao.getPendingSyncRangesFlow().first()

            // Then
            assertEquals(
                expected = listOf(removal),
                actual = pending,
            )
        }

    @Test
    fun `GIVEN everything on a verse pending WHEN marking one range synced THEN clears only that start offset`() =
        runTest {
            // Given
            val otherRange = highlightRange(
                startOffset = 20,
                isPendingSync = true,
            )
            val wholeVerse = wholeVerseHighlight(isPendingSync = true)
            prepareScenario(
                ranges = listOf(highlightRange(isPendingSync = true), otherRange),
                highlights = listOf(wholeVerse),
            )

            // When
            markFirstRangeSynced(syncedUpdatedAt = 10L)

            // Then
            assertEquals(
                expected = listOf(otherRange),
                actual = dao.getPendingSyncRanges(),
            )
            assertEquals(
                expected = listOf(wholeVerse),
                actual = wholeVerseDao.getPendingSyncHighlights(),
            )
        }

    @Test
    fun `GIVEN a range changed since the push WHEN marking it synced THEN keeps it pending`() = runTest {
        // Given
        val changed = highlightRange(
            updatedAt = 20L,
            isPendingSync = true,
        )
        prepareScenario(ranges = listOf(changed))

        // When
        markFirstRangeSynced(syncedUpdatedAt = 10L)

        // Then
        assertEquals(
            expected = listOf(changed),
            actual = dao.getPendingSyncRanges(),
        )
    }

    @Test
    fun `GIVEN other marks on the verse WHEN applying an unseen remote range THEN adds it beside them`() = runTest {
        // Given
        val local = highlightRange(startOffset = 20)
        val wholeVerse = wholeVerseHighlight()
        val remote = highlightRange(
            startOffset = 0,
            color = "green",
            updatedAt = 30L,
        )
        prepareScenario(
            ranges = listOf(local),
            highlights = listOf(wholeVerse),
        )

        // When
        dao.applyRemoteRange(remote)

        // Then
        assertEquals(
            expected = listOf(remote, local),
            actual = readVerseRanges().map { it.range },
        )
        assertEquals(
            expected = listOf(wholeVerse),
            actual = wholeVerseDao.getHighlightsByColor("yellow"),
        )
    }

    @Test
    fun `GIVEN an older synced range WHEN applying a newer remote one THEN takes its end colour quote and time`() =
        runTest {
            // Given
            val remote = highlightRange(
                endOffset = 3,
                color = "green",
                quote = "For",
                updatedAt = 20L,
            )
            prepareScenario(ranges = listOf(highlightRange(updatedAt = 10L)))

            // When
            dao.applyRemoteRange(remote)

            // Then
            assertEquals(
                expected = listOf(remote),
                actual = readVerseRanges().map { it.range },
            )
        }

    @Test
    fun `GIVEN a synced range WHEN applying a remote one of the same time THEN keeps the local one`() = runTest {
        // Given
        val local = highlightRange(updatedAt = 10L)
        prepareScenario(ranges = listOf(local))

        // When
        dao.applyRemoteRange(
            highlightRange(
                color = "green",
                updatedAt = 10L,
            ),
        )

        // Then
        assertEquals(
            expected = listOf(local),
            actual = readVerseRanges().map { it.range },
        )
    }

    @Test
    fun `GIVEN a synced range WHEN applying an older remote one THEN keeps the local one`() = runTest {
        // Given
        val local = highlightRange(updatedAt = 10L)
        prepareScenario(ranges = listOf(local))

        // When
        dao.applyRemoteRange(
            highlightRange(
                color = "green",
                updatedAt = 5L,
            ),
        )

        // Then
        assertEquals(
            expected = listOf(local),
            actual = readVerseRanges().map { it.range },
        )
    }

    @Test
    fun `GIVEN a pending range WHEN applying a newer remote one THEN keeps the local one pending`() = runTest {
        // Given
        val local = highlightRange(
            updatedAt = 10L,
            isPendingSync = true,
        )
        prepareScenario(ranges = listOf(local))

        // When
        dao.applyRemoteRange(
            highlightRange(
                color = "green",
                updatedAt = 20L,
            ),
        )

        // Then
        assertEquals(
            expected = listOf(local),
            actual = dao.getPendingSyncRanges(),
        )
    }

    @Test
    fun `GIVEN two synced ranges WHEN applying a newer remote removal THEN stops listing only that one`() = runTest {
        // Given
        val kept = highlightRange(startOffset = 20)
        prepareScenario(ranges = listOf(highlightRange(updatedAt = 10L), kept))

        // When
        dao.applyRemoteRange(
            highlightRange(
                color = null,
                updatedAt = 20L,
            ),
        )

        // Then
        assertEquals(
            expected = listOf(kept),
            actual = readVerseRanges().map { it.range },
        )
    }

    @Test
    fun `GIVEN a removal applied from the backend WHEN applying the older range THEN keeps it removed`() = runTest {
        // Given
        prepareScenario()
        dao.applyRemoteRange(
            highlightRange(
                color = null,
                updatedAt = 20L,
            ),
        )

        // When
        dao.applyRemoteRange(highlightRange(updatedAt = 10L))

        // Then
        assertEquals(
            expected = emptyList(),
            actual = readVerseRanges(),
        )
    }

    @Test
    fun `GIVEN both kinds WHEN deleting every range THEN keeps the whole verse`() = runTest {
        // Given
        val wholeVerse = wholeVerseHighlight()
        prepareScenario(
            ranges = listOf(
                highlightRange(),
                highlightRange(
                    startOffset = 20,
                    color = null,
                    isPendingSync = true,
                ),
            ),
            highlights = listOf(wholeVerse),
        )

        // When
        dao.deleteAllRanges()

        // Then
        assertEquals(
            expected = emptyList(),
            actual = readVerseRanges(),
        )
        assertEquals(
            expected = emptyList(),
            actual = dao.getPendingSyncRanges(),
        )
        assertEquals(
            expected = listOf(wholeVerse),
            actual = wholeVerseDao.getHighlightsByColor("yellow"),
        )
    }

    private fun chapterRangesFlow(): Flow<List<VerseHighlightRangeWithText>> = dao.getChapterRangesFlow(
        bibleVersionId = HIGHLIGHT_VERSION_ID,
        bookId = HIGHLIGHT_BOOK_ID,
        chapterNumber = HIGHLIGHT_CHAPTER,
    )

    private suspend fun readVerseRanges(): List<VerseHighlightRangeWithText> = dao.getRanges(
        bibleVersionId = HIGHLIGHT_VERSION_ID,
        bookId = HIGHLIGHT_BOOK_ID,
        chapterNumber = HIGHLIGHT_CHAPTER,
        verseNumbers = listOf(HIGHLIGHT_VERSE),
    )

    private suspend fun readInterval(): List<NumberedVerseText> = dao.getVerseTexts(
        bibleVersionId = HIGHLIGHT_VERSION_ID,
        bookId = HIGHLIGHT_BOOK_ID,
        chapterNumber = HIGHLIGHT_CHAPTER,
        firstVerse = 16,
        lastVerse = 17,
    )

    private suspend fun markFirstRangeSynced(syncedUpdatedAt: Long) {
        dao.markRangeSynced(
            bibleVersionId = HIGHLIGHT_VERSION_ID,
            bookId = HIGHLIGHT_BOOK_ID,
            chapterNumber = HIGHLIGHT_CHAPTER,
            verseNumber = HIGHLIGHT_VERSE,
            startOffset = 0,
            syncedUpdatedAt = syncedUpdatedAt,
        )
    }

    // Returns once the first value arrived, so what comes next can only be a re-emission.
    private suspend fun TestScope.observe(
        flow: Flow<List<VerseHighlightRangeWithText>>,
    ): Channel<List<VerseHighlightRangeWithText>> {
        val emissions = Channel<List<VerseHighlightRangeWithText>>(Channel.UNLIMITED)
        backgroundScope.launch { flow.collect(emissions::send) }
        emissions.receive()
        return emissions
    }

    private suspend fun Channel<List<VerseHighlightRangeWithText>>.awaitTextOtherThan(previous: String?): String? =
        consumeAsFlow()
            .first { ranges -> ranges.single().verseText != previous }
            .single()
            .verseText

    private suspend fun seedVerses() {
        listOf(HIGHLIGHT_VERSION_ID, OTHER_VERSION_ID).forEach { versionId ->
            database.bibleVersionDao().insertVersion(
                BibleVersionEntity(
                    id = versionId,
                    status = DownloadStatus.DONE,
                    totalChapters = 1,
                    contentVersion = "",
                ),
            )
        }
        database.bookDao().insertBook(
            BookEntity(
                id = HIGHLIGHT_BOOK_ID,
                isRead = false,
                isFavorite = false,
                favoriteUpdatedAt = null,
                isFavoritePendingSync = false,
            ),
        )
        database.chapterDao().insertChapter(
            ChapterEntity(
                id = CHAPTER_ID,
                number = HIGHLIGHT_CHAPTER,
                bookId = HIGHLIGHT_BOOK_ID,
                isRead = false,
                readUpdatedAt = null,
                isReadPendingSync = false,
            ),
        )
        // Inserted backwards, so the order of the rows is not the order of the verses.
        database.verseDao().insertVerses(
            (18 downTo 15).map { number ->
                VerseEntity(
                    id = verseId(number),
                    number = number,
                    chapterId = CHAPTER_ID,
                    isRead = false,
                    readUpdatedAt = null,
                    isReadPendingSync = false,
                )
            },
        )
    }

    private suspend fun storeText(
        text: String,
        bibleVersionId: String = HIGHLIGHT_VERSION_ID,
        verseNumber: Int = HIGHLIGHT_VERSE,
    ) {
        val versionOffset = if (bibleVersionId == HIGHLIGHT_VERSION_ID) 0L else 1_000L
        database.verseDao().upsertVerseTexts(
            listOf(
                VerseTextEntity(
                    id = versionOffset + verseId(verseNumber),
                    verseId = verseId(verseNumber),
                    bibleVersionId = bibleVersionId,
                    text = text,
                    heading = null,
                ),
            ),
        )
    }

    private fun verseId(verseNumber: Int): Long = 100L - verseNumber

    private suspend fun prepareScenario(
        ranges: List<VerseHighlightRangeRow> = emptyList(),
        highlights: List<VerseHighlightEntity> = emptyList(),
    ) {
        dao.upsertRanges(ranges)
        wholeVerseDao.upsertHighlights(highlights)
    }

    private companion object {
        const val OTHER_VERSION_ID = "NVI"
        const val CHAPTER_ID = 7L
        const val TEXT = "For God so loved the world"
        const val NEXT_TEXT = "For God sent not his Son into the world"
        const val OTHER_VERSION_TEXT = "Because God loved the world"
    }
}
