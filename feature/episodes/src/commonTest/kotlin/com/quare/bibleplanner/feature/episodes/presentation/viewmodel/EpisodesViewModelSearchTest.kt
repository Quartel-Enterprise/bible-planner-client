package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import com.quare.bibleplanner.core.books.domain.usecase.FindScripturePassagesUseCase
import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import com.quare.bibleplanner.core.books.presentation.model.BookMicrophone
import com.quare.bibleplanner.core.books.presentation.model.BookMicrophonePickerModel
import com.quare.bibleplanner.core.books.presentation.model.BookReferenceNoticeModel
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchFailure
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchState
import com.quare.bibleplanner.core.books.presentation.search.BookNameSearch
import com.quare.bibleplanner.core.books.presentation.search.BookSearch
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackStarter
import com.quare.bibleplanner.core.chapterlistening.testing.FakeEpisodePlaybackController
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadedBooksModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadsModel
import com.quare.bibleplanner.core.episodes.domain.resolver.ContinueEpisodeSelector
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeSuggestionSelector
import com.quare.bibleplanner.core.episodes.domain.resolver.SeriesProgressSummarizer
import com.quare.bibleplanner.core.episodes.testing.book
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.presentation.testing.ViewModelTestStore
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.search.domain.usecase.impl.MatchNamesUseCase
import com.quare.bibleplanner.core.search.presentation.model.SearchCorrectionModel
import com.quare.bibleplanner.core.search.presentation.model.SearchSuggestionModel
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
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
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
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodesViewModelSearchTest {
    private val downloads = MutableStateFlow(
        EpisodeDownloadsModel(
            isSupported = true,
            downloads = emptyList(),
            progressByKey = emptyMap(),
        ),
    )

    private val testDispatcher = UnconfinedTestDispatcher()
    private val viewModelStore = ViewModelTestStore(testDispatcher)
    private val namesByLanguage = mapOf(
        Language.ENGLISH to mapOf(
            BookId.GEN to "Genesis",
            BookId.EXO to "Exodus",
            BookId.JOB to "Job",
            BookId.JHN to "John",
        ),
        Language.PORTUGUESE_BRAZIL to mapOf(
            BookId.GEN to "Gênesis",
            BookId.EXO to "Êxodo",
            BookId.JOB to "Jó",
            BookId.JHN to "João",
        ),
    )
    private val genesis = seriesProgress(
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
                chapters = 3..5,
            ),
        ),
    )
    private val exodus = seriesProgress(
        bookId = BookId.EXO,
        episodes = listOf(
            episode(
                number = 1,
                chapters = 1..3,
            ),
        ),
    )
    private val job = seriesProgress(
        bookId = BookId.JOB,
        episodes = listOf(
            episode(
                number = 1,
                chapters = 1..1,
            ),
        ),
    )
    private val john = seriesProgress(
        bookId = BookId.JHN,
        episodes = listOf(
            episode(
                number = 1,
                chapters = 1..1,
            ),
        ),
    )
    private val bibleBooks = listOf(
        book(
            bookId = BookId.GEN,
            chapterCount = 50,
        ),
        book(
            bookId = BookId.EXO,
            chapterCount = 40,
        ),
        book(
            bookId = BookId.JOB,
            chapterCount = 42,
        ),
        book(
            bookId = BookId.JHN,
            chapterCount = 21,
        ),
    )
    private val microphones = listOf(
        BookMicrophone(
            id = BUILT_IN_MICROPHONE,
            name = "Built-in",
        ),
        BookMicrophone(
            id = USB_MICROPHONE,
            name = "USB",
        ),
    )
    private lateinit var viewModel: EpisodesViewModel
    private lateinit var controller: FakeEpisodePlaybackController
    private lateinit var commands: MutableList<NavigationCommand>
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var actions: MutableList<EpisodesUiAction>
    private lateinit var booksRepository: FakeBooksRepository
    private lateinit var catalog: MutableStateFlow<EpisodeCatalogModel>

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN a free user WHEN searching a chapter THEN lists the locked episode covering it above its series`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("genesis 3"))

            // Then
            val state = getLoadedState()
            val searchEpisode = state.searchEpisodes.single()
            assertEquals(BookId.GEN, searchEpisode.bookId)
            assertEquals("Genesis", searchEpisode.bookName)
            assertEquals(2, searchEpisode.row.number)
            assertTrue(searchEpisode.row.isLocked)
            assertEquals(listOf(BookId.GEN), getShownBookIds())
            assertNull(state.searchNotice)
            assertNull(state.searchCorrection)
            assertNull(state.continueListening)
            assertFalse(state.isSearchEmpty)
        }

    @Test
    fun `GIVEN a Pro user WHEN searching a chapter THEN lists the episode covering it unlocked`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isPro = true)

            // When
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("genesis 3"))

            // Then
            assertFalse(
                getLoadedState()
                    .searchEpisodes
                    .single()
                    .row.isLocked,
            )
        }

    @Test
    fun `GIVEN no Bible chapters loaded yet WHEN searching a chapter THEN searches the book name instead`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(bibleBooks = emptyList())

            // When
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("genesis 3"))

            // Then
            assertTrue(getLoadedState().searchEpisodes.isEmpty())
        }

    @Test
    fun `GIVEN the Bible chapters loading late WHEN they arrive THEN the reference shows its episodes`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(bibleBooks = emptyList())
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("genesis 3"))

            // When
            booksRepository.books.value = bibleBooks

            // Then
            assertEquals(listOf(2), getLoadedState().searchEpisodes.map { it.row.number })
        }

    @Test
    fun `GIVEN a chapter the book does not have WHEN searching it THEN tells so and the search is not empty`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("genesis 60"))

            // Then
            val state = getLoadedState()
            assertEquals(
                BookReferenceNoticeModel.ChapterNotFound(
                    bookName = "Genesis",
                    chapterNumber = 60,
                    chapterCount = 50,
                ),
                state.searchNotice,
            )
            assertFalse(state.isSearchEmpty)
            assertTrue(state.searchEpisodes.isEmpty())
        }

    @Test
    fun `GIVEN a misspelled name WHEN searching THEN shows the closest series and the correction`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("genesys"))

            // Then
            val state = getLoadedState()
            assertEquals(
                SearchCorrectionModel<BookId>(
                    shownName = "Genesis",
                    typedQuery = "genesys",
                    suggestions = emptyList(),
                ),
                state.searchCorrection,
            )
            assertEquals(listOf(BookId.GEN), getShownBookIds())
        }

    @Test
    fun `GIVEN a correction WHEN clicking a suggestion THEN searches its name showing only that book`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(language = Language.PORTUGUESE_BRAZIL)
            val suggestion = SearchSuggestionModel<BookId>(
                id = BookId.JOB,
                name = "Jó",
            )

            // When
            viewModel.onEvent(EpisodesUiEvent.OnSearchSuggestionClick(suggestion))

            // Then
            assertEquals("Jó", getLoadedState().searchQuery)
            assertEquals(listOf(BookId.JOB), getShownBookIds())
            assertEquals(
                listOf(
                    "episodes_search_suggestion_clicked" to mapOf<String, Any>("book_id" to "job"),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a clicked suggestion WHEN typing its name again THEN shows every book containing it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(language = Language.PORTUGUESE_BRAZIL)
            viewModel.onEvent(
                EpisodesUiEvent.OnSearchSuggestionClick(
                    SearchSuggestionModel<BookId>(
                        id = BookId.JOB,
                        name = "Jó",
                    ),
                ),
            )
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("J"))

            // When
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("Jó"))

            // Then
            assertEquals(listOf(BookId.JOB, BookId.JHN), getShownBookIds())
        }

    @Test
    fun `GIVEN an episode heard partway in Portuguese WHEN clicking it in the search THEN goes on in Portuguese`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isPro = true)
            catalog.value = EpisodeCatalogModel.Loaded(
                series = listOf(
                    genesis.copy(
                        progress = listOf(
                            progress(
                                episode = 2,
                                language = Language.PORTUGUESE_BRAZIL,
                                positionSeconds = 700.0,
                            ),
                        ),
                    ),
                ),
                comingSoonBookIds = emptyList(),
                hasFailedSeries = false,
            )

            // When
            viewModel.onEvent(
                EpisodesUiEvent.OnSearchEpisodeClick(
                    bookId = BookId.GEN,
                    episodeNumber = 2,
                ),
            )

            // Then
            assertEquals(Language.PORTUGUESE_BRAZIL, controller.startedRequests.single().language)
        }

    @Test
    fun `GIVEN only the app language downloaded WHEN clicking an episode heard in another THEN plays the download`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isPro = true)
            catalog.value = EpisodeCatalogModel.Loaded(
                series = listOf(
                    genesis.copy(
                        progress = listOf(
                            progress(
                                episode = 2,
                                language = Language.PORTUGUESE_BRAZIL,
                                positionSeconds = 700.0,
                            ),
                        ),
                    ),
                ),
                comingSoonBookIds = emptyList(),
                hasFailedSeries = false,
            )
            downloads.value = downloads.value.copy(
                downloads = listOf(
                    EpisodeDownloadModel(
                        key = EpisodeDownloadKeyModel(
                            bookId = BookId.GEN,
                            episode = 2,
                            language = Language.ENGLISH,
                        ),
                        version = 1,
                        sizeBytes = 1,
                        downloadedAtEpochMillis = 0,
                    ),
                ),
            )

            // When
            viewModel.onEvent(
                EpisodesUiEvent.OnSearchEpisodeClick(
                    bookId = BookId.GEN,
                    episodeNumber = 2,
                ),
            )

            // Then
            assertEquals(Language.ENGLISH, controller.startedRequests.single().language)
        }

    @Test
    fun `GIVEN a free user WHEN clicking a Pro search episode THEN opens the paywall and tracks it locked`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(
                EpisodesUiEvent.OnSearchEpisodeClick(
                    bookId = BookId.GEN,
                    episodeNumber = 2,
                ),
            )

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
                        "source" to "episodes_search",
                    ),
                ),
                trackedEvents.filter { (name, _) -> name == "episode_clicked" },
            )
        }

    @Test
    fun `GIVEN a signed out user WHEN clicking a Pro search episode THEN opens the paywall`() = viewModelStore.runTest {
        // Given
        prepareScenario(userId = null)

        // When
        viewModel.onEvent(
            EpisodesUiEvent.OnSearchEpisodeClick(
                bookId = BookId.GEN,
                episodeNumber = 2,
            ),
        )

        // Then
        assertTrue(controller.startedRequests.isEmpty())
        assertEquals(
            listOf<NavigationCommand>(
                NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.EPISODES)),
            ),
            commands,
        )
    }

    @Test
    fun `GIVEN a free user WHEN clicking the free introduction THEN plays it and tracks it unlocked`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(
                EpisodesUiEvent.OnSearchEpisodeClick(
                    bookId = BookId.GEN,
                    episodeNumber = 0,
                ),
            )

            // Then
            val request = controller.startedRequests.single()
            assertEquals(BookId.GEN, request.bookId)
            assertEquals(0, request.episode)
            assertTrue(commands.isEmpty())
            assertEquals(
                listOf(
                    "episode_clicked" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 0,
                        "is_locked" to false,
                        "source" to "episodes_search",
                    ),
                ),
                trackedEvents.filter { (name, _) -> name == "episode_clicked" },
            )
        }

    @Test
    fun `GIVEN a Pro user WHEN clicking a search episode THEN plays it`() = viewModelStore.runTest {
        // Given
        prepareScenario(isPro = true)

        // When
        viewModel.onEvent(
            EpisodesUiEvent.OnSearchEpisodeClick(
                bookId = BookId.GEN,
                episodeNumber = 2,
            ),
        )

        // Then
        val request = controller.startedRequests.single()
        assertEquals(BookId.GEN, request.bookId)
        assertEquals(2, request.episode)
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `GIVEN the subscription not known yet WHEN clicking a search episode THEN neither plays nor tracks it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isProKnown = false)

            // When
            viewModel.onEvent(
                EpisodesUiEvent.OnSearchEpisodeClick(
                    bookId = BookId.GEN,
                    episodeNumber = 0,
                ),
            )

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertTrue(commands.isEmpty())
            assertTrue(trackedEvents.none { (name, _) -> name == "episode_clicked" })
        }

    @Test
    fun `GIVEN an episode not in the catalog WHEN clicking it THEN neither plays nor tracks it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isPro = true)

            // When
            viewModel.onEvent(
                EpisodesUiEvent.OnSearchEpisodeClick(
                    bookId = BookId.GEN,
                    episodeNumber = 9,
                ),
            )

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertTrue(trackedEvents.none { (name, _) -> name == "episode_clicked" })
        }

    @Test
    fun `GIVEN a reference with episodes WHEN submitting the search THEN plays the first one`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isPro = true)
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("genesis 3"))

            // When
            viewModel.onEvent(EpisodesUiEvent.OnSearchSubmit)

            // Then
            val request = controller.startedRequests.single()
            assertEquals(BookId.GEN, request.bookId)
            assertEquals(2, request.episode)
            assertEquals(
                listOf(
                    "episode_clicked" to mapOf<String, Any>(
                        "book_id" to "gen",
                        "episode_number" to 2,
                        "is_locked" to false,
                        "source" to "episodes_search",
                    ),
                ),
                trackedEvents.filter { (name, _) -> name == "episode_clicked" },
            )
        }

    @Test
    fun `GIVEN a reference whose catalog went back to loading WHEN submitting the search THEN plays nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isPro = true)
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("genesis 3"))
            catalog.value = EpisodeCatalogModel.Loading

            // When
            viewModel.onEvent(EpisodesUiEvent.OnSearchSubmit)

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertTrue(trackedEvents.none { (name, _) -> name == "episode_clicked" })
        }

    @Test
    fun `GIVEN a typed search not tracked yet WHEN clicking a suggestion THEN tracks only the suggestion`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("genesys"))
            val suggestion = SearchSuggestionModel<BookId>(
                id = BookId.EXO,
                name = "Exodus",
            )

            // When
            viewModel.onEvent(EpisodesUiEvent.OnSearchSuggestionClick(suggestion))
            advanceTimeBy(2.seconds)
            runCurrent()

            // Then
            assertEquals(listOf("episodes_search_suggestion_clicked"), trackedEvents.map { (name, _) -> name })
        }

    @Test
    fun `GIVEN a name search without episodes WHEN submitting the search THEN plays nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isPro = true)
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("genesis"))

            // When
            viewModel.onEvent(EpisodesUiEvent.OnSearchSubmit)

            // Then
            assertTrue(controller.startedRequests.isEmpty())
            assertTrue(commands.isEmpty())
            assertTrue(trackedEvents.none { (name, _) -> name == "episode_clicked" })
        }

    @Test
    fun `GIVEN a reference typed WHEN a second passes THEN tracks the search as a reference`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("genesis 3"))

            // When
            advanceTimeBy(1.seconds)
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    "episodes_search_used" to mapOf<String, Any>(
                        "query_length" to 9,
                        "is_corrected" to false,
                        "is_reference" to true,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a misspelled name typed WHEN a second passes THEN tracks the search as corrected`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("genesys"))

            // When
            advanceTimeBy(1.seconds)
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    "episodes_search_used" to mapOf<String, Any>(
                        "query_length" to 7,
                        "is_corrected" to true,
                        "is_reference" to false,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a stored microphone WHEN clicking voice search THEN listens on it in the app language`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(storedMicrophoneId = USB_MICROPHONE)

            // When
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchClick)

            // Then
            assertEquals(BookVoiceSearchState.Listening(transcript = ""), getLoadedState().voiceSearch)
            assertEquals(
                listOf<EpisodesUiAction>(
                    EpisodesUiAction.StartVoiceRecognition(
                        languageTag = "en",
                        microphoneId = USB_MICROPHONE,
                    ),
                ),
                actions,
            )
            assertEquals(
                listOf("episodes_voice_search_started" to emptyMap<String, Any>()),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the app in Portuguese and no stored microphone WHEN clicking voice search THEN listens in Portuguese`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(language = Language.PORTUGUESE_BRAZIL)

            // When
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchClick)

            // Then
            assertEquals(
                listOf<EpisodesUiAction>(
                    EpisodesUiAction.StartVoiceRecognition(
                        languageTag = "pt-BR",
                        microphoneId = null,
                    ),
                ),
                actions,
            )
        }

    @Test
    fun `GIVEN voice search listening WHEN a transcript arrives THEN shows it in the sheet without searching`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchClick)

            // When
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchTranscript("gene"))

            // Then
            val state = getLoadedState()
            assertEquals(BookVoiceSearchState.Listening(transcript = "gene"), state.voiceSearch)
            assertEquals("", state.searchQuery)
            assertEquals(4, getShownBookIds().size)
            assertTrue(state.searchEpisodes.isEmpty())
        }

    @Test
    fun `GIVEN voice search listening WHEN the result arrives THEN closes the sheet and searches the trimmed text`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchClick)

            // When
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchResult("  genesis 3 "))

            // Then
            val state = getLoadedState()
            assertEquals(BookVoiceSearchState.Hidden, state.voiceSearch)
            assertEquals("genesis 3", state.searchQuery)
            assertEquals(listOf(2), state.searchEpisodes.map { it.row.number })
            assertEquals(
                listOf(
                    "episodes_voice_search_recognized" to mapOf<String, Any>(
                        "query_length" to 9,
                        "is_corrected" to false,
                    ),
                ),
                trackedEvents.filter { (name, _) -> name == "episodes_voice_search_recognized" },
            )
        }

    @Test
    fun `GIVEN voice search listening WHEN the result arrives THEN the sheet closes with the spoken text`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchClick)
            val states = mutableListOf<EpisodesUiState.Loaded>()
            backgroundScope.launch {
                viewModel.uiState.collect { state -> (state as? EpisodesUiState.Loaded)?.let(states::add) }
            }

            // When
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchResult("genesis 3"))

            // Then
            val firstHidden = states.first { state -> state.voiceSearch == BookVoiceSearchState.Hidden }
            assertEquals("genesis 3", firstHidden.searchQuery)
        }

    @Test
    fun `GIVEN voice search listening WHEN a misspelled result arrives THEN tracks it as corrected`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchClick)

            // When
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchResult("genesys"))

            // Then
            assertEquals(
                listOf(
                    "episodes_voice_search_recognized" to mapOf<String, Any>(
                        "query_length" to 7,
                        "is_corrected" to true,
                    ),
                ),
                trackedEvents.filter { (name, _) -> name == "episodes_voice_search_recognized" },
            )
        }

    @Test
    fun `GIVEN a typed search not tracked yet WHEN a voice result replaces it THEN tracks only the voice search`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("gen"))
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchClick)

            // When
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchResult("exodus"))
            advanceTimeBy(2.seconds)
            runCurrent()

            // Then
            assertTrue(trackedEvents.none { (name, _) -> name == "episodes_search_used" })
            assertTrue(trackedEvents.any { (name, _) -> name == "episodes_voice_search_recognized" })
        }

    @Test
    fun `GIVEN voice search listening WHEN a blank result arrives THEN asks to try again and keeps the query`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("exodus"))
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchClick)

            // When
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchResult("   "))

            // Then
            val state = getLoadedState()
            assertEquals(BookVoiceSearchState.NotUnderstood, state.voiceSearch)
            assertEquals("exodus", state.searchQuery)
            assertEquals(
                listOf(
                    "episodes_voice_search_failed" to mapOf<String, Any>("reason" to "not_understood"),
                ),
                trackedEvents.filter { (name, _) -> name.startsWith("episodes_voice_search_") && name != STARTED },
            )
        }

    @Test
    fun `GIVEN voice search hidden WHEN a late result arrives THEN changes nothing`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchResult("genesis"))

        // Then
        assertEquals("", getLoadedState().searchQuery)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN voice search listening WHEN the microphone is denied THEN shows the denied sheet and tracks it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchClick)

            // When
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchFailure(BookVoiceSearchFailure.MicrophoneDenied))

            // Then
            assertEquals(BookVoiceSearchState.MicrophoneDenied, getLoadedState().voiceSearch)
            assertEquals(
                listOf(
                    "episodes_voice_search_failed" to mapOf<String, Any>("reason" to "microphone_denied"),
                ),
                trackedEvents.filter { (name, _) -> name == "episodes_voice_search_failed" },
            )
        }

    @Test
    fun `GIVEN voice search listening WHEN cancelling THEN closes the sheet stops listening and tracks it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchClick)

            // When
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchCancel)

            // Then
            assertEquals(BookVoiceSearchState.Hidden, getLoadedState().voiceSearch)
            assertEquals(EpisodesUiAction.StopVoiceRecognition, actions.last())
            assertEquals(
                listOf("episodes_voice_search_cancelled" to emptyMap<String, Any>()),
                trackedEvents.filter { (name, _) -> name == "episodes_voice_search_cancelled" },
            )
        }

    @Test
    fun `GIVEN voice search hidden WHEN a late cancel arrives THEN neither stops nor tracks anything`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchCancel)

            // Then
            assertTrue(actions.isEmpty())
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN the microphone denied WHEN opening the microphone settings THEN closes the sheet and opens them`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchClick)
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchFailure(BookVoiceSearchFailure.MicrophoneDenied))

            // When
            viewModel.onEvent(EpisodesUiEvent.OnMicrophoneSettingsClick)

            // Then
            assertEquals(BookVoiceSearchState.Hidden, getLoadedState().voiceSearch)
            assertEquals(EpisodesUiAction.OpenMicrophoneSettings, actions.last())
            assertTrue(trackedEvents.any { (name, _) -> name == "episodes_microphone_settings_opened" })
        }

    @Test
    fun `GIVEN two microphones available WHEN listening THEN offers them with the default selected`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchClick)

            // When
            reportMicrophones()

            // Then
            assertEquals(
                BookMicrophonePickerModel(
                    microphones = microphones,
                    selectedId = BUILT_IN_MICROPHONE,
                ),
                getLoadedState().microphonePicker,
            )
        }

    @Test
    fun `GIVEN two microphones offered WHEN selecting the other THEN listens again on it and stores it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchClick)
            reportMicrophones()

            // When
            viewModel.onEvent(EpisodesUiEvent.OnMicrophoneSelect(USB_MICROPHONE))

            // Then
            assertEquals(
                EpisodesUiAction.StartVoiceRecognition(
                    languageTag = "en",
                    microphoneId = USB_MICROPHONE,
                ),
                actions.last(),
            )
            assertEquals(2, actions.count { it is EpisodesUiAction.StartVoiceRecognition })
            assertEquals(USB_MICROPHONE, booksRepository.voiceSearchMicrophoneId.value)
            val state = getLoadedState()
            assertIs<BookVoiceSearchState.Listening>(state.voiceSearch)
            assertEquals(USB_MICROPHONE, state.microphonePicker?.selectedId)
            assertEquals(
                listOf("episodes_microphone_selected" to mapOf<String, Any>("is_default" to false)),
                trackedEvents.filter { (name, _) -> name == "episodes_microphone_selected" },
            )
        }

    @Test
    fun `GIVEN two microphones offered WHEN selecting the one in use THEN keeps listening as it was`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnVoiceSearchClick)
            reportMicrophones()

            // When
            viewModel.onEvent(EpisodesUiEvent.OnMicrophoneSelect(BUILT_IN_MICROPHONE))

            // Then
            assertEquals(1, actions.count { it is EpisodesUiAction.StartVoiceRecognition })
            assertNull(booksRepository.voiceSearchMicrophoneId.value)
        }

    private fun reportMicrophones() {
        viewModel.onEvent(
            EpisodesUiEvent.OnMicrophonesAvailable(
                microphones = microphones,
                defaultMicrophoneId = BUILT_IN_MICROPHONE,
            ),
        )
    }

    private fun getShownBookIds(): List<BookId> =
        getLoadedState().groups.flatMap { group -> group.books.map(EpisodeBookUiModel::bookId) }

    private fun getLoadedState(): EpisodesUiState.Loaded = viewModel.uiState.value as EpisodesUiState.Loaded

    private fun TestScope.prepareScenario(
        language: Language = Language.ENGLISH,
        isPro: Boolean = false,
        isProKnown: Boolean = true,
        userId: String? = "user-1",
        bibleBooks: List<BookDataModel> = this@EpisodesViewModelSearchTest.bibleBooks,
        storedMicrophoneId: String? = null,
    ) {
        val appLanguage = MutableStateFlow(language)
        controller = FakeEpisodePlaybackController()
        commands = mutableListOf()
        trackedEvents = mutableListOf()
        actions = mutableListOf()
        booksRepository = FakeBooksRepository(bibleBooks)
        catalog = MutableStateFlow(
            EpisodeCatalogModel.Loaded(
                series = listOf(genesis, exodus, job, john),
                comingSoonBookIds = emptyList(),
                hasFailedSeries = false,
            ),
        )
        booksRepository.voiceSearchMicrophoneId.value = storedMicrophoneId
        val navigator = Navigator()
        val trackEvent = TrackEvent { name, params -> trackedEvents += name to params }
        val languagePicker = EpisodeLanguagePicker()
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
                        getAuthenticatedUserId = { userId },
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
                observeEpisodeCatalog = { catalog },
                localeObserver = EpisodeLocaleObserver(
                    getAppLanguageFlow = { appLanguage },
                    loadEpisodeBookNames = { language -> namesByLanguage.getValue(language) },
                ),
                observeSeriesCoverAnimationsEnabled = { MutableStateFlow(false) },
            )
        }
        backgroundScope.launch { viewModel.uiAction.collect { action -> actions += action } }
    }

    private companion object {
        const val BUILT_IN_MICROPHONE = "built-in"
        const val USB_MICROPHONE = "usb"
        const val STARTED = "episodes_voice_search_started"
    }
}
