package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.chapterlistening.domain.audio.ListeningAudioOwner
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningDayModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSegmentModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.core.chapterlistening.testing.FakeEpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.testing.session
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.watch.domain.model.WatchListeningOriginModel
import com.quare.bibleplanner.core.watch.domain.model.WatchNowPlayingModel
import com.quare.bibleplanner.core.watch.fake.FakeWatchListeningController
import com.quare.bibleplanner.core.watch.fake.chapterLocation
import com.quare.bibleplanner.core.watch.fake.dayLocation
import com.quare.bibleplanner.core.watch.fake.listeningSession
import com.quare.bibleplanner.core.watch.fake.wholeChapterSegment
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveWatchNowPlayingUseCaseTest {
    private val day = dayLocation(
        weekNumber = 1,
        dayNumber = 1,
    )
    private val otherDay = dayLocation(
        weekNumber = 3,
        dayNumber = 5,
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
        segments = listOf(genesis1, genesis2).map(::wholeChapterSegment),
    )

    private lateinit var owner: MutableStateFlow<ListeningAudioOwner?>
    private lateinit var listeningController: FakeWatchListeningController
    private lateinit var episodeController: FakeEpisodePlaybackController
    private lateinit var originHolder: WatchListeningOriginHolder
    private lateinit var titleRequests: MutableList<ChapterLocationModel>
    private lateinit var emissions: MutableList<WatchNowPlayingModel?>

    @Test
    fun `GIVEN nothing played yet WHEN observing THEN there is no player to go back to`() = runTest {
        // Given
        prepareScenario(owner = null)

        // When
        runCurrent()

        // Then
        assertEquals(listOf<WatchNowPlayingModel?>(null), emissions)
    }

    @Test
    fun `GIVEN a reading of the day WHEN its status changes THEN only one that can go on is offered`() = runTest {
        // Given
        prepareScenario(owner = ListeningAudioOwner.CHAPTER)

        // When
        val isPlayingByStatus = ListeningStatusModel.entries.associateWith { status ->
            listeningController.setSession(daySession(status = status))
            runCurrent()
            emissions.last()?.isPlaying
        }

        // Then
        assertEquals(
            mapOf(
                ListeningStatusModel.PREPARING to true,
                ListeningStatusModel.PLAYING to true,
                ListeningStatusModel.PAUSED to false,
                ListeningStatusModel.INTERRUPTED to false,
                ListeningStatusModel.NEEDS_CONNECTION to false,
                ListeningStatusModel.NEEDS_SIGN_IN to false,
                ListeningStatusModel.VERSION_UNAVAILABLE to false,
                ListeningStatusModel.AUDIO_UNAVAILABLE to false,
                ListeningStatusModel.NARRATION_PAUSED to false,
                ListeningStatusModel.LIMIT_REACHED to null,
                ListeningStatusModel.NEXT_LOCKED to null,
                ListeningStatusModel.FINISHED to null,
            ),
            isPlayingByStatus,
        )
    }

    @Test
    fun `GIVEN a chapter still waiting for its mark WHEN the next one is locked THEN is offered`() = runTest {
        // Given
        prepareScenario(
            owner = ListeningAudioOwner.CHAPTER,
            listening = daySession(status = ListeningStatusModel.NEXT_LOCKED).copy(
                finishedChapter = chapterLocation(
                    bookId = BookId.GEN,
                    chapterNumber = 1,
                ),
            ),
        )

        // When
        runCurrent()

        // Then
        assertEquals(false, emissions.last()?.isPlaying)
    }

    @Test
    fun `GIVEN an episode WHEN its status changes THEN only one that can go on is offered`() = runTest {
        // Given
        prepareScenario(owner = ListeningAudioOwner.EPISODE)

        // When
        val isPlayingByStatus = EpisodePlaybackStatusModel.entries.associateWith { status ->
            episodeController.setSession(episodeSession(status))
            runCurrent()
            emissions.last()?.isPlaying
        }

        // Then
        assertEquals(
            mapOf(
                EpisodePlaybackStatusModel.PREPARING to true,
                EpisodePlaybackStatusModel.PLAYING to true,
                EpisodePlaybackStatusModel.PAUSED to false,
                EpisodePlaybackStatusModel.INTERRUPTED to false,
                EpisodePlaybackStatusModel.FINISHED to null,
                EpisodePlaybackStatusModel.UNAVAILABLE to null,
            ),
            isPlayingByStatus,
        )
    }

    @Test
    fun `GIVEN an episode playing WHEN observing THEN says its title and what opens it`() = runTest {
        // Given
        prepareScenario(
            owner = ListeningAudioOwner.EPISODE,
            episode = episodeSession(EpisodePlaybackStatusModel.PLAYING),
        )

        // When
        runCurrent()

        // Then
        assertEquals(
            WatchNowPlayingModel.Episode(
                title = "Episode 2",
                isPlaying = true,
                bookId = BookId.EXO,
                episodeNumber = 2,
            ),
            emissions.last(),
        )
    }

    @Test
    fun `GIVEN the reading of the day playing WHEN observing THEN opens by its day with no row`() = runTest {
        // Given
        prepareScenario(
            owner = ListeningAudioOwner.CHAPTER,
            listening = daySession(),
        )

        // When
        runCurrent()

        // Then
        assertEquals(dayReadingNowPlaying(title = "GEN 1"), emissions.last())
    }

    @Test
    fun `GIVEN a chapter opened before from another day WHEN the day is read THEN opens by the day being read`() =
        runTest {
            // Given
            prepareScenario(
                owner = ListeningAudioOwner.CHAPTER,
                listening = daySession(),
                origin = origin(wholeChapterSegment(genesis1)),
            )

            // When
            runCurrent()

            // Then
            assertEquals(dayReadingNowPlaying(title = "GEN 1"), emissions.last())
        }

    @Test
    fun `GIVEN a chapter playing by itself WHEN observing THEN opens with the day and row it came from`() = runTest {
        // Given
        prepareScenario(
            owner = ListeningAudioOwner.CHAPTER,
            listening = chapterSession(),
            origin = origin(wholeChapterSegment(genesis1)),
        )

        // When
        runCurrent()

        // Then
        assertEquals(
            WatchNowPlayingModel.Listening(
                title = "GEN 1",
                isPlaying = true,
                day = otherDay,
                rowIndex = 4,
            ),
            emissions.last(),
        )
    }

    @Test
    fun `GIVEN a chapter by itself and no remembered origin WHEN observing THEN offers nothing`() = runTest {
        // Given
        prepareScenario(
            owner = ListeningAudioOwner.CHAPTER,
            listening = chapterSession(),
        )

        // When
        runCurrent()

        // Then
        assertNull(emissions.last())
    }

    @Test
    fun `GIVEN the origin of another chapter WHEN a chapter plays by itself THEN offers nothing`() = runTest {
        // Given
        prepareScenario(
            owner = ListeningAudioOwner.CHAPTER,
            listening = chapterSession(),
            origin = origin(wholeChapterSegment(genesis2)),
        )

        // When
        runCurrent()

        // Then
        assertNull(emissions.last())
    }

    @Test
    fun `GIVEN the origin of other verses of the chapter WHEN it plays by itself THEN offers nothing`() = runTest {
        // Given
        prepareScenario(
            owner = ListeningAudioOwner.CHAPTER,
            listening = chapterSession().copy(
                segment = genesis1Verses(
                    startVerse = 11,
                    endVerse = 20,
                ),
            ),
            origin = origin(
                genesis1Verses(
                    startVerse = 1,
                    endVerse = 10,
                ),
            ),
        )

        // When
        runCurrent()

        // Then
        assertNull(emissions.last())
    }

    @Test
    fun `GIVEN both paused WHEN the last one heard changes THEN offers that one`() = runTest {
        // Given
        prepareScenario(
            owner = ListeningAudioOwner.CHAPTER,
            listening = daySession(status = ListeningStatusModel.PAUSED),
            episode = episodeSession(EpisodePlaybackStatusModel.PAUSED),
        )
        runCurrent()

        // When
        owner.value = ListeningAudioOwner.EPISODE
        runCurrent()

        // Then
        assertEquals(
            listOf<WatchNowPlayingModel?>(
                dayReadingNowPlaying(
                    title = "GEN 1",
                    isPlaying = false,
                ),
                pausedEpisodeNowPlaying(),
            ),
            emissions,
        )
    }

    @Test
    fun `GIVEN a paused episode WHEN the chapter heard last ends THEN offers the episode`() = runTest {
        // Given
        prepareScenario(
            owner = ListeningAudioOwner.CHAPTER,
            listening = daySession(),
            episode = episodeSession(EpisodePlaybackStatusModel.PAUSED),
        )
        runCurrent()

        // When
        listeningController.setSession(daySession(status = ListeningStatusModel.FINISHED))
        runCurrent()

        // Then
        assertEquals(pausedEpisodeNowPlaying(), emissions.last())
    }

    @Test
    fun `GIVEN a paused reading WHEN the episode heard last fails THEN offers the reading`() = runTest {
        // Given
        prepareScenario(
            owner = ListeningAudioOwner.EPISODE,
            listening = daySession(status = ListeningStatusModel.PAUSED),
            episode = episodeSession(EpisodePlaybackStatusModel.PLAYING),
        )
        runCurrent()

        // When
        episodeController.setSession(episodeSession(EpisodePlaybackStatusModel.UNAVAILABLE))
        runCurrent()

        // Then
        assertEquals(
            dayReadingNowPlaying(
                title = "GEN 1",
                isPlaying = false,
            ),
            emissions.last(),
        )
    }

    @Test
    fun `GIVEN paused sessions and no owner WHEN observing THEN offers the episode`() = runTest {
        // Given
        prepareScenario(
            owner = null,
            listening = daySession(status = ListeningStatusModel.PAUSED),
            episode = episodeSession(EpisodePlaybackStatusModel.PAUSED),
        )

        // When
        runCurrent()

        // Then
        assertIs<WatchNowPlayingModel.Episode>(emissions.last())
    }

    @Test
    fun `GIVEN a chapter playing WHEN only its verse and word change THEN does not emit nor ask for its title again`() =
        runTest {
            // Given
            prepareScenario(
                owner = ListeningAudioOwner.CHAPTER,
                listening = daySession(),
            )
            runCurrent()

            // When
            repeat(3) { tick ->
                listeningController.updateSession { session ->
                    session.copy(
                        verseIndex = tick,
                        verseProgress = 0.5f,
                        wordIndex = tick + 1,
                    )
                }
                runCurrent()
            }

            // Then
            assertEquals(listOf<WatchNowPlayingModel?>(dayReadingNowPlaying(title = "GEN 1")), emissions)
            assertEquals(listOf(genesis1), titleRequests)
        }

    @Test
    fun `GIVEN the first chapter of the day WHEN the next one plays THEN says its title and asks for it once`() =
        runTest {
            // Given
            prepareScenario(
                owner = ListeningAudioOwner.CHAPTER,
                listening = daySession(),
            )
            runCurrent()

            // When
            listeningController.setSession(daySession(chapter = genesis2))
            runCurrent()

            // Then
            assertEquals(dayReadingNowPlaying(title = "GEN 2"), emissions.last())
            assertEquals(listOf(genesis1, genesis2), titleRequests)
        }

    @Test
    fun `GIVEN an episode playing WHEN only its position changes THEN does not emit again`() = runTest {
        // Given
        prepareScenario(
            owner = ListeningAudioOwner.EPISODE,
            episode = episodeSession(EpisodePlaybackStatusModel.PLAYING),
        )
        runCurrent()

        // When
        repeat(3) { tick ->
            episodeController.setSession(
                episodeSession(EpisodePlaybackStatusModel.PLAYING).copy(position = (tick + 1).seconds),
            )
            runCurrent()
        }

        // Then
        assertEquals(1, emissions.size)
    }

    @Test
    fun `GIVEN a chapter and an episode loaded WHEN everything stops THEN goes back to nothing`() = runTest {
        // Given
        prepareScenario(
            owner = ListeningAudioOwner.CHAPTER,
            listening = daySession(),
            episode = episodeSession(EpisodePlaybackStatusModel.PAUSED),
        )
        runCurrent()

        // When
        listeningController.stop()
        episodeController.setSession(null)
        owner.value = null
        runCurrent()

        // Then
        assertNull(emissions.last())
    }

    private fun daySession(
        chapter: ChapterLocationModel = genesis1,
        status: ListeningStatusModel = ListeningStatusModel.PLAYING,
    ): ListeningSessionModel = listeningSession(
        chapter = chapter,
        status = status,
        day = dayReading,
    )

    private fun chapterSession(): ListeningSessionModel = listeningSession(
        chapter = genesis1,
        status = ListeningStatusModel.PLAYING,
    )

    private fun episodeSession(status: EpisodePlaybackStatusModel): EpisodePlaybackSessionModel = session(
        bookId = BookId.EXO,
        episode = 2,
        status = status,
    )

    private fun genesis1Verses(
        startVerse: Int,
        endVerse: Int,
    ): ListeningSegmentModel = ListeningSegmentModel(
        chapter = genesis1,
        startVerse = startVerse,
        endVerse = endVerse,
    )

    private fun origin(segment: ListeningSegmentModel): WatchListeningOriginModel = WatchListeningOriginModel(
        day = otherDay,
        rowIndex = 4,
        segment = segment,
    )

    private fun dayReadingNowPlaying(
        title: String,
        isPlaying: Boolean = true,
    ): WatchNowPlayingModel = WatchNowPlayingModel.Listening(
        title = title,
        isPlaying = isPlaying,
        day = day,
        rowIndex = null,
    )

    private fun pausedEpisodeNowPlaying(): WatchNowPlayingModel = WatchNowPlayingModel.Episode(
        title = "Episode 2",
        isPlaying = false,
        bookId = BookId.EXO,
        episodeNumber = 2,
    )

    private fun TestScope.prepareScenario(
        owner: ListeningAudioOwner?,
        listening: ListeningSessionModel? = null,
        episode: EpisodePlaybackSessionModel? = null,
        origin: WatchListeningOriginModel? = null,
    ) {
        this@ObserveWatchNowPlayingUseCaseTest.owner = MutableStateFlow(owner)
        listeningController = FakeWatchListeningController(listening)
        episodeController = FakeEpisodePlaybackController().apply { setSession(episode) }
        originHolder = WatchListeningOriginHolder().apply { origin?.let(::set) }
        titleRequests = mutableListOf()
        val observeWatchNowPlaying = ObserveWatchNowPlayingUseCase(
            observeListeningAudioOwner = { this@ObserveWatchNowPlayingUseCaseTest.owner },
            chapterListeningController = listeningController,
            episodePlaybackController = episodeController,
            watchListeningOriginHolder = originHolder,
            getListeningChapterTitle = { chapter ->
                titleRequests += chapter
                "${chapter.bookId} ${chapter.chapterNumber}"
            },
        )
        emissions = mutableListOf()
        backgroundScope.launch { observeWatchNowPlaying().collect(emissions::add) }
    }
}
