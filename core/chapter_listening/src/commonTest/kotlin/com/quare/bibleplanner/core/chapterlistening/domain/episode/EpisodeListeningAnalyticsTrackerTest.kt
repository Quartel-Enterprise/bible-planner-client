package com.quare.bibleplanner.core.chapterlistening.domain.episode

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

internal class EpisodeListeningAnalyticsTrackerTest {
    private val episodeDuration = 10.minutes
    private val tinyStep = 200.milliseconds
    private val playedStep = 5.seconds

    private lateinit var tracker: EpisodeListeningAnalyticsTracker
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    private val startedEvents: List<Map<String, Any>>
        get() = trackedEvents.filter { (name, _) -> name == EPISODE_STARTED }.map { (_, params) -> params }

    private val milestonePercents: List<Any?>
        get() = trackedEvents.filter { (name, _) -> name == EPISODE_MILESTONE_REACHED }.map { (_, params) ->
            params["percent"]
        }

    @BeforeTest
    fun setUp() {
        trackedEvents = mutableListOf()
        tracker = EpisodeListeningAnalyticsTracker { name, params -> trackedEvents += name to params }
    }

    @Test
    fun `GIVEN an episode from the beginning WHEN it plays THEN tracks its start with the episode params`() {
        // Given
        val session = createSession(position = Duration.ZERO)

        // When
        tracker.onPlaying(session)

        // Then
        assertEquals(
            listOf<Pair<String, Map<String, Any>>>(
                EPISODE_STARTED to mapOf(
                    "book_id" to "gen",
                    "episode_number" to 2,
                    "language" to "en",
                    "duration_seconds" to 600,
                    "start_percent" to 0,
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN an episode in Brazilian Portuguese WHEN it plays THEN tracks its locale tag`() {
        // Given
        val session = createSession(position = Duration.ZERO).copy(language = Language.PORTUGUESE_BRAZIL)

        // When
        tracker.onPlaying(session)

        // Then
        assertEquals("pt-BR", startedEvents.single()["language"])
    }

    @Test
    fun `GIVEN an episode resumed at its half WHEN it plays THEN tracks a start at 50 percent`() {
        // Given
        val session = createSession(position = 5.minutes)

        // When
        tracker.onPlaying(session)

        // Then
        assertEquals(50, startedEvents.single()["start_percent"])
    }

    @Test
    fun `GIVEN an episode resumed at 90 seconds WHEN it plays THEN tracks a start at 15 percent`() {
        // Given
        val session = createSession(position = 90.seconds)

        // When
        tracker.onPlaying(session)

        // Then
        assertEquals(15, startedEvents.single()["start_percent"])
    }

    @Test
    fun `GIVEN an episode already started WHEN it plays again THEN tracks no second start`() {
        // Given
        tracker.onPlaying(createSession(position = Duration.ZERO))
        val resumed = createSession(position = 2.minutes)

        // When
        tracker.onPlaying(resumed)

        // Then
        assertEquals(1, startedEvents.size)
    }

    @Test
    fun `GIVEN an episode already started WHEN a new play-through plays THEN tracks a second start`() {
        // Given
        tracker.onPlaying(createSession(position = 2.minutes))
        tracker.onPlayThroughStarted()
        val replay = createSession(position = Duration.ZERO)

        // When
        tracker.onPlaying(replay)

        // Then
        assertEquals(
            listOf<Any?>(
                20,
                0,
            ),
            startedEvents.map { params -> params["start_percent"] },
        )
    }

    @Test
    fun `GIVEN an episode of zero length WHEN it plays THEN tracks a start at 0 percent of 0 seconds`() {
        // Given
        val session = createSession(
            position = Duration.ZERO,
            duration = Duration.ZERO,
        )

        // When
        tracker.onPlaying(session)

        // Then
        assertEquals(0, startedEvents.single()["start_percent"])
        assertEquals(0, startedEvents.single()["duration_seconds"])
    }

    @Test
    fun `GIVEN an episode of zero length playing WHEN its position is read THEN tracks no milestone`() {
        // Given
        val zeroLength = createSession(
            position = Duration.ZERO,
            duration = Duration.ZERO,
        )
        tracker.onPlaying(zeroLength)

        // When
        tracker.onPlayed(zeroLength)

        // Then
        assertTrue(milestonePercents.isEmpty())
    }

    @Test
    fun `GIVEN an episode playing just before its quarter WHEN it plays across it THEN tracks the 25 milestone`() {
        // Given
        tracker.onPlaying(createSession(position = 149.seconds))

        // When
        tracker.onPlayed(createSession(position = 151.seconds))

        // Then
        assertEquals(
            listOf<Pair<String, Map<String, Any>>>(
                EPISODE_MILESTONE_REACHED to mapOf(
                    "book_id" to "gen",
                    "episode_number" to 2,
                    "language" to "en",
                    "duration_seconds" to 600,
                    "percent" to 25,
                ),
            ),
            trackedEvents.filter { (name, _) -> name == EPISODE_MILESTONE_REACHED },
        )
    }

    @Test
    fun `GIVEN an episode playing WHEN it plays to its end in tiny steps THEN tracks each quarter once`() {
        // Given
        tracker.onPlaying(createSession(position = Duration.ZERO))

        // When
        playFrom(
            start = Duration.ZERO,
            end = episodeDuration,
            step = tinyStep,
        )

        // Then
        assertEquals(
            listOf<Any?>(
                25,
                50,
                75,
                100,
            ),
            milestonePercents,
        )
    }

    @Test
    fun `GIVEN an episode playing WHEN its position lands exactly on a quarter THEN tracks that milestone`() {
        // Given
        tracker.onPlaying(createSession(position = 148.seconds))

        // When
        tracker.onPlayed(createSession(position = 150.seconds))

        // Then
        assertEquals(listOf<Any?>(25), milestonePercents)
    }

    @Test
    fun `GIVEN an 8 second episode WHEN one read moves it 7 seconds THEN tracks the three quarters it crossed`() {
        // Given
        val shortDuration = 8.seconds
        tracker.onPlaying(
            createSession(
                position = Duration.ZERO,
                duration = shortDuration,
            ),
        )

        // When
        tracker.onPlayed(
            createSession(
                position = 7.seconds,
                duration = shortDuration,
            ),
        )

        // Then
        assertEquals(
            listOf<Any?>(
                25,
                50,
                75,
            ),
            milestonePercents,
        )
    }

    @Test
    fun `GIVEN an episode playing WHEN its position jumps more than 10 seconds across a quarter THEN tracks nothing`() {
        // Given
        tracker.onPlaying(createSession(position = 145.seconds))

        // When
        tracker.onPlayed(createSession(position = 155.seconds + 1.milliseconds))

        // Then
        assertTrue(milestonePercents.isEmpty())
    }

    @Test
    fun `GIVEN an episode playing WHEN its position moves exactly 10 seconds across a quarter THEN tracks it`() {
        // Given
        tracker.onPlaying(createSession(position = 145.seconds))

        // When
        tracker.onPlayed(createSession(position = 155.seconds))

        // Then
        assertEquals(listOf<Any?>(25), milestonePercents)
    }

    @Test
    fun `GIVEN an episode sought across a quarter WHEN it plays on from there THEN tracks no skipped milestone`() {
        // Given
        tracker.onPlaying(createSession(position = 140.seconds))
        tracker.onSought(155.seconds)

        // When
        tracker.onPlayed(createSession(position = 160.seconds))

        // Then
        assertTrue(milestonePercents.isEmpty())
    }

    @Test
    fun `GIVEN an episode sought from 10 to 80 percent WHEN it plays to the end THEN tracks only the 100 milestone`() {
        // Given
        tracker.onPlaying(createSession(position = Duration.ZERO))
        playFrom(
            start = Duration.ZERO,
            end = 60.seconds,
            step = playedStep,
        )
        tracker.onSought(480.seconds)

        // When
        playFrom(
            start = 480.seconds,
            end = episodeDuration,
            step = playedStep,
        )

        // Then
        assertEquals(listOf<Any?>(100), milestonePercents)
    }

    @Test
    fun `GIVEN an episode sought straight to its end WHEN its end is read THEN tracks no 100 milestone`() {
        // Given
        tracker.onPlaying(createSession(position = 8.minutes))
        tracker.onSought(episodeDuration)

        // When
        tracker.onPlayed(createSession(position = episodeDuration))

        // Then
        assertTrue(milestonePercents.isEmpty())
    }

    @Test
    fun `GIVEN a quarter already tracked WHEN sought back and played over it again THEN tracks it only once`() {
        // Given
        tracker.onPlaying(createSession(position = 145.seconds))
        tracker.onPlayed(createSession(position = 150.seconds))
        tracker.onSought(140.seconds)

        // When
        playFrom(
            start = 140.seconds,
            end = 160.seconds,
            step = playedStep,
        )

        // Then
        assertEquals(listOf<Any?>(25), milestonePercents)
    }

    @Test
    fun `GIVEN a quarter tracked in a play-through WHEN a new play-through plays over it THEN tracks it again`() {
        // Given
        tracker.onPlaying(createSession(position = 145.seconds))
        tracker.onPlayed(createSession(position = 150.seconds))
        tracker.onPlayThroughStarted()
        tracker.onPlaying(createSession(position = 145.seconds))

        // When
        tracker.onPlayed(createSession(position = 150.seconds))

        // Then
        assertEquals(
            listOf<Any?>(
                25,
                25,
            ),
            milestonePercents,
        )
    }

    @Test
    fun `GIVEN an episode resumed at 40 percent WHEN it plays past its half THEN tracks only the 50 milestone`() {
        // Given
        tracker.onPlaying(createSession(position = 240.seconds))

        // When
        playFrom(
            start = 240.seconds,
            end = 310.seconds,
            step = playedStep,
        )

        // Then
        assertEquals(listOf<Any?>(50), milestonePercents)
    }

    @Test
    fun `GIVEN an episode playing WHEN its position moves backward across a quarter THEN tracks nothing`() {
        // Given
        tracker.onPlaying(createSession(position = 155.seconds))

        // When
        tracker.onPlayed(createSession(position = 148.seconds))

        // Then
        assertTrue(milestonePercents.isEmpty())
    }

    @Test
    fun `GIVEN a short late seek across a quarter WHEN the player catches up THEN tracks no milestone`() {
        // Given
        tracker.onPlaying(createSession(position = 145.seconds))
        tracker.onSought(153.seconds)

        // When
        tracker.onPlayed(createSession(position = 145.seconds + tinyStep))
        tracker.onPlayed(createSession(position = 153.seconds + tinyStep))

        // Then
        assertTrue(milestonePercents.isEmpty())
    }

    @Test
    fun `GIVEN a short seek back before a quarter applied late WHEN the stale place is read THEN tracks nothing`() {
        // Given
        tracker.onPlaying(createSession(position = 155.seconds))
        tracker.onSought(147.seconds)

        // When
        tracker.onPlayed(createSession(position = 155.seconds + tinyStep))

        // Then
        assertTrue(milestonePercents.isEmpty())
    }

    @Test
    fun `GIVEN a seek back before a quarter WHEN it plays across the quarter THEN tracks it`() {
        // Given
        tracker.onPlaying(createSession(position = 155.seconds))
        tracker.onSought(147.seconds)
        tracker.onPlayed(createSession(position = 155.seconds + tinyStep))

        // When
        playFrom(
            start = 147.seconds,
            end = 151.seconds,
            step = tinyStep,
        )

        // Then
        assertEquals(listOf<Any?>(25), milestonePercents)
    }

    @Test
    fun `GIVEN a late seek near the end WHEN playback reaches the end THEN tracks the 100 milestone`() {
        // Given
        tracker.onPlaying(createSession(position = 595.seconds))
        tracker.onSought(599.seconds)
        tracker.onPlayed(createSession(position = 595.seconds + tinyStep))

        // When
        tracker.onPlayed(createSession(position = episodeDuration))

        // Then
        assertEquals(listOf<Any?>(100), milestonePercents)
    }

    @Test
    fun `GIVEN a seek back shorter than one read WHEN it plays across a later quarter THEN tracks it`() {
        // Given
        val target = 140.seconds - 100.milliseconds
        tracker.onPlaying(createSession(position = 140.seconds))
        tracker.onSought(target)

        // When
        playFrom(
            start = target,
            end = 160.seconds,
            step = tinyStep,
        )

        // Then
        assertEquals(listOf<Any?>(25), milestonePercents)
    }

    @Test
    fun `GIVEN an episode of zero length WHEN a negative position is read THEN tracks no milestone`() {
        // Given
        tracker.onPlaying(
            createSession(
                position = Duration.ZERO,
                duration = Duration.ZERO,
            ),
        )

        // When
        tracker.onPlayed(
            createSession(
                position = (-1).seconds,
                duration = Duration.ZERO,
            ),
        )
        tracker.onPlayed(
            createSession(
                position = Duration.ZERO,
                duration = Duration.ZERO,
            ),
        )

        // Then
        assertTrue(milestonePercents.isEmpty())
    }

    @Test
    fun `GIVEN an episode not started WHEN its position is read THEN tracks no milestone`() {
        // Given
        tracker.onPlayThroughStarted()

        // When
        tracker.onPlayed(createSession(position = 160.seconds))

        // Then
        assertTrue(milestonePercents.isEmpty())
    }

    private fun playFrom(
        start: Duration,
        end: Duration,
        step: Duration,
    ) {
        var position = start
        while (position < end) {
            position = (position + step).coerceAtMost(end)
            tracker.onPlayed(createSession(position = position))
        }
    }

    private fun createSession(
        position: Duration,
        duration: Duration = episodeDuration,
    ): EpisodePlaybackSessionModel = EpisodePlaybackSessionModel(
        bookId = BookId.GEN,
        episode = 2,
        language = Language.ENGLISH,
        title = "In the beginning",
        seriesTitle = "Genesis",
        media = null,
        position = position,
        duration = duration,
        status = EpisodePlaybackStatusModel.PLAYING,
        failure = null,
        hasEndedBySleepTimer = false,
    )

    private companion object {
        const val EPISODE_STARTED = "episode_started"
        const val EPISODE_MILESTONE_REACHED = "episode_milestone_reached"
    }
}
