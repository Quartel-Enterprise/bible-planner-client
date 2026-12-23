package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerModel
import com.quare.bibleplanner.core.chapterlistening.testing.session
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadsModel
import com.quare.bibleplanner.core.episodes.domain.resolver.SeriesProgressSummarizer
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeEndingModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLocaleModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerInputModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class EpisodePlayerCelebrationTest {
    private val episodes = (0..2).map(::episode)
    private val completedSeries = BookSeriesModel.Loaded(
        seriesProgress(
            bookId = BookId.GEN,
            episodes = episodes,
            progress = (0..2).map { number ->
                progress(
                    episode = number,
                    isFinished = true,
                )
            },
        ),
    )
    private val unfinishedSeries = BookSeriesModel.Loaded(
        seriesProgress(
            bookId = BookId.GEN,
            episodes = episodes,
            progress = (0..1).map { number ->
                progress(
                    episode = number,
                    isFinished = true,
                )
            },
        ),
    )
    private val finishedSession = session(
        bookId = BookId.GEN,
        episode = 1,
        status = EpisodePlaybackStatusModel.FINISHED,
    )
    private lateinit var celebration: EpisodePlayerCelebration
    private lateinit var celebratedCount: MutableStateFlow<Int?>
    private lateinit var observedBookIds: MutableList<BookId>
    private lateinit var markedCelebrations: MutableList<Pair<BookId, Int>>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    @BeforeTest
    fun setUp() {
        celebratedCount = MutableStateFlow(2)
        observedBookIds = mutableListOf()
        markedCelebrations = mutableListOf()
        trackedEvents = mutableListOf()
        celebration = EpisodePlayerCelebration(
            celebrator = SeriesCompletionCelebrator(
                shownCelebrations = ShownSeriesCelebrations(),
                observeCelebratedEpisodeCount = { bookId ->
                    observedBookIds += bookId
                    celebratedCount
                },
                markSeriesCelebrated = { bookId, episodeCount ->
                    markedCelebrations += bookId to episodeCount
                },
                trackEvent = TrackEvent { name, params -> trackedEvents += name to params },
            ),
            progressSummarizer = SeriesProgressSummarizer(),
            applicationScope = ApplicationScope(CoroutineScope(UnconfinedTestDispatcher())),
        )
    }

    @Test
    fun `GIVEN the episode on screen finished the uncelebrated series WHEN checking THEN its count is pending`() {
        // Given
        val input = createInput(completedSeries)

        // When
        val pending = findPending(
            input = input,
            celebratedHere = null,
        )

        // Then
        assertEquals(3, pending)
    }

    @Test
    fun `GIVEN nothing in the player WHEN checking a completed series THEN nothing is pending`() {
        // Given
        val input = createInput(completedSeries)

        // When
        val pending = celebration.findPendingCelebrationOrNull(
            ending = ending(null),
            input = input,
            bookId = BookId.GEN,
            episodeNumber = 1,
            celebratedHereEpisodeCount = null,
        )

        // Then
        assertNull(pending)
    }

    @Test
    fun `GIVEN an episode of another book finished WHEN checking a completed series THEN nothing is pending`() {
        // Given
        val otherBookSession = finishedSession.copy(bookId = BookId.EXO)

        // When
        val pending = celebration.findPendingCelebrationOrNull(
            ending = ending(otherBookSession),
            input = createInput(completedSeries),
            bookId = BookId.GEN,
            episodeNumber = 1,
            celebratedHereEpisodeCount = null,
        )

        // Then
        assertNull(pending)
    }

    @Test
    fun `GIVEN another episode of the book finished WHEN checking a completed series THEN nothing is pending`() {
        // Given
        val otherEpisodeSession = finishedSession.copy(episode = 2)

        // When
        val pending = celebration.findPendingCelebrationOrNull(
            ending = ending(otherEpisodeSession),
            input = createInput(completedSeries),
            bookId = BookId.GEN,
            episodeNumber = 1,
            celebratedHereEpisodeCount = null,
        )

        // Then
        assertNull(pending)
    }

    @Test
    fun `GIVEN the episode on screen paused WHEN checking a completed series THEN nothing is pending`() {
        // Given
        val pausedSession = finishedSession.copy(status = EpisodePlaybackStatusModel.PAUSED)

        // When
        val pending = celebration.findPendingCelebrationOrNull(
            ending = ending(pausedSession),
            input = createInput(completedSeries),
            bookId = BookId.GEN,
            episodeNumber = 1,
            celebratedHereEpisodeCount = null,
        )

        // Then
        assertNull(pending)
    }

    @Test
    fun `GIVEN the episode on screen finished and no input yet WHEN checking THEN nothing is pending`() {
        // Given
        val input: EpisodePlayerInputModel? = null

        // When
        val pending = findPending(
            input = input,
            celebratedHere = null,
        )

        // Then
        assertNull(pending)
    }

    @Test
    fun `GIVEN the episode on screen finished and the series loading WHEN checking THEN nothing is pending`() {
        // Given
        val input = createInput(BookSeriesModel.Loading)

        // When
        val pending = findPending(
            input = input,
            celebratedHere = null,
        )

        // Then
        assertNull(pending)
    }

    @Test
    fun `GIVEN the episode on screen finished a series not completed WHEN checking THEN nothing is pending`() {
        // Given
        val input = createInput(unfinishedSeries)

        // When
        val pending = findPending(
            input = input,
            celebratedHere = null,
        )

        // Then
        assertNull(pending)
    }

    @Test
    fun `GIVEN the series celebrated with its episodes WHEN checking THEN nothing is pending`() {
        // Given
        val input = createInput(
            series = completedSeries,
            celebrated = 3,
        )

        // When
        val pending = findPending(
            input = input,
            celebratedHere = null,
        )

        // Then
        assertNull(pending)
    }

    @Test
    fun `GIVEN the celebration closed here before the synced count WHEN checking THEN nothing is pending`() {
        // Given
        val input = createInput(
            series = completedSeries,
            celebrated = null,
        )

        // When
        val pending = findPending(
            input = input,
            celebratedHere = 3,
        )

        // Then
        assertNull(pending)
    }

    @Test
    fun `GIVEN both counts lower than the episodes WHEN checking a completed series THEN its count is pending`() {
        // Given
        val input = createInput(
            series = completedSeries,
            celebrated = 2,
        )

        // When
        val pending = findPending(
            input = input,
            celebratedHere = 1,
        )

        // Then
        assertEquals(3, pending)
    }

    @Test
    fun `GIVEN a book WHEN observing its celebrated count THEN reads the synced one`() = runTest {
        // When
        val count = celebration.observeCelebratedCount(BookId.GEN).first()

        // Then
        assertEquals(2, count)
        assertEquals(listOf(BookId.GEN), observedBookIds)
    }

    @Test
    fun `GIVEN a celebration closed in the player WHEN marking it shown THEN saves it and tracks the player`() =
        runTest {
            // When
            celebration.markShown(
                bookId = BookId.GEN,
                episodeCount = 3,
            )

            // Then
            assertEquals(listOf(BookId.GEN to 3), markedCelebrations)
            assertEquals(
                listOf(
                    "episode_series_completed" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_count" to 3,
                        "source" to "episode_player",
                    ),
                ),
                trackedEvents,
            )
        }

    private fun findPending(
        input: EpisodePlayerInputModel?,
        celebratedHere: Int?,
    ): Int? = celebration.findPendingCelebrationOrNull(
        ending = ending(finishedSession),
        input = input,
        bookId = BookId.GEN,
        episodeNumber = 1,
        celebratedHereEpisodeCount = celebratedHere,
    )

    @Test
    fun `GIVEN the episode on screen found already ended WHEN checking a completed series THEN nothing is pending`() {
        // When
        val pending = celebration.findPendingCelebrationOrNull(
            ending = ending(
                session = finishedSession,
                endedHereEpisodeNumber = null,
            ),
            input = createInput(completedSeries),
            bookId = BookId.GEN,
            episodeNumber = 1,
            celebratedHereEpisodeCount = null,
        )

        // Then
        assertNull(pending)
    }

    private fun ending(
        session: EpisodePlaybackSessionModel?,
        endedHereEpisodeNumber: Int? = 1,
    ): EpisodeEndingModel = EpisodeEndingModel(
        playback = EpisodePlaybackStateModel(
            session = session,
            speed = 1f,
            sleepTimer = ListeningSleepTimerModel.Off,
        ),
        episodeNumber = 1,
        hasEnded = session.hasEnded(
            bookId = BookId.GEN,
            episodeNumber = 1,
        ),
        endedHereEpisodeNumber = endedHereEpisodeNumber,
    )

    private fun createInput(
        series: BookSeriesModel,
        celebrated: Int? = null,
    ): EpisodePlayerInputModel = EpisodePlayerInputModel(
        bookSeries = series,
        locale = EpisodeLocaleModel(
            language = Language.ENGLISH,
            bookNames = mapOf(BookId.GEN to "Genesis"),
        ),
        isPro = true,
        celebratedEpisodeCount = celebrated,
        downloads = EpisodeDownloadsModel(
            isSupported = false,
            downloads = emptyList(),
            progressByKey = emptyMap(),
        ),
    )
}
