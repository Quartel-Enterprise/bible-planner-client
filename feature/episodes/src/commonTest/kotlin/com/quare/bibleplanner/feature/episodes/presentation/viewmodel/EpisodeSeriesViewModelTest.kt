package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.EpisodeSeriesNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.FakeEpisodePlaybackController
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.episode
import com.quare.bibleplanner.feature.episodes.part
import com.quare.bibleplanner.feature.episodes.presentation.helper.ContinueEpisodeSelector
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeAccessGate
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLanguagePicker
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLocaleObserver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePartGrouper
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackFailureWatcher
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackRequester
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackStarter
import com.quare.bibleplanner.feature.episodes.presentation.helper.SeriesProgressSummarizer
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodeRowMapper
import com.quare.bibleplanner.feature.episodes.presentation.model.ContinueEpisodeKind
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePartTitleModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePartUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowPlayback
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.SeriesContinueUiModel
import com.quare.bibleplanner.feature.episodes.progress
import com.quare.bibleplanner.feature.episodes.seriesProgress
import com.quare.bibleplanner.feature.episodes.session
import com.quare.bibleplanner.ui.testing.viewmodel.ViewModelTestStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodeSeriesViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val viewModelStore = ViewModelTestStore(testDispatcher)
    private val route = EpisodeSeriesNavRoute(BookId.GEN.name)
    private val genesis = seriesProgress(
        bookId = BookId.GEN,
        episodes = listOf(
            episode(
                number = 0,
                chapters = emptyList(),
            ),
            episode(
                number = 1,
                chapters = listOf(1, 2),
            ),
            episode(
                number = 2,
                chapters = listOf(3),
            ),
        ),
        progress = listOf(
            progress(
                episode = 0,
                isFinished = true,
                updatedAtEpochMillis = 5,
            ),
            progress(
                episode = 1,
                positionSeconds = 150.0,
                updatedAtEpochMillis = 10,
            ),
        ),
        parts = listOf(
            part(
                title = "A criacao",
                firstEpisode = 1,
                lastEpisode = 2,
            ),
        ),
    )
    private val loadedGenesis = BookSeriesModel.Loaded(genesis)
    private lateinit var viewModel: EpisodeSeriesViewModel
    private lateinit var bookSeries: MutableStateFlow<BookSeriesModel>
    private lateinit var isProUser: MutableStateFlow<Boolean>
    private lateinit var controller: FakeEpisodePlaybackController
    private lateinit var commands: MutableList<NavigationCommand>
    private lateinit var actions: MutableList<EpisodeSeriesUiAction>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var observedBookIds: MutableList<BookId>

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN the series loading WHEN opening it THEN shows Loading`() = viewModelStore.runTest {
        // Given
        val series = BookSeriesModel.Loading
        prepareScenario(series = series)

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(EpisodeSeriesUiState.Loading, state)
        assertEquals(listOf(BookId.GEN), observedBookIds)
    }

    @Test
    fun `GIVEN the series not published WHEN opening it THEN shows NotPublished`() = viewModelStore.runTest {
        // Given
        val series = BookSeriesModel.NotPublished
        prepareScenario(series = series)

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(EpisodeSeriesUiState.NotPublished, state)
    }

    @Test
    fun `GIVEN the series failing WHEN opening it THEN shows Failed`() = viewModelStore.runTest {
        // Given
        val series = BookSeriesModel.Failed
        prepareScenario(series = series)

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(EpisodeSeriesUiState.Failed, state)
    }

    @Test
    fun `GIVEN a loaded series WHEN opening it THEN shows the summary the continue action and the parts`() =
        viewModelStore.runTest {
            // Given
            val series = loadedGenesis
            prepareScenario(series = series)

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(
                EpisodeSeriesUiState.Loaded(
                    bookId = BookId.GEN,
                    bookName = "Genesis",
                    listenedCount = 1,
                    episodeCount = 3,
                    percent = 33,
                    continueAction = SeriesContinueUiModel(
                        episodeNumber = 1,
                        kind = ContinueEpisodeKind.CONTINUE,
                    ),
                    parts = listOf(
                        EpisodePartUiModel(
                            title = EpisodePartTitleModel.Introduction,
                            rows = listOf(
                                EpisodeRowUiModel(
                                    number = 0,
                                    title = "Episode 0",
                                    firstChapter = null,
                                    lastChapter = null,
                                    durationMinutes = 10,
                                    progressPercent = 100,
                                    isFinished = true,
                                    isLocked = false,
                                    playback = EpisodeRowPlayback.NONE,
                                ),
                            ),
                        ),
                        EpisodePartUiModel(
                            title = EpisodePartTitleModel.Range(
                                firstEpisode = 1,
                                lastEpisode = 2,
                            ),
                            rows = listOf(
                                EpisodeRowUiModel(
                                    number = 1,
                                    title = "Episode 1",
                                    firstChapter = 1,
                                    lastChapter = 2,
                                    durationMinutes = 10,
                                    progressPercent = 25,
                                    isFinished = false,
                                    isLocked = true,
                                    playback = EpisodeRowPlayback.NONE,
                                ),
                                EpisodeRowUiModel(
                                    number = 2,
                                    title = "Episode 2",
                                    firstChapter = 3,
                                    lastChapter = 3,
                                    durationMinutes = 10,
                                    progressPercent = 0,
                                    isFinished = false,
                                    isLocked = true,
                                    playback = EpisodeRowPlayback.NONE,
                                ),
                            ),
                        ),
                    ),
                ),
                state,
            )
        }

    @Test
    fun `GIVEN a loaded series WHEN one of its episodes starts playing THEN shows the row playing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)

            // When
            controller.setSession(
                session(
                    bookId = BookId.GEN,
                    episode = 2,
                    status = EpisodePlaybackStatusModel.PLAYING,
                ),
            )

            // Then
            assertEquals(EpisodeRowPlayback.PLAYING, findRow(2).playback)
        }

    @Test
    fun `GIVEN a loaded series WHEN the user becomes Pro THEN unlocks every row`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = loadedGenesis)

        // When
        isProUser.value = true

        // Then
        assertTrue(getLoadedState().parts.flatMap(EpisodePartUiModel::rows).none(EpisodeRowUiModel::isLocked))
    }

    @Test
    fun `GIVEN the free introduction WHEN clicking it THEN tracks the click and plays it`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = loadedGenesis)

        // When
        viewModel.onEvent(EpisodeSeriesUiEvent.OnEpisodeClick(0))

        // Then
        assertEquals(0, controller.startedRequests.single().episode)
        assertEquals(
            listOf(
                "episode_clicked" to mapOf<String, Any>(
                    "book_id" to "gen",
                    "episode_number" to 0,
                    "is_locked" to false,
                    "source" to "episode_series",
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN a locked episode WHEN clicking it THEN tracks the lock and opens the paywall without playing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)

            // When
            viewModel.onEvent(EpisodeSeriesUiEvent.OnEpisodeClick(2))

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertEquals(
                listOf<NavigationCommand>(NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES))),
                commands,
            )
            assertEquals(
                listOf(
                    "episode_clicked" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 2,
                        "is_locked" to true,
                        "source" to "episode_series",
                    ),
                    "episode_locked" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 2,
                        "reason" to "not_pro",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the episode playing WHEN clicking it THEN pauses it and tracks the toggle`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = loadedGenesis)
        controller.setSession(
            session(
                bookId = BookId.GEN,
                episode = 0,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
        )

        // When
        viewModel.onEvent(EpisodeSeriesUiEvent.OnEpisodeClick(0))

        // Then
        assertEquals(1, controller.toggleCount)
        assertTrue(controller.startedRequests.isEmpty())
        assertEquals(
            listOf("episode_clicked", "episode_playback_toggled"),
            trackedEvents.map { (name, _) -> name },
        )
    }

    @Test
    fun `GIVEN a loaded series WHEN clicking an episode it does not have THEN does nothing`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = loadedGenesis)

        // When
        viewModel.onEvent(EpisodeSeriesUiEvent.OnEpisodeClick(42))

        // Then
        assertTrue(trackedEvents.isEmpty())
        assertTrue(controller.startedRequests.isEmpty())
    }

    @Test
    fun `GIVEN the series loading WHEN clicking an episode or continue THEN does nothing`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = BookSeriesModel.Loading)

        // When
        viewModel.onEvent(EpisodeSeriesUiEvent.OnEpisodeClick(0))
        viewModel.onEvent(EpisodeSeriesUiEvent.OnContinueClick)

        // Then
        assertTrue(trackedEvents.isEmpty())
        assertTrue(controller.startedRequests.isEmpty())
    }

    @Test
    fun `GIVEN a Pro user WHEN clicking continue THEN tracks it from the series and plays the episode`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = loadedGenesis,
                isPro = true,
            )

            // When
            viewModel.onEvent(EpisodeSeriesUiEvent.OnContinueClick)

            // Then
            assertEquals(1, controller.startedRequests.single().episode)
            assertEquals(
                listOf(
                    "episode_series_continue_clicked" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 1,
                        "source" to "episode_series",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the series WHEN clicking back THEN tracks it and navigates back`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = loadedGenesis)

        // When
        viewModel.onEvent(EpisodeSeriesUiEvent.OnBackClick)

        // Then
        assertEquals(listOf<NavigationCommand>(NavigationCommand.NavigateBack), commands)
        assertEquals(
            listOf(
                "episode_series_back_clicked" to mapOf<String, Any>(
                    "book_id" to "gen",
                    "is_beside_list" to false,
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN the series beside the list WHEN clicking close THEN tracks it and closes this route`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)

            // When
            viewModel.onEvent(EpisodeSeriesUiEvent.OnCloseClick)

            // Then
            assertEquals(listOf<NavigationCommand>(NavigationCommand.NavigateBackFrom(route)), commands)
            assertEquals(
                listOf(
                    "episode_series_back_clicked" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "is_beside_list" to true,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the series failed WHEN clicking retry THEN fetches the series again`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = BookSeriesModel.Failed)

        // When
        viewModel.onEvent(EpisodeSeriesUiEvent.OnRetryClick)

        // Then
        assertEquals(listOf(BookId.GEN, BookId.GEN), observedBookIds)
        assertEquals(
            listOf("episodes_retry_clicked" to mapOf<String, Any>("screen" to "episode_series")),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN an episode started here WHEN it fails with no connection THEN shows the playback failure once`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)
            viewModel.onEvent(EpisodeSeriesUiEvent.OnEpisodeClick(0))

            // When
            controller.setSession(
                session(
                    bookId = BookId.GEN,
                    episode = 0,
                    status = EpisodePlaybackStatusModel.UNAVAILABLE,
                    failure = EpisodeFailureModel.NO_CONNECTION,
                ),
            )
            controller.setSession(
                session(
                    bookId = BookId.GEN,
                    episode = 0,
                    status = EpisodePlaybackStatusModel.UNAVAILABLE,
                    failure = EpisodeFailureModel.NO_CONNECTION,
                    position = 1.seconds,
                ),
            )

            // Then
            assertEquals(listOf<EpisodeSeriesUiAction>(EpisodeSeriesUiAction.ShowPlaybackFailure), actions)
        }

    @Test
    fun `GIVEN an episode started here WHEN it turns out unavailable THEN shows the playback failure`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)
            viewModel.onEvent(EpisodeSeriesUiEvent.OnEpisodeClick(0))

            // When
            controller.setSession(
                session(
                    bookId = BookId.GEN,
                    episode = 0,
                    status = EpisodePlaybackStatusModel.UNAVAILABLE,
                    failure = EpisodeFailureModel.UNAVAILABLE,
                ),
            )

            // Then
            assertEquals(listOf<EpisodeSeriesUiAction>(EpisodeSeriesUiAction.ShowPlaybackFailure), actions)
        }

    @Test
    fun `GIVEN an episode continued here WHEN it fails with no connection THEN shows the playback failure`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = loadedGenesis,
                isPro = true,
            )
            viewModel.onEvent(EpisodeSeriesUiEvent.OnContinueClick)

            // When
            controller.setSession(
                session(
                    bookId = BookId.GEN,
                    episode = 1,
                    status = EpisodePlaybackStatusModel.UNAVAILABLE,
                    failure = EpisodeFailureModel.NO_CONNECTION,
                ),
            )

            // Then
            assertEquals(listOf<EpisodeSeriesUiAction>(EpisodeSeriesUiAction.ShowPlaybackFailure), actions)
        }

    @Test
    fun `GIVEN an episode started here WHEN it fails for another reason THEN shows no playback failure`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)
            viewModel.onEvent(EpisodeSeriesUiEvent.OnEpisodeClick(0))

            // When
            controller.setSession(
                session(
                    bookId = BookId.GEN,
                    episode = 0,
                    status = EpisodePlaybackStatusModel.UNAVAILABLE,
                    failure = EpisodeFailureModel.LOGIN_REQUIRED,
                ),
            )

            // Then
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN an episode started elsewhere WHEN it fails with no connection THEN shows no playback failure`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)

            // When
            controller.setSession(
                session(
                    bookId = BookId.GEN,
                    episode = 0,
                    status = EpisodePlaybackStatusModel.UNAVAILABLE,
                    failure = EpisodeFailureModel.NO_CONNECTION,
                ),
            )

            // Then
            assertTrue(actions.isEmpty())
        }

    @Test
    fun `GIVEN an episode playing that was started elsewhere WHEN toggling it here and it fails THEN shows nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)
            controller.setSession(
                session(
                    bookId = BookId.GEN,
                    episode = 0,
                    status = EpisodePlaybackStatusModel.PLAYING,
                ),
            )
            viewModel.onEvent(EpisodeSeriesUiEvent.OnEpisodeClick(0))

            // When
            controller.setSession(
                session(
                    bookId = BookId.GEN,
                    episode = 0,
                    status = EpisodePlaybackStatusModel.UNAVAILABLE,
                    failure = EpisodeFailureModel.NO_CONNECTION,
                ),
            )

            // Then
            assertTrue(actions.isEmpty())
        }

    private fun getLoadedState(): EpisodeSeriesUiState.Loaded = viewModel.uiState.value as EpisodeSeriesUiState.Loaded

    private fun findRow(number: Int): EpisodeRowUiModel = getLoadedState()
        .parts
        .flatMap(EpisodePartUiModel::rows)
        .single { row -> row.number == number }

    private fun TestScope.prepareScenario(
        series: BookSeriesModel,
        isPro: Boolean = false,
    ) {
        bookSeries = MutableStateFlow(series)
        isProUser = MutableStateFlow(isPro)
        controller = FakeEpisodePlaybackController()
        commands = mutableListOf()
        actions = mutableListOf()
        trackedEvents = mutableListOf()
        observedBookIds = mutableListOf()
        val navigator = Navigator()
        val trackEvent = TrackEvent { name, params -> trackedEvents += name to params }
        val languagePicker = EpisodeLanguagePicker()
        val continueSelector = ContinueEpisodeSelector()
        backgroundScope.launch { navigator.commands.collect { command -> commands += command } }
        viewModel = viewModelStore.create(EpisodeSeriesViewModel::class) {
            EpisodeSeriesViewModel(
                route = route,
                progressSummarizer = SeriesProgressSummarizer(),
                continueSelector = continueSelector,
                partGrouper = EpisodePartGrouper(),
                rowMapper = EpisodeRowMapper(languagePicker),
                playbackRequester = EpisodePlaybackRequester(
                    accessGate = EpisodeAccessGate(
                        getAuthenticatedUserId = { "user-1" },
                        navigator = navigator,
                        trackEvent = trackEvent,
                    ),
                    playbackStarter = EpisodePlaybackStarter(
                        playbackController = controller,
                        languagePicker = languagePicker,
                        trackEvent = trackEvent,
                    ),
                    continueSelector = continueSelector,
                    trackEvent = trackEvent,
                ),
                failureWatcher = EpisodePlaybackFailureWatcher(controller),
                navigator = navigator,
                trackEvent = trackEvent,
                observeBookSeries = { bookId ->
                    observedBookIds += bookId
                    bookSeries
                },
                localeObserver = EpisodeLocaleObserver(
                    getAppLanguageFlow = { MutableStateFlow(Language.ENGLISH) },
                    loadEpisodeBookNames = { mapOf(BookId.GEN to "Genesis") },
                ),
                observeIsProUser = { isProUser },
                playbackController = controller,
            )
        }
        backgroundScope.launch { viewModel.uiAction.collect { action -> actions += action } }
    }
}
