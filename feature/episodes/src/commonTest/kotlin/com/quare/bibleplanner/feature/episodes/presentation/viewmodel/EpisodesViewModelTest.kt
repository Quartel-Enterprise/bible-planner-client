package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import com.quare.bibleplanner.core.books.domain.usecase.FindScripturePassagesUseCase
import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchState
import com.quare.bibleplanner.core.books.presentation.search.BookNameSearch
import com.quare.bibleplanner.core.books.presentation.search.BookSearch
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackStarter
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.testing.FakeEpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.testing.session
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadedBooksModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadsModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSuggestionReason
import com.quare.bibleplanner.core.episodes.domain.resolver.ContinueEpisodeSelector
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeSuggestionSelector
import com.quare.bibleplanner.core.episodes.domain.resolver.SeriesProgressSummarizer
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.illustratedEpisode
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.episodes.testing.thumbnailUrl
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.EpisodeSeriesNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.presentation.testing.ViewModelTestStore
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.search.domain.usecase.impl.MatchNamesUseCase
import com.quare.bibleplanner.core.search.presentation.model.FilterOptionModel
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
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookGroupUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeFilterType
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesContinueUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodesViewModelTest {
    private val downloads = MutableStateFlow(
        EpisodeDownloadsModel(
            isSupported = true,
            downloads = emptyList(),
            progressByKey = emptyMap(),
        ),
    )

    private val testDispatcher = UnconfinedTestDispatcher()
    private val viewModelStore = ViewModelTestStore(testDispatcher)
    private val areCoverAnimationsEnabled = MutableStateFlow(false)
    private val namesByLanguage = mapOf(
        Language.ENGLISH to mapOf(
            BookId.GEN to "Genesis",
            BookId.EXO to "Exodus",
            BookId.MAT to "Matthew",
            BookId.REV to "Revelation",
            BookId.JHN to "John",
        ),
        Language.PORTUGUESE_BRAZIL to mapOf(
            BookId.GEN to "Gênesis",
            BookId.EXO to "Êxodo",
            BookId.MAT to "Mateus",
            BookId.REV to "Apocalipse",
            BookId.JHN to "João",
        ),
    )
    private val genesis = seriesProgress(
        bookId = BookId.GEN,
        episodes = listOf(episode(0), episode(1)),
        progress = listOf(
            progress(
                episode = 0,
                isFinished = true,
                updatedAtEpochMillis = 5,
            ),
            progress(
                episode = 1,
                positionSeconds = 300.0,
                updatedAtEpochMillis = 10,
            ),
        ),
    )
    private val exodus = seriesProgress(
        bookId = BookId.EXO,
        episodes = listOf(episode(0)),
    )
    private val matthew = seriesProgress(
        bookId = BookId.MAT,
        episodes = listOf(episode(0), episode(1), episode(2)),
    )
    private val revelation = seriesProgress(
        bookId = BookId.REV,
        episodes = listOf(episode(0)),
    )
    private val john = seriesProgress(
        bookId = BookId.JHN,
        episodes = listOf(episode(0)),
    )
    private val illustratedGenesis = seriesProgress(
        bookId = BookId.GEN,
        episodes = listOf(illustratedEpisode(0), illustratedEpisode(1)),
        progress = genesis.progress,
    )
    private val illustratedExodus = seriesProgress(
        bookId = BookId.EXO,
        episodes = listOf(illustratedEpisode(0)),
    )
    private val fullCatalog = EpisodeCatalogModel.Loaded(
        series = listOf(genesis, exodus, matthew, revelation),
        comingSoonBookIds = emptyList(),
        hasFailedSeries = false,
    )
    private val comingSoonCatalog = EpisodeCatalogModel.Loaded(
        series = listOf(exodus, matthew),
        comingSoonBookIds = listOf(BookId.GEN, BookId.JHN),
        hasFailedSeries = false,
    )
    private lateinit var viewModel: EpisodesViewModel
    private lateinit var catalog: MutableStateFlow<EpisodeCatalogModel>
    private lateinit var appLanguage: MutableStateFlow<Language>
    private lateinit var controller: FakeEpisodePlaybackController
    private lateinit var commands: MutableList<NavigationCommand>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var actions: MutableList<EpisodesUiAction>
    private lateinit var booksRepository: FakeBooksRepository
    private var catalogSubscriptions = 0

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN the catalog loading WHEN opening the tab THEN shows Loading`() = viewModelStore.runTest {
        // Given
        val catalogModel = EpisodeCatalogModel.Loading
        prepareScenario(catalogModel = catalogModel)

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(EpisodesUiState.Loading, state)
    }

    @Test
    fun `GIVEN the catalog failed WHEN opening the tab THEN shows Failed`() = viewModelStore.runTest {
        // Given
        val catalogModel = EpisodeCatalogModel.Failed(EpisodeFailureModel.UNAVAILABLE)
        prepareScenario(catalogModel = catalogModel)

        // When
        val state = viewModel.uiState.value

        // Then
        assertEquals(
            EpisodesUiState.Failed(
                isAppCheckRejected = false,
                cause = ConnectionFailureCause.SERVER,
            ),
            state,
        )
    }

    @Test
    fun `GIVEN App Check rejected the catalog WHEN opening the tab THEN shows the App Check failure`() =
        viewModelStore.runTest {
            // Given
            val catalogModel = EpisodeCatalogModel.Failed(EpisodeFailureModel.APP_CHECK_REJECTED)
            prepareScenario(catalogModel = catalogModel)

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(
                EpisodesUiState.Failed(
                    isAppCheckRejected = true,
                    cause = null,
                ),
                state,
            )
        }

    @Test
    fun `GIVEN books in any order WHEN opening the tab THEN groups them by Bible group in canonical order`() =
        viewModelStore.runTest {
            // Given
            val catalogModel = EpisodeCatalogModel.Loaded(
                series = listOf(revelation, matthew, exodus, genesis),
                comingSoonBookIds = emptyList(),
                hasFailedSeries = false,
            )
            prepareScenario(catalogModel = catalogModel)

            // When
            val loadedState = getLoadedState()

            // Then
            assertEquals(
                listOf(
                    EpisodeBookGroupUiModel(
                        group = BookGroup.Pentateuch,
                        books = listOf(
                            EpisodeBookUiModel(
                                bookId = BookId.GEN,
                                name = "Genesis",
                                coverUrl = null,
                                listenedCount = 1,
                                episodeCount = 2,
                                percent = 50,
                                isCompleted = false,
                                isComingSoon = false,
                                unstartedAccess = null,
                            ),
                            EpisodeBookUiModel(
                                bookId = BookId.EXO,
                                name = "Exodus",
                                coverUrl = null,
                                listenedCount = 0,
                                episodeCount = 1,
                                percent = 0,
                                isCompleted = false,
                                isComingSoon = false,
                                unstartedAccess = EpisodeBookAccess.FREE_INTRODUCTION,
                            ),
                        ),
                    ),
                    EpisodeBookGroupUiModel(
                        group = BookGroup.Gospels,
                        books = listOf(
                            EpisodeBookUiModel(
                                bookId = BookId.MAT,
                                name = "Matthew",
                                coverUrl = null,
                                listenedCount = 0,
                                episodeCount = 3,
                                percent = 0,
                                isCompleted = false,
                                isComingSoon = false,
                                unstartedAccess = EpisodeBookAccess.FREE_INTRODUCTION,
                            ),
                        ),
                    ),
                    EpisodeBookGroupUiModel(
                        group = BookGroup.Revelation,
                        books = listOf(
                            EpisodeBookUiModel(
                                bookId = BookId.REV,
                                name = "Revelation",
                                coverUrl = null,
                                listenedCount = 0,
                                episodeCount = 1,
                                percent = 0,
                                isCompleted = false,
                                isComingSoon = false,
                                unstartedAccess = EpisodeBookAccess.FREE_INTRODUCTION,
                            ),
                        ),
                    ),
                ),
                loadedState.groups,
            )
        }

    @Test
    fun `GIVEN an episode heard partway in English WHEN opening the tab in Portuguese THEN names it in Portuguese`() =
        viewModelStore.runTest {
            // Given
            val language = Language.PORTUGUESE_BRAZIL
            prepareScenario(
                language = language,
                isPro = true,
            )

            // When
            val loadedState = getLoadedState()

            // Then
            assertEquals(
                EpisodesContinueUiModel(
                    bookId = BookId.GEN,
                    bookName = "Gênesis",
                    episodeNumber = 1,
                    title = "Episodio 1",
                    thumbnailUrl = null,
                    progressPercent = 50,
                    durationMinutes = 20,
                    kind = ContinueEpisodeKind.CONTINUE,
                    reason = EpisodeSuggestionReason.CONTINUE,
                    isTabIntroduced = true,
                    isFree = false,
                    isLocked = false,
                    isFinished = false,
                    proContinuation = null,
                ),
                loadedState.continueListening,
            )
        }

    @Test
    fun `GIVEN an episode heard partway in Portuguese WHEN the app is in English THEN shows its progress in English`() =
        viewModelStore.runTest {
            // Given
            val heardInPortuguese = genesis.copy(
                progress = listOf(
                    progress(
                        episode = 1,
                        language = Language.PORTUGUESE_BRAZIL,
                        positionSeconds = 300.0,
                        updatedAtEpochMillis = 10,
                    ),
                ),
            )
            prepareScenario(
                catalogModel = EpisodeCatalogModel.Loaded(
                    series = listOf(heardInPortuguese),
                    comingSoonBookIds = emptyList(),
                    hasFailedSeries = false,
                ),
                isPro = true,
            )

            // When
            val continueListening = getLoadedState().continueListening

            // Then
            assertEquals("Episode 1", continueListening?.title)
            assertEquals(25, continueListening?.progressPercent)
        }

    @Test
    fun `GIVEN an episode not heard yet WHEN opening the tab in Portuguese THEN offers to start it in Portuguese`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                catalogModel = EpisodeCatalogModel.Loaded(
                    series = listOf(exodus),
                    comingSoonBookIds = emptyList(),
                    hasFailedSeries = false,
                ),
                language = Language.PORTUGUESE_BRAZIL,
            )

            // When
            val continueListening = getLoadedState().continueListening

            // Then
            assertEquals("Episodio 0", continueListening?.title)
            assertEquals(ContinueEpisodeKind.START, continueListening?.kind)
        }

    @Test
    fun `GIVEN a catalog that failed beside downloaded series WHEN opening the tab THEN offers to retry it`() =
        viewModelStore.runTest {
            // Given
            val catalogModel = EpisodeCatalogModel.Loaded(
                series = listOf(exodus),
                comingSoonBookIds = emptyList(),
                hasFailedSeries = true,
            )
            prepareScenario(catalogModel = catalogModel)

            // When
            val loadedState = getLoadedState()

            // Then
            assertTrue(loadedState.hasFailedSeries)
            assertEquals(listOf(BookId.EXO), loadedState.groups.flatMap { group -> group.books.map { it.bookId } })
        }

    @Test
    fun `GIVEN no published series WHEN opening the tab THEN shows an empty list without search results`() =
        viewModelStore.runTest {
            // Given
            val catalogModel = EpisodeCatalogModel.Loaded(
                series = emptyList(),
                comingSoonBookIds = emptyList(),
                hasFailedSeries = false,
            )
            prepareScenario(catalogModel = catalogModel)

            // When
            val state = viewModel.uiState.value

            // Then
            assertEquals(
                EpisodesUiState.Loaded(
                    searchQuery = "",
                    continueListening = null,
                    groups = emptyList(),
                    searchEpisodes = emptyList(),
                    searchNotice = null,
                    searchCorrection = null,
                    isSearchEmpty = false,
                    isFilterEmpty = false,
                    sortOrder = null,
                    sortedBooks = emptyList(),
                    isSortMenuVisible = false,
                    filterOptions = EpisodeFilterType.entries.map { filterType ->
                        FilterOptionModel(
                            type = filterType,
                            isSelected = false,
                        )
                    },
                    isFilterMenuVisible = false,
                    hasFailedSeries = false,
                    areCoverAnimationsEnabled = false,
                    voiceSearch = BookVoiceSearchState.Hidden,
                    microphonePicker = null,
                ),
                state,
            )
        }

    @Test
    fun `GIVEN Portuguese book names WHEN searching without accents THEN finds the book and hides continue`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(language = Language.PORTUGUESE_BRAZIL)

            // When
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("genesis"))

            // Then
            val state = getLoadedState()
            assertEquals("genesis", state.searchQuery)
            assertEquals(listOf(BookId.GEN), state.groups.flatMap { group -> group.books.map { book -> book.bookId } })
            assertEquals(
                "Gênesis",
                state.groups
                    .single()
                    .books
                    .single()
                    .name,
            )
            assertNull(state.continueListening)
            assertEquals(false, state.isSearchEmpty)
        }

    @Test
    fun `GIVEN a misspelled book name WHEN searching THEN still finds the book`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("Genisis"))

        // Then
        assertEquals(
            listOf(BookId.GEN),
            getLoadedState().groups.flatMap { group -> group.books.map { book -> book.bookId } },
        )
    }

    @Test
    fun `GIVEN a query matching no book WHEN searching THEN shows the empty search`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("zzzzzz"))

        // Then
        val state = getLoadedState()
        assertTrue(state.isSearchEmpty)
        assertTrue(state.groups.isEmpty())
        assertNull(state.continueListening)
    }

    @Test
    fun `GIVEN a book without a series WHEN searching its name THEN shows the empty search`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("John"))

        // Then
        assertTrue(getLoadedState().isSearchEmpty)
    }

    @Test
    fun `GIVEN a blank query WHEN searching THEN shows every book and the continue card`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("   "))

        // Then
        val state = getLoadedState()
        assertEquals(false, state.isSearchEmpty)
        assertEquals(4, state.groups.sumOf { group -> group.books.size })
        assertEquals(BookId.EXO, state.continueListening?.bookId)
    }

    @Test
    fun `GIVEN a query typed WHEN less than a second passes THEN does not track the search yet`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("gen"))
            advanceTimeBy(999.milliseconds)
            runCurrent()

            // Then
            assertTrue(trackedEvents.none { (name, _) -> name == "episodes_search_used" })
        }

    @Test
    fun `GIVEN a query typed WHEN a second passes without typing THEN tracks the search with its length`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("gen"))
            advanceTimeBy(1.seconds)
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    "episodes_search_used" to mapOf<String, Any>(
                        "query_length" to 3,
                        "is_corrected" to false,
                        "is_reference" to false,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a query typed WHEN typing again within a second THEN tracks only the last query once`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("ge"))
            advanceTimeBy(500.milliseconds)

            // When
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("genes"))
            advanceTimeBy(1.seconds)
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    "episodes_search_used" to mapOf<String, Any>(
                        "query_length" to 5,
                        "is_corrected" to false,
                        "is_reference" to false,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a query typed WHEN erasing it to blank THEN does not track a search`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("ge"))

        // When
        viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange(""))
        advanceTimeBy(2.seconds)
        runCurrent()

        // Then
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a query typed WHEN clearing the search THEN clears it and cancels the pending search track`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("gen"))

            // When
            viewModel.onEvent(EpisodesUiEvent.OnSearchClear)
            advanceTimeBy(2.seconds)
            runCurrent()

            // Then
            val state = getLoadedState()
            assertEquals("", state.searchQuery)
            assertEquals(4, state.groups.sumOf { group -> group.books.size })
            assertEquals(
                listOf("episodes_search_cleared" to emptyMap<String, Any>()),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the tab WHEN clicking a book THEN opens its series and tracks the click`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(
            EpisodesUiEvent.OnBookClick(
                bookId = BookId.EXO,
                openBookId = null,
            ),
        )

        // Then
        assertEquals(
            listOf<NavigationCommand>(NavigationCommand.Navigate(EpisodeSeriesNavRoute("EXO"))),
            commands,
        )
        assertEquals(
            listOf(
                "episode_series_clicked" to mapOf<String, Any>(
                    "book_id" to "exo",
                    "source" to "episodes_tab",
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN a series open beside the list WHEN clicking another book THEN closes the open one first`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(
                EpisodesUiEvent.OnBookClick(
                    bookId = BookId.EXO,
                    openBookId = BookId.GEN,
                ),
            )

            // Then
            assertEquals(
                listOf(
                    NavigationCommand.NavigateBackFrom(EpisodeSeriesNavRoute("GEN")),
                    NavigationCommand.Navigate(EpisodeSeriesNavRoute("EXO")),
                ),
                commands,
            )
        }

    @Test
    fun `GIVEN a series open beside the list WHEN clicking its own book THEN keeps it open`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(
            EpisodesUiEvent.OnBookClick(
                bookId = BookId.GEN,
                openBookId = BookId.GEN,
            ),
        )

        // Then
        assertEquals(
            listOf<NavigationCommand>(NavigationCommand.Navigate(EpisodeSeriesNavRoute("GEN"))),
            commands,
        )
    }

    @Test
    fun `GIVEN an episode continued here WHEN it fails with no connection THEN shows the playback failure`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isPro = true)
            viewModel.onEvent(EpisodesUiEvent.OnContinueClick)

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
            assertEquals(listOf<EpisodesUiAction>(EpisodesUiAction.ShowPlaybackFailure), actions)
        }

    @Test
    fun `GIVEN a Pro user WHEN clicking continue THEN tracks the click and plays the episode`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isPro = true)

            // When
            viewModel.onEvent(EpisodesUiEvent.OnContinueClick)

            // Then
            val request = controller.startedRequests.single()
            assertEquals(BookId.GEN, request.bookId)
            assertEquals(1, request.episode)
            assertEquals("Genesis", request.seriesTitle)
            assertEquals(
                listOf(
                    "episode_series_continue_clicked" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 1,
                        "source" to "episodes_tab",
                        "reason" to "continue",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a free user WHEN clicking the Pro continuation THEN opens the paywall without playing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isPro = false)

            // When
            viewModel.onEvent(EpisodesUiEvent.OnProContinuationClick)

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertEquals(
                listOf<NavigationCommand>(NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES))),
                commands,
            )
        }

    @Test
    fun `GIVEN the subscription not known yet WHEN clicking continue THEN neither plays nor opens the paywall`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isProKnown = false)

            // When
            viewModel.onEvent(EpisodesUiEvent.OnContinueClick)

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN the catalog failed WHEN clicking retry THEN observes the catalog again`() = viewModelStore.runTest {
        // Given
        prepareScenario(catalogModel = EpisodeCatalogModel.Failed(EpisodeFailureModel.UNAVAILABLE))

        // When
        viewModel.onEvent(EpisodesUiEvent.OnRetryClick)

        // Then
        assertEquals(2, catalogSubscriptions)
        assertEquals(
            listOf("episodes_retry_clicked" to mapOf<String, Any>("screen" to "episodes_tab")),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN the tab in English WHEN the app language changes THEN shows the book names in the new language`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            appLanguage.value = Language.PORTUGUESE_BRAZIL

            // Then
            assertEquals(
                listOf("Gênesis", "Êxodo"),
                getLoadedState()
                    .groups
                    .first()
                    .books
                    .map(EpisodeBookUiModel::name),
            )
        }

    @Test
    fun `GIVEN the tab WHEN a series progress changes THEN updates the counts of the book`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        val heardGenesis = genesis.copy(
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
        )

        // When
        catalog.value = EpisodeCatalogModel.Loaded(
            series = listOf(heardGenesis, exodus),
            comingSoonBookIds = emptyList(),
            hasFailedSeries = false,
        )

        // Then
        assertEquals(
            EpisodeBookUiModel(
                bookId = BookId.GEN,
                name = "Genesis",
                coverUrl = null,
                listenedCount = 2,
                episodeCount = 2,
                percent = 100,
                isCompleted = true,
                isComingSoon = false,
                unstartedAccess = null,
            ),
            getLoadedState()
                .groups
                .first()
                .books
                .first(),
        )
    }

    @Test
    fun `GIVEN a series without episodes WHEN opening the tab THEN does not show it completed`() =
        viewModelStore.runTest {
            // Given
            val emptyGenesis = seriesProgress(
                bookId = BookId.GEN,
                episodes = emptyList(),
            )
            prepareScenario(
                catalogModel = EpisodeCatalogModel.Loaded(
                    series = listOf(emptyGenesis),
                    comingSoonBookIds = emptyList(),
                    hasFailedSeries = false,
                ),
            )

            // When
            val book = getLoadedState()
                .groups
                .single()
                .books
                .single()

            // Then
            assertFalse(book.isCompleted)
        }

    @Test
    fun `GIVEN published and coming soon books WHEN opening the tab THEN lists both in canonical order`() =
        viewModelStore.runTest {
            // Given
            val catalogModel = comingSoonCatalog
            prepareScenario(catalogModel = catalogModel)

            // When
            val groups = getLoadedState().groups

            // Then
            assertEquals(
                listOf(
                    EpisodeBookGroupUiModel(
                        group = BookGroup.Pentateuch,
                        books = listOf(
                            comingSoonBook(
                                bookId = BookId.GEN,
                                name = "Genesis",
                            ),
                            EpisodeBookUiModel(
                                bookId = BookId.EXO,
                                name = "Exodus",
                                coverUrl = null,
                                listenedCount = 0,
                                episodeCount = 1,
                                percent = 0,
                                isCompleted = false,
                                isComingSoon = false,
                                unstartedAccess = EpisodeBookAccess.FREE_INTRODUCTION,
                            ),
                        ),
                    ),
                    EpisodeBookGroupUiModel(
                        group = BookGroup.Gospels,
                        books = listOf(
                            EpisodeBookUiModel(
                                bookId = BookId.MAT,
                                name = "Matthew",
                                coverUrl = null,
                                listenedCount = 0,
                                episodeCount = 3,
                                percent = 0,
                                isCompleted = false,
                                isComingSoon = false,
                                unstartedAccess = EpisodeBookAccess.FREE_INTRODUCTION,
                            ),
                            comingSoonBook(
                                bookId = BookId.JHN,
                                name = "John",
                            ),
                        ),
                    ),
                ),
                groups,
            )
        }

    @Test
    fun `GIVEN a coming soon book WHEN searching its name THEN finds it as coming soon`() = viewModelStore.runTest {
        // Given
        prepareScenario(catalogModel = comingSoonCatalog)

        // When
        viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("John"))

        // Then
        val state = getLoadedState()
        assertEquals(
            listOf(
                EpisodeBookGroupUiModel(
                    group = BookGroup.Gospels,
                    books = listOf(
                        comingSoonBook(
                            bookId = BookId.JHN,
                            name = "John",
                        ),
                    ),
                ),
            ),
            state.groups,
        )
        assertFalse(state.isSearchEmpty)
    }

    @Test
    fun `GIVEN coming soon books WHEN searching a name matching no book THEN shows the empty search`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(catalogModel = comingSoonCatalog)

            // When
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("zzzzzz"))

            // Then
            val state = getLoadedState()
            assertTrue(state.isSearchEmpty)
            assertTrue(state.groups.isEmpty())
        }

    @Test
    fun `GIVEN a coming soon book WHEN clicking it THEN opens nothing`() = viewModelStore.runTest {
        // Given
        prepareScenario(catalogModel = comingSoonCatalog)

        // When
        viewModel.onEvent(
            EpisodesUiEvent.OnBookClick(
                bookId = BookId.JHN,
                openBookId = null,
            ),
        )

        // Then
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `GIVEN a series open beside the list WHEN clicking a coming soon book THEN keeps the open one`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(catalogModel = comingSoonCatalog)

            // When
            viewModel.onEvent(
                EpisodesUiEvent.OnBookClick(
                    bookId = BookId.GEN,
                    openBookId = BookId.EXO,
                ),
            )

            // Then
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN coming soon books WHEN clicking a published book THEN opens its series`() = viewModelStore.runTest {
        // Given
        prepareScenario(catalogModel = comingSoonCatalog)

        // When
        viewModel.onEvent(
            EpisodesUiEvent.OnBookClick(
                bookId = BookId.MAT,
                openBookId = null,
            ),
        )

        // Then
        assertEquals(
            listOf<NavigationCommand>(NavigationCommand.Navigate(EpisodeSeriesNavRoute("MAT"))),
            commands,
        )
    }

    @Test
    fun `GIVEN a coming soon book WHEN its series gets published THEN clicking it opens the series`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(catalogModel = comingSoonCatalog)
            catalog.value = EpisodeCatalogModel.Loaded(
                series = listOf(exodus, matthew, john),
                comingSoonBookIds = listOf(BookId.GEN),
                hasFailedSeries = false,
            )

            // When
            viewModel.onEvent(
                EpisodesUiEvent.OnBookClick(
                    bookId = BookId.JHN,
                    openBookId = null,
                ),
            )

            // Then
            assertEquals(
                listOf<NavigationCommand>(NavigationCommand.Navigate(EpisodeSeriesNavRoute("JHN"))),
                commands,
            )
        }

    @Test
    fun `GIVEN only coming soon books WHEN opening the tab THEN shows no continue card`() = viewModelStore.runTest {
        // Given
        val catalogModel = EpisodeCatalogModel.Loaded(
            series = emptyList(),
            comingSoonBookIds = listOf(BookId.GEN, BookId.JHN),
            hasFailedSeries = false,
        )
        prepareScenario(catalogModel = catalogModel)

        // When
        val state = getLoadedState()

        // Then
        assertNull(state.continueListening)
        assertEquals(2, state.groups.sumOf { group -> group.books.size })
    }

    @Test
    fun `GIVEN a coming soon book before a published one WHEN opening the tab THEN continues the published one`() =
        viewModelStore.runTest {
            // Given
            val catalogModel = comingSoonCatalog
            prepareScenario(catalogModel = catalogModel)

            // When
            val continueListening = getLoadedState().continueListening

            // Then
            assertEquals(BookId.EXO, continueListening?.bookId)
        }

    @Test
    fun `GIVEN a series WHEN opening the tab in Portuguese THEN covers the book with its Portuguese introduction`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                catalogModel = createCatalog(illustratedGenesis),
                language = Language.PORTUGUESE_BRAZIL,
            )

            // When
            val book = getLoadedState()
                .groups
                .single()
                .books
                .single()

            // Then
            assertEquals(
                thumbnailUrl(
                    episode = 0,
                    language = Language.PORTUGUESE_BRAZIL,
                ),
                book.coverUrl,
            )
        }

    @Test
    fun `GIVEN an episode heard in English WHEN opening the tab in Portuguese THEN shows its Portuguese thumbnail`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                catalogModel = createCatalog(illustratedGenesis),
                language = Language.PORTUGUESE_BRAZIL,
                isPro = true,
            )

            // When
            val continueListening = getLoadedState().continueListening

            // Then
            assertEquals(
                thumbnailUrl(
                    episode = 1,
                    language = Language.PORTUGUESE_BRAZIL,
                ),
                continueListening?.thumbnailUrl,
            )
        }

    @Test
    fun `GIVEN an episode not heard yet WHEN opening the tab in Portuguese THEN shows its Portuguese thumbnail`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                catalogModel = createCatalog(illustratedExodus),
                language = Language.PORTUGUESE_BRAZIL,
            )

            // When
            val continueListening = getLoadedState().continueListening

            // Then
            assertEquals(
                thumbnailUrl(
                    episode = 0,
                    language = Language.PORTUGUESE_BRAZIL,
                ),
                continueListening?.thumbnailUrl,
            )
        }

    @Test
    fun `GIVEN the tab in English WHEN the app language changes THEN shows the covers of the new language`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(catalogModel = createCatalog(illustratedExodus))

            // When
            appLanguage.value = Language.PORTUGUESE_BRAZIL

            // Then
            val state = getLoadedState()
            val portugueseThumbnail = thumbnailUrl(
                episode = 0,
                language = Language.PORTUGUESE_BRAZIL,
            )
            assertEquals(
                portugueseThumbnail,
                state.groups
                    .single()
                    .books
                    .single()
                    .coverUrl,
            )
            assertEquals(portugueseThumbnail, state.continueListening?.thumbnailUrl)
        }

    @Test
    fun `GIVEN a filtered search with a menu open WHEN the covers may move THEN changes nothing else`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("gen"))
            viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.OldTestament))
            viewModel.onEvent(EpisodesUiEvent.OnToggleFilterMenu)
            val stateBefore = getLoadedState()

            // When
            areCoverAnimationsEnabled.value = true

            // Then
            assertFalse(stateBefore.areCoverAnimationsEnabled)
            assertTrue(stateBefore.isFilterMenuVisible)
            assertEquals(stateBefore.copy(areCoverAnimationsEnabled = true), getLoadedState())
        }

    @Test
    fun `GIVEN covers that may move WHEN using a menu the search and the voice search THEN they always may`() =
        viewModelStore.runTest {
            // Given
            areCoverAnimationsEnabled.value = true
            prepareScenario()
            val states = mutableListOf<EpisodesUiState>()
            backgroundScope.launch { viewModel.uiState.collect(states::add) }

            // When
            viewModel.onEvent(EpisodesUiEvent.OnToggleSortMenu)
            viewModel.onEvent(EpisodesUiEvent.OnDismissSortMenu)
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("gen"))
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchClick)

            // Then
            assertEquals(BookVoiceSearchState.Listening(transcript = ""), getLoadedState().voiceSearch)
            assertTrue(states.all { state -> (state as EpisodesUiState.Loaded).areCoverAnimationsEnabled })
        }

    @Test
    fun `GIVEN the voice search listening WHEN the covers may move THEN keeps listening`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchClick)

        // When
        areCoverAnimationsEnabled.value = true

        // Then
        assertEquals(BookVoiceSearchState.Listening(transcript = ""), getLoadedState().voiceSearch)
    }

    @Test
    fun `GIVEN a voice result not searched yet WHEN the covers may move THEN the sheet closes with the spoken text`() =
        viewModelStore.runTest {
            // Given
            // Why: the result's search and the covers' answer wait their turn, as on the main thread.
            Dispatchers.setMain(StandardTestDispatcher(testScheduler))
            prepareScenario()
            advanceUntilIdle()
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchClick)
            advanceUntilIdle()
            val states = mutableListOf<EpisodesUiState.Loaded>()
            backgroundScope.launch {
                viewModel.uiState.collect { state -> (state as? EpisodesUiState.Loaded)?.let(states::add) }
            }

            // When
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchResult("genesis 3"))
            areCoverAnimationsEnabled.value = true
            advanceUntilIdle()

            // Then
            assertTrue(states.any { state -> state.areCoverAnimationsEnabled && state.searchQuery.isEmpty() })
            val firstHidden = states.first { state -> state.voiceSearch == BookVoiceSearchState.Hidden }
            assertEquals("genesis 3", firstHidden.searchQuery)
        }

    @Test
    fun `GIVEN the catalog loading WHEN the covers may move THEN keeps Loading`() = viewModelStore.runTest {
        // Given
        prepareScenario(catalogModel = EpisodeCatalogModel.Loading)

        // When
        areCoverAnimationsEnabled.value = true

        // Then
        assertEquals(EpisodesUiState.Loading, viewModel.uiState.value)
    }

    private fun createCatalog(seriesProgress: EpisodeSeriesProgressModel): EpisodeCatalogModel =
        EpisodeCatalogModel.Loaded(
            series = listOf(seriesProgress),
            comingSoonBookIds = emptyList(),
            hasFailedSeries = false,
        )

    private fun comingSoonBook(
        bookId: BookId,
        name: String,
    ): EpisodeBookUiModel = EpisodeBookUiModel(
        bookId = bookId,
        name = name,
        coverUrl = null,
        listenedCount = 0,
        episodeCount = 0,
        percent = 0,
        isCompleted = false,
        isComingSoon = true,
        unstartedAccess = null,
    )

    private fun getLoadedState(): EpisodesUiState.Loaded = viewModel.uiState.value as EpisodesUiState.Loaded

    private fun TestScope.prepareScenario(
        catalogModel: EpisodeCatalogModel = fullCatalog,
        language: Language = Language.ENGLISH,
        isPro: Boolean = false,
        isProKnown: Boolean = true,
    ) {
        catalog = MutableStateFlow(catalogModel)
        appLanguage = MutableStateFlow(language)
        controller = FakeEpisodePlaybackController()
        commands = mutableListOf()
        trackedEvents = mutableListOf()
        actions = mutableListOf()
        catalogSubscriptions = 0
        val navigator = Navigator()
        val trackEvent = TrackEvent { name, params -> trackedEvents += name to params }
        val languagePicker = EpisodeLanguagePicker()
        booksRepository = FakeBooksRepository(emptyList())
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
                    observeIsProUser = { if (isProKnown) MutableStateFlow(isPro) else emptyFlow() },
                    observeUnreadPlanBooks = { MutableStateFlow(emptyList()) },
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
                observeEpisodeDownloads = { downloads },
                observeEpisodeDownloadedBooks = {
                    (downloads).map { model ->
                        EpisodeDownloadedBooksModel(
                            isSupported = model.isSupported,
                            bookIds = model.downloads.map { download -> download.key.bookId }.toSet(),
                        )
                    }
                },
                observeEpisodeCatalog = {
                    catalogSubscriptions++
                    catalog
                },
                localeObserver = EpisodeLocaleObserver(
                    getAppLanguageFlow = { appLanguage },
                    loadEpisodeBookNames = { language -> namesByLanguage.getValue(language) },
                ),
                observeSeriesCoverAnimationsEnabled = { areCoverAnimationsEnabled },
            )
        }
        backgroundScope.launch { viewModel.uiAction.collect { action -> actions += action } }
    }
}
