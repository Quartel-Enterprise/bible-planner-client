package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningDayModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.watch.fake.FakeWatchListeningController
import com.quare.bibleplanner.core.watch.fake.chapterLocation
import com.quare.bibleplanner.core.watch.fake.dayLocation
import com.quare.bibleplanner.core.watch.fake.listeningSession
import com.quare.bibleplanner.core.watch.fake.wholeChapterSegment
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class IsWatchListeningActiveUseCaseTest {
    private val day = dayLocation(
        weekNumber = 1,
        dayNumber = 1,
    )
    private val otherDay = dayLocation(
        weekNumber = 1,
        dayNumber = 2,
    )
    private val genesis1 = chapterLocation(
        bookId = BookId.GEN,
        chapterNumber = 1,
    )
    private val genesis2 = chapterLocation(
        bookId = BookId.GEN,
        chapterNumber = 2,
    )
    private val dayReading = ListeningDayModel(
        location = day,
        segments = listOf(wholeChapterSegment(genesis1), wholeChapterSegment(genesis2)),
    )

    private lateinit var isWatchListeningActive: IsWatchListeningActiveUseCase

    @Test
    fun `GIVEN nothing playing WHEN asking about the day or a chapter THEN neither is active`() {
        // Given
        prepareScenario(session = null)

        // When
        val isDayActive = isWatchListeningActive(
            day = day,
            segment = null,
        )
        val isChapterActive = isWatchListeningActive(
            day = day,
            segment = wholeChapterSegment(genesis1),
        )

        // Then
        assertFalse(isDayActive)
        assertFalse(isChapterActive)
    }

    @Test
    fun `GIVEN the reading of the day playing WHEN asking about that day THEN it is active`() {
        // Given
        prepareScenario(session = dayReadingSession(ListeningStatusModel.PLAYING))

        // When
        val isActive = isWatchListeningActive(
            day = day,
            segment = null,
        )

        // Then
        assertTrue(isActive)
    }

    @Test
    fun `GIVEN the reading of the day paused WHEN asking about that day THEN it is active`() {
        // Given
        prepareScenario(session = dayReadingSession(ListeningStatusModel.PAUSED))

        // When
        val isActive = isWatchListeningActive(
            day = day,
            segment = null,
        )

        // Then
        assertTrue(isActive)
    }

    @Test
    fun `GIVEN the reading of the day playing WHEN asking about another day THEN it is not active`() {
        // Given
        prepareScenario(session = dayReadingSession(ListeningStatusModel.PLAYING))

        // When
        val isActive = isWatchListeningActive(
            day = otherDay,
            segment = null,
        )

        // Then
        assertFalse(isActive)
    }

    @Test
    fun `GIVEN the next chapter locked by the free limit WHEN asking about that day THEN it is not active`() {
        // Given
        prepareScenario(session = dayReadingSession(ListeningStatusModel.NEXT_LOCKED))

        // When
        val isActive = isWatchListeningActive(
            day = day,
            segment = null,
        )

        // Then
        assertFalse(isActive)
    }

    @Test
    fun `GIVEN a chapter the server refused at the free limit WHEN asking about that day THEN it is not active`() {
        // Given
        prepareScenario(session = dayReadingSession(ListeningStatusModel.LIMIT_REACHED))

        // When
        val isActive = isWatchListeningActive(
            day = day,
            segment = null,
        )

        // Then
        assertFalse(isActive)
    }

    @Test
    fun `GIVEN a chapter that ended before a locked one WHEN it still waits for its mark THEN it is active`() {
        // Given
        prepareScenario(session = dayReadingSession(ListeningStatusModel.NEXT_LOCKED).copy(finishedChapter = genesis1))

        // When
        val isActive = isWatchListeningActive(
            day = day,
            segment = null,
        )

        // Then
        assertTrue(isActive)
    }

    @Test
    fun `GIVEN the reading of the day finished WHEN asking about that day THEN it is not active`() {
        // Given
        prepareScenario(session = dayReadingSession(ListeningStatusModel.FINISHED))

        // When
        val isActive = isWatchListeningActive(
            day = day,
            segment = null,
        )

        // Then
        assertFalse(isActive)
    }

    @Test
    fun `GIVEN a chapter playing by itself WHEN asking about the reading of its day THEN it is not active`() {
        // Given
        prepareScenario(session = chapterSession(ListeningStatusModel.PLAYING))

        // When
        val isActive = isWatchListeningActive(
            day = day,
            segment = null,
        )

        // Then
        assertFalse(isActive)
    }

    @Test
    fun `GIVEN a chapter playing by itself WHEN asking about it THEN it is active`() {
        // Given
        prepareScenario(session = chapterSession(ListeningStatusModel.PLAYING))

        // When
        val isActive = isWatchListeningActive(
            day = day,
            segment = wholeChapterSegment(genesis1),
        )

        // Then
        assertTrue(isActive)
    }

    @Test
    fun `GIVEN the reading of the day on a chapter WHEN asking about that chapter THEN it is active`() {
        // Given
        prepareScenario(session = dayReadingSession(ListeningStatusModel.PLAYING))

        // When
        val isActive = isWatchListeningActive(
            day = day,
            segment = wholeChapterSegment(genesis1),
        )

        // Then
        assertTrue(isActive)
    }

    @Test
    fun `GIVEN the reading of the day on a chapter WHEN asking about another of its chapters THEN it is not active`() {
        // Given
        prepareScenario(session = dayReadingSession(ListeningStatusModel.PLAYING))

        // When
        val isActive = isWatchListeningActive(
            day = day,
            segment = wholeChapterSegment(genesis2),
        )

        // Then
        assertFalse(isActive)
    }

    @Test
    fun `GIVEN a chapter that finished WHEN asking about it THEN it is not active`() {
        // Given
        prepareScenario(session = chapterSession(ListeningStatusModel.FINISHED))

        // When
        val isActive = isWatchListeningActive(
            day = day,
            segment = wholeChapterSegment(genesis1),
        )

        // Then
        assertFalse(isActive)
    }

    @Test
    fun `GIVEN some verses of a chapter playing WHEN asking about its other verses THEN they are not active`() {
        // Given
        val firstHalf = wholeChapterSegment(genesis1).copy(
            startVerse = 1,
            endVerse = 15,
        )
        val secondHalf = wholeChapterSegment(genesis1).copy(
            startVerse = 16,
            endVerse = 31,
        )
        prepareScenario(session = chapterSession(ListeningStatusModel.PLAYING).copy(segment = firstHalf))

        // When
        val isFirstHalfActive = isWatchListeningActive(
            day = day,
            segment = firstHalf,
        )
        val isSecondHalfActive = isWatchListeningActive(
            day = day,
            segment = secondHalf,
        )

        // Then
        assertTrue(isFirstHalfActive)
        assertFalse(isSecondHalfActive)
    }

    private fun dayReadingSession(status: ListeningStatusModel): ListeningSessionModel = listeningSession(
        chapter = genesis1,
        status = status,
        day = dayReading,
    )

    private fun chapterSession(status: ListeningStatusModel): ListeningSessionModel = listeningSession(
        chapter = genesis1,
        status = status,
    )

    private fun prepareScenario(session: ListeningSessionModel?) {
        isWatchListeningActive = IsWatchListeningActiveUseCase(FakeWatchListeningController(session))
    }
}
