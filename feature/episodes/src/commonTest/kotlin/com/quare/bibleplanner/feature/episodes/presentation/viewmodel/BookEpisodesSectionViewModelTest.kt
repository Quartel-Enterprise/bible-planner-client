package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackStarter
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.testing.FakeEpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.testing.session
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.resolver.ContinueEpisodeSelector
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.domain.resolver.SeriesProgressSummarizer
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.illustratedEpisode
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.episodes.testing.thumbnailUrl
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.EpisodeSeriesNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.presentation.testing.ViewModelTestStore
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeAccessGate
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLocaleObserver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackFailureWatcher
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackRequester
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.SeriesContinueUiModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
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
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
internal class BookEpisodesSectionViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val viewModelStore = ViewModelTestStore(testDispatcher)
    private val areCoverAnimationsEnabled = MutableStateFlow(false)
    private val genesis = seriesProgress(
        bookId = BookId.GEN,
        episodes = listOf(episode(0), episode(1), episode(2), episode(3)),
        progress = listOf(
            progress(
                episode = 0,
                isFinished = true,
            ),
        ),
    )
    private val loadedGenesis = BookSeriesModel.Loaded(genesis)
    private val illustratedGenesis = BookSeriesModel.Loaded(
        seriesProgress(
            bookId = BookId.GEN,
            episodes = listOf(illustratedEpisode(0), illustratedEpisode(1)),
        ),
    )
    private lateinit var viewModel: BookEpisodesSectionViewModel
    private lateinit var bookSeries: MutableStateFlow<BookSeriesModel>
    private lateinit var controller: FakeEpisodePlaybackController
    private lateinit var commands: MutableList<NavigationCommand>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var observedBookIds: MutableList<BookId>
    private lateinit var actions: MutableList<BookEpisodesSectionUiAction>
    private lateinit var appLanguage: MutableStateFlow<Language>

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN episodes unavailable WHEN opening the book THEN hides the section without fetching`() =
        viewModelStore.runTest {
            // Given
            val isAvailable = false
            prepareScenario(isAvailable = isAvailable)

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(BookEpisodesSectionUiState.Hidden, state)
            assertTrue(observedBookIds.isEmpty())
        }

    @Test
    fun `GIVEN nothing known of the series yet WHEN opening the book THEN shows Loading from the first state`() =
        viewModelStore.runTest {
            // Given
            val seriesFlow = MutableSharedFlow<BookSeriesModel>()
            prepareScenario(seriesFlow = seriesFlow)

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(BookEpisodesSectionUiState.Loading, state)
        }

    @Test
    fun `GIVEN the store never saying who is Pro WHEN the series loads THEN shows it without waiting`() =
        viewModelStore.runTest {
            // Given
            val isProFlow = MutableSharedFlow<Boolean>()
            prepareScenario(
                series = loadedGenesis,
                isProFlow = isProFlow,
            )

            // When
            val state = viewModel.uiState.value

            // Then
            assertIs<BookEpisodesSectionUiState.Loaded>(state)
        }

    @Test
    fun `GIVEN the store not saying who is Pro WHEN clicking continue THEN counts the click and waits on the button`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = loadedGenesis,
                isProFlow = MutableSharedFlow(),
            )

            // When
            viewModel.onEvent(BookEpisodesSectionUiEvent.OnContinueClick)
            advanceTimeBy(1.minutes)

            // Then
            assertTrue(assertIs<BookEpisodesSectionUiState.Loaded>(viewModel.uiState.value).isContinueLoading)
            assertEquals(listOf("episode_series_continue_clicked"), trackedEvents.map { (name, _) -> name })
            assertTrue(controller.startedRequests.isEmpty())
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN the store slow to answer WHEN tapping continue twice THEN plays the episode once`() =
        viewModelStore.runTest {
            // Given
            val isProFlow = MutableSharedFlow<Boolean>()
            prepareScenario(isProFlow = isProFlow)

            // When
            viewModel.onEvent(BookEpisodesSectionUiEvent.OnContinueClick)
            viewModel.onEvent(BookEpisodesSectionUiEvent.OnContinueClick)
            isProFlow.emit(true)
            runCurrent()

            // Then
            assertEquals(1, controller.startedRequests.size)
        }

    @Test
    fun `GIVEN a tap waiting for the store WHEN it says Pro a minute later THEN plays the episode and stops waiting`() =
        viewModelStore.runTest {
            // Given
            val isProFlow = MutableSharedFlow<Boolean>()
            prepareScenario(isProFlow = isProFlow)
            viewModel.onEvent(BookEpisodesSectionUiEvent.OnContinueClick)
            advanceTimeBy(1.minutes)

            // When
            isProFlow.emit(true)
            runCurrent()

            // Then
            assertEquals(1, controller.startedRequests.single().episode)
            assertTrue(commands.isEmpty())
            assertFalse(assertIs<BookEpisodesSectionUiState.Loaded>(viewModel.uiState.value).isContinueLoading)
        }

    @Test
    fun `GIVEN a tap waiting for the store WHEN it says free THEN opens the paywall and stops waiting`() =
        viewModelStore.runTest {
            // Given
            val isProFlow = MutableSharedFlow<Boolean>()
            prepareScenario(isProFlow = isProFlow)
            viewModel.onEvent(BookEpisodesSectionUiEvent.OnContinueClick)

            // When
            isProFlow.emit(false)
            runCurrent()

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertEquals(
                listOf<NavigationCommand>(NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES))),
                commands,
            )
            assertFalse(assertIs<BookEpisodesSectionUiState.Loaded>(viewModel.uiState.value).isContinueLoading)
        }

    @Test
    fun `GIVEN the store never saying who is Pro WHEN continuing the free introduction THEN plays it at once`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = illustratedGenesis,
                isProFlow = MutableSharedFlow(),
            )

            // When
            viewModel.onEvent(BookEpisodesSectionUiEvent.OnContinueClick)
            runCurrent()

            // Then
            assertEquals(0, controller.startedRequests.single().episode)
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN a free user with the book open WHEN continuing after buying Pro THEN plays the episode`() =
        viewModelStore.runTest {
            // Given
            val isProFlow = MutableStateFlow(false)
            prepareScenario(isProFlow = isProFlow)
            isProFlow.value = true

            // When
            viewModel.onEvent(BookEpisodesSectionUiEvent.OnContinueClick)

            // Then
            assertEquals(1, controller.startedRequests.single().episode)
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN nothing known of the series yet WHEN the load fails THEN hides the section`() = viewModelStore.runTest {
        // Given
        val seriesFlow = MutableSharedFlow<BookSeriesModel>()
        prepareScenario(seriesFlow = seriesFlow)

        // When
        seriesFlow.emit(BookSeriesModel.Failed(EpisodeFailureModel.NO_CONNECTION))
        runCurrent()

        // Then
        assertEquals(BookEpisodesSectionUiState.Hidden, viewModel.uiState.value)
    }

    @Test
    fun `GIVEN a saved coming soon on show WHEN the published series comes THEN shows the series`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = BookSeriesModel.NotPublished)

            // When
            bookSeries.value = loadedGenesis

            // Then
            val state = assertIs<BookEpisodesSectionUiState.Loaded>(viewModel.uiState.value)
            assertEquals(4, state.episodeCount)
        }

    @Test
    fun `GIVEN the series loading WHEN opening the book THEN shows Loading`() = viewModelStore.runTest {
        // Given
        val series = BookSeriesModel.Loading
        prepareScenario(series = series)

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(BookEpisodesSectionUiState.Loading, state)
        assertEquals(listOf(BookId.GEN), observedBookIds)
    }

    @Test
    fun `GIVEN a loaded series WHEN opening the book THEN shows its progress and the continue action`() =
        viewModelStore.runTest {
            // Given
            val series = loadedGenesis
            prepareScenario(series = series)

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(
                BookEpisodesSectionUiState.Loaded(
                    bookId = BookId.GEN,
                    coverUrl = null,
                    areCoverAnimationsEnabled = false,
                    episodeCount = 4,
                    listenedCount = 1,
                    percent = 25,
                    isCompleted = false,
                    continueAction = SeriesContinueUiModel(
                        episodeNumber = 1,
                        kind = ContinueEpisodeKind.START,
                    ),
                    isContinueLoading = false,
                ),
                state,
            )
        }

    @Test
    fun `GIVEN the series not published WHEN opening the book THEN says it is coming soon`() = viewModelStore.runTest {
        // Given
        val series = BookSeriesModel.NotPublished
        prepareScenario(series = series)

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(BookEpisodesSectionUiState.ComingSoon, state)
    }

    @Test
    fun `GIVEN the series failing WHEN opening the book THEN hides the section`() = viewModelStore.runTest {
        // Given
        val series = BookSeriesModel.Failed(EpisodeFailureModel.UNAVAILABLE)
        prepareScenario(series = series)

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(BookEpisodesSectionUiState.Hidden, state)
    }

    @Test
    fun `GIVEN a shown section WHEN an episode is finished THEN updates the progress`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = loadedGenesis)

        // When
        bookSeries.value = BookSeriesModel.Loaded(
            genesis.copy(
                progress = listOf(
                    progress(
                        episode = 0,
                        isFinished = true,
                    ),
                    progress(
                        episode = 1,
                        isFinished = true,
                    ),
                ),
            ),
        )

        // Then
        val state = viewModel.uiState.value as BookEpisodesSectionUiState.Loaded
        assertEquals(2, state.listenedCount)
        assertEquals(50, state.percent)
    }

    @Test
    fun `GIVEN a shown section WHEN the last episode is finished in any language THEN shows the series completed`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)

            // When
            bookSeries.value = BookSeriesModel.Loaded(
                genesis.copy(
                    progress = listOf(0, 1, 2, 3).map { number ->
                        progress(
                            episode = number,
                            language = if (number == 3) Language.PORTUGUESE_BRAZIL else Language.ENGLISH,
                            isFinished = true,
                        )
                    },
                ),
            )

            // Then
            val state = viewModel.uiState.value as BookEpisodesSectionUiState.Loaded
            assertTrue(state.isCompleted)
            assertEquals(100, state.percent)
        }

    @Test
    fun `GIVEN a shown section WHEN clicking the card THEN tracks the click and opens the series`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)

            // When
            viewModel.onEvent(BookEpisodesSectionUiEvent.OnCardClick)

            // Then
            assertEquals(
                listOf<NavigationCommand>(NavigationCommand.Navigate(EpisodeSeriesNavRoute("GEN"))),
                commands,
            )
            assertEquals(
                listOf(
                    "episode_series_clicked" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "source" to "book_details",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a Pro user WHEN clicking continue THEN tracks it from the book and plays the episode`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = loadedGenesis,
                isPro = true,
            )

            // When
            viewModel.onEvent(BookEpisodesSectionUiEvent.OnContinueClick)

            // Then
            assertEquals(1, controller.startedRequests.single().episode)
            assertEquals(
                listOf(
                    "episode_series_continue_clicked" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 1,
                        "source" to "book_details",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN an episode continued here WHEN it fails with no connection THEN shows the playback failure`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = loadedGenesis,
                isPro = true,
            )
            viewModel.onEvent(BookEpisodesSectionUiEvent.OnContinueClick)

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
            assertEquals(
                listOf<BookEpisodesSectionUiAction>(BookEpisodesSectionUiAction.ShowPlaybackFailure),
                actions,
            )
        }

    @Test
    fun `GIVEN a free user WHEN clicking continue on a Pro episode THEN opens the paywall without playing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = loadedGenesis)

            // When
            viewModel.onEvent(BookEpisodesSectionUiEvent.OnContinueClick)

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertEquals(
                listOf<NavigationCommand>(NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES))),
                commands,
            )
        }

    @Test
    fun `GIVEN a hidden section WHEN clicking continue THEN does nothing`() = viewModelStore.runTest {
        // Given
        prepareScenario(isAvailable = false)

        // When
        viewModel.onEvent(BookEpisodesSectionUiEvent.OnContinueClick)

        // Then
        assertTrue(trackedEvents.isEmpty())
        assertTrue(controller.startedRequests.isEmpty())
    }

    @Test
    fun `GIVEN the series loading WHEN clicking continue THEN does nothing`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = BookSeriesModel.Loading)

        // When
        viewModel.onEvent(BookEpisodesSectionUiEvent.OnContinueClick)

        // Then
        assertTrue(trackedEvents.isEmpty())
        assertTrue(controller.startedRequests.isEmpty())
    }

    @Test
    fun `GIVEN episodes available WHEN opening the book THEN observes the series of that book`() =
        viewModelStore.runTest {
            // Given
            val series = BookSeriesModel.NotPublished
            prepareScenario(series = series)

            // When
            val observed = observedBookIds.toList()

            // Then
            assertEquals(listOf(BookId.GEN), observed)
        }

    @Test
    fun `GIVEN a coming soon series WHEN clicking continue THEN does nothing`() = viewModelStore.runTest {
        // Given
        prepareScenario(
            series = BookSeriesModel.NotPublished,
            isPro = true,
        )

        // When
        viewModel.onEvent(BookEpisodesSectionUiEvent.OnContinueClick)

        // Then
        assertTrue(trackedEvents.isEmpty())
        assertTrue(controller.startedRequests.isEmpty())
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `GIVEN a coming soon series WHEN clicking the card THEN opens nothing`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = BookSeriesModel.NotPublished)

        // When
        viewModel.onEvent(BookEpisodesSectionUiEvent.OnCardClick)

        // Then
        assertTrue(trackedEvents.isEmpty())
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `GIVEN the series loading WHEN it turns out not published THEN says it is coming soon`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = BookSeriesModel.Loading)

            // When
            bookSeries.value = BookSeriesModel.NotPublished

            // Then
            assertEquals(BookEpisodesSectionUiState.ComingSoon, viewModel.uiState.value)
        }

    @Test
    fun `GIVEN a series in Portuguese WHEN opening the book THEN covers the card with the Portuguese introduction`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = illustratedGenesis,
                language = Language.PORTUGUESE_BRAZIL,
            )

            // When
            val state = viewModel.uiState.value as BookEpisodesSectionUiState.Loaded

            // Then
            assertEquals(
                thumbnailUrl(
                    episode = 0,
                    language = Language.PORTUGUESE_BRAZIL,
                ),
                state.coverUrl,
            )
        }

    @Test
    fun `GIVEN a shown section in English WHEN the app language changes THEN covers the card in the new language`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = illustratedGenesis)

            // When
            appLanguage.value = Language.PORTUGUESE_BRAZIL

            // Then
            val state = viewModel.uiState.value as BookEpisodesSectionUiState.Loaded
            assertEquals(
                thumbnailUrl(
                    episode = 0,
                    language = Language.PORTUGUESE_BRAZIL,
                ),
                state.coverUrl,
            )
        }

    @Test
    fun `GIVEN a shown section WHEN its cover may move THEN changes nothing else`() = viewModelStore.runTest {
        // Given
        prepareScenario(series = loadedGenesis)
        val stateBefore = assertIs<BookEpisodesSectionUiState.Loaded>(viewModel.uiState.value)

        // When
        areCoverAnimationsEnabled.value = true

        // Then
        assertFalse(stateBefore.areCoverAnimationsEnabled)
        assertEquals(stateBefore.copy(areCoverAnimationsEnabled = true), viewModel.uiState.value)
    }

    @Test
    fun `GIVEN a coming soon series WHEN its cover may move THEN keeps saying it is coming soon`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = BookSeriesModel.NotPublished)

            // When
            areCoverAnimationsEnabled.value = true

            // Then
            assertEquals(BookEpisodesSectionUiState.ComingSoon, viewModel.uiState.value)
        }

    private fun TestScope.prepareScenario(
        isAvailable: Boolean = true,
        series: BookSeriesModel = loadedGenesis,
        isPro: Boolean = false,
        language: Language = Language.ENGLISH,
        seriesFlow: Flow<BookSeriesModel>? = null,
        isProFlow: Flow<Boolean> = MutableStateFlow(isPro),
    ) {
        bookSeries = MutableStateFlow(series)
        appLanguage = MutableStateFlow(language)
        controller = FakeEpisodePlaybackController()
        commands = mutableListOf()
        trackedEvents = mutableListOf()
        observedBookIds = mutableListOf()
        actions = mutableListOf()
        val navigator = Navigator()
        val trackEvent = TrackEvent { name, params -> trackedEvents += name to params }
        val languagePicker = EpisodeLanguagePicker()
        val continueSelector = ContinueEpisodeSelector()
        backgroundScope.launch { navigator.commands.collect { command -> commands += command } }
        viewModel = viewModelStore.create(BookEpisodesSectionViewModel::class) {
            BookEpisodesSectionViewModel(
                route = BookDetailsNavRoute(BookId.GEN.name),
                progressSummarizer = SeriesProgressSummarizer(),
                continueSelector = continueSelector,
                playbackRequester = EpisodePlaybackRequester(
                    accessGate = EpisodeAccessGate(
                        getAuthenticatedUserId = { "user-1" },
                        navigator = navigator,
                        trackEvent = trackEvent,
                    ),
                    playbackStarter = EpisodePlaybackStarter(
                        playbackController = controller,
                        languagePicker = languagePicker,
                        isPlayerScreenAvailable = { false },
                        trackEvent = trackEvent,
                    ),
                    navigator = navigator,
                    isPlayerScreenAvailable = { false },
                    trackEvent = trackEvent,
                ),
                failureWatcher = EpisodePlaybackFailureWatcher(controller),
                navigator = navigator,
                languagePicker = languagePicker,
                trackEvent = trackEvent,
                areEpisodesAvailable = { isAvailable },
                observeSavedFirstBookSeries = { bookId ->
                    observedBookIds += bookId
                    seriesFlow ?: bookSeries
                },
                localeObserver = EpisodeLocaleObserver(
                    getAppLanguageFlow = { appLanguage },
                    loadEpisodeBookNames = { mapOf(BookId.GEN to "Genesis") },
                ),
                observeIsProUser = { isProFlow },
                observeSeriesCoverAnimationsEnabled = { areCoverAnimationsEnabled },
            )
        }
        backgroundScope.launch { viewModel.uiAction.collect { action -> actions += action } }
    }
}
