package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import com.quare.bibleplanner.core.books.domain.usecase.FindScripturePassagesUseCase
import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import com.quare.bibleplanner.core.books.presentation.search.BookNameSearch
import com.quare.bibleplanner.core.books.presentation.search.BookSearch
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackStarter
import com.quare.bibleplanner.core.chapterlistening.testing.FakeEpisodePlaybackController
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadedBooksModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSuggestionReason
import com.quare.bibleplanner.core.episodes.domain.resolver.ContinueEpisodeSelector
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeSuggestionSelector
import com.quare.bibleplanner.core.episodes.domain.resolver.SeriesProgressSummarizer
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.presentation.testing.ViewModelTestStore
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.search.domain.usecase.impl.MatchNamesUseCase
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeAccessGate
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeCatalogFilter
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeCatalogSearcher
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeListOptions
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLocaleObserver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackFailureWatcher
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackRequester
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeSuggestionObserver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodesVoiceSearch
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodeBookUiMapper
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodeRowMapper
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodesContinueMapper
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookAccess
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesContinueUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesProContinuationUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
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
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodesViewModelSuggestionTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val viewModelStore = ViewModelTestStore(testDispatcher)
    private val bookNames = mapOf(
        BookId.GEN to "Genesis",
        BookId.EXO to "Exodus",
        BookId.JHN to "John",
    )
    private val genesis = seriesProgress(
        bookId = BookId.GEN,
        episodes = listOf(episode(0), episode(1)),
    )
    private val exodus = seriesProgress(
        bookId = BookId.EXO,
        episodes = listOf(episode(0), episode(1)),
    )
    private val john = seriesProgress(
        bookId = BookId.JHN,
        episodes = listOf(episode(0), episode(1)),
    )
    private val introducedGenesis = genesis.copy(
        progress = listOf(
            progress(
                episode = 0,
                isFinished = true,
                updatedAtEpochMillis = 5,
            ),
        ),
    )
    private val unheardSeries = listOf(genesis, exodus, john)
    private val introducedSeries = listOf(introducedGenesis, exodus, john)
    private lateinit var viewModel: EpisodesViewModel
    private lateinit var catalog: MutableStateFlow<EpisodeCatalogModel>
    private lateinit var controller: FakeEpisodePlaybackController
    private lateinit var commands: MutableList<NavigationCommand>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN nothing heard and a plan reading John WHEN opening the tab THEN offers the introduction of John`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(planBooks = MutableStateFlow(listOf(BookId.JHN)))

            // When
            val card = getLoadedState().continueListening

            // Then
            assertEquals(
                EpisodesContinueUiModel(
                    bookId = BookId.JHN,
                    bookName = "John",
                    episodeNumber = 0,
                    title = "Episode 0",
                    thumbnailUrl = null,
                    progressPercent = 0,
                    durationMinutes = 10,
                    kind = ContinueEpisodeKind.START,
                    reason = EpisodeSuggestionReason.READING_PLAN,
                    isTabIntroduced = false,
                    isFree = true,
                    isLocked = false,
                    isFinished = false,
                    proContinuation = null,
                ),
                card,
            )
        }

    @Test
    fun `GIVEN a plan reading John WHEN it moves on to Exodus THEN the card follows it`() = viewModelStore.runTest {
        // Given
        val planBooks = MutableStateFlow(listOf(BookId.JHN))
        prepareScenario(planBooks = planBooks)

        // When
        planBooks.value = listOf(BookId.EXO)

        // Then
        assertEquals(BookId.EXO, getLoadedState().continueListening?.bookId)
    }

    @Test
    fun `GIVEN a plan that fails to load WHEN opening the tab THEN shows it with the first introduction`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(planBooks = flow { throw IllegalStateException("No plan") })

            // When
            val state = getLoadedState()

            // Then
            assertEquals(3, state.groups.sumOf { group -> group.books.size })
            assertEquals(BookId.GEN, state.continueListening?.bookId)
            assertEquals(EpisodeSuggestionReason.START, state.continueListening?.reason)
        }

    @Test
    fun `GIVEN a plan not loaded yet WHEN a second passes THEN shows the tab with the first introduction`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(planBooks = MutableSharedFlow())

            // When
            advanceTimeBy(1.seconds)
            runCurrent()
            val state = getLoadedState()

            // Then
            assertEquals(3, state.groups.sumOf { group -> group.books.size })
            assertEquals(BookId.GEN, state.continueListening?.bookId)
        }

    @Test
    fun `GIVEN a plan slower than the catalog WHEN it loads THEN the first card shown has its book`() =
        viewModelStore.runTest {
            // Given
            val planBooks = MutableSharedFlow<List<BookId>>()
            prepareScenario(planBooks = planBooks)
            val stateBeforePlan = viewModel.uiState.value

            // When
            planBooks.emit(listOf(BookId.JHN))
            advanceTimeBy(2.seconds)
            runCurrent()

            // Then
            assertEquals(EpisodesUiState.Loading, stateBeforePlan)
            assertEquals(BookId.JHN, getLoadedState().continueListening?.bookId)
        }

    @Test
    fun `GIVEN an introduction finished without Pro WHEN opening the tab THEN lists its Pro continuation`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = introducedSeries)

            // When
            val card = getLoadedState().continueListening

            // Then
            assertEquals(BookId.EXO, card?.bookId)
            assertEquals(
                EpisodesProContinuationUiModel(
                    bookId = BookId.GEN,
                    bookName = "Genesis",
                    episodeNumber = 1,
                    title = "Episode 1",
                ),
                card?.proContinuation,
            )
        }

    @Test
    fun `GIVEN an introduction finished without Pro WHEN the person gets Pro THEN offers the next episode itself`() =
        viewModelStore.runTest {
            // Given
            val isPro = MutableStateFlow(false)
            prepareScenario(
                series = introducedSeries,
                isPro = isPro,
            )

            // When
            isPro.value = true

            // Then
            val card = getLoadedState().continueListening
            assertEquals(BookId.GEN, card?.bookId)
            assertEquals(1, card?.episodeNumber)
            assertEquals(false, card?.isLocked)
            assertNull(card?.proContinuation)
        }

    @Test
    fun `GIVEN a Pro person WHEN opening the tab THEN shows no card or series as free`() = viewModelStore.runTest {
        // Given
        prepareScenario(isPro = MutableStateFlow(true))

        // When
        val state = getLoadedState()

        // Then
        assertEquals(false, state.continueListening?.isFree)
        assertEquals(
            List(3) { EpisodeBookAccess.INCLUDED },
            state.groups.flatMap { group -> group.books.map(EpisodeBookUiModel::unstartedAccess) },
        )
    }

    @Test
    fun `GIVEN the subscription not known yet WHEN opening the tab THEN waits for it instead of showing a free card`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isPro = MutableSharedFlow())

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(EpisodesUiState.Loading, state)
        }

    @Test
    fun `GIVEN the subscription not known yet WHEN clicking the Pro continuation THEN opens no paywall`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                series = introducedSeries,
                isPro = MutableSharedFlow(),
            )

            // When
            viewModel.onEvent(EpisodesUiEvent.OnProContinuationClick)

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN nothing heard WHEN clicking the card THEN plays the introduction and tracks a start`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodesUiEvent.OnContinueClick)

            // Then
            assertCardPlayed(
                bookId = BookId.GEN,
                reason = "start",
            )
        }

    @Test
    fun `GIVEN the book of the plan offered WHEN clicking the card THEN plays it and tracks the reading plan`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(planBooks = MutableStateFlow(listOf(BookId.JHN)))

            // When
            viewModel.onEvent(EpisodesUiEvent.OnContinueClick)

            // Then
            assertCardPlayed(
                bookId = BookId.JHN,
                reason = "reading_plan",
            )
        }

    @Test
    fun `GIVEN an introduction finished without Pro WHEN clicking the card THEN plays the next one as up next`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = introducedSeries)

            // When
            viewModel.onEvent(EpisodesUiEvent.OnContinueClick)

            // Then
            assertCardPlayed(
                bookId = BookId.EXO,
                reason = "up_next",
            )
        }

    @Test
    fun `GIVEN every free episode finished WHEN clicking the card THEN plays the first again and tracks it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = listOf(introducedGenesis))

            // When
            viewModel.onEvent(EpisodesUiEvent.OnContinueClick)

            // Then
            assertCardPlayed(
                bookId = BookId.GEN,
                reason = "listen_again",
            )
        }

    @Test
    fun `GIVEN a Pro continuation without Pro WHEN clicking it THEN tracks the click and the lock for the paywall`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(series = introducedSeries)

            // When
            viewModel.onEvent(EpisodesUiEvent.OnProContinuationClick)

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertEquals(
                listOf<NavigationCommand>(NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES))),
                commands,
            )
            assertEquals(
                listOf(
                    "episode_series_continue_clicked" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 1,
                        "source" to "episodes_tab",
                        "reason" to "pro_continuation",
                    ),
                    "episode_locked" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 1,
                        "reason" to "not_pro",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN no Pro continuation WHEN its click arrives THEN does nothing`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodesUiEvent.OnProContinuationClick)

        // Then
        assertTrue(controller.startedRequests.isEmpty())
        assertTrue(commands.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a card shown before the catalog failed WHEN clicking it THEN plays nothing`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        catalog.value = EpisodeCatalogModel.Failed(EpisodeFailureModel.UNAVAILABLE)

        // When
        viewModel.onEvent(EpisodesUiEvent.OnContinueClick)

        // Then
        assertTrue(controller.startedRequests.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    private fun assertCardPlayed(
        bookId: BookId,
        reason: String,
    ) {
        val request = controller.startedRequests.single()
        assertEquals(bookId, request.bookId)
        assertEquals(0, request.episode)
        assertTrue(commands.isEmpty())
        assertEquals(
            listOf(
                "episode_series_continue_clicked" to mapOf<String, Any>(
                    "book_id" to bookId.name.lowercase(),
                    "episode_number" to 0,
                    "source" to "episodes_tab",
                    "reason" to reason,
                ),
            ),
            trackedEvents,
        )
    }

    private fun getLoadedState(): EpisodesUiState.Loaded = viewModel.uiState.value as EpisodesUiState.Loaded

    private fun TestScope.prepareScenario(
        series: List<EpisodeSeriesProgressModel> = unheardSeries,
        isPro: Flow<Boolean> = MutableStateFlow(false),
        planBooks: Flow<List<BookId>> = MutableStateFlow(emptyList()),
    ) {
        catalog = MutableStateFlow(
            EpisodeCatalogModel.Loaded(
                series = series,
                comingSoonBookIds = emptyList(),
                hasFailedSeries = false,
            ),
        )
        controller = FakeEpisodePlaybackController()
        commands = mutableListOf()
        trackedEvents = mutableListOf()
        val navigator = Navigator()
        val trackEvent = TrackEvent { name, params -> trackedEvents += name to params }
        val languagePicker = EpisodeLanguagePicker()
        val booksRepository = FakeBooksRepository(emptyList())
        backgroundScope.launch { navigator.commands.collect { command -> commands += command } }
        viewModel = viewModelStore.create(EpisodesViewModel::class) {
            EpisodesViewModel(
                catalogSearcher = EpisodeCatalogSearcher(
                    bookSearch = BookSearch(
                        nameSearch = BookNameSearch(MatchNamesUseCase()),
                        findScripturePassages = FindScripturePassagesUseCase(),
                    ),
                    rowMapper = EpisodeRowMapper(languagePicker),
                ),
                voiceSearch = EpisodesVoiceSearch(
                    booksRepository = booksRepository,
                    trackEvent = trackEvent,
                ),
                booksRepository = booksRepository,
                playbackController = controller,
                bookUiMapper = EpisodeBookUiMapper(
                    bookGroupMapper = BookGroupMapper(),
                    progressSummarizer = SeriesProgressSummarizer(),
                    languagePicker = languagePicker,
                ),
                suggestionObserver = EpisodeSuggestionObserver(
                    suggestionSelector = EpisodeSuggestionSelector(ContinueEpisodeSelector()),
                    observeIsProUser = { isPro },
                    observeUnreadPlanBooks = { planBooks },
                ),
                continueMapper = EpisodesContinueMapper(
                    languagePicker = languagePicker,
                    rowMapper = EpisodeRowMapper(languagePicker),
                ),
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
                listOptions = EpisodeListOptions(trackEvent),
                catalogFilter = EpisodeCatalogFilter(BookGroupMapper()),
                trackEvent = trackEvent,
                observeEpisodeDownloads = { emptyFlow() },
                observeEpisodeDownloadedBooks = {
                    MutableStateFlow(
                        EpisodeDownloadedBooksModel(
                            isSupported = true,
                            bookIds = emptySet(),
                        ),
                    )
                },
                observeEpisodeCatalog = { catalog },
                localeObserver = EpisodeLocaleObserver(
                    getAppLanguageFlow = { MutableStateFlow(Language.ENGLISH) },
                    loadEpisodeBookNames = { bookNames },
                ),
                observeSeriesCoverAnimationsEnabled = { MutableStateFlow(false) },
            )
        }
    }
}
