package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.SeriesProgressSummaryModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class SeriesCompletionCelebratorTest {
    private lateinit var celebrator: SeriesCompletionCelebrator
    private lateinit var celebratedCount: MutableStateFlow<Int?>
    private lateinit var observedBookIds: MutableList<BookId>
    private lateinit var markedCelebrations: MutableList<Pair<BookId, Int>>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    @BeforeTest
    fun setUp() {
        celebratedCount = MutableStateFlow(4)
        observedBookIds = mutableListOf()
        markedCelebrations = mutableListOf()
        trackedEvents = mutableListOf()
        celebrator = SeriesCompletionCelebrator(
            shownCelebrations = ShownSeriesCelebrations(),
            observeCelebratedEpisodeCount = { bookId ->
                observedBookIds += bookId
                celebratedCount
            },
            markSeriesCelebrated = { bookId, episodeCount ->
                markedCelebrations += bookId to episodeCount
                celebratedCount.value = episodeCount
            },
            trackEvent = TrackEvent { name, params -> trackedEvents += name to params },
        )
    }

    @Test
    fun `GIVEN a series never celebrated WHEN it is completed THEN its count is pending`() {
        // When
        val pending = celebrator.findPendingCelebrationOrNull(
            summary = completedSummary(episodeCount = 5),
            celebratedEpisodeCount = null,
        )

        // Then
        assertEquals(5, pending)
    }

    @Test
    fun `GIVEN a series celebrated with fewer episodes WHEN it is completed THEN the new count is pending`() {
        // When
        val pending = celebrator.findPendingCelebrationOrNull(
            summary = completedSummary(episodeCount = 7),
            celebratedEpisodeCount = 5,
        )

        // Then
        assertEquals(7, pending)
    }

    @Test
    fun `GIVEN a series celebrated with its episodes WHEN it is completed THEN nothing is pending`() {
        // When
        val pending = celebrator.findPendingCelebrationOrNull(
            summary = completedSummary(episodeCount = 5),
            celebratedEpisodeCount = 5,
        )

        // Then
        assertNull(pending)
    }

    @Test
    fun `GIVEN a series celebrated with more episodes WHEN it is completed with fewer THEN nothing is pending`() {
        // When
        val pending = celebrator.findPendingCelebrationOrNull(
            summary = completedSummary(episodeCount = 4),
            celebratedEpisodeCount = 5,
        )

        // Then
        assertNull(pending)
    }

    @Test
    fun `GIVEN a series not completed WHEN checking THEN nothing is pending`() {
        // When
        val pending = celebrator.findPendingCelebrationOrNull(
            summary = SeriesProgressSummaryModel(
                listenedCount = 4,
                episodeCount = 5,
                percent = 80,
                isCompleted = false,
            ),
            celebratedEpisodeCount = null,
        )

        // Then
        assertNull(pending)
    }

    @Test
    fun `GIVEN a book WHEN observing its celebrated count THEN reads the one saved for it`() = runTest {
        // When
        val count = celebrator.observeCelebratedCount(BookId.EXO).first()

        // Then
        assertEquals(4, count)
        assertEquals(listOf(BookId.EXO), observedBookIds)
    }

    @Test
    fun `GIVEN a celebration on screen WHEN the screen shows it THEN saves the count and tracks it`() = runTest {
        // When
        celebrator.markShown(
            bookId = BookId.EXO,
            episodeCount = 5,
            source = "episode_player",
        )

        // Then
        assertEquals(listOf(BookId.EXO to 5), markedCelebrations)
        assertEquals(
            listOf(
                "episode_series_completed" to mapOf<String, Any>(
                    "book_id" to "exo",
                    "episode_count" to 5,
                    "source" to "episode_player",
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN a celebration shown on one screen WHEN its save is pending THEN another screen counts it`() = runTest {
        // Given
        val saved = MutableStateFlow<Int?>(null)
        val shown = ShownSeriesCelebrations()
        val onScreen = createUnsavedCelebrator(
            saved = saved,
            shown = shown,
        )
        val otherScreen = createUnsavedCelebrator(
            saved = saved,
            shown = shown,
        )

        // When
        onScreen.markShown(
            bookId = BookId.EXO,
            episodeCount = 5,
            source = "episode_player",
        )

        // Then
        assertEquals(5, otherScreen.observeCelebratedCount(BookId.EXO).first())
    }

    private fun createUnsavedCelebrator(
        saved: MutableStateFlow<Int?>,
        shown: ShownSeriesCelebrations,
    ): SeriesCompletionCelebrator = SeriesCompletionCelebrator(
        observeCelebratedEpisodeCount = { saved },
        markSeriesCelebrated = { _, _ -> },
        trackEvent = TrackEvent { _, _ -> },
        shownCelebrations = shown,
    )
}

private fun completedSummary(episodeCount: Int): SeriesProgressSummaryModel = SeriesProgressSummaryModel(
    listenedCount = episodeCount,
    episodeCount = episodeCount,
    percent = 100,
    isCompleted = true,
)
