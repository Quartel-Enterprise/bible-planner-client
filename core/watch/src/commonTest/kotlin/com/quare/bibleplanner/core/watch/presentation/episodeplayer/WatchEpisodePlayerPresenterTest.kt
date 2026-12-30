package com.quare.bibleplanner.core.watch.presentation.episodeplayer

import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodeListenedActions
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackStarter
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackRequestModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.chapterlistening.testing.FakeEpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.testing.session
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.domain.resolver.TimelineResolver
import com.quare.bibleplanner.core.episodes.testing.FakeEpisodeProgressRepository
import com.quare.bibleplanner.core.episodes.testing.cue
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.media
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.episodes.testing.timeline
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.watch.domain.audio.WatchAudioOutput
import com.quare.bibleplanner.core.watch.domain.model.OpenOnPhoneResult
import com.quare.bibleplanner.core.watch.domain.model.PhoneDestination
import com.quare.bibleplanner.core.watch.domain.model.WatchAudioDeviceModel
import com.quare.bibleplanner.core.watch.domain.model.WatchEpisodesModel
import com.quare.bibleplanner.core.watch.fake.FakeWatchEpisodesObserver
import com.quare.bibleplanner.core.watch.fake.FakeWatchProStatusRepository
import com.quare.bibleplanner.core.watch.fake.UnansweredDeviceAudioOutput
import com.quare.bibleplanner.core.watch.fake.failedWatchEpisodes
import com.quare.bibleplanner.core.watch.fake.headphones
import com.quare.bibleplanner.core.watch.fake.watchEpisodes
import com.quare.bibleplanner.core.watch.fake.watchSpeaker
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUnavailableReason
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Genesis has the introduction (episode 0, free and about no chapter), episode 1 (chapters 1 to 3) and episode 2, each
 * of 600 seconds in English and 1200 in Portuguese. The account is Pro and the watch has an output, unless a test says
 * otherwise. Someone speaks during the first 5 seconds of an episode.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class WatchEpisodePlayerPresenterTest {
    private val countdown = 5.seconds
    private val episodeMedia = media(
        timeline(
            lines = emptyList(),
            cues = listOf(
                cue(
                    startSeconds = 0.0,
                    endSeconds = 5.0,
                    speakerId = "guide",
                ),
            ),
        ),
    )

    private lateinit var observer: FakeWatchEpisodesObserver
    private lateinit var controller: FakeEpisodePlaybackController
    private lateinit var player: FakeWatchEpisodePlayer
    private lateinit var output: FakeWatchEpisodeAudioOutput

    // The language each episode was marked as listened in, null when it was unmarked.
    private lateinit var listenedMarks: MutableList<Pair<Int, Language?>>
    private lateinit var openedDestinations: MutableList<PhoneDestination>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var presenter: WatchEpisodePlayerPresenter
    private lateinit var actions: List<WatchEpisodePlayerUiAction>
    private lateinit var actionsJob: Job
    private lateinit var watchProStatusRepository: FakeWatchProStatusRepository
    private var awakeRequestCount = 0

    @Test
    fun `GIVEN the episode playing and no catalog WHEN opening it THEN leaves it alone and shows it`() = runTest {
        // Given
        prepareScenario(
            session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
            episodes = null,
        )

        // When
        runCurrent()

        // Then
        assertEquals(true, playerState().isPlaying)
        assertEquals(0, controller.toggleCount)
        assertTrue(controller.startedRequests.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN the episode preparing and no connection WHEN opening it THEN leaves it alone`() = runTest {
        // Given
        prepareScenario(
            session = genesisSession(status = EpisodePlaybackStatusModel.PREPARING),
            episodes = failedWatchEpisodes(EpisodeFailureModel.NO_CONNECTION),
        )

        // When
        runCurrent()

        // Then
        assertEquals(true, playerState().isPlaying)
        assertEquals(0, controller.toggleCount)
        assertTrue(controller.startedRequests.isEmpty())
    }

    @Test
    fun `GIVEN the episode paused and no connection WHEN opening it THEN resumes it and tracks it`() = runTest {
        // Given
        prepareScenario(
            session = genesisSession(status = EpisodePlaybackStatusModel.PAUSED),
            episodes = failedWatchEpisodes(EpisodeFailureModel.NO_CONNECTION),
        )

        // When
        runCurrent()

        // Then
        assertEquals(true, playerState().isPlaying)
        assertEquals(1, controller.toggleCount)
        assertTrue(controller.startedRequests.isEmpty())
        assertEquals(
            listOf(
                event(
                    "episode_playback_toggled",
                    "book_id" to "gen",
                    "episode_number" to 1,
                    "is_playing" to true,
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN the episode paused WHEN coming back to its player THEN shows it still paused`() = runTest {
        // Given
        prepareScenario(
            session = genesisSession(status = EpisodePlaybackStatusModel.PAUSED),
            shouldResume = false,
        )

        // When
        runCurrent()

        // Then
        assertEquals(false, playerState().isPlaying)
        assertEquals(0, controller.toggleCount)
        assertTrue(controller.startedRequests.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN the episode playing WHEN coming back to its player THEN goes on with it`() = runTest {
        // Given
        prepareScenario(
            session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
            shouldResume = false,
        )

        // When
        runCurrent()

        // Then
        assertEquals(true, playerState().isPlaying)
        assertEquals(0, controller.toggleCount)
        assertTrue(controller.startedRequests.isEmpty())
    }

    @Test
    fun `GIVEN an episode not loaded anymore WHEN coming back to its player THEN starts it`() = runTest {
        // Given
        prepareScenario(shouldResume = false)

        // When
        runCurrent()

        // Then
        assertEquals(listOf(1), startedEpisodes())
    }

    @Test
    fun `GIVEN a player come back to still paused WHEN tapping play THEN plays it`() = runTest {
        // Given
        prepareScenario(
            session = genesisSession(status = EpisodePlaybackStatusModel.PAUSED),
            shouldResume = false,
        )
        runCurrent()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnPlayPauseClick)
        runCurrent()

        // Then
        assertEquals(true, playerState().isPlaying)
        assertEquals(1, controller.toggleCount)
        assertEquals(listOf(controlEvent("play")), trackedEvents)
    }

    @Test
    fun `GIVEN the episode paused and no audio output WHEN opening it THEN asks for one and stays paused`() = runTest {
        // Given
        prepareScenario(
            session = genesisSession(status = EpisodePlaybackStatusModel.PAUSED),
            isOutputReady = false,
        )

        // When
        runCurrent()

        // Then
        assertEquals(WatchEpisodePlayerUiState.NoOutput(isSpeakerOffered = true), presenter.uiState.value)
        assertEquals(0, controller.toggleCount)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a paused episode waiting for an output WHEN one connects THEN resumes it`() = runTest {
        // Given
        prepareScenario(
            session = genesisSession(status = EpisodePlaybackStatusModel.PAUSED),
            isOutputReady = false,
        )
        runCurrent()

        // When
        output.isReady.value = true
        runCurrent()

        // Then
        assertEquals(true, playerState().isPlaying)
        assertEquals(1, controller.toggleCount)
    }

    @Test
    fun `GIVEN the episode interrupted and no catalog WHEN opening it THEN goes on with it`() = runTest {
        // Given
        prepareScenario(
            session = genesisSession(status = EpisodePlaybackStatusModel.INTERRUPTED),
            episodes = null,
        )

        // When
        runCurrent()

        // Then
        assertEquals(true, playerState().isPlaying)
        assertTrue(controller.startedRequests.isEmpty())
    }

    @Test
    fun `GIVEN the episode ended before WHEN opening it THEN starts it again`() = runTest {
        // Given
        prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED))

        // When
        runCurrent()

        // Then
        assertEquals(listOf(1), startedEpisodes())
        assertEquals(0, controller.toggleCount)
    }

    @Test
    fun `GIVEN another episode playing WHEN opening this one THEN starts this one and stays open`() = runTest {
        // Given
        prepareScenario(
            session = genesisSession(
                episode = 2,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
        )

        // When
        runCurrent()

        // Then
        assertEquals(listOf(1), startedEpisodes())
        assertTrue(actions.isEmpty())
    }

    @Test
    fun `GIVEN a catalog that did not answer yet WHEN opening an episode THEN waits for it`() = runTest {
        // Given
        prepareScenario(episodes = null)

        // When
        runCurrent()

        // Then
        assertEquals(WatchEpisodePlayerUiState.Loading, presenter.uiState.value)
        assertTrue(controller.startedRequests.isEmpty())
        assertTrue(actions.isEmpty())
    }

    @Test
    fun `GIVEN an episode waiting for the catalog WHEN it answers THEN starts it in the app language`() = runTest {
        // Given
        prepareScenario(episodes = null)
        runCurrent()

        // When
        observer.episodes.value = genesisEpisodes(language = Language.PORTUGUESE_BRAZIL)
        runCurrent()

        // Then
        assertEquals(
            listOf(
                EpisodePlaybackRequestModel(
                    bookId = BookId.GEN,
                    episode = 1,
                    language = Language.PORTUGUESE_BRAZIL,
                    title = "Episodio 1",
                    seriesTitle = BookId.GEN.getBookName(),
                    duration = 1200.seconds,
                    startPosition = null,
                    media = null,
                    shouldPlay = true,
                ),
            ),
            controller.startedRequests,
        )
        assertEquals(WatchEpisodePlayerUiState.Preparing("Episodio 1"), presenter.uiState.value)
    }

    @Test
    fun `GIVEN no connection WHEN opening an episode THEN says so`() = runTest {
        // Given
        prepareScenario(episodes = failedWatchEpisodes(EpisodeFailureModel.NO_CONNECTION))

        // When
        runCurrent()

        // Then
        assertEquals(unavailable(WatchEpisodesUnavailableReason.NO_CONNECTION), presenter.uiState.value)
    }

    @Test
    fun `GIVEN a book with no series WHEN opening its episode THEN shows it unavailable`() = runTest {
        // Given
        prepareScenario(episodes = watchEpisodes(series = emptyList()))

        // When
        runCurrent()

        // Then
        assertEquals(unavailable(WatchEpisodesUnavailableReason.UNAVAILABLE), presenter.uiState.value)
    }

    @Test
    fun `GIVEN an episode the series does not have WHEN opening it THEN shows it unavailable`() = runTest {
        // Given
        prepareScenario(episodeNumber = 9)

        // When
        runCurrent()

        // Then
        assertEquals(unavailable(WatchEpisodesUnavailableReason.UNAVAILABLE), presenter.uiState.value)
        assertTrue(controller.startedRequests.isEmpty())
    }

    @Test
    fun `GIVEN a failed catalog WHEN retrying THEN asks for it again and starts the episode`() = runTest {
        // Given
        prepareScenario(episodes = failedWatchEpisodes(EpisodeFailureModel.NO_CONNECTION))
        runCurrent()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnRetryClick)
        observer.episodes.value = genesisEpisodes()
        runCurrent()

        // Then
        assertEquals(2, observer.collectionCount)
        assertEquals(listOf(1), startedEpisodes())
        assertEquals(listOf(controlEvent("retry")), trackedEvents)
    }

    @Test
    fun `GIVEN an episode missing from the series WHEN retrying THEN asks for them again and plays it`() = runTest {
        // Given
        prepareScenario(episodes = watchEpisodes(series = emptyList()))
        runCurrent()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnRetryClick)
        observer.episodes.value = genesisEpisodes()
        runCurrent()

        // Then
        assertEquals(2, observer.collectionCount)
        assertEquals(listOf(1), startedEpisodes())
    }

    @Test
    fun `GIVEN an episode that failed to play WHEN retrying THEN starts it again`() = runTest {
        // Given
        prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))
        runCurrent()
        controller.setSession(genesisSession(status = EpisodePlaybackStatusModel.UNAVAILABLE))
        runCurrent()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnRetryClick)
        runCurrent()

        // Then
        assertEquals(listOf(1), startedEpisodes())
        assertTrue(actions.isEmpty())
    }

    @Test
    fun `GIVEN a free account WHEN opening the introduction THEN plays it without asking the server`() = runTest {
        // Given
        prepareScenario(
            episodeNumber = 0,
            episodes = genesisEpisodes(isPro = false),
            isProOnServer = false,
        )

        // When
        runCurrent()

        // Then
        assertEquals(listOf(0), startedEpisodes())
        assertEquals(0, watchProStatusRepository.fetchCount)
    }

    @Test
    fun `GIVEN an account the server says is not Pro WHEN opening an episode THEN refuses it and tracks it`() =
        runTest {
            // Given
            prepareScenario(
                episodes = genesisEpisodes(isPro = false),
                isProOnServer = false,
            )

            // When
            runCurrent()

            // Then
            assertEquals(WatchEpisodePlayerUiState.Locked, presenter.uiState.value)
            assertTrue(controller.startedRequests.isEmpty())
            assertEquals(listOf(lockedEvent(episodeNumber = 1)), trackedEvents)
        }

    @Test
    fun `GIVEN an old answer that says not Pro WHEN the server says it is THEN plays the episode`() = runTest {
        // Given
        prepareScenario(
            episodes = genesisEpisodes(isPro = false),
            isProOnServer = true,
        )

        // When
        runCurrent()

        // Then
        assertEquals(1, watchProStatusRepository.fetchCount)
        assertEquals(listOf(1), startedEpisodes())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN an account the watch knows is Pro WHEN opening a Pro episode THEN plays it without asking the server`() =
        runTest {
            // Given
            prepareScenario(
                episodes = genesisEpisodes(isPro = true),
                isProOnServer = true,
            )

            // When
            runCurrent()

            // Then
            assertEquals(listOf(1), startedEpisodes())
            assertEquals(0, watchProStatusRepository.fetchCount)
        }

    @Test
    fun `GIVEN an episode playing WHEN the server refuses it for not being Pro THEN shows it locked`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        controller.setSession(
            genesisSession(
                status = EpisodePlaybackStatusModel.UNAVAILABLE,
                failure = EpisodeFailureModel.PRO_REQUIRED,
            ),
        )
        runCurrent()

        // Then
        assertEquals(WatchEpisodePlayerUiState.Locked, presenter.uiState.value)
        assertTrue(actions.isEmpty())
    }

    @Test
    fun `GIVEN no audio output WHEN opening an episode THEN asks for one and does not start`() = runTest {
        // Given
        prepareScenario(isOutputReady = false)

        // When
        runCurrent()

        // Then
        assertEquals(WatchEpisodePlayerUiState.NoOutput(isSpeakerOffered = true), presenter.uiState.value)
        assertTrue(controller.startedRequests.isEmpty())
    }

    @Test
    fun `GIVEN a watch that does not offer its speaker WHEN there is no output THEN does not offer it`() = runTest {
        // Given
        prepareScenario(
            isOutputReady = false,
            isSpeakerOffered = false,
        )

        // When
        runCurrent()

        // Then
        assertEquals(WatchEpisodePlayerUiState.NoOutput(isSpeakerOffered = false), presenter.uiState.value)
    }

    @Test
    fun `GIVEN an episode waiting for an output WHEN one connects THEN starts it`() = runTest {
        // Given
        prepareScenario(isOutputReady = false)
        runCurrent()

        // When
        output.isReady.value = true
        runCurrent()

        // Then
        assertEquals(listOf(1), startedEpisodes())
    }

    @Test
    fun `GIVEN an episode heard in two languages WHEN opening it THEN goes on in the most recent one`() = runTest {
        // Given
        prepareScenario(
            episodes = genesisEpisodes(
                progress = listOf(
                    heardPartway(
                        language = Language.PORTUGUESE_BRAZIL,
                        updatedAtEpochMillis = 2,
                    ),
                    heardPartway(
                        language = Language.ENGLISH,
                        updatedAtEpochMillis = 1,
                    ),
                ),
            ),
        )

        // When
        runCurrent()

        // Then
        assertEquals(listOf(Language.PORTUGUESE_BRAZIL), startedLanguages())
    }

    @Test
    fun `GIVEN an episode finished in another language WHEN opening it THEN plays in the app language`() = runTest {
        // Given
        prepareScenario(
            episodes = genesisEpisodes(
                progress = listOf(
                    heardPartway(language = Language.PORTUGUESE_BRAZIL).copy(isFinished = true),
                ),
            ),
        )

        // When
        runCurrent()

        // Then
        assertEquals(listOf(Language.ENGLISH), startedLanguages())
    }

    @Test
    fun `GIVEN an episode heard partway and completed in another WHEN opening it THEN plays in the app language`() =
        runTest {
            // Given
            val episodes = genesisEpisodes(
                progress = listOf(heardPartway(Language.PORTUGUESE_BRAZIL), completed()),
            )
            prepareScenario(episodes = episodes)

            // When
            runCurrent()

            // Then
            assertEquals(listOf(Language.ENGLISH), startedLanguages())
        }

    @Test
    fun `GIVEN only another episode heard in another language WHEN opening this one THEN plays in the app language`() =
        runTest {
            // Given
            prepareScenario(
                episodes = genesisEpisodes(
                    progress = listOf(
                        heardPartway(
                            episode = 2,
                            language = Language.PORTUGUESE_BRAZIL,
                        ),
                    ),
                ),
            )

            // When
            runCurrent()

            // Then
            assertEquals(listOf(Language.ENGLISH), startedLanguages())
        }

    @Test
    fun `GIVEN no audio output WHEN tapping headphones THEN opens their settings and tracks it`() = runTest {
        // Given
        prepareScenario(isOutputReady = false)
        runCurrent()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnConnectHeadphonesClick)

        // Then
        assertEquals(1, output.headphoneSettingsCount)
        assertEquals(0, output.speakerPickerCount)
        assertEquals(
            listOf(
                event(
                    "watch_audio_output_clicked",
                    "output" to "headphones",
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN no audio output WHEN tapping the speaker THEN opens its picker and tracks it`() = runTest {
        // Given
        prepareScenario(isOutputReady = false)
        runCurrent()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnUseSpeakerClick)

        // Then
        assertEquals(0, output.headphoneSettingsCount)
        assertEquals(1, output.speakerPickerCount)
        assertEquals(
            listOf(
                event(
                    "watch_audio_output_clicked",
                    "output" to "speaker",
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN an episode playing WHEN tapping play and pause twice THEN pauses and plays it again`() = runTest {
        // Given
        preparePlayingScenario()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnPlayPauseClick)
        runCurrent()
        val isPlayingAfterFirstTap = playerState().isPlaying
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnPlayPauseClick)
        runCurrent()

        // Then
        assertEquals(false, isPlayingAfterFirstTap)
        assertEquals(true, playerState().isPlaying)
        assertEquals(listOf(controlEvent("pause"), controlEvent("play")), trackedEvents)
    }

    @Test
    fun `GIVEN no session yet WHEN tapping play THEN does nothing`() = runTest {
        // Given
        prepareScenario(episodes = null)
        runCurrent()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnPlayPauseClick)

        // Then
        assertEquals(0, controller.toggleCount)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN an episode playing WHEN tapping both skips THEN moves back and forward and tracks each`() = runTest {
        // Given
        preparePlayingScenario()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnSkipBackwardClick)
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnSkipForwardClick)

        // Then
        assertEquals(1, controller.skipBackwardCount)
        assertEquals(1, controller.skipForwardCount)
        assertEquals(listOf(controlEvent("skip_backward"), controlEvent("skip_forward")), trackedEvents)
    }

    @Test
    fun `GIVEN the normal speed WHEN tapping it THEN goes to the next one and tracks it`() = runTest {
        // Given
        preparePlayingScenario()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnSpeedClick)

        // Then
        assertEquals(listOf(1.25f), controller.speeds)
        assertEquals(listOf(speedEvent(1.25)), trackedEvents)
    }

    @Test
    fun `GIVEN the fastest speed WHEN tapping it THEN wraps to the slowest`() = runTest {
        // Given
        preparePlayingScenario()
        controller.state.value = controller.state.value.copy(speed = 2f)

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnSpeedClick)

        // Then
        assertEquals(listOf(0.75f), controller.speeds)
        assertEquals(listOf(speedEvent(0.75)), trackedEvents)
    }

    @Test
    fun `GIVEN no sleep timer WHEN tapping it THEN sets the first one and tracks it`() = runTest {
        // Given
        preparePlayingScenario()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnSleepTimerClick)

        // Then
        assertEquals(listOf(ListeningSleepTimerOption.FIFTEEN_MINUTES), controller.sleepTimerOptions)
        assertEquals(listOf(sleepTimerEvent("fifteen_minutes")), trackedEvents)
    }

    @Test
    fun `GIVEN the last sleep timer WHEN tapping it THEN wraps to none`() = runTest {
        // Given
        preparePlayingScenario()
        controller.state.value = controller.state.value.copy(sleepTimer = ListeningSleepTimerModel.EndOfChapter)

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnSleepTimerClick)

        // Then
        assertEquals(listOf(ListeningSleepTimerOption.OFF), controller.sleepTimerOptions)
        assertEquals(listOf(sleepTimerEvent("off")), trackedEvents)
    }

    @Test
    fun `GIVEN a caption on screen WHEN switching captions off THEN hides it and tracks it`() = runTest {
        // Given
        preparePlayingScenario()
        val captionBefore = playerState().caption

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnCaptionToggle(isEnabled = false))
        runCurrent()

        // Then
        assertEquals("Cue at 0.0", captionBefore)
        assertNull(playerState().caption)
        assertEquals(
            listOf(
                event(
                    "episode_player_subtitles_toggled",
                    "is_enabled" to false,
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN an episode heard in another language WHEN completing it THEN marks it in that one`() = runTest {
        // Given
        prepareScenario(
            session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING).copy(
                language = Language.PORTUGUESE_BRAZIL,
            ),
        )
        runCurrent()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnCompletedToggle)
        runCurrent()

        // Then
        assertEquals(listOf<Pair<Int, Language?>>(1 to Language.PORTUGUESE_BRAZIL), listenedMarks)
        assertEquals(listOf(completedEvent(isListened = true)), trackedEvents)
    }

    @Test
    fun `GIVEN a completed episode in the middle WHEN undoing it THEN unmarks it and keeps its place`() = runTest {
        // Given
        prepareScenario(
            session = genesisSession(
                status = EpisodePlaybackStatusModel.PLAYING,
                position = 60.seconds,
            ),
            bookProgress = listOf(completed()),
        )
        runCurrent()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnCompletedToggle)
        runCurrent()

        // Then
        assertEquals(listOf<Pair<Int, Language?>>(1 to null), listenedMarks)
        assertTrue(controller.seekPositions.isEmpty())
        assertEquals(listOf(completedEvent(isListened = false)), trackedEvents)
    }

    @Test
    fun `GIVEN a completed episode and no connection WHEN undoing it THEN shows it completed and unmarks it`() =
        runTest {
            // Given
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
                episodes = failedWatchEpisodes(EpisodeFailureModel.NO_CONNECTION),
                bookProgress = listOf(completed()),
            )
            runCurrent()
            val isCompleted = playerState().isCompleted

            // When
            presenter.onEvent(WatchEpisodePlayerUiEvent.OnCompletedToggle)
            runCurrent()

            // Then
            assertTrue(isCompleted)
            assertEquals(listOf<Pair<Int, Language?>>(1 to null), listenedMarks)
        }

    @Test
    fun `GIVEN a completed episode at its end WHEN undoing it THEN unmarks it and goes back to the start`() = runTest {
        // Given
        prepareScenario(
            session = genesisSession(
                status = EpisodePlaybackStatusModel.PLAYING,
                position = 600.seconds,
            ),
            bookProgress = listOf(completed()),
        )
        runCurrent()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnCompletedToggle)
        runCurrent()

        // Then
        assertEquals(listOf<Pair<Int, Language?>>(1 to null), listenedMarks)
        assertEquals(listOf(Duration.ZERO), controller.seekPositions)
    }

    @Test
    fun `GIVEN an episode about chapters 1 to 3 WHEN tapping read THEN opens the first and tracks it`() = runTest {
        // Given
        preparePlayingScenario()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnReadChapterClick)
        runCurrent()

        // Then
        assertEquals(
            listOf<WatchEpisodePlayerUiAction>(
                WatchEpisodePlayerUiAction.OpenChapter(
                    bookId = BookId.GEN,
                    chapterNumber = 1,
                ),
            ),
            actions,
        )
        assertEquals(
            listOf(
                event(
                    "episode_player_reference_clicked",
                    "book_id" to "gen",
                    "chapter_number" to 1,
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN an introduction about no chapter WHEN tapping read THEN does nothing`() = runTest {
        // Given
        prepareScenario(
            episodeNumber = 0,
            session = genesisSession(
                episode = 0,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
        )
        runCurrent()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnReadChapterClick)
        runCurrent()

        // Then
        assertTrue(actions.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN an episode playing WHEN it ends THEN shows the next one and counts down from 5 seconds`() = runTest {
        // Given
        preparePlayingScenario()

        // When
        endEpisode()
        val stateAtTheEnd = presenter.uiState.value
        advanceTimeBy(1.seconds)
        runCurrent()

        // Then
        assertEquals(finishedBeforeEpisode2(countdownSeconds = 5), stateAtTheEnd)
        assertEquals(finishedBeforeEpisode2(countdownSeconds = 4), presenter.uiState.value)
        assertTrue(controller.startedRequests.isEmpty())
    }

    @Test
    fun `GIVEN an episode that ended WHEN the countdown is over THEN plays the next one and stays open`() = runTest {
        // Given
        preparePlayingScenario()
        endEpisode()

        // When
        advanceTimeBy(countdown)
        runCurrent()

        // Then
        assertEquals(listOf(2), startedEpisodes())
        assertEquals(WatchEpisodePlayerUiState.Preparing("Episode 2"), presenter.uiState.value)
        assertTrue(actions.isEmpty())
    }

    @Test
    fun `GIVEN a screen that runs its work at once WHEN the countdown is over THEN plays the next and stays open`() =
        runTest {
            // Given
            // The app runs the presenter on the main thread's immediate dispatcher, which orders its work differently.
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
                isDispatchedAtOnce = true,
            )
            endEpisode()

            // When
            advanceTimeBy(countdown)
            runCurrent()

            // Then
            assertEquals(listOf(2), startedEpisodes())
            assertEquals(WatchEpisodePlayerUiState.Preparing("Episode 2"), presenter.uiState.value)
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN the screen went on to the next episode WHEN it plays THEN shows it and it is the last`() = runTest {
        // Given
        preparePlayingScenario()
        endEpisode()
        advanceTimeBy(countdown)
        runCurrent()

        // When
        controller.setSession(
            genesisSession(
                episode = 2,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
        )
        runCurrent()
        val episodeNumber = playerState().episodeNumber
        endEpisode()

        // Then
        assertEquals(2, episodeNumber)
        assertEquals(
            WatchEpisodePlayerUiState.Finished(
                nextEpisode = null,
                countdownSeconds = null,
            ),
            presenter.uiState.value,
        )
    }

    @Test
    fun `GIVEN a catalog that takes long WHEN it answers after the episode ended THEN counts down to the next`() =
        runTest {
            // Given
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
                episodes = null,
            )
            runCurrent()
            endEpisode()

            // When
            observer.episodes.value = genesisEpisodes()
            runCurrent()

            // Then
            assertEquals(finishedBeforeEpisode2(countdownSeconds = 5), presenter.uiState.value)
        }

    @Test
    fun `GIVEN a sleep timer until the end WHEN the episode ends THEN shows the next one and never plays it`() =
        runTest {
            // Given
            preparePlayingScenario()

            // When
            endEpisode(hasEndedBySleepTimer = true)
            val state = presenter.uiState.value
            advanceTimeBy(countdown * 2)
            runCurrent()

            // Then
            assertEquals(finishedBeforeEpisode2(countdownSeconds = null), state)
            assertTrue(controller.startedRequests.isEmpty())
        }

    @Test
    fun `GIVEN a next episode the account cannot play WHEN this one ends THEN shows it locked and never plays it`() =
        runTest {
            // Given
            prepareScenario(
                episodeNumber = 0,
                session = genesisSession(
                    episode = 0,
                    status = EpisodePlaybackStatusModel.PLAYING,
                ),
                episodes = genesisEpisodes(isPro = false),
            )
            runCurrent()

            // When
            endEpisode()
            val state = presenter.uiState.value
            advanceTimeBy(countdown * 2)
            runCurrent()

            // Then
            assertEquals(WatchEpisodePlayerUiState.Locked, state)
            assertTrue(controller.startedRequests.isEmpty())
        }

    @Test
    fun `GIVEN an old answer that says not Pro WHEN the episode ends THEN asks the server about the next`() = runTest {
        // Given
        prepareScenario(
            episodeNumber = 0,
            session = genesisSession(
                episode = 0,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
            episodes = genesisEpisodes(isPro = false),
        )
        runCurrent()

        // When
        endEpisode()

        // Then
        assertEquals(1, watchProStatusRepository.fetchCount)
        assertEquals(1, awakeRequestCount)
    }

    @Test
    fun `GIVEN a next episode the watch knows it can play WHEN this one ends THEN does not ask the server`() = runTest {
        // Given
        preparePlayingScenario()

        // When
        endEpisode()

        // Then
        assertEquals(0, watchProStatusRepository.fetchCount)
    }

    @Test
    fun `GIVEN the next episode shown locked WHEN the account turns Pro THEN counts down to it`() = runTest {
        // Given
        prepareScenario(
            episodeNumber = 0,
            session = genesisSession(
                episode = 0,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
            episodes = genesisEpisodes(isPro = false),
        )
        runCurrent()
        endEpisode()

        // When
        observer.episodes.value = genesisEpisodes(isPro = true)
        runCurrent()

        // Then
        assertEquals(
            WatchEpisodePlayerUiState.Finished(
                nextEpisode = WatchNextEpisodeModel(
                    number = 1,
                    title = "Episode 1",
                ),
                countdownSeconds = 5,
            ),
            presenter.uiState.value,
        )
    }

    @Test
    fun `GIVEN an episode that ended WHEN counting down THEN keeps the watch awake for the next one`() = runTest {
        // Given
        preparePlayingScenario()

        // When
        endEpisode()

        // Then
        assertEquals(1, awakeRequestCount)
    }

    @Test
    fun `GIVEN an episode heard in another language WHEN the next one plays THEN goes on in that language`() = runTest {
        // Given
        prepareScenario(
            session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING)
                .copy(language = Language.PORTUGUESE_BRAZIL),
        )
        runCurrent()
        endEpisode()

        // When
        advanceTimeBy(countdown)
        runCurrent()

        // Then
        assertEquals(listOf(Language.PORTUGUESE_BRAZIL), startedLanguages())
    }

    @Test
    fun `GIVEN the countdown WHEN cancelling it THEN stays there and never plays the next`() = runTest {
        // Given
        preparePlayingScenario()
        endEpisode()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnCountdownCancelClick)
        advanceTimeBy(countdown * 2)
        runCurrent()

        // Then
        assertEquals(finishedBeforeEpisode2(countdownSeconds = null), presenter.uiState.value)
        assertTrue(controller.startedRequests.isEmpty())
        assertTrue(actions.isEmpty())
        assertEquals(listOf(event("episode_player_countdown_cancelled")), trackedEvents)
    }

    @Test
    fun `GIVEN the countdown WHEN the episode is played again from the headset THEN stops counting`() = runTest {
        // Given
        preparePlayingScenario()
        endEpisode()

        // When
        controller.setSession(genesisSession(status = EpisodePlaybackStatusModel.PLAYING))
        advanceTimeBy(countdown * 2)
        runCurrent()

        // Then
        assertEquals(1, playerState().episodeNumber)
        assertTrue(controller.startedRequests.isEmpty())
    }

    @Test
    fun `GIVEN the countdown WHEN tapping listen now THEN plays the next at once and only once`() = runTest {
        // Given
        preparePlayingScenario()
        endEpisode()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnNextClick)
        runCurrent()
        val startedAtOnce = startedEpisodes()
        advanceTimeBy(countdown * 2)
        runCurrent()

        // Then
        assertEquals(listOf(2), startedAtOnce)
        assertEquals(listOf(2), startedEpisodes())
        assertTrue(actions.isEmpty())
        assertEquals(
            listOf(
                nextEvent(
                    episodeNumber = 2,
                    isLocked = false,
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN a locked next episode WHEN tapping listen now THEN the server refuses it and it is tracked`() = runTest {
        // Given
        prepareScenario(
            episodeNumber = 0,
            session = genesisSession(
                episode = 0,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
            episodes = genesisEpisodes(isPro = false),
            isProOnServer = false,
        )
        runCurrent()
        endEpisode()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnNextClick)
        runCurrent()

        // Then
        assertEquals(WatchEpisodePlayerUiState.Locked, presenter.uiState.value)
        assertTrue(controller.startedRequests.isEmpty())
        assertEquals(
            listOf(
                nextEvent(
                    episodeNumber = 1,
                    isLocked = true,
                ),
                lockedEvent(episodeNumber = 1),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN an episode playing WHEN tapping next twice in a row THEN goes only to the next one`() = runTest {
        // Given
        prepareScenario(
            episodeNumber = 0,
            session = genesisSession(
                episode = 0,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
        )
        runCurrent()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnNextClick)
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnNextClick)
        runCurrent()

        // Then
        assertEquals(listOf(1), startedEpisodes())
    }

    @Test
    fun `GIVEN the last episode WHEN tapping listen now THEN does nothing`() = runTest {
        // Given
        prepareScenario(
            episodeNumber = 2,
            session = genesisSession(
                episode = 2,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
        )
        runCurrent()
        endEpisode()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnNextClick)
        runCurrent()

        // Then
        assertTrue(controller.startedRequests.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN the middle of an episode WHEN tapping next THEN the next one takes its place at once`() = runTest {
        // Given
        preparePlayingScenario()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnNextClick)
        runCurrent()

        // Then
        assertEquals(listOf(2), startedEpisodes())
        assertEquals(WatchEpisodePlayerUiState.Preparing("Episode 2"), presenter.uiState.value)
        assertTrue(actions.isEmpty())
        assertEquals(
            listOf(
                nextEvent(
                    episodeNumber = 2,
                    isLocked = false,
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN a screen that runs its work at once WHEN tapping next in the middle THEN plays it and stays open`() =
        runTest {
            // Given
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
                isDispatchedAtOnce = true,
            )
            runCurrent()

            // When
            presenter.onEvent(WatchEpisodePlayerUiEvent.OnNextClick)
            runCurrent()

            // Then
            assertEquals(listOf(2), startedEpisodes())
            assertEquals(WatchEpisodePlayerUiState.Preparing("Episode 2"), presenter.uiState.value)
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN a free account in the middle of an episode WHEN tapping next THEN shows it locked and goes on`() =
        runTest {
            // Given
            prepareScenario(
                episodeNumber = 0,
                session = genesisSession(
                    episode = 0,
                    status = EpisodePlaybackStatusModel.PLAYING,
                ),
                episodes = genesisEpisodes(isPro = false),
                isProOnServer = false,
            )
            runCurrent()
            val playbackBefore = controller.state.value

            // When
            presenter.onEvent(WatchEpisodePlayerUiEvent.OnNextClick)
            runCurrent()

            // Then
            assertEquals(WatchEpisodePlayerUiState.Locked, presenter.uiState.value)
            assertEquals(playbackBefore, controller.state.value)
            assertEquals(0, controller.stopCount)
            assertTrue(controller.startedRequests.isEmpty())
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN the next episode refused WHEN the one still playing stops THEN closes the screen`() = runTest {
        // Given
        prepareRefusedNextScenario()

        // When
        player.stop()
        runCurrent()

        // Then
        assertEquals(listOf<WatchEpisodePlayerUiAction>(WatchEpisodePlayerUiAction.Close), actions)
    }

    @Test
    fun `GIVEN the next episode refused WHEN the account turns Pro THEN goes back to the one still playing`() =
        runTest {
            // Given
            prepareRefusedNextScenario()

            // When
            observer.episodes.value = genesisEpisodes(isPro = true)
            runCurrent()

            // Then
            assertEquals(0, playerState().episodeNumber)
            assertTrue(controller.startedRequests.isEmpty())
        }

    @Test
    fun `GIVEN the next episode refused WHEN the one still playing fails THEN shows why`() = runTest {
        // Given
        prepareRefusedNextScenario()

        // When
        controller.setSession(
            genesisSession(
                episode = 0,
                status = EpisodePlaybackStatusModel.UNAVAILABLE,
                failure = EpisodeFailureModel.NO_CONNECTION,
            ),
        )
        runCurrent()

        // Then
        assertEquals(unavailable(WatchEpisodesUnavailableReason.NO_CONNECTION), presenter.uiState.value)
    }

    @Test
    fun `GIVEN a server that takes long WHEN tapping next twice THEN stays on this episode and asks once`() = runTest {
        // Given
        prepareFreeScenario()
        watchProStatusRepository.isAnswering.value = false

        // When
        repeat(2) {
            presenter.onEvent(WatchEpisodePlayerUiEvent.OnNextClick)
            runCurrent()
        }

        // Then
        assertEquals(0, playerState().episodeNumber)
        assertEquals(1, watchProStatusRepository.fetchCount)
    }

    @Test
    fun `GIVEN the server asked about the next episode WHEN stopping before it answers THEN never plays it`() =
        runTest {
            // Given
            prepareFreeScenario(isProOnServer = true)
            watchProStatusRepository.isAnswering.value = false
            presenter.onEvent(WatchEpisodePlayerUiEvent.OnNextClick)
            runCurrent()

            // When
            presenter.onEvent(WatchEpisodePlayerUiEvent.OnDismissClick)
            runCurrent()
            watchProStatusRepository.isAnswering.value = true
            runCurrent()

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertEquals(listOf<WatchEpisodePlayerUiAction>(WatchEpisodePlayerUiAction.Close), actions)
        }

    @Test
    fun `GIVEN an old answer that says not Pro WHEN tapping next and the server says it is THEN plays it`() = runTest {
        // Given
        prepareFreeScenario(isProOnServer = true)

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnNextClick)
        runCurrent()

        // Then
        assertEquals(listOf(1), startedEpisodes())
    }

    @Test
    fun `GIVEN an episode playing in another language WHEN tapping next THEN goes on in that language`() = runTest {
        // Given
        prepareScenario(
            session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING)
                .copy(language = Language.PORTUGUESE_BRAZIL),
        )
        runCurrent()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnNextClick)
        runCurrent()

        // Then
        assertEquals(listOf(Language.PORTUGUESE_BRAZIL), startedLanguages())
    }

    @Test
    fun `GIVEN an episode playing without a connection WHEN tapping next THEN does nothing`() = runTest {
        // Given
        prepareScenario(
            session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
            episodes = failedWatchEpisodes(EpisodeFailureModel.NO_CONNECTION),
        )
        runCurrent()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnNextClick)
        runCurrent()

        // Then
        assertEquals(1, playerState().episodeNumber)
        assertTrue(controller.startedRequests.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN an episode playing WHEN the sound goes to another device THEN shows each one by itself`() = runTest {
        // Given
        preparePlayingScenario()

        // When
        val shownDevices = listOf(headphones, watchSpeaker, null).map { device ->
            output.device.value = device
            runCurrent()
            playerState().outputDevice
        }

        // Then
        assertEquals(listOf(headphones, watchSpeaker, null), shownDevices)
    }

    @Test
    fun `GIVEN a system that never names the device WHEN an output connects THEN plays without waiting for it`() =
        runTest {
            // Given
            prepareScenario(
                isOutputReady = false,
                isDeviceAnswered = false,
            )
            runCurrent()

            // When
            output.isReady.value = true
            runCurrent()

            // Then
            assertEquals(listOf(1), startedEpisodes())
        }

    @Test
    fun `GIVEN a system that never names the device WHEN an episode plays THEN shows its player`() = runTest {
        // Given
        prepareScenario(
            session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
            isDeviceAnswered = false,
        )

        // When
        runCurrent()

        // Then
        assertNull(playerState().outputDevice)
    }

    @Test
    fun `GIVEN an episode playing WHEN tapping its output THEN opens the list of the system and tracks it`() = runTest {
        // Given
        preparePlayingScenario()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnOutputClick)

        // Then
        assertEquals(1, output.outputPickerCount)
        assertEquals(
            listOf(
                event(
                    "watch_audio_output_clicked",
                    "output" to "picker",
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN an episode playing WHEN stopping it from this screen THEN closes the screen and tracks it`() = runTest {
        // Given
        preparePlayingScenario()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnDismissClick)
        runCurrent()

        // Then
        assertEquals(1, controller.stopCount)
        assertEquals(listOf<WatchEpisodePlayerUiAction>(WatchEpisodePlayerUiAction.Close), actions)
        assertEquals(listOf(event("episode_player_closed")), trackedEvents)
    }

    @Test
    fun `GIVEN an episode started here WHEN the notification stops it THEN closes the screen`() = runTest {
        // Given
        prepareScenario()
        runCurrent()
        val actionsBefore = actions.toList()

        // When
        player.stop()
        runCurrent()

        // Then
        assertTrue(actionsBefore.isEmpty())
        assertEquals(listOf<WatchEpisodePlayerUiAction>(WatchEpisodePlayerUiAction.Close), actions)
    }

    @Test
    fun `GIVEN the passage over the player WHEN it stops meanwhile THEN closes when the passage leaves`() = runTest {
        // Given
        preparePlayingScenario()
        actionsJob.cancel()

        // When
        player.stop()
        runCurrent()
        val action = presenter.uiAction.first()

        // Then
        assertEquals(WatchEpisodePlayerUiAction.Close, action)
    }

    @Test
    fun `GIVEN the countdown WHEN the player is stopped THEN closes the screen and never plays the next`() = runTest {
        // Given
        preparePlayingScenario()
        endEpisode()

        // When
        player.stop()
        advanceTimeBy(countdown * 2)
        runCurrent()

        // Then
        assertEquals(listOf<WatchEpisodePlayerUiAction>(WatchEpisodePlayerUiAction.Close), actions)
        assertTrue(controller.startedRequests.isEmpty())
    }

    @Test
    fun `GIVEN the screen went on to the next episode WHEN the player is stopped THEN closes the screen`() = runTest {
        // Given
        preparePlayingScenario()
        endEpisode()
        advanceTimeBy(countdown)
        runCurrent()

        // When
        player.stop()
        runCurrent()

        // Then
        assertEquals(listOf<WatchEpisodePlayerUiAction>(WatchEpisodePlayerUiAction.Close), actions)
    }

    @Test
    fun `GIVEN a player that takes long to load WHEN starting an episode THEN does not close before its session`() =
        runTest {
            // Given
            prepareScenario(isPlayerAnswering = false)

            // When
            runCurrent()

            // Then
            assertEquals(listOf(1), startedEpisodes())
            assertEquals(WatchEpisodePlayerUiState.Loading, presenter.uiState.value)
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN a locked episode WHEN tapping open on phone THEN opens the Pro screen there and says it did`() =
        runTest {
            // Given
            prepareScenario(
                episodes = genesisEpisodes(isPro = false),
                isProOnServer = false,
            )
            runCurrent()
            trackedEvents.clear()

            // When
            presenter.onEvent(WatchEpisodePlayerUiEvent.OnOpenOnPhoneClick)
            runCurrent()

            // Then
            assertEquals(listOf(PhoneDestination.PRO), openedDestinations)
            assertEquals(
                listOf<WatchEpisodePlayerUiAction>(
                    WatchEpisodePlayerUiAction.ShowOpenOnPhoneResult(OpenOnPhoneResult.OPENED),
                ),
                actions,
            )
            assertEquals(
                listOf(
                    event(
                        "open_on_phone_clicked",
                        "destination" to "pro",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a phone out of reach WHEN tapping open on phone THEN says it did not open`() = runTest {
        // Given
        prepareScenario(
            episodes = genesisEpisodes(isPro = false),
            isProOnServer = false,
            openOnPhoneAnswer = OpenOnPhoneResult.PHONE_OUT_OF_REACH,
        )
        runCurrent()

        // When
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnOpenOnPhoneClick)
        runCurrent()

        // Then
        assertEquals(
            listOf<WatchEpisodePlayerUiAction>(
                WatchEpisodePlayerUiAction.ShowOpenOnPhoneResult(OpenOnPhoneResult.PHONE_OUT_OF_REACH),
            ),
            actions,
        )
    }

    private fun playerState(): WatchEpisodePlayerUiState.Player =
        assertIs<WatchEpisodePlayerUiState.Player>(presenter.uiState.value)

    private fun startedEpisodes(): List<Int> = controller.startedRequests.map(EpisodePlaybackRequestModel::episode)

    private fun startedLanguages(): List<Language> =
        controller.startedRequests.map(EpisodePlaybackRequestModel::language)

    // As the player leaves it when the audio reaches its end.
    private fun TestScope.endEpisode(hasEndedBySleepTimer: Boolean = false) {
        val session = controller.state.value.session ?: error("no episode to end")
        controller.setSession(
            session.copy(
                status = EpisodePlaybackStatusModel.FINISHED,
                position = session.duration,
                hasEndedBySleepTimer = hasEndedBySleepTimer,
            ),
        )
        runCurrent()
    }

    private fun unavailable(reason: WatchEpisodesUnavailableReason): WatchEpisodePlayerUiState =
        WatchEpisodePlayerUiState.Unavailable(reason)

    private fun finishedBeforeEpisode2(countdownSeconds: Int?): WatchEpisodePlayerUiState =
        WatchEpisodePlayerUiState.Finished(
            nextEpisode = WatchNextEpisodeModel(
                number = 2,
                title = "Episode 2",
            ),
            countdownSeconds = countdownSeconds,
        )

    private fun event(
        name: String,
        vararg params: Pair<String, Any>,
    ): Pair<String, Map<String, Any>> = name to params.toMap()

    private fun controlEvent(control: String): Pair<String, Map<String, Any>> = event(
        "episode_player_control_clicked",
        "control" to control,
    )

    private fun speedEvent(speed: Double): Pair<String, Map<String, Any>> = event(
        "episode_player_speed_changed",
        "speed" to speed,
        "source" to "preset",
    )

    private fun sleepTimerEvent(option: String): Pair<String, Map<String, Any>> = event(
        "episode_player_sleep_timer_set",
        "option" to option,
    )

    private fun lockedEvent(episodeNumber: Int): Pair<String, Map<String, Any>> = event(
        "episode_locked",
        "book_id" to "gen",
        "episode_number" to episodeNumber,
        "reason" to "not_pro",
    )

    private fun nextEvent(
        episodeNumber: Int,
        isLocked: Boolean,
    ): Pair<String, Map<String, Any>> = event(
        "episode_player_next_clicked",
        "book_id" to "gen",
        "episode_number" to episodeNumber,
        "is_locked" to isLocked,
    )

    private fun completedEvent(isListened: Boolean): Pair<String, Map<String, Any>> = event(
        AnalyticsEventNames.EPISODE_LISTENED_TOGGLED,
        "book_id" to "gen",
        "episode_number" to 1,
        "is_listened" to isListened,
        "source" to "watch_episode_player",
    )

    private fun genesisSession(
        status: EpisodePlaybackStatusModel,
        episode: Int = 1,
        failure: EpisodeFailureModel? = null,
        position: Duration = Duration.ZERO,
    ): EpisodePlaybackSessionModel = session(
        bookId = BookId.GEN,
        episode = episode,
        status = status,
        failure = failure,
        position = position,
        media = episodeMedia,
    )

    private fun genesisEpisodes(
        isPro: Boolean = true,
        progress: List<EpisodeProgressModel> = emptyList(),
        language: Language = Language.ENGLISH,
    ): WatchEpisodesModel = watchEpisodes(
        series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(
                    episode(
                        number = 0,
                        chapters = null,
                    ),
                    episode(
                        number = 1,
                        chapters = 1..3,
                    ),
                    episode(2),
                ),
                progress = progress,
            ),
        ),
        language = language,
        isPro = isPro,
    )

    private fun heardPartway(
        language: Language,
        episode: Int = 1,
        updatedAtEpochMillis: Long = 0,
    ): EpisodeProgressModel = progress(
        episode = episode,
        language = language,
        positionSeconds = 60.0,
        updatedAtEpochMillis = updatedAtEpochMillis,
    )

    private fun completed(): EpisodeProgressModel = progress(
        episode = 1,
        positionSeconds = 600.0,
        isFinished = true,
    )

    private fun TestScope.createPresenterScope(isDispatchedAtOnce: Boolean): CoroutineScope = if (isDispatchedAtOnce) {
        backgroundScope + UnconfinedTestDispatcher(testScheduler)
    } else {
        backgroundScope
    }

    private fun track(
        name: String,
        params: Map<String, Any>,
    ) {
        trackedEvents += name to params
    }

    private fun TestScope.preparePlayingScenario() {
        prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))
        runCurrent()
    }

    // The introduction plays, and the watch takes the account for a free one, which can't play episode 1.
    private fun TestScope.prepareFreeScenario(isProOnServer: Boolean = false) {
        prepareScenario(
            episodeNumber = 0,
            session = genesisSession(
                episode = 0,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
            episodes = genesisEpisodes(isPro = false),
            isProOnServer = isProOnServer,
        )
        runCurrent()
    }

    private fun TestScope.prepareRefusedNextScenario() {
        prepareFreeScenario()
        presenter.onEvent(WatchEpisodePlayerUiEvent.OnNextClick)
        runCurrent()
        assertEquals(WatchEpisodePlayerUiState.Locked, presenter.uiState.value)
    }

    private fun TestScope.prepareScenario(
        episodeNumber: Int = 1,
        session: EpisodePlaybackSessionModel? = null,
        episodes: WatchEpisodesModel? = genesisEpisodes(),
        bookProgress: List<EpisodeProgressModel> = emptyList(),
        isProOnServer: Boolean = true,
        isOutputReady: Boolean = true,
        isSpeakerOffered: Boolean = true,
        isDeviceAnswered: Boolean = true,
        isPlayerAnswering: Boolean = true,
        openOnPhoneAnswer: OpenOnPhoneResult = OpenOnPhoneResult.OPENED,
        isDispatchedAtOnce: Boolean = false,
        shouldResume: Boolean = true,
    ) {
        observer = FakeWatchEpisodesObserver(episodes)
        controller = FakeEpisodePlaybackController().apply { setSession(session) }
        player = FakeWatchEpisodePlayer(
            controller = controller,
            isAnswering = isPlayerAnswering,
        )
        output = FakeWatchEpisodeAudioOutput(
            isSpeakerOffered = isSpeakerOffered,
            isReady = isOutputReady,
        )
        listenedMarks = mutableListOf()
        openedDestinations = mutableListOf()
        trackedEvents = mutableListOf()
        watchProStatusRepository = FakeWatchProStatusRepository(isPro = isProOnServer)
        val languagePicker = EpisodeLanguagePicker()
        presenter = WatchEpisodePlayerPresenter(
            bookId = BookId.GEN,
            coroutineScope = createPresenterScope(isDispatchedAtOnce),
            controller = player,
            watchAudioOutput = if (isDeviceAnswered) output else UnansweredDeviceAudioOutput(output),
            observeWatchEpisodes = observer,
            watchProStatusRepository = watchProStatusRepository,
            episodeProgressRepository = FakeEpisodeProgressRepository().apply {
                progressOf(BookId.GEN).value = bookProgress
            },
            keepWatchAwake = { awakeRequestCount++ },
            episodePlaybackStarter = EpisodePlaybackStarter(
                playbackController = player,
                languagePicker = languagePicker,
                isPlayerScreenAvailable = { true },
                trackEvent = ::track,
            ),
            episodeListenedActions = EpisodeListenedActions(
                markEpisodeListened = { _, episode, language -> listenedMarks += episode to language },
                markEpisodeNotListened = { _, episode -> listenedMarks += episode to null },
                trackEvent = ::track,
            ),
            watchEpisodePlayerUiStateMapper = WatchEpisodePlayerUiStateMapper(
                timelineResolver = TimelineResolver(),
                languagePicker = languagePicker,
            ),
            openOnPhone = { destination ->
                openedDestinations += destination
                openOnPhoneAnswer
            },
            trackEvent = ::track,
            episodeNumber = episodeNumber,
            shouldResume = shouldResume,
        )
        actions = mutableListOf<WatchEpisodePlayerUiAction>().also { collected ->
            actionsJob = backgroundScope.launch { presenter.uiAction.collect(collected::add) }
        }
    }
}

// The shared fake only records what it is asked; this one also moves its session, as the player on the phone does.
private class FakeWatchEpisodePlayer(
    private val controller: FakeEpisodePlaybackController,
    private val isAnswering: Boolean,
) : EpisodePlaybackController by controller {
    override fun startEpisode(request: EpisodePlaybackRequestModel) {
        controller.startEpisode(request)
        if (!isAnswering) return
        controller.setSession(
            session(
                bookId = request.bookId,
                episode = request.episode,
                status = EpisodePlaybackStatusModel.PREPARING,
                language = request.language,
            ).copy(
                title = request.title,
                duration = request.duration,
            ),
        )
    }

    override fun togglePlayPause() {
        controller.togglePlayPause()
        val session = controller.state.value.session ?: return
        controller.setSession(
            session.copy(
                status = if (session.isPlaying) {
                    EpisodePlaybackStatusModel.PAUSED
                } else {
                    EpisodePlaybackStatusModel.PLAYING
                },
            ),
        )
    }

    override fun stop() {
        controller.stop()
        controller.setSession(null)
    }
}

private class FakeWatchEpisodeAudioOutput(
    override val isSpeakerOffered: Boolean,
    isReady: Boolean,
) : WatchAudioOutput {
    val isReady = MutableStateFlow(isReady)
    val device = MutableStateFlow<WatchAudioDeviceModel?>(null)
    var headphoneSettingsCount = 0
        private set
    var speakerPickerCount = 0
        private set
    var outputPickerCount = 0
        private set

    override fun observeIsReady(): Flow<Boolean> = isReady

    override fun observeDevice(): Flow<WatchAudioDeviceModel?> = device

    override fun openHeadphoneSettings() {
        headphoneSettingsCount++
    }

    override fun openSpeakerPicker() {
        speakerPickerCount++
    }

    override fun openOutputPicker() {
        outputPickerCount++
    }
}
