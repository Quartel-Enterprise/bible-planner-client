package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.quare.bibleplanner.core.books.domain.usecase.FindScripturePassagesUseCase
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodeListenedActions
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackStarter
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackRequestModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.chapterlistening.testing.FakeEpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.testing.session
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadEventModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadsModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.domain.resolver.SeriesProgressSummarizer
import com.quare.bibleplanner.core.episodes.domain.resolver.TimelineResolver
import com.quare.bibleplanner.core.episodes.testing.ENGLISH_DURATION_SECONDS
import com.quare.bibleplanner.core.episodes.testing.FakeEpisodesRepository
import com.quare.bibleplanner.core.episodes.testing.PORTUGUESE_DURATION_SECONDS
import com.quare.bibleplanner.core.episodes.testing.book
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.languageDetails
import com.quare.bibleplanner.core.episodes.testing.line
import com.quare.bibleplanner.core.episodes.testing.media
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.episodes.testing.timeline
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.testing.ViewModelTestStore
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeAccessGate
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeDownloadActions
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLinkShareFeedback
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLocaleObserver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerCelebration
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerLanguageSwitcher
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerLineSeeker
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerReferenceOpener
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerSavedSettings
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerSeriesActions
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerShortcutEditor
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerShortcutKeysResolver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlayerVoteActions
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeReferenceRouteFinder
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeShareLinkBuilder
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeStageChoices
import com.quare.bibleplanner.feature.episodes.presentation.helper.SeriesCompletionCelebrator
import com.quare.bibleplanner.feature.episodes.presentation.helper.ShownEpisodePlayers
import com.quare.bibleplanner.feature.episodes.presentation.helper.ShownSeriesCelebrations
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodePlayerUiStateMapper
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodeRowMapper
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePictureInPictureControl
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerSheet
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcut
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutEditUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutEditUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowDownload
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSpeedChangeSource
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeVoteRequestModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodePlayerViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val viewModelStore = ViewModelTestStore(testDispatcher)
    private val route = EpisodePlayerNavRoute(
        bookId = BookId.GEN.name,
        episodeNumber = 1,
    )
    private val countdownLength = 5.seconds
    private val afterCountdown = 6.seconds
    private val englishTimeline = timeline(
        lines = listOf(
            line(
                number = 1,
                speakerId = "guide",
                startSeconds = 0.0,
                endSeconds = 4.0,
            ),
            line(
                number = 2,
                speakerId = "curious",
                startSeconds = 5.0,
                endSeconds = 9.0,
            ),
            line(
                number = 3,
                speakerId = "guide",
                startSeconds = 10.0,
                endSeconds = 14.0,
            ),
        ),
    )
    private val portugueseTimeline = timeline(
        lines = listOf(
            line(
                number = 1,
                speakerId = "guide",
                startSeconds = 0.0,
                endSeconds = 6.0,
            ),
            line(
                number = 2,
                speakerId = "curious",
                startSeconds = 7.0,
                endSeconds = 12.0,
            ),
        ),
    )
    private val genesis = BookSeriesModel.Loaded(
        seriesProgress(
            bookId = BookId.GEN,
            episodes = listOf(
                episode(
                    number = 0,
                    chapters = null,
                ),
                episode(
                    number = 1,
                    chapters = 1..2,
                ),
                episode(
                    number = 2,
                    chapters = 3..3,
                ),
            ),
        ),
    )
    private val genesisWithoutNext = BookSeriesModel.Loaded(
        seriesProgress(
            bookId = BookId.GEN,
            episodes = listOf(
                episode(0),
                episode(1),
            ),
        ),
    )
    private val genesisWithoutIntroduction = BookSeriesModel.Loaded(
        seriesProgress(
            bookId = BookId.GEN,
            episodes = listOf(
                episode(1),
                episode(2),
            ),
        ),
    )
    private val genesisSkippingEpisode2 = BookSeriesModel.Loaded(
        seriesProgress(
            bookId = BookId.GEN,
            episodes = listOf(
                episode(0),
                episode(1),
                episode(3),
            ),
        ),
    )
    private val completedGenesis = BookSeriesModel.Loaded(
        genesis.seriesProgress.copy(
            progress = (0..2).map { number ->
                progress(
                    episode = number,
                    isFinished = true,
                )
            },
        ),
    )
    private val genesisLackingEpisode1 = BookSeriesModel.Loaded(
        genesis.seriesProgress.copy(
            progress = listOf(0, 2).map { number ->
                progress(
                    episode = number,
                    isFinished = true,
                )
            },
        ),
    )
    private val fullScreenKeyClick = EpisodePlayerShortcutEditUiEvent.OnKeyClick(
        shortcut = EpisodePlayerShortcut.FULL_SCREEN,
        key = "f",
    )
    private lateinit var viewModel: EpisodePlayerViewModel
    private lateinit var savedStateHandle: SavedStateHandle
    private lateinit var controller: FakeEpisodePlaybackController
    private lateinit var shownEpisodePlayers: ShownEpisodePlayers
    private lateinit var celebratedCount: MutableStateFlow<Int?>
    private lateinit var episodesRepository: FakeEpisodesRepository
    private lateinit var bookSeries: MutableStateFlow<BookSeriesModel>
    private var seriesObservations = 0
    private lateinit var commands: MutableList<NavigationCommand>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var states: MutableList<EpisodePlayerUiState>
    private lateinit var startedDownloads: MutableList<EpisodeDownloadKeyModel>
    private lateinit var cancelledDownloads: MutableList<EpisodeDownloadKeyModel>
    private lateinit var deletedDownloads: MutableList<EpisodeDownloadKeyModel>
    private lateinit var listenedMarks: MutableList<Triple<BookId, Int, Language>>
    private lateinit var notListenedMarks: MutableList<Pair<BookId, Int>>
    private lateinit var downloadEvents: MutableSharedFlow<EpisodeDownloadEventModel>
    private lateinit var isAutoPlaySaved: MutableStateFlow<Boolean>
    private lateinit var isTheaterModeSaved: MutableStateFlow<Boolean>
    private lateinit var savedShortcutKeys: MutableStateFlow<Map<String, List<String>>>
    private lateinit var actions: MutableList<EpisodePlayerUiAction>
    private lateinit var authenticatedUserId: MutableStateFlow<String?>
    private val keptVotes = mutableListOf<EpisodeVoteModel?>()
    private lateinit var episodeVotes: MutableStateFlow<Map<Int, EpisodeVoteModel?>>
    private lateinit var savedVotes: MutableList<EpisodeVoteRequestModel>

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN nothing playing and the series loading WHEN opening the player THEN shows Loading and starts nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = BookSeriesModel.Loading,
                session = null,
            )

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(EpisodePlayerUiState.Loading(isTheaterModeEnabled = false), state)
            assertTrue(controller.startedRequests.isEmpty())
        }

    @Test
    fun `GIVEN nothing playing WHEN the series loads without the episode of the route THEN offers to play it again`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = BookSeriesModel.Loading,
                session = null,
            )

            // When
            bookSeries.value = BookSeriesModel.Loaded(
                seriesProgress(
                    bookId = BookId.GEN,
                    episodes = listOf(episode(0)),
                ),
            )

            // Then
            assertEquals(
                EpisodePlayerUiState.Stopped(
                    bookName = "Genesis",
                    episodeNumber = 1,
                    title = null,
                    isTheaterModeEnabled = false,
                ),
                viewModel.uiState.value,
            )
            assertTrue(controller.startedRequests.isEmpty())
        }

    @Test
    fun `GIVEN nothing playing WHEN the series loads THEN starts the episode of the route`() = viewModelStore.runTest {
        // Given
        prepareScenario(
            series = BookSeriesModel.Loading,
            session = null,
        )

        // When
        bookSeries.value = genesis

        // Then
        assertEquals(
            listOf(
                request(
                    episode = 1,
                    language = Language.ENGLISH,
                    title = "Episode 1",
                    seriesTitle = "Genesis",
                    duration = ENGLISH_DURATION_SECONDS.seconds,
                    startPosition = null,
                ),
            ),
            controller.startedRequests,
        )
    }

    @Test
    fun `GIVEN nothing playing and a free user WHEN a Pro episode loads THEN opens the paywall and starts nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = BookSeriesModel.Loading,
                session = null,
                isPro = false,
            )

            // When
            bookSeries.value = genesis

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertEquals<List<NavigationCommand>>(
                listOf(NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES))),
                commands,
            )
            assertEquals(
                listOf(
                    mapOf(
                        "book_id" to "gen",
                        "episode_number" to 1,
                        "reason" to "not_pro",
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_LOCKED),
            )
        }

    @Test
    fun `GIVEN nothing playing and signed out WHEN a Pro episode loads THEN opens the paywall`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = BookSeriesModel.Loading,
                session = null,
                isPro = false,
                userId = null,
            )

            // When
            bookSeries.value = genesis

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertEquals<List<NavigationCommand>>(
                listOf(
                    NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES)),
                ),
                commands,
            )
        }

    @Test
    fun `GIVEN the episode of the route paused WHEN the series loads THEN neither restarts nor resumes it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = BookSeriesModel.Loading,
                session = genesisSession(status = EpisodePlaybackStatusModel.PAUSED),
            )

            // When
            bookSeries.value = genesis

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertEquals(0, controller.toggleCount)
        }

    @Test
    fun `GIVEN the episode of the route playing WHEN the series loads THEN neither restarts nor pauses it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = BookSeriesModel.Loading,
                session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
            )

            // When
            bookSeries.value = genesis

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertEquals(0, controller.toggleCount)
        }

    @Test
    fun `GIVEN the episode started on opening WHEN the series emits again THEN does not start it again`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = BookSeriesModel.Loading,
                session = null,
            )
            bookSeries.value = genesis

            // When
            bookSeries.value = BookSeriesModel.Loaded(
                genesis.seriesProgress.copy(progress = listOf(progress(episode = 0))),
            )

            // Then
            assertEquals(1, controller.startedRequests.size)
        }

    @Test
    fun `GIVEN an episode of another book playing WHEN the series loads THEN starts the episode of the route`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = BookSeriesModel.Loading,
                session = session(
                    bookId = BookId.EXO,
                    episode = 1,
                    status = EpisodePlaybackStatusModel.PAUSED,
                ),
            )

            // When
            bookSeries.value = genesis

            // Then
            assertEquals(
                listOf(BookId.GEN to 1),
                controller.startedRequests.map { request -> request.bookId to request.episode },
            )
        }

    @Test
    fun `GIVEN an episode of another book in the player WHEN opening the player THEN shows Loading`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = BookSeriesModel.Loading,
                session = session(
                    bookId = BookId.EXO,
                    episode = 1,
                    status = EpisodePlaybackStatusModel.PAUSED,
                ),
            )

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(EpisodePlayerUiState.Loading(isTheaterModeEnabled = false), state)
        }

    @Test
    fun `GIVEN another episode of the book in the player WHEN opening the player THEN offers to play its own`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = session(
                    bookId = BookId.GEN,
                    episode = 2,
                    status = EpisodePlaybackStatusModel.PAUSED,
                ),
            )

            // When
            val state = viewModel.uiState.value

            // Then
            assertIs<EpisodePlayerUiState.Stopped>(state)
        }

    @Test
    fun `GIVEN the episode of the route in the player WHEN opening THEN shows it at its position with defaults`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(position = 30.seconds)

            // When
            val state = viewModel.uiState.value

            // Then
            val loaded = assertIs<EpisodePlayerUiState.Loaded>(state)
            assertEquals(1, loaded.episodeNumber)
            assertEquals(3, loaded.episodeCount)
            assertEquals(30.seconds, loaded.position)
            assertEquals(false, loaded.isAudioOnly)
            assertEquals(false, loaded.isTranscriptOpen)
            assertTrue(loaded.isAutoPlayNextEnabled)
            assertTrue(loaded.isSubtitlesEnabled)
            assertEquals(false, loaded.isSpeakerNameShown)
            assertNull(loaded.openSheet)
            assertNull(loaded.countdownSeconds)
        }

    @Test
    fun `GIVEN the episode playing WHEN 100 ms pass THEN shows the new player position`() = viewModelStore.runTest {
        // Given
        prepareScenario(
            session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
            position = 1.seconds,
        )
        controller.currentPosition = 6.seconds

        // When
        advanceTimeBy(100.milliseconds)
        runCurrent()

        // Then
        val loaded = loadedState()
        assertEquals(6.seconds, loaded.position)
        assertEquals(2, loaded.currentLineNumber)
    }

    @Test
    fun `GIVEN the episode playing WHEN the screen goes off THEN stops following the position and keeps playing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
                position = 1.seconds,
            )
            viewModel.onEvent(EpisodePlayerUiEvent.OnVisibleChange(isVisible = false))

            // When
            playOnTo(6.seconds)

            // Then
            assertEquals(1.seconds, loadedState().position)
            assertEquals(0, controller.toggleCount)
            assertEquals(0, controller.stopCount)
        }

    @Test
    fun `GIVEN the episode playing WHEN another screen covers the player THEN stops following the position`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
                position = 1.seconds,
            )
            viewModel.onEvent(EpisodePlayerUiEvent.OnShownChange(isShown = true))
            viewModel.onEvent(EpisodePlayerUiEvent.OnShownChange(isShown = false))

            // When
            playOnTo(6.seconds)

            // Then
            assertEquals(1.seconds, loadedState().position)
            assertEquals(0, controller.toggleCount)
        }

    @Test
    fun `GIVEN another screen over the playing player WHEN it shows again THEN shows the player position at once`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
                position = 1.seconds,
            )
            viewModel.onEvent(EpisodePlayerUiEvent.OnShownChange(isShown = false))
            playOnTo(6.seconds)

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnShownChange(isShown = true))
            runCurrent()

            // Then
            assertEquals(6.seconds, loadedState().position)
        }

    @Test
    fun `GIVEN the screen off while the episode plays WHEN it comes back THEN shows the player position at once`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
                position = 1.seconds,
            )
            viewModel.onEvent(EpisodePlayerUiEvent.OnVisibleChange(isVisible = false))
            playOnTo(6.seconds)

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnVisibleChange(isVisible = true))
            runCurrent()

            // Then
            val loaded = loadedState()
            assertEquals(6.seconds, loaded.position)
            assertEquals(2, loaded.currentLineNumber)
        }

    @Test
    fun `GIVEN the video WHEN turning audio only on THEN plays audio only`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnAudioOnlyToggle(isEnabled = true))

        // Then
        assertTrue(loadedState().isAudioOnly)
    }

    @Test
    fun `GIVEN audio only turned on in an earlier player WHEN opening it again THEN plays audio only`() =
        viewModelStore.runTest {
            // Given
            val earlierChoices = EpisodeStageChoices()
            prepareScenario(stageChoices = earlierChoices)
            viewModel.onEvent(EpisodePlayerUiEvent.OnAudioOnlyToggle(isEnabled = true))
            prepareScenario(stageChoices = earlierChoices)

            // When
            val state = loadedState()

            // Then
            assertTrue(state.isAudioOnly)
        }

    @Test
    fun `GIVEN the subtitles off and the speaker name on in an earlier player WHEN opening it again THEN keeps both`() =
        viewModelStore.runTest {
            // Given
            val earlierChoices = EpisodeStageChoices()
            prepareScenario(stageChoices = earlierChoices)
            viewModel.onEvent(EpisodePlayerUiEvent.OnSubtitlesToggle(isEnabled = false))
            viewModel.onEvent(EpisodePlayerUiEvent.OnSpeakerNameToggle(isEnabled = true))
            prepareScenario(stageChoices = earlierChoices)

            // When
            val state = loadedState()

            // Then
            assertFalse(state.isSubtitlesEnabled)
            assertTrue(state.isSpeakerNameShown)
        }

    @Test
    fun `GIVEN subtitles on WHEN turning them off THEN shows no subtitle`() = viewModelStore.runTest {
        // Given
        prepareScenario(position = 6.seconds)

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnSubtitlesToggle(isEnabled = false))

        // Then
        val loaded = loadedState()
        assertEquals(false, loaded.isSubtitlesEnabled)
        assertNull(loaded.subtitle)
    }

    @Test
    fun `GIVEN the speaker name hidden WHEN turning it on THEN shows it`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnSpeakerNameToggle(isEnabled = true))

        // Then
        assertTrue(loadedState().isSpeakerNameShown)
    }

    @Test
    fun `GIVEN no sheet open WHEN opening a sheet THEN shows it`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SPEED))

        // Then
        assertEquals(EpisodePlayerSheet.SPEED, loadedState().openSheet)
    }

    @Test
    fun `GIVEN a sheet open WHEN dismissing it THEN closes it and tracks which sheet was dismissed`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.AUDIO_LANGUAGE))

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnSheetDismiss)

            // Then
            assertNull(loadedState().openSheet)
            assertEquals(
                listOf(mapOf("type" to "audio_language")),
                paramsOf(AnalyticsEventNames.EPISODE_PLAYER_SHEET_DISMISSED),
            )
        }

    @Test
    fun `GIVEN no sheet open WHEN dismissing a sheet THEN tracks nothing`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnSheetDismiss)

        // Then
        assertTrue(paramsOf(AnalyticsEventNames.EPISODE_PLAYER_SHEET_DISMISSED).isEmpty())
    }

    @Test
    fun `GIVEN the speed sheet open WHEN changing the speed THEN sets it in the player and keeps the sheet open`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SPEED))

            // When
            viewModel.onEvent(
                EpisodePlayerUiEvent.OnSpeedChange(
                    speed = 1.5f,
                    source = EpisodeSpeedChangeSource.PRESET,
                ),
            )

            // Then
            assertEquals(listOf(1.5f), controller.speeds)
            assertEquals(EpisodePlayerSheet.SPEED, loadedState().openSheet)
        }

    @Test
    fun `GIVEN the speed sheet open WHEN stepping the speed THEN sets it in the player and keeps the sheet open`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SPEED))

            // When
            viewModel.onEvent(
                EpisodePlayerUiEvent.OnSpeedChange(
                    speed = 1.05f,
                    source = EpisodeSpeedChangeSource.STEP,
                ),
            )

            // Then
            assertEquals(listOf(1.05f), controller.speeds)
            assertEquals(EpisodePlayerSheet.SPEED, loadedState().openSheet)
        }

    @Test
    fun `GIVEN the speed sheet open WHEN a slider drag ends THEN sets it in the player and keeps the sheet open`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SPEED))

            // When
            viewModel.onEvent(
                EpisodePlayerUiEvent.OnSpeedChange(
                    speed = 0.6f,
                    source = EpisodeSpeedChangeSource.SLIDER,
                ),
            )

            // Then
            assertEquals(listOf(0.6f), controller.speeds)
            assertEquals(EpisodePlayerSheet.SPEED, loadedState().openSheet)
        }

    @Test
    fun `GIVEN the speed sheet open WHEN changing the speed twice THEN sets both and keeps the sheet open`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SPEED))
            viewModel.onEvent(
                EpisodePlayerUiEvent.OnSpeedChange(
                    speed = 1.25f,
                    source = EpisodeSpeedChangeSource.PRESET,
                ),
            )

            // When
            viewModel.onEvent(
                EpisodePlayerUiEvent.OnSpeedChange(
                    speed = 1.3f,
                    source = EpisodeSpeedChangeSource.STEP,
                ),
            )

            // Then
            assertEquals(listOf(1.25f, 1.3f), controller.speeds)
            assertEquals(EpisodePlayerSheet.SPEED, loadedState().openSheet)
        }

    @Test
    fun `GIVEN no sheet open WHEN changing the speed THEN sets it in the player and opens no sheet`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(
                EpisodePlayerUiEvent.OnSpeedChange(
                    speed = 1.75f,
                    source = EpisodeSpeedChangeSource.PRESET,
                ),
            )

            // Then
            assertEquals(listOf(1.75f), controller.speeds)
            assertNull(loadedState().openSheet)
        }

    @Test
    fun `GIVEN the speed sheet open WHEN stepping the speed THEN tracks the speed change with its source`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SPEED))

            // When
            viewModel.onEvent(
                EpisodePlayerUiEvent.OnSpeedChange(
                    speed = 1.5f,
                    source = EpisodeSpeedChangeSource.STEP,
                ),
            )

            // Then
            assertEquals(
                listOf(mapOf("speed" to 1.5, "source" to "step")),
                paramsOf(AnalyticsEventNames.EPISODE_PLAYER_SPEED_CHANGED),
            )
        }

    @Test
    fun `GIVEN the sleep timer sheet open WHEN picking an option THEN sets it in the player and closes the sheet`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SLEEP_TIMER))

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnSleepTimerClick(ListeningSleepTimerOption.THIRTY_MINUTES))

            // Then
            assertEquals(listOf(ListeningSleepTimerOption.THIRTY_MINUTES), controller.sleepTimerOptions)
            assertNull(loadedState().openSheet)
        }

    @Test
    fun `GIVEN the episode playing WHEN tapping play pause THEN toggles the player and tracks a pause`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnPlayPauseClick)

            // Then
            assertEquals(1, controller.toggleCount)
            assertEquals(
                listOf(mapOf("control" to "pause")),
                paramsOf(AnalyticsEventNames.EPISODE_PLAYER_CONTROL_CLICKED),
            )
        }

    @Test
    fun `GIVEN the episode preparing WHEN tapping play pause THEN toggles the player and tracks a pause`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PREPARING))

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnPlayPauseClick)

            // Then
            assertEquals(1, controller.toggleCount)
            assertEquals(
                listOf(mapOf("control" to "pause")),
                paramsOf(AnalyticsEventNames.EPISODE_PLAYER_CONTROL_CLICKED),
            )
        }

    @Test
    fun `GIVEN the episode paused WHEN tapping play pause THEN toggles the player and tracks a play`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PAUSED))

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnPlayPauseClick)

            // Then
            assertEquals(1, controller.toggleCount)
            assertEquals(
                listOf(mapOf("control" to "play")),
                paramsOf(AnalyticsEventNames.EPISODE_PLAYER_CONTROL_CLICKED),
            )
        }

    @Test
    fun `GIVEN the episode in the player WHEN skipping forward THEN skips forward in the player`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnSkipForwardClick)

            // Then
            assertEquals(1, controller.skipForwardCount)
        }

    @Test
    fun `GIVEN the episode in the player WHEN skipping backward THEN skips backward in the player`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnSkipBackwardClick)

            // Then
            assertEquals(1, controller.skipBackwardCount)
        }

    @Test
    fun `GIVEN the episode in the player WHEN seeking THEN seeks the player to that second`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnSeek(positionSeconds = 12.5))

        // Then
        assertEquals(listOf(12.5.seconds), controller.seekPositions)
    }

    @Test
    fun `GIVEN the transcript WHEN tapping a line THEN seeks the player to the start of that line`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnTranscriptLineClick(lineNumber = 2))

            // Then
            assertEquals(listOf(5.seconds), controller.seekPositions)
        }

    @Test
    fun `GIVEN the parts of the episode WHEN tapping a part THEN seeks the player to the start of its line`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnTimelinePartClick(lineNumber = 3))

            // Then
            assertEquals(listOf(10.seconds), controller.seekPositions)
        }

    @Test
    fun `GIVEN the parts of the episode WHEN tapping a part THEN tracks the timeline part control`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnTimelinePartClick(lineNumber = 3))

            // Then
            assertEquals(
                listOf(mapOf<String, Any>("control" to "timeline_part")),
                paramsOf("episode_player_control_clicked"),
            )
        }

    @Test
    fun `GIVEN a line missing in the timeline WHEN tapping a part on it THEN does not seek`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnTimelinePartClick(lineNumber = 99))

        // Then
        assertTrue(controller.seekPositions.isEmpty())
    }

    @Test
    fun `GIVEN the episode files not loaded yet WHEN tapping a part THEN does not seek`() = viewModelStore.runTest {
        // Given
        prepareScenario(session = genesisSession(media = null))

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnTimelinePartClick(lineNumber = 2))

        // Then
        assertTrue(controller.seekPositions.isEmpty())
    }

    @Test
    fun `GIVEN nothing playing WHEN tapping a part THEN does not seek`() = viewModelStore.runTest {
        // Given
        prepareScenario(
            series = BookSeriesModel.Loading,
            session = null,
        )

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnTimelinePartClick(lineNumber = 2))

        // Then
        assertTrue(controller.seekPositions.isEmpty())
    }

    @Test
    fun `GIVEN the player WHEN expanding the parts THEN keeps the state and tracks the toggle`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            val before = loadedState()

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnTimelinePartsToggle(isExpanded = true))

            // Then
            assertEquals(before, loadedState())
            assertEquals(
                listOf(mapOf<String, Any>("is_expanded" to true)),
                paramsOf("episode_player_parts_toggled"),
            )
        }

    @Test
    fun `GIVEN the player WHEN collapsing the parts THEN tracks the toggle as collapsed`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnTimelinePartsToggle(isExpanded = false))

        // Then
        assertEquals(
            listOf(mapOf<String, Any>("is_expanded" to false)),
            paramsOf("episode_player_parts_toggled"),
        )
    }

    @Test
    fun `GIVEN the episode failed WHEN retrying THEN toggles the player`() = viewModelStore.runTest {
        // Given
        prepareScenario(
            session = session(
                bookId = BookId.GEN,
                episode = 1,
                status = EpisodePlaybackStatusModel.UNAVAILABLE,
                failure = EpisodeFailureModel.NO_CONNECTION,
            ),
        )

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnRetryClick)

        // Then
        assertEquals(1, controller.toggleCount)
    }

    @Test
    fun `GIVEN the episode ended WHEN replaying THEN toggles the player`() = viewModelStore.runTest {
        // Given
        prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED))

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnReplayClick)

        // Then
        assertEquals(1, controller.toggleCount)
    }

    @Test
    fun `GIVEN a slow switch to Portuguese WHEN picking English back before it lands THEN keeps English playing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                position = 6.seconds,
                portugueseMedia = EpisodeMediaResultModel.Success(media(portugueseTimeline)),
            )
            episodesRepository.mediaDelays[Language.PORTUGUESE_BRAZIL] = 5.seconds
            viewModel.onEvent(EpisodePlayerUiEvent.OnLanguageClick(Language.PORTUGUESE_BRAZIL))

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnLanguageClick(Language.ENGLISH))
            advanceTimeBy(10.seconds)

            // Then
            assertTrue(controller.startedRequests.isEmpty())
        }

    @Test
    fun `GIVEN a slow switch to Portuguese WHEN the episode stops before it lands THEN starts nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                position = 6.seconds,
                portugueseMedia = EpisodeMediaResultModel.Success(media(portugueseTimeline)),
            )
            episodesRepository.mediaDelays[Language.PORTUGUESE_BRAZIL] = 5.seconds
            viewModel.onEvent(EpisodePlayerUiEvent.OnLanguageClick(Language.PORTUGUESE_BRAZIL))

            // When
            controller.setSession(null)
            advanceTimeBy(10.seconds)

            // Then
            assertTrue(controller.startedRequests.isEmpty())
        }

    @Test
    fun `GIVEN the episode loading again WHEN retrying twice THEN does not toggle it`() = viewModelStore.runTest {
        // Given
        prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PREPARING))

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnRetryClick)

        // Then
        assertEquals(0, controller.toggleCount)
    }

    @Test
    fun `GIVEN the episode playing again WHEN replaying a second time THEN does not toggle it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnReplayClick)

            // Then
            assertEquals(0, controller.toggleCount)
        }

    @Test
    fun `GIVEN the episode playing WHEN picking Portuguese THEN plays on with the files the switch fetched`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
                position = 6.seconds,
                portugueseMedia = EpisodeMediaResultModel.Success(media(portugueseTimeline)),
            )

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnLanguageClick(Language.PORTUGUESE_BRAZIL))
            runCurrent()

            // Then
            val started = controller.startedRequests.single()
            assertEquals(true, started.shouldPlay)
            assertEquals(media(portugueseTimeline), started.media)
            assertEquals(1, episodesRepository.mediaRequests.size)
        }

    @Test
    fun `GIVEN the subscription unknown WHEN opening a restored player THEN neither starts nor opens the paywall`() =
        viewModelStore.runTest {
            // Given
            val isProUser = MutableSharedFlow<Boolean>()
            prepareScenario(
                session = null,
                isProUser = isProUser,
            )

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(EpisodePlayerUiState.Loading(isTheaterModeEnabled = false), state)
            assertTrue(controller.startedRequests.isEmpty())
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN a restored player of a Pro user WHEN the subscription becomes known THEN starts the episode`() =
        viewModelStore.runTest {
            // Given
            val isProUser = MutableSharedFlow<Boolean>()
            prepareScenario(
                session = null,
                isProUser = isProUser,
            )

            // When
            isProUser.emit(true)

            // Then
            assertEquals(listOf(1), controller.startedRequests.map { request -> request.episode })
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN a player saved on a later episode WHEN it is restored with nothing playing THEN starts that episode`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = BookSeriesModel.Loading,
                session = null,
                savedState = SavedStateHandle(mapOf("episode_number" to 2)),
            )

            // When
            bookSeries.value = genesis

            // Then
            assertEquals(listOf(2), controller.startedRequests.map { request -> request.episode })
        }

    @Test
    fun `GIVEN the next episode played here WHEN it starts THEN saves its number for a restored player`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnNextEpisodeClick)

            // Then
            assertEquals(2, savedStateHandle.get<Int>("episode_number"))
        }

    @Test
    fun `GIVEN a sheet open WHEN the episode stops THEN closes the sheet`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        viewModel.onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SPEED))

        // When
        controller.setSession(null)
        controller.setSession(genesisSession())

        // Then
        assertNull(loadedState().openSheet)
    }

    @Test
    fun `GIVEN English on the second line WHEN picking Portuguese THEN restarts at the start of that line`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                position = 6.seconds,
                portugueseMedia = EpisodeMediaResultModel.Success(media(portugueseTimeline)),
            )
            viewModel.onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.AUDIO_LANGUAGE))

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnLanguageClick(Language.PORTUGUESE_BRAZIL))

            // Then
            assertEquals(
                listOf(
                    request(
                        episode = 1,
                        language = Language.PORTUGUESE_BRAZIL,
                        title = "Episodio 1",
                        seriesTitle = BookId.GEN.name,
                        duration = PORTUGUESE_DURATION_SECONDS.seconds,
                        startPosition = 7.seconds,
                        media = media(portugueseTimeline),
                        shouldPlay = false,
                    ),
                ),
                controller.startedRequests,
            )
            assertNull(loadedState().openSheet)
        }

    @Test
    fun `GIVEN the other language files failing WHEN picking Portuguese THEN restarts at the same second`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                position = 6.seconds,
                portugueseMedia = EpisodeMediaResultModel.Failed(EpisodeFailureModel.NO_CONNECTION),
            )

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnLanguageClick(Language.PORTUGUESE_BRAZIL))

            // Then
            assertEquals(
                listOf(Language.PORTUGUESE_BRAZIL to 6.seconds),
                controller.startedRequests.map { request -> request.language to request.startPosition },
            )
        }

    @Test
    fun `GIVEN a line missing in the other language WHEN picking Portuguese THEN restarts at the same second`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                position = 11.seconds,
                portugueseMedia = EpisodeMediaResultModel.Success(media(portugueseTimeline)),
            )

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnLanguageClick(Language.PORTUGUESE_BRAZIL))

            // Then
            assertEquals(
                listOf(Language.PORTUGUESE_BRAZIL to 11.seconds),
                controller.startedRequests.map { request -> request.language to request.startPosition },
            )
        }

    @Test
    fun `GIVEN the episode files not loaded yet WHEN picking Portuguese THEN restarts at the same second`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = genesisSession(media = null),
                position = 6.seconds,
            )

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnLanguageClick(Language.PORTUGUESE_BRAZIL))

            // Then
            assertEquals(
                listOf(Language.PORTUGUESE_BRAZIL to 6.seconds),
                controller.startedRequests.map { request -> request.language to request.startPosition },
            )
        }

    @Test
    fun `GIVEN the episode in English WHEN picking English THEN only closes the sheet`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        viewModel.onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.AUDIO_LANGUAGE))

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnLanguageClick(Language.ENGLISH))

        // Then
        assertTrue(controller.startedRequests.isEmpty())
        assertNull(loadedState().openSheet)
    }

    @Test
    fun `GIVEN an episode not recorded in Spanish WHEN picking Spanish THEN starts nothing`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnLanguageClick(Language.SPANISH))

        // Then
        assertTrue(controller.startedRequests.isEmpty())
    }

    @Test
    fun `GIVEN a Pro user and the next episode WHEN the episode ends THEN counts down from 5`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            controller.setSession(genesisSession(status = EpisodePlaybackStatusModel.FINISHED))

            // Then
            assertEquals(5, loadedState().countdownSeconds)
        }

    @Test
    fun `GIVEN the episode ended WHEN the countdown runs THEN shows each second left without starting the next one`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED))

            // When
            advanceTimeBy(countdownLength - 100.milliseconds)

            // Then
            assertEquals(
                listOf(5, 4, 3, 2, 1),
                states
                    .filterIsInstance<EpisodePlayerUiState.Loaded>()
                    .mapNotNull { state -> state.countdownSeconds }
                    .distinct(),
            )
            assertTrue(controller.startedRequests.isEmpty())
        }

    @Test
    fun `GIVEN the episode ended in Portuguese WHEN the countdown ends THEN starts the next episode in Portuguese`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = genesisSession(
                    status = EpisodePlaybackStatusModel.FINISHED,
                    language = Language.PORTUGUESE_BRAZIL,
                ),
            )

            // When
            advanceTimeBy(countdownLength)
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    request(
                        episode = 2,
                        language = Language.PORTUGUESE_BRAZIL,
                        title = "Episodio 2",
                        seriesTitle = "Genesis",
                        duration = PORTUGUESE_DURATION_SECONDS.seconds,
                        startPosition = null,
                    ),
                ),
                controller.startedRequests,
            )
        }

    @Test
    fun `GIVEN the next episode started by the countdown WHEN it is in the player THEN shows the next episode`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED))
            advanceTimeBy(countdownLength)
            runCurrent()

            // When
            controller.setSession(
                session(
                    bookId = BookId.GEN,
                    episode = 2,
                    status = EpisodePlaybackStatusModel.PAUSED,
                ),
            )

            // Then
            val loaded = loadedState()
            assertEquals(2, loaded.episodeNumber)
            assertNull(loaded.countdownSeconds)
        }

    @Test
    fun `GIVEN a free user and a locked next episode WHEN the episode ends THEN neither counts down nor starts it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED),
                isPro = false,
            )

            // When
            advanceTimeBy(afterCountdown)

            // Then
            assertNull(loadedState().countdownSeconds)
            assertTrue(controller.startedRequests.isEmpty())
        }

    @Test
    fun `GIVEN the last episode WHEN it ends THEN does not count down`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = genesisWithoutNext)

        // When
        controller.setSession(genesisSession(status = EpisodePlaybackStatusModel.FINISHED))

        // Then
        assertNull(loadedState().countdownSeconds)
    }

    @Test
    fun `GIVEN the episode ended and the series loading WHEN the series loads THEN counts down to the next episode`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = BookSeriesModel.Loading,
                session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED),
            )

            // When
            bookSeries.value = genesis

            // Then
            assertEquals(5, loadedState().countdownSeconds)
        }

    @Test
    fun `GIVEN an episode ended by the sleep timer WHEN the countdown time passes THEN offers the next but waits`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            controller.setSession(
                genesisSession(status = EpisodePlaybackStatusModel.FINISHED).copy(hasEndedBySleepTimer = true),
            )
            advanceTimeBy(afterCountdown)

            // Then
            assertNull(loadedState().countdownSeconds)
            assertEquals(2, loadedState().nextEpisode?.number)
            assertTrue(controller.startedRequests.isEmpty())
        }

    @Test
    fun `GIVEN the episode started on opening WHEN it stops playing THEN offers to play it again`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = null)

            // When
            controller.setSession(null)

            // Then
            assertEquals(
                EpisodePlayerUiState.Stopped(
                    bookName = "Genesis",
                    episodeNumber = 1,
                    title = "Episode 1",
                    isTheaterModeEnabled = false,
                ),
                viewModel.uiState.value,
            )
        }

    @Test
    fun `GIVEN the episode stopped WHEN playing it again THEN starts it again`() = viewModelStore.runTest {
        // Given
        prepareScenario(session = null)
        controller.startedRequests.clear()

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnRetryClick)

        // Then
        assertEquals(listOf(1), controller.startedRequests.map { request -> request.episode })
        assertEquals(0, controller.toggleCount)
    }

    @Test
    fun `GIVEN the series failed WHEN retrying THEN asks for the series again`() = viewModelStore.runTest {
        // Given
        prepareScenario(
            series = BookSeriesModel.Failed(EpisodeFailureModel.UNAVAILABLE),
            session = null,
        )

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnRetryClick)

        // Then
        assertEquals(2, seriesObservations)
        assertTrue(controller.startedRequests.isEmpty())
    }

    @Test
    fun `GIVEN the countdown running WHEN cancelling it THEN hides the countdown`() = viewModelStore.runTest {
        // Given
        prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED))

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnCountdownCancelClick)

        // Then
        assertNull(loadedState().countdownSeconds)
    }

    @Test
    fun `GIVEN a cancelled countdown WHEN its time passes THEN does not start the next episode`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED))
            viewModel.onEvent(EpisodePlayerUiEvent.OnCountdownCancelClick)

            // When
            advanceTimeBy(afterCountdown)

            // Then
            assertTrue(controller.startedRequests.isEmpty())
        }

    @Test
    fun `GIVEN the countdown running WHEN the episode leaves the end THEN hides the countdown`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED))

            // When
            controller.setSession(genesisSession(status = EpisodePlaybackStatusModel.PAUSED))

            // Then
            assertNull(loadedState().countdownSeconds)
        }

    @Test
    fun `GIVEN the episode left the end in the countdown WHEN its time passes THEN does not start the next`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED))
            controller.setSession(genesisSession(status = EpisodePlaybackStatusModel.PAUSED))

            // When
            advanceTimeBy(afterCountdown)

            // Then
            assertTrue(controller.startedRequests.isEmpty())
        }

    @Test
    fun `GIVEN a Pro user WHEN tapping the next episode THEN tracks it and starts it right away`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnNextEpisodeClick)

            // Then
            assertEquals(
                listOf(
                    mapOf(
                        "book_id" to "gen",
                        "episode_number" to 2,
                        "is_locked" to false,
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_PLAYER_NEXT_CLICKED),
            )
            assertEquals(listOf(2), controller.startedRequests.map { request -> request.episode })
        }

    @Test
    fun `GIVEN the next episode tapped during the countdown WHEN the countdown time passes THEN starts it only once`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED))
            viewModel.onEvent(EpisodePlayerUiEvent.OnNextEpisodeClick)

            // When
            advanceTimeBy(afterCountdown)

            // Then
            assertEquals(listOf(2), controller.startedRequests.map { request -> request.episode })
        }

    @Test
    fun `GIVEN a signed in free user WHEN tapping the locked next episode THEN opens the paywall and starts nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isPro = false)

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnNextEpisodeClick)

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertEquals<List<NavigationCommand>>(
                listOf(NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES))),
                commands,
            )
            assertEquals(
                listOf(
                    mapOf(
                        "book_id" to "gen",
                        "episode_number" to 2,
                        "is_locked" to true,
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_PLAYER_NEXT_CLICKED),
            )
            assertEquals(
                listOf(
                    mapOf(
                        "book_id" to "gen",
                        "episode_number" to 2,
                        "reason" to "not_pro",
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_LOCKED),
            )
        }

    @Test
    fun `GIVEN signed out WHEN tapping the locked next episode THEN opens the paywall`() = viewModelStore.runTest {
        // Given
        prepareScenario(
            isPro = false,
            userId = null,
        )

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnNextEpisodeClick)

        // Then
        assertTrue(controller.startedRequests.isEmpty())
        assertEquals<List<NavigationCommand>>(
            listOf(
                NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES)),
            ),
            commands,
        )
    }

    @Test
    fun `GIVEN the last episode WHEN tapping the next episode THEN neither tracks nor starts anything`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = genesisWithoutNext)

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnNextEpisodeClick)

            // Then
            assertTrue(paramsOf(AnalyticsEventNames.EPISODE_PLAYER_NEXT_CLICKED).isEmpty())
            assertTrue(controller.startedRequests.isEmpty())
        }

    @Test
    fun `GIVEN a Pro user WHEN tapping the previous episode THEN tracks it and plays it in place`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnPreviousEpisodeClick)

            // Then
            assertEquals(
                listOf(
                    mapOf(
                        "book_id" to "gen",
                        "episode_number" to 0,
                        "is_locked" to false,
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_PLAYER_PREVIOUS_CLICKED),
            )
            assertEquals(
                listOf(
                    request(
                        episode = 0,
                        language = Language.ENGLISH,
                        title = "Episode 0",
                        seriesTitle = "Genesis",
                        duration = ENGLISH_DURATION_SECONDS.seconds,
                        startPosition = null,
                    ),
                ),
                controller.startedRequests,
            )
            assertTrue(commands.isEmpty())
            assertEquals(0, savedStateHandle.get<Int>("episode_number"))
        }

    @Test
    fun `GIVEN a free user WHEN tapping the previous episode to the introduction THEN plays it in place`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isPro = false)

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnPreviousEpisodeClick)

            // Then
            assertEquals(listOf(0), controller.startedRequests.map { request -> request.episode })
            assertTrue(commands.isEmpty())
            assertEquals(
                listOf(false),
                paramsOf(AnalyticsEventNames.EPISODE_PLAYER_PREVIOUS_CLICKED).map { params -> params["is_locked"] },
            )
        }

    @Test
    fun `GIVEN the episode playing in Portuguese WHEN tapping the previous episode THEN plays it in Portuguese`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(language = Language.PORTUGUESE_BRAZIL))

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnPreviousEpisodeClick)

            // Then
            assertEquals(
                listOf(Language.PORTUGUESE_BRAZIL),
                controller.startedRequests.map { request -> request.language },
            )
        }

    @Test
    fun `GIVEN the previous episode played in place WHEN it is in the player THEN shows it without a previous one`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodePlayerUiEvent.OnPreviousEpisodeClick)

            // When
            controller.setSession(episodeSession(episode = 0))

            // Then
            val loaded = loadedState()
            assertEquals(0, loaded.episodeNumber)
            assertFalse(loaded.hasPreviousEpisode)
        }

    @Test
    fun `GIVEN a signed in free user WHEN tapping the locked previous episode THEN opens the paywall only`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = episodeSession(episode = 2),
                isPro = false,
                savedState = SavedStateHandle(mapOf("episode_number" to 2)),
            )

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnPreviousEpisodeClick)

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertEquals<List<NavigationCommand>>(
                listOf(NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES))),
                commands,
            )
            assertEquals(
                listOf(
                    mapOf(
                        "book_id" to "gen",
                        "episode_number" to 1,
                        "is_locked" to true,
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_PLAYER_PREVIOUS_CLICKED),
            )
            assertEquals(
                listOf(
                    mapOf(
                        "book_id" to "gen",
                        "episode_number" to 1,
                        "reason" to "not_pro",
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_LOCKED),
            )
            assertEquals(2, loadedState().episodeNumber)
            assertEquals(2, savedStateHandle.get<Int>("episode_number"))
        }

    @Test
    fun `GIVEN signed out WHEN tapping the locked previous episode THEN opens the paywall`() = viewModelStore.runTest {
        // Given
        prepareScenario(
            session = episodeSession(episode = 2),
            isPro = false,
            userId = null,
            savedState = SavedStateHandle(mapOf("episode_number" to 2)),
        )

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnPreviousEpisodeClick)

        // Then
        assertTrue(controller.startedRequests.isEmpty())
        assertEquals<List<NavigationCommand>>(
            listOf(
                NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES)),
            ),
            commands,
        )
    }

    @Test
    fun `GIVEN the introduction WHEN tapping the previous episode THEN neither tracks nor starts anything`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = episodeSession(episode = 0),
                savedState = SavedStateHandle(mapOf("episode_number" to 0)),
            )

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnPreviousEpisodeClick)

            // Then
            assertTrue(paramsOf(AnalyticsEventNames.EPISODE_PLAYER_PREVIOUS_CLICKED).isEmpty())
            assertTrue(paramsOf(AnalyticsEventNames.EPISODE_LOCKED).isEmpty())
            assertTrue(controller.startedRequests.isEmpty())
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN the first episode of a series without an introduction WHEN tapping the previous THEN does nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = genesisWithoutIntroduction)

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnPreviousEpisodeClick)

            // Then
            assertTrue(paramsOf(AnalyticsEventNames.EPISODE_PLAYER_PREVIOUS_CLICKED).isEmpty())
            assertTrue(controller.startedRequests.isEmpty())
            assertFalse(loadedState().hasPreviousEpisode)
        }

    @Test
    fun `GIVEN an episode after a skipped number WHEN tapping the previous THEN plays the one before the gap`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = genesisSkippingEpisode2,
                session = episodeSession(episode = 3),
                savedState = SavedStateHandle(mapOf("episode_number" to 3)),
            )

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnPreviousEpisodeClick)

            // Then
            assertEquals(listOf(1), controller.startedRequests.map { request -> request.episode })
            assertEquals(
                listOf(1),
                paramsOf(AnalyticsEventNames.EPISODE_PLAYER_PREVIOUS_CLICKED).map { params ->
                    params["episode_number"]
                },
            )
        }

    @Test
    fun `GIVEN the series loading WHEN tapping the previous episode THEN neither tracks nor starts anything`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = BookSeriesModel.Loading)

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnPreviousEpisodeClick)

            // Then
            assertTrue(paramsOf(AnalyticsEventNames.EPISODE_PLAYER_PREVIOUS_CLICKED).isEmpty())
            assertTrue(controller.startedRequests.isEmpty())
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN the previous episode tapped in the countdown WHEN it is in the player THEN shows no countdown`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED))
            viewModel.onEvent(EpisodePlayerUiEvent.OnPreviousEpisodeClick)

            // When
            controller.setSession(episodeSession(episode = 0))

            // Then
            assertNull(loadedState().countdownSeconds)
        }

    @Test
    fun `GIVEN the previous episode tapped in the countdown WHEN the countdown time passes THEN plays only it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED))
            viewModel.onEvent(EpisodePlayerUiEvent.OnPreviousEpisodeClick)

            // When
            advanceTimeBy(afterCountdown)

            // Then
            assertEquals(listOf(0), controller.startedRequests.map { request -> request.episode })
        }

    @Test
    fun `GIVEN an episode after the introduction WHEN opening the player THEN offers the previous episode`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            val state = loadedState()

            // Then
            assertTrue(state.hasPreviousEpisode)
        }

    @Test
    fun `GIVEN the series loading WHEN opening the player THEN offers no previous episode`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = BookSeriesModel.Loading)

        // When
        val state = loadedState()

        // Then
        assertFalse(state.hasPreviousEpisode)
    }

    @Test
    fun `GIVEN a reference WHEN tapping it THEN opens it in the reader and tracks its book and chapter`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnReferenceClick("Gênesis 1:1"))

            // Then
            assertEquals<List<NavigationCommand>>(
                listOf(
                    NavigationCommand.Navigate(
                        ReadNavRoute(
                            bookId = BookId.GEN.name,
                            chapterNumber = 1,
                            isChapterRead = false,
                            isFromBookDetails = false,
                            targetVerseNumbers = listOf(1),
                        ),
                    ),
                ),
                commands,
            )
            assertEquals(
                listOf(
                    mapOf(
                        "book_id" to "gen",
                        "chapter_number" to 1,
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_PLAYER_REFERENCE_CLICKED),
            )
        }

    @Test
    fun `GIVEN text that is not a reference WHEN tapping it THEN stays and tracks the tap without parameters`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnReferenceClick("the creation"))

            // Then
            assertTrue(commands.isEmpty())
            assertEquals(
                listOf(emptyMap()),
                paramsOf(AnalyticsEventNames.EPISODE_PLAYER_REFERENCE_CLICKED),
            )
        }

    @Test
    fun `GIVEN the episode playing WHEN closing the player THEN goes back from it and keeps the episode playing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnCloseClick)

            // Then
            assertEquals<List<NavigationCommand>>(listOf(NavigationCommand.NavigateBackFrom(route)), commands)
            assertEquals(0, controller.stopCount)
        }

    @Test
    fun `GIVEN the player WHEN it shows THEN tells the mini player it is shown`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnShownChange(isShown = true))

        // Then
        assertTrue(shownEpisodePlayers.isAnyShown)
    }

    @Test
    fun `GIVEN the player shown WHEN it reports shown again and then hidden THEN counts it once`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodePlayerUiEvent.OnShownChange(isShown = true))
            viewModel.onEvent(EpisodePlayerUiEvent.OnShownChange(isShown = true))

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnShownChange(isShown = false))

            // Then
            assertFalse(shownEpisodePlayers.isAnyShown)
        }

    @Test
    fun `GIVEN the player shown WHEN it is cleared THEN no longer counts as shown`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        viewModel.onEvent(EpisodePlayerUiEvent.OnShownChange(isShown = true))

        // When
        viewModelStore.clear()

        // Then
        assertFalse(shownEpisodePlayers.isAnyShown)
    }

    @Test
    fun `GIVEN a completed uncelebrated series WHEN the episode on screen finishes THEN celebrates its count`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = completedGenesis)

            // When
            endOnScreen()

            // Then
            assertEquals(3, loadedState().pendingCelebrationEpisodeCount)
        }

    @Test
    fun `GIVEN a series completed elsewhere WHEN opening the player of a paused episode THEN celebrates nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = completedGenesis,
                session = genesisSession(status = EpisodePlaybackStatusModel.PAUSED),
            )

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnShownChange(isShown = true))
            val state = loadedState()

            // Then
            assertNull(state.pendingCelebrationEpisodeCount)
        }

    @Test
    fun `GIVEN a completed series WHEN the episode on screen plays THEN celebrates nothing`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = completedGenesis)

        // When
        controller.setSession(genesisSession(status = EpisodePlaybackStatusModel.PLAYING))

        // Then
        assertNull(loadedState().pendingCelebrationEpisodeCount)
    }

    @Test
    fun `GIVEN a series celebrated with its episodes WHEN the episode on screen finishes THEN celebrates nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = completedGenesis,
                celebrated = 3,
            )

            // When
            endOnScreen()

            // Then
            assertNull(loadedState().pendingCelebrationEpisodeCount)
        }

    @Test
    fun `GIVEN a series celebrated before new episodes WHEN the episode on screen finishes THEN celebrates again`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = completedGenesis,
                celebrated = 2,
            )

            // When
            endOnScreen()

            // Then
            assertEquals(3, loadedState().pendingCelebrationEpisodeCount)
        }

    @Test
    fun `GIVEN a pending celebration WHEN the person closes it THEN saves it and tracks it from the player`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = completedGenesis,
            )
            endOnScreen()

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnSeriesCompletedShown(3))

            // Then
            assertEquals(3, celebratedCount.value)
            assertEquals(
                listOf(
                    mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_count" to 3,
                        "source" to "episode_player",
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_SERIES_COMPLETED),
            )
        }

    @Test
    fun `GIVEN a pending celebration not synced yet WHEN the person closes it THEN hides it right away`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = completedGenesis,
                isCelebrationSaved = false,
            )
            endOnScreen()

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnSeriesCompletedShown(3))

            // Then
            assertNull(celebratedCount.value)
            assertNull(loadedState().pendingCelebrationEpisodeCount)
        }

    @Test
    fun `GIVEN a pending celebration WHEN the countdown time passes THEN neither counts down nor plays the next`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = completedGenesis,
            )
            endOnScreen()

            // When
            advanceTimeBy(afterCountdown)

            // Then
            assertNull(loadedState().countdownSeconds)
            assertTrue(controller.startedRequests.isEmpty())
        }

    @Test
    fun `GIVEN a pending celebration WHEN the person closes it THEN counts down from 5`() = viewModelStore.runTest {
        // Given
        prepareScenario(
            series = completedGenesis,
            isCelebrationSaved = false,
        )
        endOnScreen()

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnSeriesCompletedShown(3))

        // Then
        assertEquals(5, loadedState().countdownSeconds)
    }

    @Test
    fun `GIVEN the celebration closed WHEN the countdown ends THEN starts the next episode`() = viewModelStore.runTest {
        // Given
        prepareScenario(
            series = completedGenesis,
        )
        endOnScreen()
        viewModel.onEvent(EpisodePlayerUiEvent.OnSeriesCompletedShown(3))

        // When
        advanceTimeBy(countdownLength)
        runCurrent()

        // Then
        assertEquals(listOf(2), controller.startedRequests.map { request -> request.episode })
    }

    @Test
    fun `GIVEN the countdown running WHEN the progress completing the series arrives THEN stops the countdown`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            endOnScreen()

            // When
            bookSeries.value = completedGenesis

            // Then
            assertNull(loadedState().countdownSeconds)
            assertEquals(3, loadedState().pendingCelebrationEpisodeCount)
        }

    @Test
    fun `GIVEN the countdown stopped by the celebration WHEN the countdown time passes THEN does not play the next`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            endOnScreen()
            bookSeries.value = completedGenesis

            // When
            advanceTimeBy(afterCountdown)

            // Then
            assertTrue(controller.startedRequests.isEmpty())
        }

    @Test
    fun `GIVEN a series finished from the mini player WHEN opening its ended episode THEN celebrates nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = completedGenesis,
                session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED),
            )

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnShownChange(isShown = true))

            // Then
            assertNull(loadedState().pendingCelebrationEpisodeCount)
        }

    @Test
    fun `GIVEN a player not on screen WHEN its episode finishes the series THEN celebrates nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = completedGenesis)

            // When
            controller.setSession(genesisSession(status = EpisodePlaybackStatusModel.FINISHED))

            // Then
            assertNull(loadedState().pendingCelebrationEpisodeCount)
        }

    @Test
    fun `GIVEN a pending celebration WHEN the person closes it twice THEN saves and tracks it once`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = completedGenesis,
                isCelebrationSaved = false,
            )
            endOnScreen()

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnSeriesCompletedShown(3))
            viewModel.onEvent(EpisodePlayerUiEvent.OnSeriesCompletedShown(3))

            // Then
            assertEquals(1, paramsOf(AnalyticsEventNames.EPISODE_SERIES_COMPLETED).size)
        }

    @Test
    fun `GIVEN the last episode the series lacked WHEN it ends before its progress saves THEN holds the countdown`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = genesisLackingEpisode1)

            // When
            endOnScreen()
            advanceTimeBy(afterCountdown)

            // Then
            assertNull(loadedState().countdownSeconds)
            assertNull(loadedState().pendingCelebrationEpisodeCount)
            assertTrue(controller.startedRequests.isEmpty())
        }

    @Test
    fun `GIVEN the countdown held for the last episode WHEN its progress is saved THEN celebrates the series`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = genesisLackingEpisode1)
            endOnScreen()

            // When
            bookSeries.value = completedGenesis

            // Then
            assertEquals(3, loadedState().pendingCelebrationEpisodeCount)
            assertNull(loadedState().countdownSeconds)
        }

    @Test
    fun `GIVEN the series loaded WHEN opening the player THEN lists every episode of the series as rows`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            val state = loadedState()

            // Then
            assertEquals(listOf(0, 1, 2), state.episodes.map { row -> row.number })
            assertEquals(0, state.finishedCount)
        }

    @Test
    fun `GIVEN the episode in the player and the series loading WHEN opening THEN lists no rows yet`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = BookSeriesModel.Loading)

            // When
            val state = loadedState()

            // Then
            assertTrue(state.episodes.isEmpty())
            assertNull(state.finishedCount)
            assertEquals(EpisodeRowDownload.Hidden, state.download)
        }

    @Test
    fun `GIVEN a Pro user WHEN tapping another row THEN plays it in place and tracks the click from the player`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnEpisodeRowClick(episodeNumber = 2))

            // Then
            assertEquals(
                listOf(
                    request(
                        episode = 2,
                        language = Language.ENGLISH,
                        title = "Episode 2",
                        seriesTitle = "Genesis",
                        duration = ENGLISH_DURATION_SECONDS.seconds,
                        startPosition = null,
                    ),
                ),
                controller.startedRequests,
            )
            assertTrue(commands.isEmpty())
            assertEquals(2, savedStateHandle.get<Int>("episode_number"))
            assertEquals(
                listOf(
                    mapOf(
                        "book_id" to "gen",
                        "episode_number" to 2,
                        "is_locked" to false,
                        "source" to "episode_player",
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_CLICKED),
            )
        }

    @Test
    fun `GIVEN a row played in place WHEN it is in the player THEN shows that episode`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        viewModel.onEvent(EpisodePlayerUiEvent.OnEpisodeRowClick(episodeNumber = 2))

        // When
        controller.setSession(
            session(
                bookId = BookId.GEN,
                episode = 2,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
        )

        // Then
        assertEquals(2, loadedState().episodeNumber)
    }

    @Test
    fun `GIVEN the episode playing in Portuguese WHEN tapping another row THEN plays it in Portuguese`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(language = Language.PORTUGUESE_BRAZIL))

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnEpisodeRowClick(episodeNumber = 2))

            // Then
            assertEquals(
                listOf(
                    request(
                        episode = 2,
                        language = Language.PORTUGUESE_BRAZIL,
                        title = "Episodio 2",
                        seriesTitle = "Genesis",
                        duration = PORTUGUESE_DURATION_SECONDS.seconds,
                        startPosition = null,
                    ),
                ),
                controller.startedRequests,
            )
        }

    @Test
    fun `GIVEN a row heard partway in Portuguese WHEN tapping it from an English episode THEN goes on in Portuguese`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = BookSeriesModel.Loaded(
                    seriesProgress(
                        bookId = BookId.GEN,
                        episodes = listOf(
                            episode(1),
                            episode(2),
                        ),
                        progress = listOf(
                            progress(
                                episode = 2,
                                language = Language.PORTUGUESE_BRAZIL,
                                positionSeconds = 700.0,
                            ),
                        ),
                    ),
                ),
                session = genesisSession(language = Language.ENGLISH),
            )

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnEpisodeRowClick(episodeNumber = 2))

            // Then
            assertEquals(
                listOf(Language.PORTUGUESE_BRAZIL),
                controller.startedRequests.map { request -> request.language },
            )
        }

    @Test
    fun `GIVEN a row heard in Portuguese and downloaded in English WHEN tapping it THEN plays the download`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = BookSeriesModel.Loaded(
                    seriesProgress(
                        bookId = BookId.GEN,
                        episodes = listOf(
                            episode(1),
                            episode(2),
                        ),
                        progress = listOf(
                            progress(
                                episode = 2,
                                language = Language.PORTUGUESE_BRAZIL,
                                positionSeconds = 700.0,
                            ),
                        ),
                    ),
                ),
                session = genesisSession(language = Language.ENGLISH),
                downloads = EpisodeDownloadsModel(
                    isSupported = true,
                    downloads = listOf(
                        EpisodeDownloadModel(
                            key = downloadKey(
                                episode = 2,
                                language = Language.ENGLISH,
                            ),
                            version = 1,
                            sizeBytes = 1,
                            downloadedAtEpochMillis = 0,
                        ),
                    ),
                    progressByKey = emptyMap(),
                ),
            )

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnEpisodeRowClick(episodeNumber = 2))

            // Then
            assertEquals(
                listOf(Language.ENGLISH),
                controller.startedRequests.map { request -> request.language },
            )
        }

    @Test
    fun `GIVEN the episode in Portuguese WHEN tapping a row not recorded in it THEN plays it in the app language`() =
        viewModelStore.runTest {
            // Given
            val englishOnlyEpisode2 = BookSeriesModel.Loaded(
                seriesProgress(
                    bookId = BookId.GEN,
                    episodes = listOf(
                        episode(1),
                        episode(
                            number = 2,
                            languages = mapOf(
                                Language.ENGLISH to languageDetails(
                                    title = "Episode 2",
                                    durationSeconds = ENGLISH_DURATION_SECONDS,
                                ),
                            ),
                        ),
                    ),
                ),
            )
            prepareScenario(
                series = englishOnlyEpisode2,
                session = genesisSession(language = Language.PORTUGUESE_BRAZIL),
            )

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnEpisodeRowClick(episodeNumber = 2))

            // Then
            assertEquals(listOf(Language.ENGLISH), controller.startedRequests.map { request -> request.language })
        }

    @Test
    fun `GIVEN the countdown running WHEN tapping a row and the countdown time passes THEN plays only that row`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED))

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnEpisodeRowClick(episodeNumber = 0))
            advanceTimeBy(afterCountdown)

            // Then
            assertEquals(listOf(0), controller.startedRequests.map { request -> request.episode })
        }

    @Test
    fun `GIVEN the episode on screen ended WHEN tapping its row THEN plays it again`() = viewModelStore.runTest {
        // Given
        prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED))

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnEpisodeRowClick(episodeNumber = 1))

        // Then
        assertEquals(1, controller.toggleCount)
        assertTrue(controller.startedRequests.isEmpty())
    }

    @Test
    fun `GIVEN the episode on screen failed WHEN tapping its row THEN loads it again`() = viewModelStore.runTest {
        // Given
        prepareScenario(
            session = session(
                bookId = BookId.GEN,
                episode = 1,
                status = EpisodePlaybackStatusModel.UNAVAILABLE,
                failure = EpisodeFailureModel.NO_CONNECTION,
            ),
        )

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnEpisodeRowClick(episodeNumber = 1))

        // Then
        assertEquals(1, controller.toggleCount)
        assertTrue(controller.startedRequests.isEmpty())
    }

    @Test
    fun `GIVEN a signed in free user WHEN tapping a locked row THEN opens the paywall and keeps the episode`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isPro = false)

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnEpisodeRowClick(episodeNumber = 2))

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertEquals<List<NavigationCommand>>(
                listOf(NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES))),
                commands,
            )
            assertEquals(
                listOf(
                    mapOf(
                        "book_id" to "gen",
                        "episode_number" to 2,
                        "reason" to "not_pro",
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_LOCKED),
            )
            assertEquals(
                listOf(
                    mapOf(
                        "book_id" to "gen",
                        "episode_number" to 2,
                        "is_locked" to true,
                        "source" to "episode_player",
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_CLICKED),
            )
            assertEquals(1, loadedState().episodeNumber)
            assertNull(savedStateHandle.get<Int>("episode_number"))
        }

    @Test
    fun `GIVEN signed out WHEN tapping a locked row THEN opens the paywall`() = viewModelStore.runTest {
        // Given
        prepareScenario(
            isPro = false,
            userId = null,
        )

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnEpisodeRowClick(episodeNumber = 2))

        // Then
        assertTrue(controller.startedRequests.isEmpty())
        assertEquals<List<NavigationCommand>>(
            listOf(
                NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES)),
            ),
            commands,
        )
    }

    @Test
    fun `GIVEN a free user WHEN tapping the introduction row THEN plays it in place`() = viewModelStore.runTest {
        // Given
        prepareScenario(isPro = false)

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnEpisodeRowClick(episodeNumber = 0))

        // Then
        assertEquals(listOf(0), controller.startedRequests.map { request -> request.episode })
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `GIVEN the episode playing WHEN tapping its own row THEN only tracks the click`() = viewModelStore.runTest {
        // Given
        prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnEpisodeRowClick(episodeNumber = 1))

        // Then
        assertTrue(controller.startedRequests.isEmpty())
        assertEquals(0, controller.toggleCount)
        assertEquals(1, paramsOf(AnalyticsEventNames.EPISODE_CLICKED).size)
        assertEquals(1, loadedState().episodeNumber)
    }

    @Test
    fun `GIVEN a number not in the series WHEN tapping its row THEN neither tracks nor plays anything`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnEpisodeRowClick(episodeNumber = 9))

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertTrue(paramsOf(AnalyticsEventNames.EPISODE_CLICKED).isEmpty())
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN the series loading WHEN tapping a row THEN neither tracks nor plays anything`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = BookSeriesModel.Loading)

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnEpisodeRowClick(episodeNumber = 2))

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertTrue(paramsOf(AnalyticsEventNames.EPISODE_CLICKED).isEmpty())
        }

    @Test
    fun `GIVEN a Pro user in Portuguese WHEN downloading the episode on screen THEN downloads it in Portuguese`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(appLanguage = Language.PORTUGUESE_BRAZIL)

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnDownloadClick(episodeNumber = 1))

            // Then
            assertEquals(
                listOf(
                    downloadKey(
                        episode = 1,
                        language = Language.PORTUGUESE_BRAZIL,
                    ),
                ),
                startedDownloads,
            )
        }

    @Test
    fun `GIVEN a free user WHEN downloading a row THEN opens the paywall and starts nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isPro = false)

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnDownloadClick(episodeNumber = 0))

            // Then
            assertTrue(startedDownloads.isEmpty())
            assertEquals<List<NavigationCommand>>(
                listOf(NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES))),
                commands,
            )
            assertEquals(
                listOf(
                    mapOf(
                        "book_id" to "gen",
                        "episode_number" to 0,
                        "reason" to "not_pro",
                        "source" to "download",
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_LOCKED),
            )
        }

    @Test
    fun `GIVEN a download under way WHEN cancelling it from a row THEN cancels the download of that row`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnCancelDownloadClick(episodeNumber = 2))

            // Then
            assertEquals(
                listOf(
                    downloadKey(
                        episode = 2,
                        language = Language.ENGLISH,
                    ),
                ),
                cancelledDownloads,
            )
        }

    @Test
    fun `GIVEN a downloaded row WHEN deleting it THEN deletes it and tracks it from the player`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnDeleteDownloadClick(episodeNumber = 2))

            // Then
            assertEquals(
                listOf(
                    downloadKey(
                        episode = 2,
                        language = Language.ENGLISH,
                    ),
                ),
                deletedDownloads,
            )
            assertEquals(
                listOf(
                    mapOf(
                        "book_id" to "gen",
                        "episode_number" to 2,
                        "language" to "en",
                        "source" to "episode_player",
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_DOWNLOAD_DELETED),
            )
        }

    @Test
    fun `GIVEN a platform keeping downloads and the episode downloaded WHEN opening THEN shows it downloaded`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                downloads = EpisodeDownloadsModel(
                    isSupported = true,
                    downloads = listOf(
                        EpisodeDownloadModel(
                            key = downloadKey(
                                episode = 1,
                                language = Language.ENGLISH,
                            ),
                            version = 1,
                            sizeBytes = 1,
                            downloadedAtEpochMillis = 0,
                        ),
                    ),
                    progressByKey = emptyMap(),
                ),
            )

            // When
            val state = loadedState()

            // Then
            assertEquals(EpisodeRowDownload.Downloaded, state.download)
            assertEquals(
                listOf(
                    EpisodeRowDownload.NotDownloaded,
                    EpisodeRowDownload.Downloaded,
                    EpisodeRowDownload.NotDownloaded,
                ),
                state.episodes.map { row -> row.download },
            )
        }

    @Test
    fun `GIVEN the episode playing in Portuguese WHEN marking it finished THEN saves it heard in Portuguese`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(language = Language.PORTUGUESE_BRAZIL))

            // When
            viewModel.onEvent(
                EpisodePlayerUiEvent.OnFinishedToggle(
                    episodeNumber = 1,
                    isFinished = true,
                ),
            )

            // Then
            assertEquals(
                listOf(
                    Triple(
                        first = BookId.GEN,
                        second = 1,
                        third = Language.PORTUGUESE_BRAZIL,
                    ),
                ),
                listenedMarks,
            )
            assertEquals(
                listOf(
                    mapOf(
                        "book_id" to "gen",
                        "episode_number" to 1,
                        "is_listened" to true,
                        "source" to "episode_player",
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_LISTENED_TOGGLED),
            )
        }

    @Test
    fun `GIVEN the episode on screen finished WHEN marking it not finished THEN clears it and seeks to 0`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED))

            // When
            viewModel.onEvent(
                EpisodePlayerUiEvent.OnFinishedToggle(
                    episodeNumber = 1,
                    isFinished = false,
                ),
            )

            // Then
            assertEquals(listOf(BookId.GEN to 1), notListenedMarks)
            assertEquals(listOf(Duration.ZERO), controller.seekPositions)
        }

    @Test
    fun `GIVEN the episode on screen WHEN marking another row not finished THEN clears it without seeking`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(
                EpisodePlayerUiEvent.OnFinishedToggle(
                    episodeNumber = 2,
                    isFinished = false,
                ),
            )

            // Then
            assertEquals(listOf(BookId.GEN to 2), notListenedMarks)
            assertTrue(controller.seekPositions.isEmpty())
        }

    @Test
    fun `GIVEN the transcript closed WHEN opening it THEN shows it open`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnTranscriptOpen)

        // Then
        assertTrue(loadedState().isTranscriptOpen)
    }

    @Test
    fun `GIVEN the transcript open WHEN closing it THEN shows it closed`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        viewModel.onEvent(EpisodePlayerUiEvent.OnTranscriptOpen)

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnTranscriptClose)

        // Then
        assertFalse(loadedState().isTranscriptOpen)
    }

    @Test
    fun `GIVEN the transcript open WHEN turning audio only on THEN keeps the transcript open`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodePlayerUiEvent.OnTranscriptOpen)

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnAudioOnlyToggle(isEnabled = true))

            // Then
            val loaded = loadedState()
            assertTrue(loaded.isAudioOnly)
            assertTrue(loaded.isTranscriptOpen)
        }

    @Test
    fun `GIVEN audio only on WHEN turning it off THEN plays the video again`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        viewModel.onEvent(EpisodePlayerUiEvent.OnAudioOnlyToggle(isEnabled = true))

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnAudioOnlyToggle(isEnabled = false))

        // Then
        val loaded = loadedState()
        assertFalse(loaded.isAudioOnly)
        assertFalse(loaded.isTranscriptOpen)
    }

    @Test
    fun `GIVEN autoplay off WHEN the episode ends THEN shows the next one without counting down`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodePlayerUiEvent.OnAutoPlayNextToggle(isEnabled = false))

            // When
            controller.setSession(genesisSession(status = EpisodePlaybackStatusModel.FINISHED))
            advanceTimeBy(afterCountdown)

            // Then
            val loaded = loadedState()
            assertFalse(loaded.isAutoPlayNextEnabled)
            assertEquals(2, loaded.nextEpisode?.number)
            assertNull(loaded.countdownSeconds)
            assertTrue(controller.startedRequests.isEmpty())
        }

    @Test
    fun `GIVEN the countdown running WHEN turning autoplay off THEN hides the countdown`() = viewModelStore.runTest {
        // Given
        prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED))

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnAutoPlayNextToggle(isEnabled = false))

        // Then
        assertNull(loadedState().countdownSeconds)
    }

    @Test
    fun `GIVEN autoplay turned off in the countdown WHEN its time passes THEN plays nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED))
            viewModel.onEvent(EpisodePlayerUiEvent.OnAutoPlayNextToggle(isEnabled = false))

            // When
            advanceTimeBy(afterCountdown)

            // Then
            assertTrue(controller.startedRequests.isEmpty())
        }

    @Test
    fun `GIVEN the episode ended with autoplay off WHEN turning it on THEN counts down from 5`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodePlayerUiEvent.OnAutoPlayNextToggle(isEnabled = false))
            controller.setSession(genesisSession(status = EpisodePlaybackStatusModel.FINISHED))

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnAutoPlayNextToggle(isEnabled = true))

            // Then
            assertEquals(5, loadedState().countdownSeconds)
        }

    @Test
    fun `GIVEN autoplay saved on WHEN opening the player THEN shows it on`() = viewModelStore.runTest {
        // Given
        prepareScenario(isAutoPlayEnabled = true)

        // When
        val loaded = loadedState()

        // Then
        assertTrue(loaded.isAutoPlayNextEnabled)
    }

    @Test
    fun `GIVEN autoplay saved off WHEN opening the player THEN shows it off`() = viewModelStore.runTest {
        // Given
        prepareScenario(isAutoPlayEnabled = false)

        // When
        val loaded = loadedState()

        // Then
        assertFalse(loaded.isAutoPlayNextEnabled)
    }

    @Test
    fun `GIVEN autoplay on WHEN turning it off THEN saves it off`() = viewModelStore.runTest {
        // Given
        prepareScenario(isAutoPlayEnabled = true)

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnAutoPlayNextToggle(isEnabled = false))

        // Then
        assertFalse(isAutoPlaySaved.value)
        assertFalse(loadedState().isAutoPlayNextEnabled)
    }

    @Test
    fun `GIVEN autoplay saved off WHEN turning it on THEN saves it on`() = viewModelStore.runTest {
        // Given
        prepareScenario(isAutoPlayEnabled = false)

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnAutoPlayNextToggle(isEnabled = true))

        // Then
        assertTrue(isAutoPlaySaved.value)
        assertTrue(loadedState().isAutoPlayNextEnabled)
    }

    @Test
    fun `GIVEN saving autoplay still under way WHEN turning it off THEN shows it off at once`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isAutoPlaySaveHanging = true)

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnAutoPlayNextToggle(isEnabled = false))

            // Then
            assertFalse(loadedState().isAutoPlayNextEnabled)
            assertTrue(isAutoPlaySaved.value)
        }

    @Test
    fun `GIVEN autoplay saved off WHEN the episode ends THEN offers the next without a countdown`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isAutoPlayEnabled = false)

            // When
            controller.setSession(genesisSession(status = EpisodePlaybackStatusModel.FINISHED))
            advanceTimeBy(afterCountdown)

            // Then
            val loaded = loadedState()
            assertEquals(2, loaded.nextEpisode?.number)
            assertNull(loaded.countdownSeconds)
            assertTrue(controller.startedRequests.isEmpty())
        }

    @Test
    fun `GIVEN autoplay saved on WHEN another player saves it off THEN shows it off`() = viewModelStore.runTest {
        // Given
        prepareScenario(isAutoPlayEnabled = true)

        // When
        isAutoPlaySaved.value = false

        // Then
        assertFalse(loadedState().isAutoPlayNextEnabled)
    }

    @Test
    fun `GIVEN the countdown running WHEN another player saves autoplay off THEN hides it`() = viewModelStore.runTest {
        // Given
        prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED))

        // When
        isAutoPlaySaved.value = false

        // Then
        assertNull(loadedState().countdownSeconds)
    }

    @Test
    fun `GIVEN the episode ended and autoplay saved off WHEN another player saves it on THEN counts down`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED),
                isAutoPlayEnabled = false,
            )

            // When
            isAutoPlaySaved.value = true

            // Then
            val loaded = loadedState()
            assertTrue(loaded.isAutoPlayNextEnabled)
            assertEquals(5, loaded.countdownSeconds)
        }

    @Test
    fun `GIVEN the theater mode never chosen WHEN opening the player THEN shows it off`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        val loaded = loadedState()

        // Then
        assertFalse(loaded.isTheaterModeEnabled)
    }

    @Test
    fun `GIVEN the theater mode saved on WHEN opening the player THEN shows it on`() = viewModelStore.runTest {
        // Given
        prepareScenario(isTheaterModeEnabled = true)

        // When
        val loaded = loadedState()

        // Then
        assertTrue(loaded.isTheaterModeEnabled)
    }

    @Test
    fun `GIVEN the theater mode off WHEN turning it on THEN saves it and leaves autoplay as it was`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnTheaterModeToggle(isEnabled = true))

            // Then
            val loaded = loadedState()
            assertTrue(isTheaterModeSaved.value)
            assertTrue(loaded.isTheaterModeEnabled)
            assertTrue(loaded.isAutoPlayNextEnabled)
        }

    @Test
    fun `GIVEN the theater mode on WHEN turning it off THEN tracks it with the new value`() = viewModelStore.runTest {
        // Given
        prepareScenario(isTheaterModeEnabled = true)

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnTheaterModeToggle(isEnabled = false))

        // Then
        assertFalse(isTheaterModeSaved.value)
        assertEquals(
            listOf<Map<String, Any>>(mapOf(AnalyticsParams.IS_ENABLED to false)),
            paramsOf(AnalyticsEventNames.EPISODE_PLAYER_THEATER_MODE_TOGGLED),
        )
    }

    @Test
    fun `GIVEN the player WHEN changing its volume THEN tracks it with the new volume`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnVolumeChange(percent = 60))

        // Then
        assertEquals(
            listOf<Map<String, Any>>(mapOf(AnalyticsParams.PERCENT to 60)),
            paramsOf(AnalyticsEventNames.EPISODE_PLAYER_VOLUME_CHANGED),
        )
    }

    @Test
    fun `GIVEN the player WHEN muting it THEN tracks it as muted`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnMuteToggle(isMuted = true))

        // Then
        assertEquals(
            listOf<Map<String, Any>>(mapOf(AnalyticsParams.IS_MUTED to true)),
            paramsOf(AnalyticsEventNames.EPISODE_PLAYER_MUTE_TOGGLED),
        )
    }

    @Test
    fun `GIVEN no sheet open WHEN opening the settings THEN shows the settings sheet`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SETTINGS))

        // Then
        assertEquals(EpisodePlayerSheet.SETTINGS, loadedState().openSheet)
    }

    @Test
    fun `GIVEN the settings open WHEN opening the speed from it THEN shows the speed sheet in its place`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SETTINGS))

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SPEED))

            // Then
            assertEquals(EpisodePlayerSheet.SPEED, loadedState().openSheet)
        }

    @Test
    fun `GIVEN the settings open WHEN dismissing them THEN closes them and tracks the settings sheet`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SETTINGS))

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnSheetDismiss)

            // Then
            assertNull(loadedState().openSheet)
            assertEquals(
                listOf(mapOf("type" to "settings")),
                paramsOf(AnalyticsEventNames.EPISODE_PLAYER_SHEET_DISMISSED),
            )
        }

    @Test
    fun `GIVEN the speaker name hidden by default WHEN a line is spoken THEN shows no speaker indicator`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(position = 6.seconds)

            // When
            val state = loadedState()

            // Then
            assertFalse(state.isSpeakerNameShown)
            assertNull(state.speakerName)
        }

    @Test
    fun `GIVEN a line spoken WHEN turning the speaker name on THEN shows its speaker in the indicator`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(position = 6.seconds)

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnSpeakerNameToggle(isEnabled = true))

            // Then
            assertEquals("Curious", loadedState().speakerName)
        }

    @Test
    fun `GIVEN the episode playing WHEN entering Picture in Picture THEN tracks its book and episode`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))

            // When
            viewModel.onEvent(
                EpisodePlayerUiEvent.OnPictureInPictureChange(
                    isActive = true,
                    isDismissed = false,
                ),
            )

            // Then
            assertEquals(
                listOf(
                    mapOf(
                        "book_id" to "gen",
                        "episode_number" to 1,
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_PIP_ENTERED),
            )
            assertEquals(0, controller.toggleCount)
        }

    @Test
    fun `GIVEN the previous episode played in place WHEN entering Picture in Picture THEN tracks the episode shown`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodePlayerUiEvent.OnPreviousEpisodeClick)
            controller.setSession(episodeSession(episode = 0))

            // When
            viewModel.onEvent(
                EpisodePlayerUiEvent.OnPictureInPictureChange(
                    isActive = true,
                    isDismissed = false,
                ),
            )

            // Then
            assertEquals(
                listOf(
                    mapOf(
                        "book_id" to "gen",
                        "episode_number" to 0,
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_PIP_ENTERED),
            )
        }

    @Test
    fun `GIVEN the episode playing WHEN the window is closed THEN pauses it`() = viewModelStore.runTest {
        // Given
        prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))

        // When
        viewModel.onEvent(
            EpisodePlayerUiEvent.OnPictureInPictureChange(
                isActive = false,
                isDismissed = true,
            ),
        )

        // Then
        assertEquals(1, controller.toggleCount)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN the episode playing WHEN the window expands back THEN keeps it playing`() = viewModelStore.runTest {
        // Given
        prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))

        // When
        viewModel.onEvent(
            EpisodePlayerUiEvent.OnPictureInPictureChange(
                isActive = false,
                isDismissed = false,
            ),
        )

        // Then
        assertEquals(0, controller.toggleCount)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN an episode of another book playing WHEN the window is closed THEN does not pause it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = session(
                    bookId = BookId.EXO,
                    episode = 1,
                    status = EpisodePlaybackStatusModel.PLAYING,
                ),
            )

            // When
            viewModel.onEvent(
                EpisodePlayerUiEvent.OnPictureInPictureChange(
                    isActive = false,
                    isDismissed = true,
                ),
            )

            // Then
            assertEquals(0, controller.toggleCount)
        }

    @Test
    fun `GIVEN the episode playing WHEN tapping play pause in the window THEN pauses and tracks the window control`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))

            // When
            viewModel.onEvent(
                EpisodePlayerUiEvent.OnPictureInPictureControlClick(EpisodePictureInPictureControl.PLAY_PAUSE),
            )

            // Then
            assertEquals(1, controller.toggleCount)
            assertEquals(
                listOf(mapOf("control" to "pause")),
                paramsOf(AnalyticsEventNames.EPISODE_PIP_CONTROL_CLICKED),
            )
            assertTrue(paramsOf(AnalyticsEventNames.EPISODE_PLAYER_CONTROL_CLICKED).isEmpty())
        }

    @Test
    fun `GIVEN the episode in the player WHEN skipping forward in the window THEN skips forward and tracks it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(
                EpisodePlayerUiEvent.OnPictureInPictureControlClick(EpisodePictureInPictureControl.SKIP_FORWARD),
            )

            // Then
            assertEquals(1, controller.skipForwardCount)
            assertEquals(
                listOf(mapOf("control" to "skip_forward")),
                paramsOf(AnalyticsEventNames.EPISODE_PIP_CONTROL_CLICKED),
            )
        }

    @Test
    fun `GIVEN a Pro user WHEN tapping next in the window THEN starts the next episode as the next button does`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnPictureInPictureControlClick(EpisodePictureInPictureControl.NEXT))

            // Then
            assertEquals(listOf(2), controller.startedRequests.map { request -> request.episode })
            assertEquals(
                listOf(mapOf("control" to "next")),
                paramsOf(AnalyticsEventNames.EPISODE_PIP_CONTROL_CLICKED),
            )
            assertEquals(
                listOf(
                    mapOf(
                        "book_id" to "gen",
                        "episode_number" to 2,
                        "is_locked" to false,
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_PLAYER_NEXT_CLICKED),
            )
        }

    @Test
    fun `GIVEN a free user and a locked next episode WHEN tapping next in the window THEN opens the paywall only`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
                isPro = false,
            )

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnPictureInPictureControlClick(EpisodePictureInPictureControl.NEXT))

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertEquals<List<NavigationCommand>>(
                listOf(NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES))),
                commands,
            )
            assertEquals(
                listOf(mapOf("control" to "next")),
                paramsOf(AnalyticsEventNames.EPISODE_PIP_CONTROL_CLICKED),
            )
            assertEquals(1, paramsOf(AnalyticsEventNames.EPISODE_LOCKED).size)
        }

    @Test
    fun `GIVEN the last episode WHEN tapping next in the window THEN starts nothing`() = viewModelStore.runTest {
        // Given
        prepareScenario(
            series = genesisWithoutNext,
            session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
        )

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnPictureInPictureControlClick(EpisodePictureInPictureControl.NEXT))

        // Then
        assertTrue(controller.startedRequests.isEmpty())
        assertTrue(paramsOf(AnalyticsEventNames.EPISODE_PLAYER_NEXT_CLICKED).isEmpty())
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `GIVEN an episode of another book playing WHEN tapping next in the window THEN neither tracks nor plays it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = session(
                    bookId = BookId.EXO,
                    episode = 1,
                    status = EpisodePlaybackStatusModel.PLAYING,
                ),
            )

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnPictureInPictureControlClick(EpisodePictureInPictureControl.NEXT))

            // Then
            assertTrue(paramsOf(AnalyticsEventNames.EPISODE_PIP_CONTROL_CLICKED).isEmpty())
            assertTrue(paramsOf(AnalyticsEventNames.EPISODE_PLAYER_NEXT_CLICKED).isEmpty())
            assertTrue(controller.startedRequests.none { request -> request.episode == 2 })
        }

    @Test
    fun `GIVEN nothing playing WHEN tapping play pause in the window THEN neither tracks nor toggles anything`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = null)

            // When
            viewModel.onEvent(
                EpisodePlayerUiEvent.OnPictureInPictureControlClick(EpisodePictureInPictureControl.PLAY_PAUSE),
            )

            // Then
            assertEquals(0, controller.toggleCount)
            assertTrue(paramsOf(AnalyticsEventNames.EPISODE_PIP_CONTROL_CLICKED).isEmpty())
        }

    @Test
    fun `GIVEN a like on the episode on screen WHEN opening the player THEN shows the like`() = viewModelStore.runTest {
        // Given
        prepareScenario(votes = mapOf(1 to EpisodeVoteModel.LIKE))

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(EpisodeVoteModel.LIKE, assertIs<EpisodePlayerUiState.Loaded>(state).vote)
    }

    @Test
    fun `GIVEN a dislike on another row WHEN that row played in place is in the player THEN shows the dislike`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                votes = mapOf(
                    1 to EpisodeVoteModel.LIKE,
                    2 to EpisodeVoteModel.DISLIKE,
                ),
            )
            viewModel.onEvent(EpisodePlayerUiEvent.OnEpisodeRowClick(episodeNumber = 2))

            // When
            controller.setSession(episodeSession(episode = 2))

            // Then
            assertEquals(EpisodeVoteModel.DISLIKE, loadedState().vote)
        }

    @Test
    fun `GIVEN the vote on screen WHEN it changes THEN shows the new vote`() = viewModelStore.runTest {
        // Given
        prepareScenario(votes = mapOf(1 to EpisodeVoteModel.LIKE))

        // When
        episodeVotes.value = mapOf(1 to null)

        // Then
        assertNull(loadedState().vote)
    }

    @Test
    fun `GIVEN signed in and no vote WHEN tapping like THEN saves a like for the episode in its language`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnVoteClick(EpisodeVoteModel.LIKE))

            // Then
            assertEquals(
                listOf(
                    EpisodeVoteRequestModel(
                        bookId = BookId.GEN,
                        episodeNumber = 1,
                        vote = EpisodeVoteModel.LIKE,
                        language = Language.ENGLISH,
                    ),
                ),
                savedVotes,
            )
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN a like on screen WHEN tapping like THEN clears the vote`() = viewModelStore.runTest {
        // Given
        prepareScenario(votes = mapOf(1 to EpisodeVoteModel.LIKE))

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnVoteClick(EpisodeVoteModel.LIKE))

        // Then
        assertEquals(listOf(null), savedVotes.map { request -> request.vote })
    }

    @Test
    fun `GIVEN signed out WHEN tapping like THEN keeps it for sign in and opens the login`() = viewModelStore.runTest {
        // Given
        prepareScenario(userId = null)

        // When
        viewModel.onEvent(EpisodePlayerUiEvent.OnVoteClick(EpisodeVoteModel.LIKE))

        // Then
        assertEquals(
            listOf<NavigationCommand>(NavigationCommand.Navigate(LoginNavRoute(notifyResultViaSnackbar = true))),
            commands,
        )
        assertTrue(savedVotes.isEmpty())
        assertEquals(listOf<EpisodeVoteModel?>(EpisodeVoteModel.LIKE), keptVotes)
    }

    @Test
    fun `GIVEN the episode playing WHEN pressing play pause THEN pauses it and tracks the pause and the shortcut`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING))

            // When
            pressShortcut(EpisodePlayerShortcut.PLAY_PAUSE)

            // Then
            assertEquals(1, controller.toggleCount)
            assertEquals(listOf("pause"), trackedControls())
            assertEquals(listOf("play_pause"), trackedShortcuts())
        }

    @Test
    fun `GIVEN the episode ended WHEN pressing play pause THEN plays it again as listen again does`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED))

            // When
            pressShortcut(EpisodePlayerShortcut.PLAY_PAUSE)

            // Then
            assertEquals(1, controller.toggleCount)
            assertEquals(listOf("replay"), trackedControls())
        }

    @Test
    fun `GIVEN the episode failed WHEN pressing play pause THEN tries again`() = viewModelStore.runTest {
        // Given
        prepareScenario(session = genesisSession(status = EpisodePlaybackStatusModel.UNAVAILABLE))

        // When
        pressShortcut(EpisodePlayerShortcut.PLAY_PAUSE)

        // Then
        assertEquals(1, controller.toggleCount)
        assertEquals(listOf("retry"), trackedControls())
    }

    @Test
    fun `GIVEN the first load with nothing on screen WHEN pressing play pause THEN leaves the player alone`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                session = genesisSession(
                    status = EpisodePlaybackStatusModel.PREPARING,
                    media = null,
                ),
            )

            // When
            pressShortcut(EpisodePlayerShortcut.PLAY_PAUSE)

            // Then
            assertEquals(0, controller.toggleCount)
            assertTrue(trackedControls().isEmpty())
        }

    @Test
    fun `GIVEN the episode 42 s in WHEN pressing the short skip twice THEN tracks each skip and the shortcut once`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(position = 42.seconds)

            // When
            repeat(2) { pressShortcut(EpisodePlayerShortcut.SKIP_FORWARD_SHORT) }

            // Then
            assertEquals(listOf(47.seconds, 47.seconds), controller.seekPositions)
            assertEquals(listOf("skip_forward", "skip_forward"), trackedControls())
            assertEquals(listOf("skip_forward_short"), trackedShortcuts())
        }

    @Test
    fun `GIVEN the episode 42 s in WHEN holding the long skip back THEN seeks on each repeat and tracks one skip`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(position = 42.seconds)

            // When
            pressShortcut(EpisodePlayerShortcut.SKIP_BACKWARD)
            repeat(2) { holdShortcut(EpisodePlayerShortcut.SKIP_BACKWARD) }

            // Then
            assertEquals(listOf(32.seconds, 32.seconds, 32.seconds), controller.seekPositions)
            assertEquals(listOf("skip_backward"), trackedControls())
            assertEquals(listOf("skip_backward"), trackedShortcuts())
        }

    @Test
    fun `GIVEN an episode of 600 s WHEN pressing two percent keys THEN seeks to each and counts the shortcut once`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            listOf(30, 90).forEach { percent ->
                viewModel.onEvent(EpisodePlayerUiEvent.OnShortcutPercentPress(percent))
            }

            // Then
            assertEquals(listOf(180.seconds, 540.seconds), controller.seekPositions)
            assertEquals(listOf("seek", "seek"), trackedControls())
            assertEquals(listOf("seek_to_percent"), trackedShortcuts())
        }

    @Test
    fun `GIVEN the normal speed WHEN pressing faster THEN plays at the next step and tracks it as a step`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            pressShortcut(EpisodePlayerShortcut.FASTER)

            // Then
            assertEquals(listOf(1.05f), controller.speeds)
            assertEquals(
                listOf(
                    mapOf(
                        "speed" to 1.05,
                        "source" to "step",
                    ),
                ),
                paramsOf(AnalyticsEventNames.EPISODE_PLAYER_SPEED_CHANGED),
            )
        }

    @Test
    fun `GIVEN the fastest speed WHEN pressing faster THEN keeps the speed`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        controller.state.value = controller.state.value.copy(speed = 2f)

        // When
        pressShortcut(EpisodePlayerShortcut.FASTER)

        // Then
        assertTrue(controller.speeds.isEmpty())
        assertTrue(paramsOf(AnalyticsEventNames.EPISODE_PLAYER_SPEED_CHANGED).isEmpty())
    }

    @Test
    fun `GIVEN a free user WHEN pressing next with a locked next episode THEN opens the paywall and starts nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isPro = false)

            // When
            pressShortcut(EpisodePlayerShortcut.NEXT_EPISODE)

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertEquals<List<NavigationCommand>>(
                listOf(NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES))),
                commands,
            )
            assertEquals(1, paramsOf(AnalyticsEventNames.EPISODE_PLAYER_NEXT_CLICKED).size)
        }

    @Test
    fun `GIVEN a Pro user WHEN pressing previous THEN plays the previous episode in place`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        pressShortcut(EpisodePlayerShortcut.PREVIOUS_EPISODE)

        // Then
        assertEquals(listOf(0), controller.startedRequests.map { request -> request.episode })
        assertEquals(1, paramsOf(AnalyticsEventNames.EPISODE_PLAYER_PREVIOUS_CLICKED).size)
    }

    @Test
    fun `GIVEN the theater mode off WHEN pressing its key THEN saves it on`() = viewModelStore.runTest {
        // Given
        prepareScenario(isTheaterModeEnabled = false)

        // When
        pressShortcut(EpisodePlayerShortcut.THEATER_MODE)

        // Then
        assertTrue(isTheaterModeSaved.value)
        assertTrue(loadedState().isTheaterModeEnabled)
    }

    @Test
    fun `GIVEN the transcript opened by its key WHEN pressing it again THEN closes the transcript`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            pressShortcut(EpisodePlayerShortcut.TRANSCRIPT)
            val wasOpen = loadedState().isTranscriptOpen

            // When
            pressShortcut(EpisodePlayerShortcut.TRANSCRIPT)

            // Then
            assertTrue(wasOpen)
            assertFalse(loadedState().isTranscriptOpen)
        }

    @Test
    fun `GIVEN the subtitles on WHEN pressing their key THEN turns them off`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        pressShortcut(EpisodePlayerShortcut.SUBTITLES)

        // Then
        assertFalse(loadedState().isSubtitlesEnabled)
    }

    @Test
    fun `GIVEN the player WHEN pressing the shortcuts list key THEN opens the shortcuts sheet`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            pressShortcut(EpisodePlayerShortcut.SHORTCUTS_LIST)

            // Then
            assertEquals(EpisodePlayerSheet.SHORTCUTS, loadedState().openSheet)
        }

    @Test
    fun `GIVEN the player WHEN pressing the full screen key THEN only counts the shortcut`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        val shown = loadedState()
        trackedEvents.clear()

        // When
        pressShortcut(EpisodePlayerShortcut.FULL_SCREEN)

        // Then
        assertEquals(
            listOf<Pair<String, Map<String, Any>>>(
                AnalyticsEventNames.EPISODE_PLAYER_SHORTCUT_USED to mapOf("shortcut" to "full_screen"),
            ),
            trackedEvents,
        )
        assertEquals(shown, loadedState())
    }

    @Test
    fun `GIVEN the subtitles on WHEN their key repeats THEN keeps them on and counts nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            holdShortcut(EpisodePlayerShortcut.SUBTITLES)

            // Then
            assertTrue(loadedState().isSubtitlesEnabled)
            assertTrue(trackedShortcuts().isEmpty())
        }

    @Test
    fun `GIVEN the episode stopped WHEN pressing play pause and a percent key THEN neither acts nor counts`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            controller.setSession(null)
            assertIs<EpisodePlayerUiState.Stopped>(viewModel.uiState.value)

            // When
            pressShortcut(EpisodePlayerShortcut.PLAY_PAUSE)
            viewModel.onEvent(EpisodePlayerUiEvent.OnShortcutPercentPress(percent = 50))

            // Then
            assertEquals(0, controller.toggleCount)
            assertTrue(controller.startedRequests.isEmpty())
            assertTrue(controller.seekPositions.isEmpty())
            assertTrue(trackedShortcuts().isEmpty())
        }

    @Test
    fun `GIVEN the shortcuts sheet WHEN clicking a key THEN shows the edit and tracks its start`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SHORTCUTS))

            // When
            viewModel.onEvent(fullScreenKeyClick)

            // Then
            assertEquals(
                EpisodePlayerShortcutEditUiModel(
                    shortcut = EpisodePlayerShortcut.FULL_SCREEN,
                    key = "f",
                    refusal = null,
                ),
                loadedState().shortcutEdit,
            )
            assertEquals(
                listOf<Map<String, Any>>(mapOf("shortcut" to "full_screen")),
                paramsOf(AnalyticsEventNames.EPISODE_PLAYER_SHORTCUT_EDIT_STARTED),
            )
        }

    @Test
    fun `GIVEN a key being changed WHEN pressing a free one THEN saves it and the state has the new key`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SHORTCUTS))
            viewModel.onEvent(fullScreenKeyClick)

            // When
            viewModel.onEvent(EpisodePlayerShortcutEditUiEvent.OnNewKeyPress("x"))

            // Then
            assertEquals(mapOf("full_screen" to listOf("x")), savedShortcutKeys.value)
            val state = loadedState()
            val fullScreen = state.shortcuts.single { model -> model.shortcut == EpisodePlayerShortcut.FULL_SCREEN }
            assertEquals(listOf("x"), fullScreen.keys)
            assertNull(state.shortcutEdit)
        }

    @Test
    fun `GIVEN a key being changed WHEN closing the sheet and opening it again THEN shows no edit`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SHORTCUTS))
            viewModel.onEvent(fullScreenKeyClick)

            // When
            viewModel.onEvent(EpisodePlayerUiEvent.OnSheetDismiss)
            viewModel.onEvent(EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SHORTCUTS))

            // Then
            assertEquals(EpisodePlayerSheet.SHORTCUTS, loadedState().openSheet)
            assertNull(loadedState().shortcutEdit)
        }

    private fun pressShortcut(shortcut: EpisodePlayerShortcut) {
        viewModel.onEvent(
            EpisodePlayerUiEvent.OnShortcutPress(
                shortcut = shortcut,
                isRepeat = false,
            ),
        )
    }

    private fun holdShortcut(shortcut: EpisodePlayerShortcut) {
        viewModel.onEvent(
            EpisodePlayerUiEvent.OnShortcutPress(
                shortcut = shortcut,
                isRepeat = true,
            ),
        )
    }

    private fun trackedShortcuts(): List<Any?> = paramsOf(AnalyticsEventNames.EPISODE_PLAYER_SHORTCUT_USED)
        .map { params -> params[AnalyticsParams.SHORTCUT] }

    private fun trackedControls(): List<Any?> = paramsOf(AnalyticsEventNames.EPISODE_PLAYER_CONTROL_CLICKED)
        .map { params -> params[AnalyticsParams.CONTROL] }

    private fun endOnScreen() {
        viewModel.onEvent(EpisodePlayerUiEvent.OnShownChange(isShown = true))
        controller.setSession(genesisSession(status = EpisodePlaybackStatusModel.FINISHED))
    }

    private fun loadedState(): EpisodePlayerUiState.Loaded = assertIs(viewModel.uiState.value)

    private fun downloadKey(
        episode: Int,
        language: Language,
    ): EpisodeDownloadKeyModel = EpisodeDownloadKeyModel(
        bookId = BookId.GEN,
        episode = episode,
        language = language,
    )

    private fun paramsOf(eventName: String): List<Map<String, Any>> = trackedEvents
        .filter { (name, _) -> name == eventName }
        .map { (_, params) -> params }

    private fun request(
        episode: Int,
        language: Language,
        title: String,
        seriesTitle: String,
        duration: Duration,
        startPosition: Duration?,
        media: EpisodeMediaModel? = null,
        shouldPlay: Boolean = true,
    ): EpisodePlaybackRequestModel = EpisodePlaybackRequestModel(
        bookId = BookId.GEN,
        episode = episode,
        language = language,
        title = title,
        seriesTitle = seriesTitle,
        duration = duration,
        startPosition = startPosition,
        media = media,
        shouldPlay = shouldPlay,
    )

    // Why: as the real controller does while it plays, the position moves and the session follows it.
    private fun TestScope.playOnTo(position: Duration) {
        controller.currentPosition = position
        controller.setSession(genesisSession(status = EpisodePlaybackStatusModel.PLAYING).copy(position = position))
        advanceTimeBy(1.seconds)
        runCurrent()
    }

    private fun genesisSession(
        status: EpisodePlaybackStatusModel = EpisodePlaybackStatusModel.PAUSED,
        language: Language = Language.ENGLISH,
        media: EpisodeMediaModel? = media(englishTimeline),
    ): EpisodePlaybackSessionModel = session(
        bookId = BookId.GEN,
        episode = 1,
        status = status,
        language = language,
        media = media,
    )

    private fun episodeSession(
        episode: Int,
        status: EpisodePlaybackStatusModel = EpisodePlaybackStatusModel.PAUSED,
    ): EpisodePlaybackSessionModel = session(
        bookId = BookId.GEN,
        episode = episode,
        status = status,
        media = media(englishTimeline),
    )

    @Test
    fun `GIVEN the player WHEN a download of its book fails THEN says the download failed`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        downloadEvents.emit(
            EpisodeDownloadEventModel.Failed(
                key = EpisodeDownloadKeyModel(
                    bookId = BookId.GEN,
                    episode = 1,
                    language = Language.ENGLISH,
                ),
                isNoStorage = true,
            ),
        )

        // Then
        assertEquals(listOf<EpisodePlayerUiAction>(EpisodePlayerUiAction.ShowDownloadFailure(true)), actions)
    }

    @Test
    fun `GIVEN the player WHEN a download of another book fails THEN says nothing`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        downloadEvents.emit(
            EpisodeDownloadEventModel.Failed(
                key = EpisodeDownloadKeyModel(
                    bookId = BookId.EXO,
                    episode = 1,
                    language = Language.ENGLISH,
                ),
                isNoStorage = false,
            ),
        )

        // Then
        assertTrue(actions.isEmpty())
    }

    private fun TestScope.prepareScenario(
        series: BookSeriesModel = genesis,
        session: EpisodePlaybackSessionModel? = genesisSession(),
        isPro: Boolean = true,
        userId: String? = "user-1",
        position: Duration = Duration.ZERO,
        portugueseMedia: EpisodeMediaResultModel = EpisodeMediaResultModel.Failed(EpisodeFailureModel.NOT_FOUND),
        isProUser: Flow<Boolean> = MutableStateFlow(isPro),
        savedState: SavedStateHandle = SavedStateHandle(),
        celebrated: Int? = null,
        isCelebrationSaved: Boolean = true,
        appLanguage: Language = Language.ENGLISH,
        downloads: EpisodeDownloadsModel = EpisodeDownloadsModel(
            isSupported = false,
            downloads = emptyList(),
            progressByKey = emptyMap(),
        ),
        isAutoPlayEnabled: Boolean = true,
        isAutoPlaySaveHanging: Boolean = false,
        isTheaterModeEnabled: Boolean = false,
        votes: Map<Int, EpisodeVoteModel?> = emptyMap(),
        stageChoices: EpisodeStageChoices = EpisodeStageChoices(),
    ) {
        bookSeries = MutableStateFlow(series)
        savedStateHandle = savedState
        seriesObservations = 0
        controller = FakeEpisodePlaybackController()
        controller.setSession(session)
        shownEpisodePlayers = ShownEpisodePlayers()
        celebratedCount = MutableStateFlow(celebrated)
        controller.currentPosition = position
        episodesRepository = FakeEpisodesRepository(emptyMap())
        episodesRepository.mediaResults[Language.PORTUGUESE_BRAZIL] = portugueseMedia
        commands = mutableListOf()
        trackedEvents = mutableListOf()
        states = mutableListOf()
        downloadEvents = MutableSharedFlow()
        isAutoPlaySaved = MutableStateFlow(isAutoPlayEnabled)
        isTheaterModeSaved = MutableStateFlow(isTheaterModeEnabled)
        savedShortcutKeys = MutableStateFlow(emptyMap())
        actions = mutableListOf()
        startedDownloads = mutableListOf()
        cancelledDownloads = mutableListOf()
        deletedDownloads = mutableListOf()
        listenedMarks = mutableListOf()
        notListenedMarks = mutableListOf()
        authenticatedUserId = MutableStateFlow(userId)
        episodeVotes = MutableStateFlow(votes)
        savedVotes = mutableListOf()
        val navigator = Navigator()
        val trackEvent = TrackEvent { name, params -> trackedEvents += name to params }
        val resolver = TimelineResolver()
        val languagePicker = EpisodeLanguagePicker()
        val accessGate = EpisodeAccessGate(
            getAuthenticatedUserId = { userId },
            navigator = navigator,
            trackEvent = trackEvent,
        )
        backgroundScope.launch { navigator.commands.collect { command -> commands += command } }
        viewModel = viewModelStore.create(EpisodePlayerViewModel::class) {
            EpisodePlayerViewModel(
                route = route,
                playbackController = controller,
                lineSeeker = EpisodePlayerLineSeeker(
                    playbackController = controller,
                    timelineResolver = resolver,
                ),
                languageSwitcher = EpisodePlayerLanguageSwitcher(
                    playbackController = controller,
                    timelineResolver = resolver,
                    episodesRepository = episodesRepository,
                ),
                seriesActions = EpisodePlayerSeriesActions(
                    languagePicker = languagePicker,
                    downloadActions = EpisodeDownloadActions(
                        accessGate = accessGate,
                        startEpisodeDownload = { key -> startedDownloads.add(key) },
                        cancelEpisodeDownload = { key -> cancelledDownloads += key },
                        deleteEpisodeDownload = { key -> deletedDownloads += key },
                        deleteAllEpisodeDownloads = { emptyList() },
                        trackEvent = trackEvent,
                    ),
                    listenedActions = EpisodeListenedActions(
                        markEpisodeListened = { bookId, episode, language ->
                            listenedMarks += Triple(
                                first = bookId,
                                second = episode,
                                third = language,
                            )
                        },
                        markEpisodeNotListened = { bookId, episode -> notListenedMarks += bookId to episode },
                        trackEvent = trackEvent,
                    ),
                    playbackController = controller,
                ),
                accessGate = accessGate,
                playbackStarter = EpisodePlaybackStarter(
                    playbackController = controller,
                    languagePicker = languagePicker,
                    isPlayerScreenAvailable = { true },
                    trackEvent = trackEvent,
                ),
                referenceOpener = EpisodePlayerReferenceOpener(
                    referenceRouteFinder = EpisodeReferenceRouteFinder(
                        findScripturePassages = FindScripturePassagesUseCase(),
                        booksRepository = FakeBooksRepository(
                            listOf(
                                book(
                                    bookId = BookId.GEN,
                                    chapterCount = 50,
                                ),
                            ),
                        ),
                    ),
                    navigator = navigator,
                    trackEvent = trackEvent,
                ),
                navigator = navigator,
                savedStateHandle = savedStateHandle,
                shownEpisodePlayers = shownEpisodePlayers,
                celebration = EpisodePlayerCelebration(
                    celebrator = SeriesCompletionCelebrator(
                        shownCelebrations = ShownSeriesCelebrations(),
                        observeCelebratedEpisodeCount = { celebratedCount },
                        markSeriesCelebrated = { _, episodeCount ->
                            if (isCelebrationSaved) celebratedCount.value = episodeCount
                        },
                        trackEvent = trackEvent,
                    ),
                    progressSummarizer = SeriesProgressSummarizer(),
                    applicationScope = ApplicationScope(CoroutineScope(testDispatcher)),
                ),
                uiStateMapper = EpisodePlayerUiStateMapper(
                    timelineResolver = resolver,
                    languagePicker = languagePicker,
                    rowMapper = EpisodeRowMapper(languagePicker),
                    progressSummarizer = SeriesProgressSummarizer(),
                    shareLinkBuilder = EpisodeShareLinkBuilder { bookId -> bookId.name.lowercase() },
                ),
                linkShareFeedback = EpisodeLinkShareFeedback(AppSnackbarController()),
                savedSettings = EpisodePlayerSavedSettings(
                    stageChoices = stageChoices,
                    observeEpisodeAutoPlayEnabled = { isAutoPlaySaved },
                    setEpisodeAutoPlayEnabled = { isEnabled ->
                        if (isAutoPlaySaveHanging) awaitCancellation()
                        isAutoPlaySaved.value = isEnabled
                    },
                    observeEpisodeTheaterModeEnabled = { isTheaterModeSaved },
                    setEpisodeTheaterModeEnabled = { isEnabled -> isTheaterModeSaved.value = isEnabled },
                    shortcutEditor = EpisodePlayerShortcutEditor(
                        observeEpisodeShortcutKeys = { savedShortcutKeys },
                        setEpisodeShortcutKeys = { keys -> savedShortcutKeys.value = keys },
                        keysResolver = EpisodePlayerShortcutKeysResolver(hasOwnVolume = true),
                        trackEvent = trackEvent,
                    ),
                ),
                voteActions = EpisodePlayerVoteActions(
                    observeEpisodeVote = { bookId, episode ->
                        episodeVotes
                            .map { votes -> votes[episode].takeIf { bookId == BookId.GEN } }
                            .distinctUntilChanged()
                    },
                    setEpisodeVote = { bookId, episode, vote, language ->
                        savedVotes += EpisodeVoteRequestModel(
                            bookId = bookId,
                            episodeNumber = episode,
                            vote = vote,
                            language = language,
                        )
                        true
                    },
                    keepEpisodeVoteForSignIn = { _, _, vote, _ -> keptVotes += vote },
                    getAuthenticatedUserId = { authenticatedUserId.value },
                    awaitSessionRestored = {},
                    isSignedOut = { authenticatedUserId.value == null },
                    navigator = navigator,
                    appSnackbarController = AppSnackbarController(),
                    trackEvent = trackEvent,
                ),
                trackEvent = trackEvent,
                observeBookSeries = {
                    seriesObservations++
                    bookSeries
                },
                localeObserver = EpisodeLocaleObserver(
                    getAppLanguageFlow = { MutableStateFlow(appLanguage) },
                    loadEpisodeBookNames = { mapOf(BookId.GEN to "Genesis") },
                ),
                observeIsProUser = { isProUser },
                observeEpisodeDownloads = { MutableStateFlow(downloads) },
                observeEpisodeDownloadEvents = { downloadEvents },
            )
        }
        backgroundScope.launch { viewModel.uiState.collect { state -> states += state } }
        backgroundScope.launch { viewModel.uiAction.collect { action -> actions += action } }
    }
}
