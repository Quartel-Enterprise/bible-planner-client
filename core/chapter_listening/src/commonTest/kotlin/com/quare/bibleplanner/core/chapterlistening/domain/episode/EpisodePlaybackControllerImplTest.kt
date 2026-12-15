package com.quare.bibleplanner.core.chapterlistening.domain.episode

import com.quare.bibleplanner.core.chapterlistening.domain.audio.ListeningAudioFocus
import com.quare.bibleplanner.core.chapterlistening.domain.audio.ListeningAudioOwner
import com.quare.bibleplanner.core.chapterlistening.domain.controller.FakeChapterAudioPlayer
import com.quare.bibleplanner.core.chapterlistening.domain.controller.FakeListeningMediaSession
import com.quare.bibleplanner.core.chapterlistening.domain.controller.FakeSettingsRepository
import com.quare.bibleplanner.core.chapterlistening.domain.model.AudioInterruptionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterAudioPlayerEvent
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningEventModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningSettingsModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackRequestModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningAudioSource
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningRemoteCommand
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningTimeModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingArtworkModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.NowPlayingNavigationModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeImageModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeTimelineModel
import com.quare.bibleplanner.core.episodes.domain.model.SceneMotionModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineSceneModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodePlaybackControllerImplTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val followTick = 200.milliseconds

    // Why: one read of the follow loop plays one tick of audio, as a real player at normal speed does.
    private val playStep = followTick
    private val episodeDuration = 10.minutes
    private val startTimestamp = 1_700_000_000_000L
    private val audioUrl = "https://episodes.example/gen-2.mp3?grant=first"
    private val renewedAudioUrl = "https://episodes.example/gen-2.mp3?grant=renewed"
    private val media = createMedia(
        audioUrl = audioUrl,
        expiresAtEpochMillis = startTimestamp + 1.hours.inWholeMilliseconds,
    )
    private val request = EpisodePlaybackRequestModel(
        bookId = BookId.GEN,
        episode = 2,
        language = Language.ENGLISH,
        title = "In the beginning",
        seriesTitle = "Genesis",
        duration = episodeDuration,
        startPosition = null,
        media = null,
        shouldPlay = true,
    )

    private lateinit var controller: EpisodePlaybackControllerImpl
    private lateinit var audioFocus: ListeningAudioFocus
    private lateinit var audioPlayer: FakeChapterAudioPlayer
    private lateinit var mediaSession: FakeListeningMediaSession
    private lateinit var episodesRepository: FakeEpisodesRepository
    private lateinit var progressRepository: FakeEpisodeProgressRepository
    private lateinit var settingsRepository: FakeSettingsRepository
    private lateinit var authenticatedUserId: MutableStateFlow<String?>
    private lateinit var emittedEvents: MutableList<ChapterListeningEventModel>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private var chapterReplacedCount = 0
    private var currentTimestamp = 0L

    private val session: EpisodePlaybackSessionModel?
        get() = controller.state.value.session

    private val startedEvents: List<Map<String, Any>>
        get() = trackedEvents.filter { (name, _) -> name == "episode_started" }.map { (_, params) -> params }

    private val milestonePercents: List<Any?>
        get() = trackedEvents.filter { (name, _) -> name == "episode_milestone_reached" }.map { (_, params) ->
            params["percent"]
        }

    @Test
    fun `GIVEN a chapter playing WHEN starting an episode THEN the chapter is paused`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        audioFocus.claim(ListeningAudioOwner.CHAPTER)

        // When
        controller.startEpisode(request)

        // Then
        assertEquals(1, chapterReplacedCount)
        assertEquals(ListeningAudioOwner.EPISODE, audioFocus.owner.value)
    }

    @Test
    fun `GIVEN the media still loading WHEN starting an episode THEN the session is preparing without media`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            episodesRepository.gate = CompletableDeferred()

            // When
            controller.startEpisode(request)

            // Then
            assertEquals(EpisodePlaybackStatusModel.PREPARING, session?.status)
            assertNull(session?.media)
            assertTrue(session?.isPlaying == true)
            assertTrue(audioPlayer.plays.isEmpty())
        }

    @Test
    fun `GIVEN the media WHEN starting an episode THEN streams its audio URL from the start at the current speed`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(speed = 1.5f)

            // When
            controller.startEpisode(request)

            // Then
            assertEquals(listOf<ListeningAudioSource>(ListeningAudioSource.Stream(audioUrl)), audioPlayer.sources)
            assertEquals(Duration.ZERO, audioPlayer.plays.single().position)
            assertEquals(1.5f, audioPlayer.speed)
            assertEquals(EpisodePlaybackStatusModel.PLAYING, session?.status)
            assertEquals(media, session?.media)
        }

    @Test
    fun `GIVEN an episode WHEN starting it THEN fetches the media of its book episode and language`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            controller.startEpisode(request.copy(language = Language.SPANISH))

            // Then
            assertEquals(
                listOf(
                    EpisodeMediaRequest(
                        bookId = BookId.GEN,
                        episode = 2,
                        language = Language.SPANISH,
                    ),
                ),
                episodesRepository.requests,
            )
        }

    @Test
    fun `GIVEN a start position and saved progress WHEN starting an episode THEN plays from the start position`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(savedProgress = listOf(createProgress(positionSeconds = 300.0)))

            // When
            controller.startEpisode(request.copy(startPosition = 45.seconds))

            // Then
            assertEquals(45.seconds, audioPlayer.plays.single().position)
        }

    @Test
    fun `GIVEN saved progress of the episode WHEN starting it without a start position THEN resumes from it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(savedProgress = listOf(createProgress(positionSeconds = 300.0)))

            // When
            controller.startEpisode(request)

            // Then
            assertEquals(300.seconds, audioPlayer.plays.single().position)
        }

    @Test
    fun `GIVEN saved progress 6 seconds before the end WHEN starting the episode THEN resumes from it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(savedProgress = listOf(createProgress(positionSeconds = 594.0)))

            // When
            controller.startEpisode(request)

            // Then
            assertEquals(594.seconds, audioPlayer.plays.single().position)
        }

    @Test
    fun `GIVEN saved progress 4 seconds before the end WHEN starting the episode THEN starts over`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(savedProgress = listOf(createProgress(positionSeconds = 596.0)))

            // When
            controller.startEpisode(request)

            // Then
            assertEquals(Duration.ZERO, audioPlayer.plays.single().position)
        }

    @Test
    fun `GIVEN a finished episode replayed up to a point WHEN starting it THEN resumes from that point`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                savedProgress = listOf(
                    createProgress(
                        positionSeconds = 120.0,
                        isFinished = true,
                    ),
                ),
            )

            // When
            controller.startEpisode(request)

            // Then
            assertEquals(120.seconds, audioPlayer.plays.single().position)
        }

    @Test
    fun `GIVEN a stream that recovered from a failure WHEN it fails again later THEN retries again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            emitPlayerFailure()
            audioPlayer.position = 2.minutes
            advanceTimeBy(1.seconds)

            // When
            emitPlayerFailure()

            // Then
            assertEquals(EpisodePlaybackStatusModel.PLAYING, session?.status)
            assertEquals(3, audioPlayer.plays.size)
        }

    @Test
    fun `GIVEN saved progress in another language WHEN starting the episode THEN starts from the beginning`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                savedProgress = listOf(
                    createProgress(
                        positionSeconds = 300.0,
                        language = Language.PORTUGUESE_BRAZIL,
                    ),
                ),
            )

            // When
            controller.startEpisode(request)

            // Then
            assertEquals(Duration.ZERO, audioPlayer.plays.single().position)
        }

    @Test
    fun `GIVEN saved progress of another episode WHEN starting the episode THEN starts from the beginning`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                savedProgress = listOf(
                    createProgress(
                        positionSeconds = 300.0,
                        episode = 3,
                    ),
                ),
            )

            // When
            controller.startEpisode(request)

            // Then
            assertEquals(Duration.ZERO, audioPlayer.plays.single().position)
        }

    @Test
    fun `GIVEN saved progress of the same episode in another book WHEN starting it THEN starts from the beginning`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                savedProgress = emptyList(),
                otherBookProgress = listOf(createProgress(positionSeconds = 300.0)),
            )

            // When
            controller.startEpisode(request)

            // Then
            assertEquals(Duration.ZERO, audioPlayer.plays.single().position)
        }

    @Test
    fun `GIVEN a start position past the end WHEN starting an episode THEN plays from the end`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            controller.startEpisode(request.copy(startPosition = 20.minutes))

            // Then
            assertEquals(episodeDuration, audioPlayer.plays.single().position)
        }

    @Test
    fun `GIVEN a negative start position WHEN starting an episode THEN plays from the beginning`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            controller.startEpisode(request.copy(startPosition = (-5).seconds))

            // Then
            assertEquals(Duration.ZERO, audioPlayer.plays.single().position)
        }

    @Test
    fun `GIVEN the media fails to load WHEN starting an episode THEN it is unavailable with that failure`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(mediaResult = EpisodeMediaResultModel.Failed(EpisodeFailureModel.NO_CONNECTION))

            // When
            controller.startEpisode(request)

            // Then
            assertEquals(EpisodePlaybackStatusModel.UNAVAILABLE, session?.status)
            assertEquals(EpisodeFailureModel.NO_CONNECTION, session?.failure)
            assertTrue(audioPlayer.plays.isEmpty())
        }

    @Test
    fun `GIVEN the system refuses the session WHEN starting an episode THEN it is paused and nothing plays`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(canActivate = false)

            // When
            controller.startEpisode(request)

            // Then
            assertEquals(EpisodePlaybackStatusModel.PAUSED, session?.status)
            assertEquals(1, mediaSession.activationCount)
            assertTrue(audioPlayer.plays.isEmpty())
        }

    @Test
    fun `GIVEN an episode playing WHEN 200 ms pass THEN the position follows the player`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        controller.startEpisode(request)
        audioPlayer.position = 42.seconds

        // When
        advanceTimeBy(followTick)
        runCurrent()

        // Then
        assertEquals(42.seconds, session?.position)
    }

    @Test
    fun `GIVEN the player past the episode end WHEN 200 ms pass THEN the position stops at the duration`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            audioPlayer.position = 11.minutes

            // When
            advanceTimeBy(followTick)
            runCurrent()

            // Then
            assertEquals(episodeDuration, session?.position)
        }

    @Test
    fun `GIVEN an episode playing WHEN reading the current position THEN reads the live player`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            audioPlayer.position = 42.5.seconds

            // When
            val position = controller.currentPosition

            // Then
            assertEquals(42.5.seconds, position)
        }

    @Test
    fun `GIVEN a paused episode WHEN reading the current position THEN reads the session position`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            audioPlayer.position = 42.seconds
            controller.togglePlayPause()
            audioPlayer.position = 50.seconds

            // When
            val position = controller.currentPosition

            // Then
            assertEquals(42.seconds, position)
        }

    @Test
    fun `GIVEN no episode WHEN reading the current position THEN it is zero`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        val position = controller.currentPosition

        // Then
        assertEquals(Duration.ZERO, position)
    }

    @Test
    fun `GIVEN an episode playing WHEN toggling THEN pauses where it is and saves the progress`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            audioPlayer.position = 75.seconds

            // When
            controller.togglePlayPause()

            // Then
            assertEquals(1, audioPlayer.pauseCount)
            assertEquals(EpisodePlaybackStatusModel.PAUSED, session?.status)
            assertEquals(75.seconds, session?.position)
            assertEquals(createSave(positionSeconds = 75.0), progressRepository.saves.last())
        }

    @Test
    fun `GIVEN an episode still loading WHEN toggling THEN pauses and never plays the loaded media`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val gate = CompletableDeferred<Unit>()
            episodesRepository.gate = gate
            controller.startEpisode(request)
            controller.togglePlayPause()

            // When
            gate.complete(Unit)

            // Then
            assertEquals(EpisodePlaybackStatusModel.PAUSED, session?.status)
            assertTrue(audioPlayer.plays.isEmpty())
        }

    @Test
    fun `GIVEN a paused episode WHEN toggling THEN plays again from where it paused`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        controller.startEpisode(request)
        audioPlayer.position = 75.seconds
        controller.togglePlayPause()

        // When
        controller.togglePlayPause()

        // Then
        assertEquals(2, audioPlayer.plays.size)
        assertEquals(75.seconds, audioPlayer.plays.last().position)
        assertEquals(EpisodePlaybackStatusModel.PLAYING, session?.status)
    }

    @Test
    fun `GIVEN a finished episode WHEN toggling THEN plays it again from the beginning`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        controller.startEpisode(request)
        audioPlayer.finish()

        // When
        controller.togglePlayPause()

        // Then
        assertEquals(Duration.ZERO, audioPlayer.plays.last().position)
        assertEquals(EpisodePlaybackStatusModel.PLAYING, session?.status)
    }

    @Test
    fun `GIVEN an episode whose media failed to load WHEN toggling THEN fetches the media again and plays`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(mediaResult = EpisodeMediaResultModel.Failed(EpisodeFailureModel.NO_CONNECTION))
            controller.startEpisode(request)
            episodesRepository.result = EpisodeMediaResultModel.Success(media)

            // When
            controller.togglePlayPause()

            // Then
            assertEquals(2, episodesRepository.requests.size)
            assertEquals(EpisodePlaybackStatusModel.PLAYING, session?.status)
            assertNull(session?.failure)
        }

    @Test
    fun `GIVEN an unavailable episode with its media kept WHEN toggling THEN fetches the media again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            emitPlayerFailure()
            emitPlayerFailure()
            episodesRepository.result = EpisodeMediaResultModel.Success(media.copy(audioUrl = renewedAudioUrl))

            // When
            controller.togglePlayPause()

            // Then
            assertEquals(3, episodesRepository.requests.size)
            assertEquals(renewedAudioUrl, audioPlayer.plays.last().audioPath)
            assertEquals(EpisodePlaybackStatusModel.PLAYING, session?.status)
        }

    @Test
    fun `GIVEN a paused episode whose media is valid for 11 more minutes WHEN toggling THEN reuses the media`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            controller.togglePlayPause()
            currentTimestamp = media.expiresAtEpochMillis - 11.minutes.inWholeMilliseconds

            // When
            controller.togglePlayPause()

            // Then
            assertEquals(1, episodesRepository.requests.size)
            assertEquals(audioUrl, audioPlayer.plays.last().audioPath)
        }

    @Test
    fun `GIVEN a paused episode whose media expires in 9 minutes WHEN toggling THEN plays a renewed media`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            controller.togglePlayPause()
            currentTimestamp = media.expiresAtEpochMillis - 9.minutes.inWholeMilliseconds
            val renewedMedia = media.copy(
                audioUrl = renewedAudioUrl,
                expiresAtEpochMillis = currentTimestamp + 1.hours.inWholeMilliseconds,
            )
            episodesRepository.result = EpisodeMediaResultModel.Success(renewedMedia)

            // When
            controller.togglePlayPause()

            // Then
            assertEquals(2, episodesRepository.requests.size)
            assertEquals(renewedAudioUrl, audioPlayer.plays.last().audioPath)
            assertEquals(renewedMedia, session?.media)
        }

    @Test
    fun `GIVEN no episode WHEN toggling THEN nothing plays`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        controller.togglePlayPause()

        // Then
        assertNull(session)
        assertTrue(audioPlayer.plays.isEmpty())
    }

    @Test
    fun `GIVEN an episode playing WHEN seeking THEN seeks the player and saves the progress`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)

            // When
            controller.seekTo(2.minutes)

            // Then
            assertEquals(listOf(2.minutes), audioPlayer.seeks)
            assertEquals(2.minutes, session?.position)
            assertEquals(EpisodePlaybackStatusModel.PLAYING, session?.status)
            assertEquals(createSave(positionSeconds = 120.0), progressRepository.saves.last())
        }

    @Test
    fun `GIVEN an episode playing WHEN seeking past the end THEN seeks to the end`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        controller.startEpisode(request)

        // When
        controller.seekTo(15.minutes)

        // Then
        assertEquals(listOf(episodeDuration), audioPlayer.seeks)
        assertEquals(episodeDuration, session?.position)
    }

    @Test
    fun `GIVEN an episode playing WHEN seeking before the beginning THEN seeks to the beginning`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request.copy(startPosition = 1.minutes))

            // When
            controller.seekTo((-10).seconds)

            // Then
            assertEquals(listOf(Duration.ZERO), audioPlayer.seeks)
            assertEquals(Duration.ZERO, session?.position)
        }

    @Test
    fun `GIVEN a paused episode WHEN seeking THEN moves the position and the paused player`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            controller.togglePlayPause()

            // When
            controller.seekTo(3.minutes)

            // Then
            assertEquals(listOf(3.minutes), audioPlayer.seeks)
            assertEquals(3.minutes, session?.position)
            assertEquals(EpisodePlaybackStatusModel.PAUSED, session?.status)
            assertEquals(createSave(positionSeconds = 180.0), progressRepository.saves.last())
        }

    @Test
    fun `GIVEN a finished episode WHEN seeking THEN it is paused at that position`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        controller.startEpisode(request)
        audioPlayer.finish()

        // When
        controller.seekTo(3.minutes)

        // Then
        assertEquals(EpisodePlaybackStatusModel.PAUSED, session?.status)
        assertEquals(3.minutes, session?.position)
        assertEquals(createSave(positionSeconds = 180.0), progressRepository.saves.last())
    }

    @Test
    fun `GIVEN no episode WHEN seeking THEN nothing is saved`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        controller.seekTo(3.minutes)

        // Then
        assertTrue(progressRepository.saves.isEmpty())
        assertTrue(audioPlayer.seeks.isEmpty())
    }

    @Test
    fun `GIVEN an episode playing WHEN skipping forward THEN seeks 15 seconds past the live position`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            audioPlayer.position = 40.5.seconds

            // When
            controller.skipForward()

            // Then
            assertEquals(listOf(55.5.seconds), audioPlayer.seeks)
        }

    @Test
    fun `GIVEN an episode playing WHEN skipping backward THEN seeks 15 seconds before the live position`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            audioPlayer.position = 40.seconds

            // When
            controller.skipBackward()

            // Then
            assertEquals(listOf(25.seconds), audioPlayer.seeks)
        }

    @Test
    fun `GIVEN an episode 10 seconds in WHEN skipping backward THEN seeks to the beginning`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            audioPlayer.position = 10.seconds

            // When
            controller.skipBackward()

            // Then
            assertEquals(listOf(Duration.ZERO), audioPlayer.seeks)
        }

    @Test
    fun `GIVEN an episode 10 seconds from its end WHEN skipping forward THEN seeks to the end`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            audioPlayer.position = episodeDuration - 10.seconds

            // When
            controller.skipForward()

            // Then
            assertEquals(listOf(episodeDuration), audioPlayer.seeks)
        }

    @Test
    fun `GIVEN a paused episode WHEN skipping forward THEN moves 15 seconds past the paused position`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            audioPlayer.position = 40.seconds
            controller.togglePlayPause()

            // When
            controller.skipForward()

            // Then
            assertEquals(55.seconds, session?.position)
            assertEquals(listOf(55.seconds), audioPlayer.seeks)
        }

    @Test
    fun `GIVEN an episode playing WHEN setting the speed THEN updates the state the player and the settings`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)

            // When
            controller.setSpeed(1.5f)

            // Then
            assertEquals(1.5f, controller.state.value.speed)
            assertEquals(1.5f, audioPlayer.speed)
            assertEquals(1.5f, settingsRepository.settings.value.speed)
        }

    @Test
    fun `GIVEN an episode playing WHEN setting a speed below the range THEN plays and saves the slowest speed`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)

            // When
            controller.setSpeed(0.1f)

            // Then
            assertEquals(0.25f, controller.state.value.speed)
            assertEquals(0.25f, audioPlayer.speed)
            assertEquals(0.25f, settingsRepository.settings.value.speed)
        }

    @Test
    fun `GIVEN an episode playing WHEN setting a speed above the range THEN plays and saves the fastest speed`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)

            // When
            controller.setSpeed(3f)

            // Then
            assertEquals(2f, controller.state.value.speed)
            assertEquals(2f, audioPlayer.speed)
            assertEquals(2f, settingsRepository.settings.value.speed)
        }

    @Test
    fun `GIVEN an episode playing WHEN setting a speed off the steps THEN plays and saves the nearest step`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)

            // When
            controller.setSpeed(1.33f)

            // Then
            assertEquals(1.35f, controller.state.value.speed)
            assertEquals(1.35f, audioPlayer.speed)
            assertEquals(1.35f, settingsRepository.settings.value.speed)
        }

    @Test
    fun `GIVEN a paused episode WHEN setting a speed off the steps THEN keeps the nearest step for the next play`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            controller.togglePlayPause()
            controller.setSpeed(1.33f)

            // When
            controller.togglePlayPause()

            // Then
            assertEquals(1.35f, audioPlayer.speed)
        }

    @Test
    fun `GIVEN a paused episode WHEN setting the speed THEN leaves the player alone`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        controller.startEpisode(request)
        controller.togglePlayPause()

        // When
        controller.setSpeed(1.5f)

        // Then
        assertEquals(1f, audioPlayer.speed)
        assertEquals(1.5f, controller.state.value.speed)
        assertEquals(1.5f, settingsRepository.settings.value.speed)
    }

    @Test
    fun `GIVEN a paused episode at a new speed WHEN toggling THEN plays at the new speed`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        controller.startEpisode(request)
        controller.togglePlayPause()
        controller.setSpeed(1.5f)

        // When
        controller.togglePlayPause()

        // Then
        assertEquals(1.5f, audioPlayer.speed)
    }

    @Test
    fun `GIVEN the speed setting WHEN it changes elsewhere THEN the state follows it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        settingsRepository.settings.update { it.copy(speed = 1.25f) }

        // Then
        assertEquals(1.25f, controller.state.value.speed)
    }

    @Test
    fun `GIVEN an episode playing WHEN the speed setting changes elsewhere THEN the player follows it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)

            // When
            settingsRepository.settings.update { it.copy(speed = 1.25f) }

            // Then
            assertEquals(1.25f, audioPlayer.speed)
        }

    @Test
    fun `GIVEN an episode playing WHEN the player ends THEN it is finished at its full duration and saved`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)

            // When
            audioPlayer.finish()

            // Then
            assertEquals(EpisodePlaybackStatusModel.FINISHED, session?.status)
            assertEquals(episodeDuration, session?.position)
            assertEquals(
                createSave(
                    positionSeconds = 600.0,
                    isFinished = true,
                ),
                progressRepository.saves.last(),
            )
            assertTrue(emittedEvents.isEmpty())
        }

    @Test
    fun `GIVEN the end of episode sleep timer WHEN the player ends THEN turns the timer off and says it ended`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            controller.setSleepTimer(ListeningSleepTimerOption.END_OF_CHAPTER)

            // When
            audioPlayer.finish()

            // Then
            assertEquals(ListeningSleepTimerModel.Off, controller.state.value.sleepTimer)
            assertEquals(listOf<ChapterListeningEventModel>(ChapterListeningEventModel.SleepTimerEnded), emittedEvents)
        }

    @Test
    fun `GIVEN the end of episode sleep timer WHEN the player ends THEN marks the episode as ended by the timer`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            controller.setSleepTimer(ListeningSleepTimerOption.END_OF_CHAPTER)

            // When
            audioPlayer.finish()

            // Then
            assertEquals(EpisodePlaybackStatusModel.FINISHED, session?.status)
            assertEquals(true, session?.hasEndedBySleepTimer)
        }

    @Test
    fun `GIVEN the end of episode sleep timer WHEN the player ends THEN tracks the timer ending at the episode end`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            controller.setSleepTimer(ListeningSleepTimerOption.END_OF_CHAPTER)

            // When
            audioPlayer.finish()

            // Then
            assertEquals(
                listOf<Pair<String, Map<String, Any>>>(
                    "chapter_listening_sleep_timer_ended" to mapOf("option" to "end_of_episode"),
                ),
                trackedEvents.filter { (name, _) -> name == "chapter_listening_sleep_timer_ended" },
            )
        }

    @Test
    fun `GIVEN media already fetched WHEN starting the episode paused THEN shows it paused there without fetching`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            controller.startEpisode(
                request.copy(
                    startPosition = 90.seconds,
                    media = media,
                    shouldPlay = false,
                ),
            )

            // Then
            assertEquals(EpisodePlaybackStatusModel.PAUSED, session?.status)
            assertEquals(90.seconds, session?.position)
            assertEquals(media, session?.media)
            assertTrue(audioPlayer.plays.isEmpty())
            assertTrue(episodesRepository.requests.isEmpty())
        }

    @Test
    fun `GIVEN an episode started paused WHEN resuming it THEN plays it from where it was placed`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(
                request.copy(
                    startPosition = 90.seconds,
                    media = media,
                    shouldPlay = false,
                ),
            )

            // When
            controller.togglePlayPause()

            // Then
            assertEquals(EpisodePlaybackStatusModel.PLAYING, session?.status)
            assertEquals(90.seconds, audioPlayer.plays.last().position)
        }

    @Test
    fun `GIVEN no sleep timer WHEN the player ends THEN the episode did not end by the timer`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)

            // When
            audioPlayer.finish()

            // Then
            assertEquals(false, session?.hasEndedBySleepTimer)
        }

    @Test
    fun `GIVEN an episode ended by the sleep timer WHEN playing it again THEN it no longer counts as ended by it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            controller.setSleepTimer(ListeningSleepTimerOption.END_OF_CHAPTER)
            audioPlayer.finish()

            // When
            controller.togglePlayPause()

            // Then
            assertEquals(false, session?.hasEndedBySleepTimer)
        }

    @Test
    fun `GIVEN an episode ended by the sleep timer WHEN seeking in it THEN it no longer counts as ended by it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            controller.setSleepTimer(ListeningSleepTimerOption.END_OF_CHAPTER)
            audioPlayer.finish()

            // When
            controller.seekTo(30.seconds)

            // Then
            assertEquals(false, session?.hasEndedBySleepTimer)
        }

    @Test
    fun `GIVEN a downloaded episode WHEN starting it THEN plays its file instead of streaming`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                mediaResult = EpisodeMediaResultModel.Success(media.copy(audioFilePath = DOWNLOADED_AUDIO_PATH)),
            )

            // When
            controller.startEpisode(request)

            // Then
            assertEquals(
                listOf<ListeningAudioSource>(ListeningAudioSource.File(DOWNLOADED_AUDIO_PATH)),
                audioPlayer.sources,
            )
        }

    @Test
    fun `GIVEN a downloaded file the player cannot read WHEN it fails THEN drops the download and streams once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                mediaResult = EpisodeMediaResultModel.Success(media.copy(audioFilePath = DOWNLOADED_AUDIO_PATH)),
            )
            controller.startEpisode(request)
            episodesRepository.result = EpisodeMediaResultModel.Success(media.copy(audioUrl = renewedAudioUrl))

            // When
            audioPlayer.emit(
                ChapterAudioPlayerEvent.Failed(
                    playbackId = audioPlayer.plays.last().playbackId,
                    isFileUnreadable = true,
                ),
            )

            // Then
            assertEquals(
                listOf(
                    EpisodeMediaRequest(
                        bookId = request.bookId,
                        episode = request.episode,
                        language = request.language,
                    ),
                ),
                episodesRepository.discardedDownloads,
            )
            assertEquals(ListeningAudioSource.Stream(renewedAudioUrl), audioPlayer.sources.last())
            assertEquals(EpisodePlaybackStatusModel.PLAYING, session?.status)
        }

    @Test
    fun `GIVEN a stream that fails as an unreadable file WHEN it fails THEN retries without dropping any download`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)

            // When
            audioPlayer.emit(
                ChapterAudioPlayerEvent.Failed(
                    playbackId = audioPlayer.plays.last().playbackId,
                    isFileUnreadable = true,
                ),
            )

            // Then
            assertTrue(episodesRepository.discardedDownloads.isEmpty())
            assertEquals(2, episodesRepository.requests.size)
        }

    @Test
    fun `GIVEN an episode playing WHEN the player fails once THEN fetches the media again and resumes there`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            audioPlayer.position = 30.seconds
            episodesRepository.result = EpisodeMediaResultModel.Success(media.copy(audioUrl = renewedAudioUrl))

            // When
            emitPlayerFailure()

            // Then
            assertEquals(2, episodesRepository.requests.size)
            assertEquals(renewedAudioUrl, audioPlayer.plays.last().audioPath)
            assertEquals(30.seconds, audioPlayer.plays.last().position)
            assertEquals(EpisodePlaybackStatusModel.PLAYING, session?.status)
        }

    @Test
    fun `GIVEN a retried playback WHEN the player fails again THEN it is unavailable where it was`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            emitPlayerFailure()
            audioPlayer.position = 40.seconds

            // When
            emitPlayerFailure()

            // Then
            assertEquals(EpisodePlaybackStatusModel.UNAVAILABLE, session?.status)
            assertEquals(EpisodeFailureModel.UNAVAILABLE, session?.failure)
            assertEquals(40.seconds, session?.position)
            assertEquals(2, audioPlayer.plays.size)
        }

    @Test
    fun `GIVEN an episode still loading WHEN pausing THEN saves no progress over the saved one`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            episodesRepository.gate = CompletableDeferred()
            controller.startEpisode(request)

            // When
            controller.togglePlayPause()

            // Then
            assertTrue(progressRepository.saves.isEmpty())
        }

    @Test
    fun `GIVEN the player fails WHEN the files are fetched again THEN the episode shows as preparing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            episodesRepository.gate = CompletableDeferred()

            // When
            emitPlayerFailure()

            // Then
            assertEquals(EpisodePlaybackStatusModel.PREPARING, session?.status)
        }

    @Test
    fun `GIVEN an episode loading WHEN a call begins THEN it waits for the call before playing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val gate = CompletableDeferred<Unit>()
            episodesRepository.gate = gate
            controller.startEpisode(request)

            // When
            mediaSession.interruptions.tryEmit(AudioInterruptionModel.BEGAN)
            gate.complete(Unit)

            // Then
            assertEquals(EpisodePlaybackStatusModel.INTERRUPTED, session?.status)
            assertTrue(audioPlayer.plays.isEmpty())
        }

    @Test
    fun `GIVEN a call that began while loading WHEN it ends before the files load THEN loads them once and plays`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val gate = CompletableDeferred<Unit>()
            episodesRepository.gate = gate
            controller.startEpisode(request)
            mediaSession.interruptions.tryEmit(AudioInterruptionModel.BEGAN)
            mediaSession.interruptions.tryEmit(AudioInterruptionModel.ENDED)

            // When
            gate.complete(Unit)

            // Then
            assertEquals(1, episodesRepository.requests.size)
            assertEquals(1, audioPlayer.plays.size)
            assertEquals(EpisodePlaybackStatusModel.PLAYING, session?.status)
        }

    @Test
    fun `GIVEN an episode playing WHEN a call begins THEN saves where it stopped`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        controller.startEpisode(request)
        audioPlayer.position = 75.seconds

        // When
        mediaSession.interruptions.tryEmit(AudioInterruptionModel.BEGAN)

        // Then
        assertEquals(createSave(positionSeconds = 75.0), progressRepository.saves.last())
    }

    @Test
    fun `GIVEN the player past the episode end WHEN reading the position THEN stops at the end`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)

            // When
            audioPlayer.position = request.duration + 3.seconds

            // Then
            assertEquals(request.duration, controller.currentPosition)
        }

    @Test
    fun `GIVEN a resumed playback after a retry WHEN the player fails THEN retries once more`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            emitPlayerFailure()
            controller.togglePlayPause()
            controller.togglePlayPause()

            // When
            emitPlayerFailure()

            // Then
            assertEquals(EpisodePlaybackStatusModel.PLAYING, session?.status)
            assertEquals(4, audioPlayer.plays.size)
        }

    @Test
    fun `GIVEN a 15 minute sleep timer on a playing episode WHEN 15 minutes pass THEN pauses and says it ended`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            controller.setSleepTimer(ListeningSleepTimerOption.FIFTEEN_MINUTES)

            // When
            advanceTimeBy(15.minutes)
            runCurrent()

            // Then
            assertEquals(EpisodePlaybackStatusModel.PAUSED, session?.status)
            assertEquals(1, audioPlayer.pauseCount)
            assertEquals(ListeningSleepTimerModel.Off, controller.state.value.sleepTimer)
            assertEquals(listOf<ChapterListeningEventModel>(ChapterListeningEventModel.SleepTimerEnded), emittedEvents)
        }

    @Test
    fun `GIVEN a 30 minute sleep timer on a playing episode WHEN a minute passes THEN counts a minute down`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            controller.setSleepTimer(ListeningSleepTimerOption.THIRTY_MINUTES)

            // When
            advanceTimeBy(1.minutes)
            runCurrent()

            // Then
            assertEquals(
                ListeningSleepTimerModel.Countdown(
                    option = ListeningSleepTimerOption.THIRTY_MINUTES,
                    remaining = 29.minutes,
                ),
                controller.state.value.sleepTimer,
            )
        }

    @Test
    fun `GIVEN a 15 minute sleep timer on a paused episode WHEN 15 minutes pass THEN keeps the time left`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            controller.togglePlayPause()
            controller.setSleepTimer(ListeningSleepTimerOption.FIFTEEN_MINUTES)

            // When
            advanceTimeBy(15.minutes)
            runCurrent()

            // Then
            assertEquals(
                ListeningSleepTimerModel.Countdown(
                    option = ListeningSleepTimerOption.FIFTEEN_MINUTES,
                    remaining = 15.minutes,
                ),
                controller.state.value.sleepTimer,
            )
            assertTrue(emittedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a sleep timer set while paused WHEN the episode plays for 15 minutes THEN pauses`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            controller.togglePlayPause()
            controller.setSleepTimer(ListeningSleepTimerOption.FIFTEEN_MINUTES)
            controller.togglePlayPause()

            // When
            advanceTimeBy(15.minutes)
            runCurrent()

            // Then
            assertEquals(EpisodePlaybackStatusModel.PAUSED, session?.status)
            assertEquals(listOf<ChapterListeningEventModel>(ChapterListeningEventModel.SleepTimerEnded), emittedEvents)
        }

    @Test
    fun `GIVEN a paused episode WHEN the remote play command arrives THEN plays again`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        controller.startEpisode(request)
        controller.togglePlayPause()

        // When
        mediaSession.commands.tryEmit(ListeningRemoteCommand.Play)

        // Then
        assertEquals(EpisodePlaybackStatusModel.PLAYING, session?.status)
        assertEquals(2, audioPlayer.plays.size)
    }

    @Test
    fun `GIVEN an episode playing WHEN the remote play command arrives THEN plays nothing new`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)

            // When
            mediaSession.commands.tryEmit(ListeningRemoteCommand.Play)

            // Then
            assertEquals(1, audioPlayer.plays.size)
        }

    @Test
    fun `GIVEN an episode playing WHEN the remote pause command arrives THEN pauses`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        controller.startEpisode(request)

        // When
        mediaSession.commands.tryEmit(ListeningRemoteCommand.Pause)

        // Then
        assertEquals(EpisodePlaybackStatusModel.PAUSED, session?.status)
        assertEquals(1, audioPlayer.pauseCount)
    }

    @Test
    fun `GIVEN an episode playing WHEN the remote stop command arrives THEN stops`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        controller.startEpisode(request)

        // When
        mediaSession.commands.tryEmit(ListeningRemoteCommand.Stop)

        // Then
        assertNull(session)
        assertEquals(1, audioPlayer.releaseCount)
    }

    @Test
    fun `GIVEN an episode playing at double speed WHEN the remote seeks THEN seeks to the media time it sent`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(speed = 2f)
            controller.startEpisode(request)

            // When
            mediaSession.commands.tryEmit(ListeningRemoteCommand.SeekTo(100.seconds))

            // Then
            assertEquals(listOf(100.seconds), audioPlayer.seeks)
            assertEquals(100.seconds, session?.position)
        }

    @Test
    fun `GIVEN an episode playing WHEN the remote next verse command arrives THEN skips 15 seconds forward`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            audioPlayer.position = 40.seconds

            // When
            mediaSession.commands.tryEmit(ListeningRemoteCommand.NextVerse)

            // Then
            assertEquals(listOf(55.seconds), audioPlayer.seeks)
        }

    @Test
    fun `GIVEN an episode playing WHEN the remote previous verse command arrives THEN skips 15 seconds back`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            audioPlayer.position = 40.seconds

            // When
            mediaSession.commands.tryEmit(ListeningRemoteCommand.PreviousVerse)

            // Then
            assertEquals(listOf(25.seconds), audioPlayer.seeks)
        }

    @Test
    fun `GIVEN an episode playing WHEN the remote skip forward command arrives THEN skips 15 seconds forward`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            audioPlayer.position = 40.seconds

            // When
            mediaSession.commands.tryEmit(ListeningRemoteCommand.SkipForward)

            // Then
            assertEquals(listOf(55.seconds), audioPlayer.seeks)
        }

    @Test
    fun `GIVEN an episode playing WHEN the remote skip backward command arrives THEN skips 15 seconds back`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            audioPlayer.position = 40.seconds

            // When
            mediaSession.commands.tryEmit(ListeningRemoteCommand.SkipBackward)

            // Then
            assertEquals(listOf(25.seconds), audioPlayer.seeks)
        }

    @Test
    fun `GIVEN an episode playing WHEN the remote chapter commands arrive THEN nothing changes`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            val before = session

            // When
            mediaSession.commands.tryEmit(ListeningRemoteCommand.NextChapter)
            mediaSession.commands.tryEmit(ListeningRemoteCommand.PreviousChapter)

            // Then
            assertEquals(before, session)
            assertTrue(audioPlayer.seeks.isEmpty())
            assertEquals(1, audioPlayer.plays.size)
            assertEquals(0, audioPlayer.pauseCount)
        }

    @Test
    fun `GIVEN an episode playing WHEN an interruption begins THEN it is interrupted where it was`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            audioPlayer.position = 75.seconds

            // When
            mediaSession.interruptions.tryEmit(AudioInterruptionModel.BEGAN)

            // Then
            assertEquals(EpisodePlaybackStatusModel.INTERRUPTED, session?.status)
            assertEquals(75.seconds, session?.position)
            assertEquals(0, audioPlayer.pauseCount)
        }

    @Test
    fun `GIVEN a paused episode WHEN an interruption begins THEN it stays paused`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        controller.startEpisode(request)
        controller.togglePlayPause()

        // When
        mediaSession.interruptions.tryEmit(AudioInterruptionModel.BEGAN)

        // Then
        assertEquals(EpisodePlaybackStatusModel.PAUSED, session?.status)
    }

    @Test
    fun `GIVEN an interrupted episode WHEN the interruption ends THEN resumes where it was`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            audioPlayer.position = 75.seconds
            mediaSession.interruptions.tryEmit(AudioInterruptionModel.BEGAN)

            // When
            mediaSession.interruptions.tryEmit(AudioInterruptionModel.ENDED)

            // Then
            assertEquals(EpisodePlaybackStatusModel.PLAYING, session?.status)
            assertEquals(2, audioPlayer.plays.size)
            assertEquals(75.seconds, audioPlayer.plays.last().position)
        }

    @Test
    fun `GIVEN a paused episode WHEN an interruption ends THEN it stays paused`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        controller.startEpisode(request)
        controller.togglePlayPause()

        // When
        mediaSession.interruptions.tryEmit(AudioInterruptionModel.ENDED)

        // Then
        assertEquals(EpisodePlaybackStatusModel.PAUSED, session?.status)
        assertEquals(1, audioPlayer.plays.size)
    }

    @Test
    fun `GIVEN an episode playing WHEN the system asks for a pause THEN pauses`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        controller.startEpisode(request)

        // When
        mediaSession.interruptions.tryEmit(AudioInterruptionModel.PAUSE_REQUESTED)

        // Then
        assertEquals(EpisodePlaybackStatusModel.PAUSED, session?.status)
        assertEquals(1, audioPlayer.pauseCount)
    }

    @Test
    fun `GIVEN an interrupted episode WHEN toggling THEN plays again`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        controller.startEpisode(request)
        mediaSession.interruptions.tryEmit(AudioInterruptionModel.BEGAN)

        // When
        controller.togglePlayPause()

        // Then
        assertEquals(EpisodePlaybackStatusModel.PLAYING, session?.status)
        assertEquals(2, audioPlayer.plays.size)
    }

    @Test
    fun `GIVEN an episode playing WHEN a chapter takes the player THEN pauses and saves the progress`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            audioPlayer.position = 75.seconds

            // When
            audioFocus.claim(ListeningAudioOwner.CHAPTER)

            // Then
            assertEquals(EpisodePlaybackStatusModel.PAUSED, session?.status)
            assertEquals(1, audioPlayer.pauseCount)
            assertEquals(75.seconds, session?.position)
            assertEquals(createSave(positionSeconds = 75.0), progressRepository.saves.last())
        }

    @Test
    fun `GIVEN an episode playing WHEN stopping THEN saves the progress and releases the player and the session`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            controller.setSleepTimer(ListeningSleepTimerOption.FIFTEEN_MINUTES)
            audioPlayer.position = 75.seconds

            // When
            controller.stop()

            // Then
            assertEquals(createSave(positionSeconds = 75.0), progressRepository.saves.last())
            assertEquals(1, audioPlayer.releaseCount)
            assertEquals(1, mediaSession.deactivationCount)
            assertNull(session)
            assertEquals(ListeningSleepTimerModel.Off, controller.state.value.sleepTimer)
        }

    @Test
    fun `GIVEN a stopped episode WHEN minutes pass THEN no more progress is saved`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        controller.startEpisode(request)
        controller.stop()
        val savesAfterStop = progressRepository.saves.toList()

        // When
        advanceTimeBy(5.minutes)
        runCurrent()

        // Then
        assertEquals(savesAfterStop, progressRepository.saves)
    }

    @Test
    fun `GIVEN an episode playing for an account WHEN another account signs in THEN stops the episode`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)

            // When
            authenticatedUserId.value = "user-2"

            // Then
            assertNull(session)
            assertEquals(1, audioPlayer.releaseCount)
        }

    @Test
    fun `GIVEN an episode playing for an account WHEN it signs out THEN stops the episode`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        controller.startEpisode(request)

        // When
        authenticatedUserId.value = null

        // Then
        assertNull(session)
    }

    @Test
    fun `GIVEN an episode playing for an account WHEN it signs out THEN saves no progress`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        controller.startEpisode(request)
        audioPlayer.position = 75.seconds
        val savesBefore = progressRepository.saves.size

        // When
        authenticatedUserId.value = null
        advanceTimeBy(1.minutes)

        // Then
        assertEquals(savesBefore, progressRepository.saves.size)
    }

    @Test
    fun `GIVEN an episode playing signed out WHEN an account signs in THEN keeps playing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(initialUserId = null)
        controller.startEpisode(request)

        // When
        authenticatedUserId.value = "user-1"

        // Then
        assertEquals(EpisodePlaybackStatusModel.PLAYING, session?.status)
        assertEquals(0, audioPlayer.releaseCount)
    }

    @Test
    fun `GIVEN an episode playing WHEN starting another episode THEN saves the first one progress before`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            audioPlayer.position = 75.seconds

            // When
            controller.startEpisode(request.copy(episode = 3))

            // Then
            assertTrue(createSave(positionSeconds = 75.0) in progressRepository.saves)
            assertEquals(3, session?.episode)
            assertEquals(2, audioPlayer.plays.size)
        }

    @Test
    fun `GIVEN an episode playing WHEN another episode fails to load THEN the first one stops sounding`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            val pausesBefore = audioPlayer.pauseCount
            episodesRepository.result = EpisodeMediaResultModel.Failed(EpisodeFailureModel.NO_CONNECTION)

            // When
            controller.startEpisode(request.copy(episode = 3))

            // Then
            assertEquals(pausesBefore + 1, audioPlayer.pauseCount)
            assertEquals(EpisodePlaybackStatusModel.UNAVAILABLE, session?.status)
        }

    @Test
    fun `GIVEN an episode playing at double speed WHEN published THEN Now Playing shows the system time`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(speed = 2f)

            // When
            controller.startEpisode(request.copy(startPosition = 61.seconds))

            // Then
            assertEquals(
                NowPlayingModel(
                    chapterTitle = "In the beginning",
                    subtitle = "Genesis",
                    verseNumber = null,
                    artwork = null,
                    navigation = NowPlayingNavigationModel.Skip(15.seconds),
                    time = ListeningTimeModel(
                        elapsed = 30.seconds,
                        total = 5.minutes,
                    ),
                    isAudioLoaded = true,
                    isPlaying = true,
                ),
                mediaSession.updates.last(),
            )
        }

    @Test
    fun `GIVEN an episode with a thumbnail WHEN published THEN Now Playing shows the thumbnail as artwork`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                mediaResult = EpisodeMediaResultModel.Success(
                    createMedia(
                        audioUrl = audioUrl,
                        expiresAtEpochMillis = startTimestamp + 1.hours.inWholeMilliseconds,
                        thumbnail = EpisodeImageModel(
                            url = "https://episodes.example/thumb.jpg?grant=first",
                            cacheKey = "https://episodes.example/thumb.jpg",
                        ),
                        scenes = listOf(createScene("lamp")),
                    ),
                ),
            )

            // When
            controller.startEpisode(request)

            // Then
            assertEquals(
                NowPlayingArtworkModel(
                    url = "https://episodes.example/thumb.jpg?grant=first",
                    cacheKey = "https://episodes.example/thumb.jpg",
                ),
                mediaSession.updates.last().artwork,
            )
        }

    @Test
    fun `GIVEN an episode without a thumbnail WHEN published THEN Now Playing shows its first scene as artwork`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                mediaResult = EpisodeMediaResultModel.Success(
                    createMedia(
                        audioUrl = audioUrl,
                        expiresAtEpochMillis = startTimestamp + 1.hours.inWholeMilliseconds,
                        scenes = listOf(
                            createScene("lamp"),
                            createScene("garden"),
                        ),
                    ),
                ),
            )

            // When
            controller.startEpisode(request)

            // Then
            assertEquals(
                NowPlayingArtworkModel(
                    url = "https://episodes.example/lamp.webp?grant=first",
                    cacheKey = "https://episodes.example/lamp.webp",
                ),
                mediaSession.updates.last().artwork,
            )
        }

    @Test
    fun `GIVEN an episode whose media is still loading WHEN published THEN Now Playing has no artwork yet`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            episodesRepository.gate = CompletableDeferred()

            // When
            controller.startEpisode(request)

            // Then
            assertNull(mediaSession.updates.last().artwork)
            assertEquals(NowPlayingNavigationModel.Skip(15.seconds), mediaSession.updates.last().navigation)
        }

    @Test
    fun `GIVEN an episode still loading WHEN published THEN Now Playing shows it playing without audio`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            episodesRepository.gate = CompletableDeferred()

            // When
            controller.startEpisode(request)

            // Then
            assertFalse(mediaSession.updates.last().isAudioLoaded)
            assertTrue(mediaSession.updates.last().isPlaying)
        }

    @Test
    fun `GIVEN an episode playing WHEN paused THEN Now Playing shows it paused`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        controller.startEpisode(request)

        // When
        controller.togglePlayPause()

        // Then
        assertFalse(mediaSession.updates.last().isPlaying)
    }

    @Test
    fun `GIVEN a player that cannot stream WHEN asking for support THEN episodes are not supported`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(supportsStreaming = false)

            // When
            val isSupported = controller.isSupported

            // Then
            assertFalse(isSupported)
        }

    @Test
    fun `GIVEN a player that can stream WHEN asking for support THEN episodes are supported`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            val isSupported = controller.isSupported

            // Then
            assertTrue(isSupported)
        }

    @Test
    fun `GIVEN an episode WHEN it starts playing THEN tracks its start from the beginning with the episode params`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            controller.startEpisode(request)

            // Then
            assertEquals(
                listOf<Map<String, Any>>(
                    mapOf(
                        "book_id" to "gen",
                        "episode_number" to 2,
                        "language" to "en",
                        "duration_seconds" to 600,
                        "start_percent" to 0,
                    ),
                ),
                startedEvents,
            )
        }

    @Test
    fun `GIVEN saved progress at the half of the episode WHEN it starts playing THEN tracks a start at 50 percent`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(savedProgress = listOf(createProgress(positionSeconds = 300.0)))

            // When
            controller.startEpisode(request)

            // Then
            assertEquals(50, startedEvents.single()["start_percent"])
        }

    @Test
    fun `GIVEN an episode playing WHEN paused and resumed THEN tracks a single start`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        controller.startEpisode(request)
        audioPlayer.position = 30.seconds
        controller.togglePlayPause()

        // When
        controller.togglePlayPause()

        // Then
        assertEquals(1, startedEvents.size)
    }

    @Test
    fun `GIVEN an interrupted episode WHEN the interruption ends THEN tracks a single start`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            mediaSession.interruptions.tryEmit(AudioInterruptionModel.BEGAN)

            // When
            mediaSession.interruptions.tryEmit(AudioInterruptionModel.ENDED)

            // Then
            assertEquals(1, startedEvents.size)
        }

    @Test
    fun `GIVEN an episode playing WHEN a stream failure is retried THEN tracks a single start`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            audioPlayer.position = 30.seconds

            // When
            emitPlayerFailure()

            // Then
            assertEquals(2, audioPlayer.plays.size)
            assertEquals(1, startedEvents.size)
        }

    @Test
    fun `GIVEN an episode playing WHEN seeking THEN tracks a single start`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        controller.startEpisode(request)

        // When
        controller.seekTo(4.minutes)

        // Then
        assertEquals(1, startedEvents.size)
    }

    @Test
    fun `GIVEN media already fetched WHEN starting the episode paused THEN tracks no start`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            controller.startEpisode(
                request.copy(
                    startPosition = 90.seconds,
                    media = media,
                    shouldPlay = false,
                ),
            )

            // Then
            assertTrue(startedEvents.isEmpty())
        }

    @Test
    fun `GIVEN an episode started paused at 90 seconds WHEN resuming it THEN tracks a start at 15 percent`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(
                request.copy(
                    startPosition = 90.seconds,
                    media = media,
                    shouldPlay = false,
                ),
            )

            // When
            controller.togglePlayPause()

            // Then
            assertEquals(15, startedEvents.single()["start_percent"])
        }

    @Test
    fun `GIVEN the media fails to load WHEN starting an episode THEN tracks no start`() = runTest(testDispatcher) {
        // Given
        prepareScenario(mediaResult = EpisodeMediaResultModel.Failed(EpisodeFailureModel.UNAVAILABLE))

        // When
        controller.startEpisode(request)

        // Then
        assertTrue(startedEvents.isEmpty())
    }

    @Test
    fun `GIVEN an episode playing WHEN starting the same episode again THEN tracks a second start`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)

            // When
            controller.startEpisode(request)

            // Then
            assertEquals(2, startedEvents.size)
        }

    @Test
    fun `GIVEN a finished episode WHEN playing it again THEN tracks a new start from the beginning`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request.copy(startPosition = 5.minutes))
            audioPlayer.finish()

            // When
            controller.togglePlayPause()

            // Then
            assertEquals(
                listOf<Any?>(
                    50,
                    0,
                ),
                startedEvents.map { params -> params["start_percent"] },
            )
        }

    @Test
    fun `GIVEN an episode playing WHEN it plays to its end THEN tracks the 25 50 75 and 100 milestones`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)

            // When
            playTo(episodeDuration - 1.seconds)
            audioPlayer.finish()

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
    fun `GIVEN an episode playing WHEN it plays across its quarter THEN the milestone carries the episode params`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)

            // When
            playTo(160.seconds)

            // Then
            assertEquals(
                listOf<Pair<String, Map<String, Any>>>(
                    "episode_milestone_reached" to mapOf(
                        "book_id" to "gen",
                        "episode_number" to 2,
                        "language" to "en",
                        "duration_seconds" to 600,
                        "percent" to 25,
                    ),
                ),
                trackedEvents.filter { (name, _) -> name == "episode_milestone_reached" },
            )
        }

    @Test
    fun `GIVEN an episode sought from 10 to 80 percent WHEN it plays to the end THEN tracks only the 100 milestone`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            playTo(60.seconds)
            controller.seekTo(480.seconds)
            audioPlayer.position = 480.seconds

            // When
            playTo(episodeDuration - 1.seconds)
            audioPlayer.finish()

            // Then
            assertEquals(listOf<Any?>(100), milestonePercents)
        }

    @Test
    fun `GIVEN a seek the player applies a tick late WHEN it plays to the end THEN tracks only the 100 milestone`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            playTo(60.seconds)
            controller.seekTo(480.seconds)
            advanceTimeBy(followTick)
            runCurrent()
            audioPlayer.position = 480.seconds

            // When
            playTo(episodeDuration - 1.seconds)
            audioPlayer.finish()

            // Then
            assertEquals(listOf<Any?>(100), milestonePercents)
        }

    @Test
    fun `GIVEN an episode sought straight to its end WHEN the player ends THEN tracks no 100 milestone`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            playTo(8.minutes)
            controller.seekTo(episodeDuration)
            audioPlayer.position = episodeDuration

            // When
            audioPlayer.finish()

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
    fun `GIVEN an episode just before its quarter WHEN skipping forward across it THEN tracks only later milestones`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            playTo(140.seconds)
            controller.skipForward()
            audioPlayer.position = 155.seconds

            // When
            playTo(310.seconds)

            // Then
            assertEquals(listOf<Any?>(50), milestonePercents)
        }

    @Test
    fun `GIVEN an episode just before its quarter WHEN the remote seeks across it THEN tracks no milestone`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            playTo(140.seconds)
            mediaSession.commands.tryEmit(ListeningRemoteCommand.SeekTo(200.seconds))
            audioPlayer.position = 200.seconds

            // When
            playTo(220.seconds)

            // Then
            assertTrue(milestonePercents.isEmpty())
        }

    @Test
    fun `GIVEN the quarter already tracked WHEN skipping back and playing over it again THEN tracks it once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            playTo(160.seconds)
            controller.skipBackward()
            audioPlayer.position = 145.seconds

            // When
            playTo(170.seconds)

            // Then
            assertEquals(listOf<Any?>(25), milestonePercents)
        }

    @Test
    fun `GIVEN saved progress at 40 percent WHEN it plays past the half THEN tracks only the 50 milestone`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(savedProgress = listOf(createProgress(positionSeconds = 240.0)))
            controller.startEpisode(request)

            // When
            playTo(310.seconds)

            // Then
            assertEquals(listOf<Any?>(50), milestonePercents)
        }

    @Test
    fun `GIVEN a finished episode WHEN played again past its quarter THEN tracks the 25 milestone again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            playTo(episodeDuration - 1.seconds)
            audioPlayer.finish()
            controller.togglePlayPause()

            // When
            playTo(160.seconds)

            // Then
            assertEquals(
                listOf<Any?>(
                    25,
                    50,
                    75,
                    100,
                    25,
                ),
                milestonePercents,
            )
        }

    @Test
    fun `GIVEN the quarter crossed after the last position read WHEN paused resumed and played on THEN tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            playTo(149_900.milliseconds)
            audioPlayer.position = 150_100.milliseconds
            controller.togglePlayPause()
            controller.togglePlayPause()

            // When
            playTo(170.seconds)

            // Then
            assertEquals(listOf<Any?>(25), milestonePercents)
        }

    @Test
    fun `GIVEN the quarter crossed after the last position read WHEN paused and sought away THEN tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            playTo(149_900.milliseconds)
            audioPlayer.position = 150_100.milliseconds

            // When
            controller.togglePlayPause()
            controller.seekTo(10.seconds)

            // Then
            assertEquals(listOf<Any?>(25), milestonePercents)
        }

    @Test
    fun `GIVEN the quarter crossed after the last position read WHEN the episode is stopped THEN tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            playTo(149_900.milliseconds)
            audioPlayer.position = 150_100.milliseconds

            // When
            controller.stop()

            // Then
            assertEquals(listOf<Any?>(25), milestonePercents)
        }

    @Test
    fun `GIVEN the quarter crossed after the last position read WHEN skipping forward THEN tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            playTo(149_900.milliseconds)
            audioPlayer.position = 150_100.milliseconds

            // When
            controller.skipForward()

            // Then
            assertEquals(listOf<Any?>(25), milestonePercents)
        }

    @Test
    fun `GIVEN a finished episode WHEN sought back and played again THEN tracks a new start from there`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            audioPlayer.finish()
            controller.seekTo(5.minutes)

            // When
            controller.togglePlayPause()

            // Then
            assertEquals(
                listOf<Any?>(
                    0,
                    50,
                ),
                startedEvents.map { params -> params["start_percent"] },
            )
        }

    @Test
    fun `GIVEN the quarter crossed after the last position read WHEN the account changes THEN tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            playTo(149_900.milliseconds)
            audioPlayer.position = 150_100.milliseconds

            // When
            authenticatedUserId.value = "user-2"

            // Then
            assertTrue(milestonePercents.isEmpty())
        }

    @Test
    fun `GIVEN audio 12 seconds shorter than listed WHEN it plays to its end THEN tracks the 100 milestone`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request.copy(duration = episodeDuration + 12.seconds))
            playTo(episodeDuration)

            // When
            audioPlayer.finish()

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
    fun `GIVEN a stream that ends a minute in WHEN the player ends THEN tracks no milestone`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request)
            playTo(1.minutes)

            // When
            audioPlayer.finish()

            // Then
            assertTrue(milestonePercents.isEmpty())
        }

    @Test
    fun `GIVEN an episode of zero length WHEN it plays and ends THEN tracks its start without failing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            controller.startEpisode(request.copy(duration = Duration.ZERO))
            advanceTimeBy(followTick)
            runCurrent()

            // When
            audioPlayer.finish()

            // Then
            assertEquals(EpisodePlaybackStatusModel.FINISHED, session?.status)
            assertEquals(0, startedEvents.single()["start_percent"])
            assertEquals(0, startedEvents.single()["duration_seconds"])
        }

    private fun TestScope.playTo(target: Duration) {
        while (audioPlayer.position < target) {
            audioPlayer.position = (audioPlayer.position + playStep).coerceAtMost(target)
            advanceTimeBy(followTick)
            runCurrent()
        }
    }

    private fun emitPlayerFailure() {
        audioPlayer.emit(
            ChapterAudioPlayerEvent.Failed(
                playbackId = audioPlayer.plays.last().playbackId,
                isFileUnreadable = false,
            ),
        )
    }

    private fun createProgress(
        positionSeconds: Double,
        episode: Int = request.episode,
        language: Language = request.language,
        isFinished: Boolean = false,
    ): EpisodeProgressModel = EpisodeProgressModel(
        episode = episode,
        language = language,
        positionSeconds = positionSeconds,
        isFinished = isFinished,
        updatedAtEpochMillis = 0L,
    )

    private fun createSave(
        positionSeconds: Double,
        isFinished: Boolean = false,
    ): EpisodeProgressSave = EpisodeProgressSave(
        bookId = request.bookId,
        episode = request.episode,
        language = request.language,
        positionSeconds = positionSeconds,
        isFinished = isFinished,
    )

    private fun createMedia(
        audioUrl: String,
        expiresAtEpochMillis: Long,
        thumbnail: EpisodeImageModel? = null,
        scenes: List<TimelineSceneModel> = emptyList(),
    ): EpisodeMediaModel = EpisodeMediaModel(
        timeline = EpisodeTimelineModel(
            title = "In the beginning",
            speakers = emptyMap(),
            lines = emptyList(),
            cues = emptyList(),
            scenes = scenes,
            elements = emptyList(),
            parts = emptyList(),
        ),
        audioUrl = audioUrl,
        audioFilePath = null,
        subtitlesUrl = null,
        thumbnail = thumbnail,
        expiresAtEpochMillis = expiresAtEpochMillis,
    )

    private fun createScene(image: String): TimelineSceneModel = TimelineSceneModel(
        imageUrl = "https://episodes.example/$image.webp?grant=first",
        imageCacheKey = "https://episodes.example/$image.webp",
        motion = SceneMotionModel.ZOOM_IN,
        fromSeconds = 0.0,
        toSeconds = 10.0,
    )

    private fun TestScope.prepareScenario(
        savedProgress: List<EpisodeProgressModel> = emptyList(),
        otherBookProgress: List<EpisodeProgressModel> = emptyList(),
        mediaResult: EpisodeMediaResultModel = EpisodeMediaResultModel.Success(media),
        canActivate: Boolean = true,
        speed: Float = 1f,
        initialUserId: String? = "user-1",
        supportsStreaming: Boolean = true,
    ) {
        currentTimestamp = startTimestamp
        chapterReplacedCount = 0
        audioPlayer = FakeChapterAudioPlayer()
        audioPlayer.supportsStreaming = supportsStreaming
        mediaSession = FakeListeningMediaSession(canActivate)
        audioFocus = ListeningAudioFocus(
            audioPlayer = audioPlayer,
            mediaSession = mediaSession,
            scope = backgroundScope,
        )
        audioFocus.register(ListeningAudioOwner.CHAPTER) { chapterReplacedCount++ }
        episodesRepository = FakeEpisodesRepository(mediaResult)
        progressRepository = FakeEpisodeProgressRepository(
            mapOf(
                BookId.GEN to savedProgress,
                BookId.EXO to otherBookProgress,
            ),
        )
        settingsRepository = FakeSettingsRepository(
            ChapterListeningSettingsModel(
                speed = speed,
                isAutoNextEnabled = true,
                isWordHighlightEnabled = true,
            ),
        )
        authenticatedUserId = MutableStateFlow(initialUserId)
        emittedEvents = mutableListOf()
        trackedEvents = mutableListOf()
        controller = createEpisodePlaybackController(
            scope = backgroundScope,
            audioFocus = audioFocus,
            episodesRepository = episodesRepository,
            progressRepository = progressRepository,
            settingsRepository = settingsRepository,
            currentTimestampProvider = { currentTimestamp },
            observeAuthenticatedUserId = { authenticatedUserId },
            trackEvent = TrackEvent { name, params -> trackedEvents += name to params },
            timeSource = testScheduler.timeSource,
        )
        backgroundScope.launch { controller.events.collect { event -> emittedEvents += event } }
    }

    private companion object {
        const val DOWNLOADED_AUDIO_PATH = "/downloads/podcasts/genesis/02/v1/en/audio.m4a"
    }
}
