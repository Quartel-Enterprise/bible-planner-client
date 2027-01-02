package com.quare.bibleplanner.core.watch.presentation.listening

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningDayModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSegmentModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.model.plan.PassageModel
import com.quare.bibleplanner.core.plan.data.mapper.ChaptersRangeMapper
import com.quare.bibleplanner.core.plan.testing.chaptersPassage
import com.quare.bibleplanner.core.plan.testing.planDay
import com.quare.bibleplanner.core.watch.fake.chapterLocation
import com.quare.bibleplanner.core.watch.fake.dayLocation
import com.quare.bibleplanner.core.watch.fake.genesisVerses
import com.quare.bibleplanner.core.watch.fake.storedBook
import com.quare.bibleplanner.core.watch.fake.wholeBookPassage
import com.quare.bibleplanner.core.watch.fake.wholeChapterSegment
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPassagesMapper
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class WatchListeningDayMapperTest {
    private val location = dayLocation(
        weekNumber = 1,
        dayNumber = 1,
    )
    private val genesis1To2 = chaptersPassage(
        bookId = BookId.GEN,
        chapterNumbers = 1..2,
    )
    private val jonah = wholeBookPassage(BookId.JON)
    private val mapper = WatchListeningDayMapper(WatchDayPassagesMapper(ChaptersRangeMapper()))

    @Test
    fun `GIVEN chapters and a whole book WHEN mapping the day THEN every chapter is a segment in order`() {
        // Given
        val passages = listOf(genesis1To2, jonah)

        // When
        val day = map(passages)

        // Then
        assertEquals(
            ListeningDayModel(
                location = location,
                segments = listOf(
                    genesis(1),
                    genesis(2),
                    jonah(1),
                    jonah(2),
                    jonah(3),
                    jonah(4),
                ).map(::wholeChapterSegment),
            ),
            day.listeningDay,
        )
        assertEquals(3, day.rows.size)
    }

    @Test
    fun `GIVEN a chapter split by the plan WHEN mapping the day THEN its segment holds only those verses`() {
        // Given
        val passages = listOf(
            genesisVerses(
                startVerse = 2,
                endVerse = 3,
            ),
        )

        // When
        val day = map(passages)

        // Then
        assertEquals(
            listOf(
                ListeningSegmentModel(
                    chapter = genesis(1),
                    startVerse = 2,
                    endVerse = 3,
                ),
            ),
            day.listeningDay.segments,
        )
    }

    @Test
    fun `GIVEN nothing read WHEN mapping the day THEN starts from its first chapter`() {
        // Given
        val passages = listOf(genesis1To2, jonah)

        // When
        val day = map(passages)

        // Then
        assertEquals(genesis(1), day.firstUnreadChapter)
    }

    @Test
    fun `GIVEN the first chapter read WHEN mapping the day THEN starts from the next one`() {
        // Given
        val readChapters = setOf(1)

        // When
        val day = map(
            passages = listOf(genesis1To2, jonah),
            readGenesisChapters = readChapters,
        )

        // Then
        assertEquals(genesis(2), day.firstUnreadChapter)
        assertEquals(
            listOf(genesis(2), jonah(1), jonah(2), jonah(3), jonah(4)),
            day.listeningDay.segments.map(ListeningSegmentModel::chapter),
        )
    }

    @Test
    fun `GIVEN only the whole book unread WHEN mapping the day THEN starts from its first chapter`() {
        // Given
        val readChapters = setOf(1, 2)

        // When
        val day = map(
            passages = listOf(genesis1To2, jonah),
            readGenesisChapters = readChapters,
        )

        // Then
        assertEquals(jonah(1), day.firstUnreadChapter)
    }

    @Test
    fun `GIVEN a whole book read before an unread chapter WHEN mapping the day THEN starts from that chapter`() {
        // Given
        val passages = listOf(jonah.copy(isRead = true), genesis1To2)

        // When
        val day = map(passages)

        // Then
        assertEquals(genesis(1), day.firstUnreadChapter)
    }

    @Test
    fun `GIVEN a day all read WHEN mapping it THEN starts from its first chapter`() {
        // Given
        val passages = listOf(genesis1To2, jonah.copy(isRead = true))

        // When
        val day = map(
            passages = passages,
            readGenesisChapters = setOf(1, 2),
        )

        // Then
        assertEquals(genesis(1), day.firstUnreadChapter)
    }

    @Test
    fun `GIVEN chapters and a whole book WHEN mapping the day THEN each row ends with its last chapter`() {
        // Given
        val passages = listOf(genesis1To2, jonah)

        // When
        val day = map(passages)

        // Then
        assertEquals(
            mapOf(
                genesis(1) to day.rows[0],
                genesis(2) to day.rows[1],
                jonah(4) to day.rows[2],
            ),
            day.rowByLastChapter,
        )
    }

    @Test
    fun `GIVEN a whole book not stored on the watch WHEN mapping the day THEN there is nothing to play`() {
        // Given
        val books = emptyList<BookDataModel>()

        // When
        val day = mapper.map(
            location = location,
            planDay = planDay(
                number = 1,
                passages = listOf(jonah),
            ),
            books = books,
        )

        // Then
        assertTrue(day.listeningDay.segments.isEmpty())
        assertNull(day.firstUnreadChapter)
        assertTrue(day.rowByLastChapter.isEmpty())
    }

    @Test
    fun `GIVEN a day with no reading WHEN mapping it THEN there is nothing to play`() {
        // Given
        val passages = emptyList<PassageModel>()

        // When
        val day = map(passages)

        // Then
        assertTrue(day.rows.isEmpty())
        assertTrue(day.listeningDay.segments.isEmpty())
        assertNull(day.firstUnreadChapter)
    }

    private fun map(
        passages: List<PassageModel>,
        readGenesisChapters: Set<Int> = emptySet(),
    ): WatchListeningDay = mapper.map(
        location = location,
        planDay = planDay(
            number = 1,
            passages = passages,
        ),
        books = listOf(
            storedBook(
                bookId = BookId.GEN,
                chapterCount = 3,
                readChapters = readGenesisChapters,
            ),
            storedBook(
                bookId = BookId.JON,
                chapterCount = 4,
                readChapters = emptySet(),
            ),
        ),
    )

    private fun genesis(chapterNumber: Int): ChapterLocationModel = chapterLocation(
        bookId = BookId.GEN,
        chapterNumber = chapterNumber,
    )

    private fun jonah(chapterNumber: Int): ChapterLocationModel = chapterLocation(
        bookId = BookId.JON,
        chapterNumber = chapterNumber,
    )
}
