package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.EpisodeSeriesNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.FakeEpisodePlaybackController
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.episode
import com.quare.bibleplanner.feature.episodes.illustratedEpisode
import com.quare.bibleplanner.feature.episodes.presentation.helper.ContinueEpisodeSelector
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeAccessGate
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLanguagePicker
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLinkStarts
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLocaleObserver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackFailureWatcher
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackRequester
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackStarter
import com.quare.bibleplanner.feature.episodes.presentation.helper.SeriesProgressSummarizer
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.ContinueEpisodeKind
import com.quare.bibleplanner.feature.episodes.presentation.model.SeriesContinueUiModel
import com.quare.bibleplanner.feature.episodes.progress
import com.quare.bibleplanner.feature.episodes.seriesProgress
import com.quare.bibleplanner.feature.episodes.session
import com.quare.bibleplanner.feature.episodes.thumbnailUrl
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

@OptIn(ExperimentalCoroutinesApi::class)
internal class BookEpisodesSectionViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val viewModelStore = ViewModelTestStore(testDispatcher)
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
                    coverUrl = null,
                    episodeCount = 4,
                    listenedCount = 1,
                    percent = 25,
                    isCompleted = false,
                    continueAction = SeriesContinueUiModel(
                        episodeNumber = 1,
                        kind = ContinueEpisodeKind.START,
                    ),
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
        val series = BookSeriesModel.Failed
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

    private fun TestScope.prepareScenario(
        isAvailable: Boolean = true,
        series: BookSeriesModel = loadedGenesis,
        isPro: Boolean = false,
        language: Language = Language.ENGLISH,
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
                        linkStarts = EpisodeLinkStarts(),
                    ),
                    continueSelector = continueSelector,
                    navigator = navigator,
                    isPlayerScreenAvailable = { false },
                    trackEvent = trackEvent,
                ),
                failureWatcher = EpisodePlaybackFailureWatcher(controller),
                navigator = navigator,
                languagePicker = languagePicker,
                trackEvent = trackEvent,
                areEpisodesAvailable = { isAvailable },
                observeBookSeries = { bookId ->
                    observedBookIds += bookId
                    bookSeries
                },
                localeObserver = EpisodeLocaleObserver(
                    getAppLanguageFlow = { appLanguage },
                    loadEpisodeBookNames = { mapOf(BookId.GEN to "Genesis") },
                ),
                observeIsProUser = { MutableStateFlow(isPro) },
            )
        }
        backgroundScope.launch { viewModel.uiAction.collect { action -> actions += action } }
    }
}
