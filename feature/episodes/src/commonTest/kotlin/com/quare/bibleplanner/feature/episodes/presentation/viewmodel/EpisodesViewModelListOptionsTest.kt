package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import com.quare.bibleplanner.core.books.domain.usecase.FindScripturePassagesUseCase
import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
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
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.presentation.testing.ViewModelTestStore
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.search.domain.usecase.impl.MatchNamesUseCase
import com.quare.bibleplanner.core.search.presentation.model.FilterOptionModel
import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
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
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeFilterType
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodesViewModelListOptionsTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val viewModelStore = ViewModelTestStore(testDispatcher)
    private val namesByLanguage = mapOf(
        Language.ENGLISH to mapOf(
            BookId.GEN to "Genesis",
            BookId.EXO to "Exodus",
            BookId.MAT to "Matthew",
            BookId.JHN to "John",
            BookId.REV to "Revelation",
        ),
        Language.PORTUGUESE_BRAZIL to mapOf(
            BookId.GEN to "Gênesis",
            BookId.EXO to "Êxodo",
            BookId.MAT to "Mateus",
            BookId.JHN to "João",
            BookId.REV to "Apocalipse",
        ),
    )

    // Genesis heard partway, Exodus untouched, Matthew heard to the end, John coming.
    // Revelation was only heard in an episode no longer published, so it counts as not started.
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
        episodes = listOf(episode(1)),
    )
    private val matthew = seriesProgress(
        bookId = BookId.MAT,
        episodes = listOf(episode(0), episode(1)),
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
    private val revelation = seriesProgress(
        bookId = BookId.REV,
        episodes = listOf(episode(1)),
        progress = listOf(
            progress(
                episode = 5,
                positionSeconds = 100.0,
            ),
        ),
    )
    private val catalogModel = EpisodeCatalogModel.Loaded(
        series = listOf(genesis, exodus, matthew, revelation),
        comingSoonBookIds = listOf(BookId.JHN),
        hasFailedSeries = false,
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
            bookId = BookId.MAT,
            chapterCount = 28,
        ),
        book(
            bookId = BookId.JHN,
            chapterCount = 21,
        ),
        book(
            bookId = BookId.REV,
            chapterCount = 22,
        ),
    )
    private lateinit var viewModel: EpisodesViewModel
    private lateinit var downloads: MutableStateFlow<EpisodeDownloadsModel>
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
    fun `GIVEN no order picked WHEN opening the tab THEN lists the series in the Bible groups`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            val state = getLoadedState()

            // Then
            assertNull(state.sortOrder)
            assertEquals(emptyList(), state.sortedBooks)
            assertEquals(listOf(BookId.GEN, BookId.EXO, BookId.MAT, BookId.JHN, BookId.REV), state.groupedBookIds())
        }

    @Test
    fun `GIVEN Portuguese names WHEN sorting A to Z THEN lists every book by name ignoring accents without groups`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(language = Language.PORTUGUESE_BRAZIL)

            // When
            viewModel.onEvent(EpisodesUiEvent.OnSortOrderSelect(NameSortOrder.AlphabeticalAscending))

            // Then
            val state = getLoadedState()
            assertEquals(NameSortOrder.AlphabeticalAscending, state.sortOrder)
            assertEquals(
                listOf("Apocalipse", "Êxodo", "Gênesis", "João", "Mateus"),
                state.sortedBooks.map { book -> book.name },
            )
            assertEquals(emptyList(), state.groups)
        }

    @Test
    fun `GIVEN the tab WHEN sorting Z to A THEN lists every book by name in reverse with those coming soon`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodesUiEvent.OnSortOrderSelect(NameSortOrder.AlphabeticalDescending))

            // Then
            val state = getLoadedState()
            assertEquals(
                listOf("Revelation", "Matthew", "John", "Genesis", "Exodus"),
                state.sortedBooks.map { book -> book.name },
            )
            assertTrue(state.sortedBooks.single { book -> book.bookId == BookId.JHN }.isComingSoon)
            assertEquals(emptyList(), state.groups)
        }

    @Test
    fun `GIVEN A to Z on WHEN picking A to Z again THEN goes back to the Bible groups`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        viewModel.onEvent(EpisodesUiEvent.OnSortOrderSelect(NameSortOrder.AlphabeticalAscending))

        // When
        viewModel.onEvent(EpisodesUiEvent.OnSortOrderSelect(NameSortOrder.AlphabeticalAscending))

        // Then
        val state = getLoadedState()
        assertNull(state.sortOrder)
        assertEquals(emptyList(), state.sortedBooks)
        assertEquals(listOf(BookId.GEN, BookId.EXO, BookId.MAT, BookId.JHN, BookId.REV), state.groupedBookIds())
    }

    @Test
    fun `GIVEN the tab WHEN sorting THEN keeps the continue card`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodesUiEvent.OnSortOrderSelect(NameSortOrder.AlphabeticalAscending))

        // Then
        assertEquals(BookId.GEN, getLoadedState().continueListening?.bookId)
    }

    @Test
    fun `GIVEN A to Z on WHEN searching THEN lists only the matching books by name`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        viewModel.onEvent(EpisodesUiEvent.OnSortOrderSelect(NameSortOrder.AlphabeticalAscending))

        // When
        viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("Genesis"))

        // Then
        assertEquals(listOf(BookId.GEN), getLoadedState().sortedBooks.map { book -> book.bookId })
    }

    @Test
    fun `GIVEN the tab WHEN filtering the Old Testament THEN lists only its books`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.OldTestament))

        // Then
        assertEquals(listOf(BookId.GEN, BookId.EXO), getLoadedState().groupedBookIds())
    }

    @Test
    fun `GIVEN a coming soon book WHEN filtering the New Testament THEN lists it with the published ones`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.NewTestament))

            // Then
            assertEquals(listOf(BookId.MAT, BookId.JHN, BookId.REV), getLoadedState().groupedBookIds())
        }

    @Test
    fun `GIVEN the Old Testament on WHEN filtering the New Testament THEN lists only the New Testament`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.OldTestament))

            // When
            viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.NewTestament))

            // Then
            assertEquals(listOf(BookId.MAT, BookId.JHN, BookId.REV), getLoadedState().groupedBookIds())
        }

    @Test
    fun `GIVEN progress only on an unpublished episode WHEN filtering not started THEN lists that series`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.NotStarted))

            // Then
            assertEquals(listOf(BookId.EXO, BookId.REV), getLoadedState().groupedBookIds())
        }

    @Test
    fun `GIVEN a series heard partway WHEN filtering in progress THEN lists only it`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.InProgress))

        // Then
        assertEquals(listOf(BookId.GEN), getLoadedState().groupedBookIds())
    }

    @Test
    fun `GIVEN a Pro user WHEN filtering in progress THEN lists the same series as for a free one`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isPro = true)

            // When
            viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.InProgress))

            // Then
            assertEquals(listOf(BookId.GEN), getLoadedState().groupedBookIds())
        }

    @Test
    fun `GIVEN a series heard to the end WHEN filtering completed THEN lists only it`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.Completed))

        // Then
        assertEquals(listOf(BookId.MAT), getLoadedState().groupedBookIds())
    }

    @Test
    fun `GIVEN the New Testament on WHEN filtering not started THEN lists only the books matching both`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.NewTestament))

            // When
            viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.NotStarted))

            // Then
            assertEquals(listOf(BookId.REV), getLoadedState().groupedBookIds())
        }

    @Test
    fun `GIVEN A to Z on WHEN filtering the Old Testament THEN lists only its books by name`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnSortOrderSelect(NameSortOrder.AlphabeticalAscending))

            // When
            viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.OldTestament))

            // Then
            assertEquals(listOf("Exodus", "Genesis"), getLoadedState().sortedBooks.map { book -> book.name })
        }

    @Test
    fun `GIVEN the tab WHEN turning a filter on THEN hides the continue card`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.InProgress))

        // Then
        assertNull(getLoadedState().continueListening)
    }

    @Test
    fun `GIVEN a filter on WHEN turning it off THEN shows the continue card again`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.InProgress))

        // When
        viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.InProgress))

        // Then
        assertNotNull(getLoadedState().continueListening)
    }

    @Test
    fun `GIVEN nothing downloaded WHEN filtering downloaded THEN shows the empty filter`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.Downloaded))

        // Then
        val state = getLoadedState()
        assertTrue(state.isFilterEmpty)
        assertFalse(state.isSearchEmpty)
        assertEquals(emptyList(), state.groups)
    }

    @Test
    fun `GIVEN a filter keeping series WHEN opening the tab THEN does not show the empty filter`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.Completed))

            // Then
            assertFalse(getLoadedState().isFilterEmpty)
        }

    @Test
    fun `GIVEN a filter on WHEN searching a name matching nothing THEN shows the empty search instead`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.Completed))

            // When
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("zzzzzz"))

            // Then
            val state = getLoadedState()
            assertTrue(state.isSearchEmpty)
            assertFalse(state.isFilterEmpty)
        }

    @Test
    fun `GIVEN an episode of Exodus downloaded WHEN filtering downloaded THEN lists only Exodus`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(downloadedBookIds = listOf(BookId.EXO))

            // When
            viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.Downloaded))

            // Then
            assertEquals(listOf(BookId.EXO), getLoadedState().groupedBookIds())
        }

    @Test
    fun `GIVEN the downloaded filter on WHEN an episode of Genesis finishes downloading THEN lists Genesis too`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(downloadedBookIds = listOf(BookId.EXO))
            viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.Downloaded))

            // When
            downloads.value = downloads.value.copy(
                downloads = listOf(BookId.EXO, BookId.GEN).map(::download),
            )

            // Then
            assertEquals(listOf(BookId.GEN, BookId.EXO), getLoadedState().groupedBookIds())
        }

    @Test
    fun `GIVEN the downloaded filter on WHEN a Matthew episode is still downloading THEN leaves Matthew out`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(downloadedBookIds = listOf(BookId.EXO))
            viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.Downloaded))

            // When
            downloads.value = downloads.value.copy(
                progressByKey = mapOf(downloadKey(BookId.MAT) to 0.5f),
            )

            // Then
            assertEquals(listOf(BookId.EXO), getLoadedState().groupedBookIds())
        }

    @Test
    fun `GIVEN downloads supported WHEN turning a filter on THEN offers every filter with it selected`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.Completed))

            // Then
            assertEquals(
                EpisodeFilterType.entries.map { filterType ->
                    FilterOptionModel(
                        type = filterType,
                        isSelected = filterType == EpisodeFilterType.Completed,
                    )
                },
                getLoadedState().filterOptions,
            )
        }

    @Test
    fun `GIVEN downloads not supported WHEN opening the tab THEN does not offer the downloaded filter`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isDownloadSupported = false)

            // When
            val options = getLoadedState().filterOptions

            // Then
            assertFalse(options.any { option -> option.type == EpisodeFilterType.Downloaded })
            assertEquals(EpisodeFilterType.entries.size - 1, options.size)
        }

    @Test
    fun `GIVEN the downloads failing WHEN opening the tab THEN lists the series without the downloaded filter`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(downloadsFlow = flow { error("downloads unavailable") })

            // When
            val state = getLoadedState()

            // Then
            assertFalse(state.filterOptions.any { option -> option.type == EpisodeFilterType.Downloaded })
            assertEquals(5, state.groupedBookIds().size)
        }

    @Test
    fun `GIVEN the downloaded filter on WHEN downloads stop being supported THEN lists every series again`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.Downloaded))

            // When
            downloads.value = downloads.value.copy(isSupported = false)

            // Then
            val state = getLoadedState()
            assertFalse(state.isFilterEmpty)
            assertEquals(5, state.groupedBookIds().size)
        }

    @Test
    fun `GIVEN the New Testament on WHEN misspelling Exodus THEN neither lists nor suggests it`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.NewTestament))

            // When
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("Exodos"))

            // Then
            val state = getLoadedState()
            assertFalse(BookId.EXO in state.groupedBookIds())
            assertFalse(
                state.searchCorrection
                    ?.suggestions
                    .orEmpty()
                    .any { suggestion -> suggestion.id == BookId.EXO },
            )
        }

    @Test
    fun `GIVEN no filter WHEN misspelling Exodus THEN lists it`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("Exodos"))

        // Then
        assertEquals(listOf(BookId.EXO), getLoadedState().groupedBookIds())
    }

    @Test
    fun `GIVEN the New Testament on WHEN searching a chapter of Genesis THEN shows nothing for Genesis`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.NewTestament))

            // When
            viewModel.onEvent(EpisodesUiEvent.OnSearchQueryChange("Genesis 1"))

            // Then
            val state = getLoadedState()
            assertEquals(emptyList(), state.searchEpisodes)
            assertFalse(BookId.GEN in state.groupedBookIds())
        }

    @Test
    fun `GIVEN the sort menu closed WHEN toggling it THEN opens it and tracks the opening`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(EpisodesUiEvent.OnToggleSortMenu)

        // Then
        assertTrue(getLoadedState().isSortMenuVisible)
        assertEquals(
            listOf(AnalyticsEventNames.EPISODES_SORT_MENU_OPENED to emptyMap<String, Any>()),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN the sort menu open WHEN dismissing it THEN closes it and tracks the dismissal`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnToggleSortMenu)
            trackedEvents.clear()

            // When
            viewModel.onEvent(EpisodesUiEvent.OnDismissSortMenu)

            // Then
            assertFalse(getLoadedState().isSortMenuVisible)
            assertEquals(
                listOf(AnalyticsEventNames.EPISODES_SORT_MENU_DISMISSED to emptyMap<String, Any>()),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the filter menu closed WHEN toggling it THEN opens it and tracks the opening`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(EpisodesUiEvent.OnToggleFilterMenu)

            // Then
            assertTrue(getLoadedState().isFilterMenuVisible)
            assertEquals(
                listOf(AnalyticsEventNames.EPISODES_FILTER_MENU_OPENED to emptyMap<String, Any>()),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the filter menu open WHEN dismissing it THEN closes it and tracks the dismissal`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnToggleFilterMenu)
            trackedEvents.clear()

            // When
            viewModel.onEvent(EpisodesUiEvent.OnDismissFilterMenu)

            // Then
            assertFalse(getLoadedState().isFilterMenuVisible)
            assertEquals(
                listOf(AnalyticsEventNames.EPISODES_FILTER_MENU_DISMISSED to emptyMap<String, Any>()),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the sort menu open WHEN picking Z to A THEN closes the menu and tracks the new order`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnToggleSortMenu)
            trackedEvents.clear()

            // When
            viewModel.onEvent(EpisodesUiEvent.OnSortOrderSelect(NameSortOrder.AlphabeticalDescending))

            // Then
            assertFalse(getLoadedState().isSortMenuVisible)
            assertEquals(
                listOf(
                    AnalyticsEventNames.EPISODES_SORT_CHANGED to mapOf<String, Any>(
                        AnalyticsParams.SORT_ORDER to "alphabetical_descending",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN Z to A on WHEN picking Z to A again THEN does not track a sort change`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        viewModel.onEvent(EpisodesUiEvent.OnSortOrderSelect(NameSortOrder.AlphabeticalDescending))
        trackedEvents.clear()

        // When
        viewModel.onEvent(EpisodesUiEvent.OnSortOrderSelect(NameSortOrder.AlphabeticalDescending))

        // Then
        assertEquals(emptyList(), trackedEvents)
    }

    @Test
    fun `GIVEN the filter menu open WHEN turning a filter on THEN closes the menu and tracks it as on`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(EpisodesUiEvent.OnToggleFilterMenu)
            trackedEvents.clear()

            // When
            viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.OldTestament))

            // Then
            assertFalse(getLoadedState().isFilterMenuVisible)
            assertEquals(
                listOf(
                    AnalyticsEventNames.EPISODES_FILTER_TOGGLED to mapOf<String, Any>(
                        AnalyticsParams.FILTER_TYPE to "old_testament",
                        AnalyticsParams.IS_ACTIVE to true,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a filter on WHEN turning it off THEN tracks it as off`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.NotStarted))
        trackedEvents.clear()

        // When
        viewModel.onEvent(EpisodesUiEvent.OnToggleFilter(EpisodeFilterType.NotStarted))

        // Then
        assertEquals(
            listOf(
                AnalyticsEventNames.EPISODES_FILTER_TOGGLED to mapOf<String, Any>(
                    AnalyticsParams.FILTER_TYPE to "not_started",
                    AnalyticsParams.IS_ACTIVE to false,
                ),
            ),
            trackedEvents,
        )
    }

    private fun getLoadedState(): EpisodesUiState.Loaded = viewModel.uiState.value as EpisodesUiState.Loaded

    private fun EpisodesUiState.Loaded.groupedBookIds(): List<BookId> =
        groups.flatMap { group -> group.books.map { book -> book.bookId } }

    private fun downloadKey(bookId: BookId): EpisodeDownloadKeyModel = EpisodeDownloadKeyModel(
        bookId = bookId,
        episode = 1,
        language = Language.ENGLISH,
    )

    private fun download(bookId: BookId): EpisodeDownloadModel = EpisodeDownloadModel(
        key = downloadKey(bookId),
        version = 1,
        sizeBytes = 1_000,
        downloadedAtEpochMillis = 0,
    )

    private fun prepareScenario(
        language: Language = Language.ENGLISH,
        isPro: Boolean = false,
        isDownloadSupported: Boolean = true,
        downloadedBookIds: List<BookId> = emptyList(),
        downloadsFlow: Flow<EpisodeDownloadsModel>? = null,
    ) {
        downloads = MutableStateFlow(
            EpisodeDownloadsModel(
                isSupported = isDownloadSupported,
                downloads = downloadedBookIds.map(::download),
                progressByKey = emptyMap(),
            ),
        )
        trackedEvents = mutableListOf()
        val appLanguage = MutableStateFlow(language)
        val controller = FakeEpisodePlaybackController()
        val navigator = Navigator()
        val trackEvent = TrackEvent { name, params -> trackedEvents += name to params }
        val languagePicker = EpisodeLanguagePicker()
        val booksRepository = FakeBooksRepository(bibleBooks)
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
                    observeIsProUser = { MutableStateFlow(isPro) },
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
                observeEpisodeDownloads = { downloadsFlow ?: downloads },
                observeEpisodeDownloadedBooks = {
                    (downloadsFlow ?: downloads).map { model ->
                        EpisodeDownloadedBooksModel(
                            isSupported = model.isSupported,
                            bookIds = model.downloads.map { download -> download.key.bookId }.toSet(),
                        )
                    }
                },
                observeEpisodeCatalog = { MutableStateFlow(catalogModel) },
                localeObserver = EpisodeLocaleObserver(
                    getAppLanguageFlow = { appLanguage },
                    loadEpisodeBookNames = { language -> namesByLanguage.getValue(language) },
                ),
                observeSeriesCoverAnimationsEnabled = { MutableStateFlow(false) },
            )
        }
    }
}
