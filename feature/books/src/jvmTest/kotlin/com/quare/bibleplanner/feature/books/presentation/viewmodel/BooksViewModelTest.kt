package com.quare.bibleplanner.feature.books.presentation.viewmodel

import com.quare.bibleplanner.core.books.domain.usecase.ObserveBooksScreenPreferencesUseCase
import com.quare.bibleplanner.core.books.domain.usecase.SearchBooksUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ToggleBookFavoriteUseCase
import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.books.util.getBookNames
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.books.presentation.mapper.BookCategorizationMapper
import com.quare.bibleplanner.feature.books.presentation.model.BookFilterType
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat
import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BookSearchCorrectionModel
import com.quare.bibleplanner.feature.books.presentation.model.BookSearchSuggestionModel
import com.quare.bibleplanner.feature.books.presentation.model.BookSortOrder
import com.quare.bibleplanner.feature.books.presentation.model.BookTestamentFilter
import com.quare.bibleplanner.feature.books.presentation.model.BookVoiceSearchFailure
import com.quare.bibleplanner.feature.books.presentation.model.BookVoiceSearchState
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiAction
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class BooksViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val almostSearchDebounce = 999.milliseconds
    private lateinit var viewModel: BooksViewModel
    private lateinit var repository: FakeBooksRepository
    private lateinit var actions: List<BooksUiAction>
    private lateinit var commands: List<NavigationCommand>
    private lateinit var trackedEvents: List<Pair<String, Map<String, Any>>>
    private var loginNudgeRequests = 0
    private val appLanguage = MutableStateFlow(Language.ENGLISH)

    private val genesis = BookDataModel(
        id = BookId.GEN,
        chapters = listOf(chapter(isRead = true), chapter(isRead = true)),
        isRead = true,
        isFavorite = false,
    )
    private val exodus = BookDataModel(
        id = BookId.EXO,
        chapters = listOf(chapter(isRead = true), chapter(isRead = false)),
        isRead = false,
        isFavorite = false,
    )
    private val matthew = BookDataModel(
        id = BookId.MAT,
        chapters = listOf(chapter(isRead = false)),
        isRead = false,
        isFavorite = true,
    )
    private val john = BookDataModel(
        id = BookId.JHN,
        chapters = emptyList(),
        isRead = false,
        isFavorite = false,
    )

    // Why: two names one letter away from the same typo, so the search has a tie to suggest.
    // Why: a short name contained in the others, so a tapped suggestion must not bring them along.
    private val containedBookNames = mapOf(
        BookId.GEN to "Jo",
        BookId.EXO to "Jonah",
        BookId.MAT to "Matthew",
        BookId.JHN to "Joel",
    )

    private val tiedBookNames = mapOf(
        BookId.GEN to "Jonas",
        BookId.EXO to "Jonah",
        BookId.MAT to "Matthew",
        BookId.JHN to "John",
    )

    private val defaultLocale: Locale = Locale.getDefault()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        Locale.setDefault(Locale.US)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        Locale.setDefault(defaultLocale)
    }

    @Test
    fun `GIVEN a persisted old testament WHEN opening THEN lists its books in a list`() = runTest(testDispatcher) {
        // Given
        prepareScenario(selectedTestament = BookTestamentFilter.OldTestament.name)

        // When
        val state = successState()

        // Then
        assertEquals(BookTestamentFilter.OldTestament, state.selectedTestamentFilter)
        assertEquals(BookLayoutFormat.List, state.layoutFormat)
        assertTrue(state.shouldShowTestamentToggle)
        assertEquals(
            listOf(
                BookPresentationModel(
                    id = BookId.GEN,
                    name = "Genesis",
                    chapterProgressText = "2 / 2",
                    progress = 1f,
                    percentageText = "100%",
                    isCompleted = true,
                    isFavorite = false,
                ),
                BookPresentationModel(
                    id = BookId.EXO,
                    name = "Exodus",
                    chapterProgressText = "1 / 2",
                    progress = 0.5f,
                    percentageText = "50%",
                    isCompleted = false,
                    isFavorite = false,
                ),
            ),
            state.filteredBooks,
        )
        assertEquals(listOf(BookGroup.Pentateuch), state.visibleGroups.map { it.group })
    }

    @Test
    fun `GIVEN the book names still loading WHEN the books change twice THEN reads the names once`() =
        runTest(testDispatcher) {
            // Given
            val names = CompletableDeferred<Map<BookId, String>>()
            var nameReads = 0
            createViewModel(
                loadBookNames = {
                    nameReads++
                    names.await()
                },
            )
            runCurrent()

            // When
            repository.books.value = listOf(genesis)
            runCurrent()
            repository.books.value = listOf(genesis, exodus)
            runCurrent()
            names.complete(mapOf(BookId.GEN to "Genesis", BookId.EXO to "Exodus"))
            advanceUntilIdle()

            // Then
            assertEquals(1, nameReads)
            assertEquals(listOf("Genesis", "Exodus"), successState().filteredBooks.map { it.name })
        }

    @Test
    fun `GIVEN a book without chapters WHEN opening THEN shows it with no progress`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        val state = successState()

        // Then
        val johnModel = state.books.single { it.id == BookId.JHN }
        assertEquals(0f, johnModel.progress)
        assertEquals("0 / 0", johnModel.chapterProgressText)
        assertFalse(johnModel.isCompleted)
    }

    @Test
    fun `GIVEN a persisted grid layout and new testament WHEN opening THEN restores them`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            layoutFormat = BookLayoutFormat.Grid.name,
            selectedTestament = BookTestamentFilter.NewTestament.name,
        )

        // When
        val state = successState()

        // Then
        assertEquals(BookLayoutFormat.Grid, state.layoutFormat)
        assertEquals(BookTestamentFilter.NewTestament, state.selectedTestamentFilter)
        assertEquals(listOf(BookId.MAT, BookId.JHN), state.filteredBooks.map { it.id })
    }

    @Test
    fun `GIVEN unknown persisted preferences WHEN opening THEN falls back to the defaults`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            layoutFormat = "Carousel",
            selectedTestament = "ApocryphalTestament",
        )

        // When
        val state = successState()

        // Then
        assertEquals(BookLayoutFormat.List, state.layoutFormat)
        assertEquals(BookTestamentFilter.All, state.selectedTestamentFilter)
    }

    @Test
    fun `GIVEN the books change WHEN they are emitted again THEN refreshes the list keeping the names`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            repository.books.value = listOf(genesis.copy(isFavorite = true), exodus, matthew, john)
            runCurrent()

            // Then
            val genesisModel = successState().books.first { it.id == BookId.GEN }
            assertTrue(genesisModel.isFavorite)
            assertEquals("Genesis", genesisModel.name)
        }

    @Test
    fun `GIVEN a search query WHEN typing THEN searches both testaments and scrolls to the top`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("MATT"))

            // Then
            val state = successState()
            assertEquals(listOf(BookId.MAT), state.filteredBooks.map { it.id })
            assertFalse(state.shouldShowTestamentToggle)
            assertEquals(listOf<BooksUiAction>(BooksUiAction.ScrollToTop), actions)
        }

    @Test
    fun `GIVEN a search query WHEN the typing settles THEN tracks the search once with the last query length`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnSearchQueryChange("ge"))

            // When
            advanceTimeBy(almostSearchDebounce)
            sendEvent(BooksUiEvent.OnSearchQueryChange("gen"))
            advanceUntilIdle()

            // Then
            assertEquals(
                listOf(
                    AnalyticsEventNames.BOOKS_SEARCH_USED to mapOf<String, Any>(
                        AnalyticsParams.QUERY_LENGTH to 3,
                        AnalyticsParams.IS_CORRECTED to false,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a blank search query WHEN typing THEN does not track a search`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        sendEvent(BooksUiEvent.OnSearchQueryChange("  "))
        advanceUntilIdle()

        // Then
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN an active search WHEN clearing it THEN shows the testament books again`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnSearchQueryChange("zzz"))

        // When
        sendEvent(BooksUiEvent.OnClearSearch)

        // Then
        val state = successState()
        assertEquals("", state.searchQuery)
        assertTrue(state.shouldShowTestamentToggle)
        assertEquals(listOf(BookId.GEN, BookId.EXO, BookId.MAT, BookId.JHN), state.filteredBooks.map { it.id })
    }

    @Test
    fun `GIVEN all testaments WHEN selecting the new testament THEN persists it and tracks the switch`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            sendEvent(BooksUiEvent.OnTestamentSelect(BookTestamentFilter.NewTestament))

            // Then
            assertEquals(BookTestamentFilter.NewTestament, successState().selectedTestamentFilter)
            assertEquals(listOf(BookTestamentFilter.NewTestament.name), repository.selectedTestaments)
            assertEquals(listOf<BooksUiAction>(BooksUiAction.ScrollToTop), actions)
            assertEquals(
                AnalyticsEventNames.TESTAMENT_SWITCHED to mapOf<String, Any>(AnalyticsParams.TESTAMENT to "new"),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN a book WHEN clicking it THEN opens its details`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        val book = successState().filteredBooks.first()

        // When
        sendEvent(BooksUiEvent.OnBookClick(book))

        // Then
        assertEquals(listOf<NavigationCommand>(NavigationCommand.Navigate(BookDetailsNavRoute("GEN"))), commands)
        assertEquals(
            AnalyticsEventNames.BOOK_CLICKED to mapOf<String, Any>(AnalyticsParams.BOOK_ID to "gen"),
            trackedEvents.single(),
        )
    }

    @Test
    fun `GIVEN no filter WHEN toggling only read THEN shows the completed books of every testament`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnToggleFilterMenu)

            // When
            sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.OnlyRead))

            // Then
            val state = successState()
            assertEquals(listOf(BookId.GEN), state.filteredBooks.map { it.id })
            assertFalse(state.isFilterMenuVisible)
            assertEquals(
                listOf(BookFilterType.OnlyRead),
                state.filterOptions.filter { it.isSelected }.map { it.type },
            )
            assertEquals(
                AnalyticsEventNames.BOOKS_FILTER_TOGGLED to mapOf<String, Any>(
                    AnalyticsParams.FILTER_TYPE to "only_read",
                    AnalyticsParams.IS_ACTIVE to true,
                ),
                trackedEvents.last(),
            )
            assertEquals(listOf<BooksUiAction>(BooksUiAction.ScrollToTop), actions)
        }

    @Test
    fun `GIVEN only read active WHEN toggling only unread THEN replaces it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.OnlyRead))

        // When
        sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.OnlyUnread))

        // Then
        val state = successState()
        assertEquals(listOf(BookId.EXO, BookId.MAT, BookId.JHN), state.filteredBooks.map { it.id })
        assertEquals(
            listOf(BookFilterType.OnlyUnread),
            state.filterOptions.filter { it.isSelected }.map { it.type },
        )
    }

    @Test
    fun `GIVEN only unread active WHEN toggling only read THEN replaces it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.OnlyUnread))

        // When
        sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.OnlyRead))

        // Then
        assertEquals(listOf(BookId.GEN), successState().filteredBooks.map { it.id })
    }

    @Test
    fun `GIVEN a filter active WHEN toggling it again THEN removes it and tracks it as inactive`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.OnlyUnread))

            // When
            sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.OnlyUnread))

            // Then
            val state = successState()
            assertTrue(state.filterOptions.none { it.isSelected })
            assertTrue(state.shouldShowTestamentToggle)
            assertEquals(
                AnalyticsEventNames.BOOKS_FILTER_TOGGLED to mapOf<String, Any>(
                    AnalyticsParams.FILTER_TYPE to "only_unread",
                    AnalyticsParams.IS_ACTIVE to false,
                ),
                trackedEvents.last(),
            )
        }

    @Test
    fun `GIVEN only read active WHEN toggling only read again THEN removes it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.OnlyRead))

        // When
        sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.OnlyRead))

        // Then
        assertTrue(successState().filterOptions.none { it.isSelected })
    }

    @Test
    fun `GIVEN only unread active WHEN toggling favorites THEN combines both filters`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.OnlyUnread))

        // When
        sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.Favorites))

        // Then
        assertEquals(listOf(BookId.MAT), successState().filteredBooks.map { it.id })
        assertEquals(
            AnalyticsEventNames.BOOKS_FILTER_TOGGLED to mapOf<String, Any>(
                AnalyticsParams.FILTER_TYPE to "favorites",
                AnalyticsParams.IS_ACTIVE to true,
            ),
            trackedEvents.last(),
        )
    }

    @Test
    fun `GIVEN favorites active WHEN toggling favorites again THEN removes it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.Favorites))

        // When
        sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.Favorites))

        // Then
        assertTrue(successState().filterOptions.none { it.isSelected })
    }

    @Test
    fun `GIVEN a favorite book WHEN toggling its favorite THEN unfavorites it and requests the login nudge`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            sendEvent(BooksUiEvent.OnToggleFavorite(BookId.MAT))

            // Then
            assertEquals(listOf(BookId.MAT to false), repository.favoriteUpdates)
            assertEquals(1, loginNudgeRequests)
            assertEquals(
                AnalyticsEventNames.BOOK_FAVORITE_TOGGLED to mapOf<String, Any>(
                    AnalyticsParams.BOOK_ID to "mat",
                    AnalyticsParams.IS_FAVORITE to false,
                    AnalyticsParams.SOURCE to "books_list",
                ),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN a book that is not listed WHEN toggling its favorite THEN does nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        sendEvent(BooksUiEvent.OnToggleFavorite(BookId.REV))

        // Then
        assertTrue(repository.favoriteUpdates.isEmpty())
        assertEquals(0, loginNudgeRequests)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a closed filter menu WHEN toggling and then dismissing it THEN opens and closes it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnToggleFilterMenu)
            val openedState = successState()

            // When
            sendEvent(BooksUiEvent.OnDismissFilterMenu)

            // Then
            assertTrue(openedState.isFilterMenuVisible)
            assertFalse(successState().isFilterMenuVisible)
        }

    @Test
    fun `GIVEN a closed sort menu WHEN toggling and then dismissing it THEN opens and closes it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnToggleSortMenu)
            val openedState = successState()

            // When
            sendEvent(BooksUiEvent.OnDismissSortMenu)

            // Then
            assertTrue(openedState.isSortMenuVisible)
            assertFalse(successState().isSortMenuVisible)
        }

    @Test
    fun `GIVEN no sort WHEN sorting ascending THEN sorts every book by name and tracks it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnToggleSortMenu)

        // When
        sendEvent(BooksUiEvent.OnSortOrderSelect(BookSortOrder.AlphabeticalAscending))

        // Then
        val state = successState()
        assertEquals(listOf(BookId.EXO, BookId.GEN, BookId.JHN, BookId.MAT), state.filteredBooks.map { it.id })
        assertEquals(BookSortOrder.AlphabeticalAscending, state.sortOrder)
        assertFalse(state.isSortMenuVisible)
        assertFalse(state.shouldShowTestamentToggle)
        assertEquals(
            AnalyticsEventNames.BOOKS_SORT_CHANGED to
                mapOf<String, Any>(AnalyticsParams.SORT_ORDER to "alphabetical_ascending"),
            trackedEvents.last(),
        )
        assertEquals(listOf<BooksUiAction>(BooksUiAction.ScrollToTop), actions)
    }

    @Test
    fun `GIVEN no sort WHEN sorting descending THEN sorts every group by name descending`() = runTest(testDispatcher) {
        // Given
        prepareScenario(selectedTestament = BookTestamentFilter.OldTestament.name)

        // When
        sendEvent(BooksUiEvent.OnSortOrderSelect(BookSortOrder.AlphabeticalDescending))

        // Then
        val state = successState()
        assertEquals(listOf(BookId.MAT, BookId.JHN, BookId.GEN, BookId.EXO), state.filteredBooks.map { it.id })
        assertEquals(
            listOf(BookId.GEN, BookId.EXO),
            state.visibleGroups
                .single()
                .books
                .map { it.id },
        )
        assertEquals(
            AnalyticsEventNames.BOOKS_SORT_CHANGED to
                mapOf<String, Any>(AnalyticsParams.SORT_ORDER to "alphabetical_descending"),
            trackedEvents.last(),
        )
    }

    @Test
    fun `GIVEN an ascending sort WHEN sorting ascending again THEN clears the sort without tracking`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selectedTestament = BookTestamentFilter.OldTestament.name)
            sendEvent(BooksUiEvent.OnSortOrderSelect(BookSortOrder.AlphabeticalAscending))

            // When
            sendEvent(BooksUiEvent.OnSortOrderSelect(BookSortOrder.AlphabeticalAscending))

            // Then
            val state = successState()
            assertEquals(null, state.sortOrder)
            assertEquals(listOf(BookId.GEN, BookId.EXO), state.filteredBooks.map { it.id })
            assertEquals(1, trackedEvents.count { it.first == AnalyticsEventNames.BOOKS_SORT_CHANGED })
        }

    @Test
    fun `GIVEN the list layout WHEN selecting the grid layout THEN persists it and scrolls to the top`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            sendEvent(BooksUiEvent.OnLayoutFormatSelect(BookLayoutFormat.Grid))

            // Then
            assertEquals(BookLayoutFormat.Grid, successState().layoutFormat)
            assertEquals(listOf(BookLayoutFormat.Grid.name), repository.layoutFormats)
            assertEquals(listOf<BooksUiAction>(BooksUiAction.ScrollToTop), actions)
        }

    @Test
    fun `GIVEN no persisted testament WHEN opening THEN lists every book grouped old testament first`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            val state = successState()

            // Then
            assertEquals(BookTestamentFilter.All, state.selectedTestamentFilter)
            assertTrue(state.shouldShowTestamentToggle)
            assertFalse(state.isTestamentMenuVisible)
            assertEquals(listOf(BookId.GEN, BookId.EXO, BookId.MAT, BookId.JHN), state.filteredBooks.map { it.id })
            assertEquals(
                listOf(
                    BookGroup.Pentateuch to listOf(BookId.GEN, BookId.EXO),
                    BookGroup.Gospels to listOf(BookId.MAT, BookId.JHN),
                ),
                state.visibleGroups.map { group -> group.group to group.books.map { it.id } },
            )
        }

    @Test
    fun `GIVEN all testaments WHEN new testament books are emitted first THEN groups the old testament first`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            repository.books.value = listOf(matthew, john, genesis, exodus)
            runCurrent()

            // Then
            assertEquals(
                listOf(BookGroup.Pentateuch, BookGroup.Gospels),
                successState().visibleGroups.map { it.group },
            )
        }

    @Test
    fun `GIVEN a persisted all testaments WHEN opening THEN restores it and lists every book`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selectedTestament = BookTestamentFilter.All.name)

            // When
            val state = successState()

            // Then
            assertEquals(BookTestamentFilter.All, state.selectedTestamentFilter)
            assertEquals(listOf(BookId.GEN, BookId.EXO, BookId.MAT, BookId.JHN), state.filteredBooks.map { it.id })
        }

    @Test
    fun `GIVEN the old testament selected WHEN all testaments is persisted THEN restores all testaments`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selectedTestament = BookTestamentFilter.OldTestament.name)

            // When
            repository.selectedTestament.value = BookTestamentFilter.All.name
            runCurrent()

            // Then
            val state = successState()
            assertEquals(BookTestamentFilter.All, state.selectedTestamentFilter)
            assertEquals(listOf(BookGroup.Pentateuch, BookGroup.Gospels), state.visibleGroups.map { it.group })
        }

    @Test
    fun `GIVEN a closed testament menu WHEN toggling it THEN opens it and tracks the opening`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            sendEvent(BooksUiEvent.OnToggleTestamentMenu)

            // Then
            assertTrue(successState().isTestamentMenuVisible)
            assertEquals(
                AnalyticsEventNames.BOOKS_TESTAMENT_MENU_OPENED to emptyMap<String, Any>(),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN an open testament menu WHEN toggling it again THEN closes it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnToggleTestamentMenu)

        // When
        sendEvent(BooksUiEvent.OnToggleTestamentMenu)

        // Then
        assertFalse(successState().isTestamentMenuVisible)
    }

    @Test
    fun `GIVEN an open testament menu WHEN dismissing it THEN closes it and tracks the dismissal`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnToggleTestamentMenu)

            // When
            sendEvent(BooksUiEvent.OnDismissTestamentMenu)

            // Then
            val state = successState()
            assertFalse(state.isTestamentMenuVisible)
            assertEquals(BookTestamentFilter.All, state.selectedTestamentFilter)
            assertTrue(repository.selectedTestaments.isEmpty())
            assertEquals(
                AnalyticsEventNames.BOOKS_TESTAMENT_MENU_DISMISSED to emptyMap<String, Any>(),
                trackedEvents.last(),
            )
        }

    @Test
    fun `GIVEN an open testament menu WHEN selecting a testament THEN closes the menu`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnToggleTestamentMenu)

        // When
        sendEvent(BooksUiEvent.OnTestamentSelect(BookTestamentFilter.OldTestament))

        // Then
        val state = successState()
        assertFalse(state.isTestamentMenuVisible)
        assertEquals(BookTestamentFilter.OldTestament, state.selectedTestamentFilter)
    }

    @Test
    fun `GIVEN an open testament menu WHEN selecting the current testament THEN only closes the menu`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnToggleTestamentMenu)

            // When
            sendEvent(BooksUiEvent.OnTestamentSelect(BookTestamentFilter.All))

            // Then
            val state = successState()
            assertFalse(state.isTestamentMenuVisible)
            assertEquals(BookTestamentFilter.All, state.selectedTestamentFilter)
            assertTrue(repository.selectedTestaments.isEmpty())
            assertTrue(actions.isEmpty())
            assertEquals(
                listOf(AnalyticsEventNames.BOOKS_TESTAMENT_MENU_OPENED),
                trackedEvents.map { it.first },
            )
        }

    @Test
    fun `GIVEN all testaments WHEN selecting the old testament THEN lists only its books and tracks old`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            sendEvent(BooksUiEvent.OnTestamentSelect(BookTestamentFilter.OldTestament))

            // Then
            val state = successState()
            assertEquals(listOf(BookId.GEN, BookId.EXO), state.filteredBooks.map { it.id })
            assertEquals(listOf(BookGroup.Pentateuch), state.visibleGroups.map { it.group })
            assertEquals(listOf(BookTestamentFilter.OldTestament.name), repository.selectedTestaments)
            assertEquals(
                AnalyticsEventNames.TESTAMENT_SWITCHED to mapOf<String, Any>(AnalyticsParams.TESTAMENT to "old"),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN the new testament WHEN selecting all testaments THEN lists every book persists it and tracks all`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selectedTestament = BookTestamentFilter.NewTestament.name)

            // When
            sendEvent(BooksUiEvent.OnTestamentSelect(BookTestamentFilter.All))

            // Then
            val state = successState()
            assertEquals(BookTestamentFilter.All, state.selectedTestamentFilter)
            assertEquals(listOf(BookId.GEN, BookId.EXO, BookId.MAT, BookId.JHN), state.filteredBooks.map { it.id })
            assertEquals(listOf(BookGroup.Pentateuch, BookGroup.Gospels), state.visibleGroups.map { it.group })
            assertEquals(listOf(BookTestamentFilter.All.name), repository.selectedTestaments)
            assertEquals(listOf<BooksUiAction>(BooksUiAction.ScrollToTop), actions)
            assertEquals(
                AnalyticsEventNames.TESTAMENT_SWITCHED to mapOf<String, Any>(AnalyticsParams.TESTAMENT to "all"),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN the old testament WHEN searching a new testament book THEN finds it and hides the testament chip`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selectedTestament = BookTestamentFilter.OldTestament.name)

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("MATT"))

            // Then
            val state = successState()
            assertEquals(listOf(BookId.MAT), state.filteredBooks.map { it.id })
            assertFalse(state.shouldShowTestamentToggle)
        }

    @Test
    fun `GIVEN the new testament WHEN toggling the only read filter THEN shows the completed old testament books`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selectedTestament = BookTestamentFilter.NewTestament.name)

            // When
            sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.OnlyRead))

            // Then
            val state = successState()
            assertEquals(listOf(BookId.GEN), state.filteredBooks.map { it.id })
            assertFalse(state.shouldShowTestamentToggle)
        }

    @Test
    fun `GIVEN loaded books WHEN a native UI watches the state THEN receives the current state`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val states = mutableListOf<BooksUiState>()

            // When
            viewModel.stateWatcher.observe { states += it }

            // Then
            assertEquals(listOf(viewModel.uiState.value), states)
            assertIs<BooksUiState.Success>(states.single())
        }

    @Test
    fun `GIVEN a native UI watches the state WHEN selecting a testament THEN receives the updated state`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val states = mutableListOf<BooksUiState>()
            viewModel.stateWatcher.observe { states += it }

            // When
            sendEvent(BooksUiEvent.OnTestamentSelect(BookTestamentFilter.NewTestament))

            // Then
            assertEquals(
                BookTestamentFilter.NewTestament,
                assertIs<BooksUiState.Success>(states.last()).selectedTestamentFilter,
            )
        }

    @Test
    fun `GIVEN a native UI watches the actions WHEN selecting a testament THEN receives the scroll to top`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            val watchedActions = mutableListOf<BooksUiAction>()
            viewModel.actionWatcher.observe { watchedActions += it }

            // When
            sendEvent(BooksUiEvent.OnTestamentSelect(BookTestamentFilter.NewTestament))

            // Then
            assertEquals(listOf<BooksUiAction>(BooksUiAction.ScrollToTop), watchedActions)
        }

    @Test
    fun `GIVEN the books in English WHEN the app language changes THEN renames and searches in the new language`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            Locale.setDefault(Locale.forLanguageTag("pt-BR"))

            // When
            appLanguage.value = Language.PORTUGUESE_BRAZIL
            // Why: the names load from the resources off the test dispatcher, so this waits for the renamed state.
            viewModel.uiState.first { state ->
                (state as? BooksUiState.Success)?.books?.any { it.name == PORTUGUESE_GENESIS } == true
            }
            sendEvent(BooksUiEvent.OnSearchQueryChange("gênesis"))

            // Then
            val state = successState()
            assertEquals(PORTUGUESE_GENESIS, state.books.first { it.id == BookId.GEN }.name)
            assertEquals(listOf(BookId.GEN), state.filteredBooks.map { it.id })
        }

    @Test
    fun `GIVEN a query that matches as typed WHEN typing it THEN shows the matches without a correction`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("gen "))

            // Then
            val state = successState()
            assertEquals(listOf(BookId.GEN), state.filteredBooks.map { it.id })
            assertNull(state.searchCorrection)
            assertEquals("gen ", state.searchQuery)
            assertEquals("gen", state.highlightQuery)
        }

    @Test
    fun `GIVEN a misspelled book name WHEN typing it THEN shows the closest book with a correction`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange(" genezis "))

            // Then
            val state = successState()
            assertEquals(listOf(BookId.GEN), state.filteredBooks.map { it.id })
            assertEquals(
                BookSearchCorrectionModel(
                    shownName = "Genesis",
                    typedQuery = "genezis",
                    suggestions = emptyList(),
                ),
                state.searchCorrection,
            )
            assertEquals("Genesis", state.highlightQuery)
            assertEquals(" genezis ", state.searchQuery)
            assertFalse(state.shouldShowTestamentToggle)
            assertEquals(listOf<BooksUiAction>(BooksUiAction.ScrollToTop), actions)
        }

    @Test
    fun `GIVEN a new testament name missing a letter WHEN typing it THEN shows that book as the correction`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selectedTestament = BookTestamentFilter.OldTestament.name)

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("mathew"))

            // Then
            val state = successState()
            assertEquals(listOf(BookId.MAT), state.filteredBooks.map { it.id })
            assertEquals("Matthew", state.searchCorrection?.shownName)
            assertEquals("mathew", state.searchCorrection?.typedQuery)
            assertEquals("Matthew", state.highlightQuery)
        }

    @Test
    fun `GIVEN favorites WHEN a typo ties with a book the filter hides THEN does not suggest it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadBookNames = LoadBookNames { tiedBookNames })
            repository.books.value = listOf(genesis.copy(isFavorite = true), exodus, matthew, john)
            sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.Favorites))

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("Jonax"))

            // Then
            val state = successState()
            assertEquals(listOf(BookId.GEN), state.filteredBooks.map { it.id })
            assertEquals(emptyList(), state.searchCorrection?.suggestions)
        }

    @Test
    fun `GIVEN a suggestion whose name others contain WHEN clicking it THEN shows only that book`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadBookNames = LoadBookNames { containedBookNames })
            sendEvent(BooksUiEvent.OnSearchQueryChange("jox"))
            val suggestion = successState().searchCorrection?.suggestions?.first { it.id == BookId.GEN }

            // When
            sendEvent(BooksUiEvent.OnSearchSuggestionClick(checkNotNull(suggestion)))

            // Then
            val state = successState()
            assertEquals(listOf(BookId.GEN), state.filteredBooks.map { it.id })
            assertNull(state.searchCorrection)
        }

    @Test
    fun `GIVEN a clicked suggestion WHEN typing again THEN searches every name containing the text`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadBookNames = LoadBookNames { containedBookNames })
            sendEvent(BooksUiEvent.OnSearchQueryChange("jox"))
            val suggestion = successState().searchCorrection?.suggestions?.first { it.id == BookId.GEN }
            sendEvent(BooksUiEvent.OnSearchSuggestionClick(checkNotNull(suggestion)))

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("Jo"))

            // Then
            assertEquals(listOf(BookId.GEN, BookId.EXO, BookId.JHN), successState().filteredBooks.map { it.id })
        }

    @Test
    fun `GIVEN two names equally close to the typo WHEN typing it THEN suggests the other name`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadBookNames = LoadBookNames { tiedBookNames })

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("Jonax"))

            // Then
            val state = successState()
            assertEquals(listOf(BookId.GEN), state.filteredBooks.map { it.id })
            assertEquals(
                BookSearchCorrectionModel(
                    shownName = "Jonas",
                    typedQuery = "Jonax",
                    suggestions = listOf(
                        BookSearchSuggestionModel(
                            id = BookId.EXO,
                            name = "Jonah",
                        ),
                    ),
                ),
                state.searchCorrection,
            )
            assertEquals("Jonas", state.highlightQuery)
        }

    @Test
    fun `GIVEN a query far from every name WHEN typing it THEN shows no books and no correction`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("qwxyzk"))

            // Then
            val state = successState()
            assertTrue(state.filteredBooks.isEmpty())
            assertNull(state.searchCorrection)
            assertEquals("qwxyzk", state.highlightQuery)
        }

    @Test
    fun `GIVEN a corrected search WHEN clearing it THEN removes the correction and restores the groups`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnSearchQueryChange("genezis"))

            // When
            sendEvent(BooksUiEvent.OnClearSearch)

            // Then
            val state = successState()
            assertNull(state.searchCorrection)
            assertEquals("", state.highlightQuery)
            assertTrue(state.shouldShowTestamentToggle)
            assertEquals(
                listOf(
                    BookGroup.Pentateuch to listOf(BookId.GEN, BookId.EXO),
                    BookGroup.Gospels to listOf(BookId.MAT, BookId.JHN),
                ),
                state.visibleGroups.map { group -> group.group to group.books.map { it.id } },
            )
        }

    @Test
    fun `GIVEN a corrected search WHEN erasing the query THEN removes the correction and restores the groups`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnSearchQueryChange("genezis"))

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange(""))

            // Then
            val state = successState()
            assertNull(state.searchCorrection)
            assertTrue(state.shouldShowTestamentToggle)
            assertEquals(listOf(BookId.GEN, BookId.EXO, BookId.MAT, BookId.JHN), state.filteredBooks.map { it.id })
            assertEquals(
                listOf(BookGroup.Pentateuch, BookGroup.Gospels),
                state.visibleGroups.map { it.group },
            )
        }

    @Test
    fun `GIVEN a suggestion WHEN clicking it THEN searches its name without correction and scrolls up`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadBookNames = LoadBookNames { tiedBookNames })
            sendEvent(BooksUiEvent.OnSearchQueryChange("Jonax"))
            val suggestion = successState().searchCorrection!!.suggestions.single()

            // When
            sendEvent(BooksUiEvent.OnSearchSuggestionClick(suggestion))

            // Then
            val state = successState()
            assertEquals("Jonah", state.searchQuery)
            assertEquals(listOf(BookId.EXO), state.filteredBooks.map { it.id })
            assertNull(state.searchCorrection)
            assertEquals("Jonah", state.highlightQuery)
            assertEquals(listOf<BooksUiAction>(BooksUiAction.ScrollToTop, BooksUiAction.ScrollToTop), actions)
        }

    @Test
    fun `GIVEN a suggestion WHEN clicking it THEN tracks the click with the book id`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        val suggestion = BookSearchSuggestionModel(
            id = BookId.EXO,
            name = "Exodus",
        )

        // When
        sendEvent(BooksUiEvent.OnSearchSuggestionClick(suggestion))

        // Then
        assertEquals(
            listOf(
                AnalyticsEventNames.BOOKS_SEARCH_SUGGESTION_CLICKED to mapOf<String, Any>(
                    AnalyticsParams.BOOK_ID to "exo",
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN a misspelled query WHEN the typing settles THEN tracks the search as corrected`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnSearchQueryChange("genezis"))

            // When
            advanceUntilIdle()

            // Then
            assertEquals(
                listOf(
                    AnalyticsEventNames.BOOKS_SEARCH_USED to mapOf<String, Any>(
                        AnalyticsParams.QUERY_LENGTH to 7,
                        AnalyticsParams.IS_CORRECTED to true,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a query far from every name WHEN the typing settles THEN tracks the search as not corrected`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnSearchQueryChange("qwxyzk"))

            // When
            advanceUntilIdle()

            // Then
            assertEquals(
                AnalyticsEventNames.BOOKS_SEARCH_USED to mapOf<String, Any>(
                    AnalyticsParams.QUERY_LENGTH to 6,
                    AnalyticsParams.IS_CORRECTED to false,
                ),
                trackedEvents.single(),
            )
        }

    @Test
    fun `GIVEN a corrected query WHEN clicking a suggestion before the debounce THEN tracks it as corrected`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadBookNames = LoadBookNames { tiedBookNames })
            sendEvent(BooksUiEvent.OnSearchQueryChange("Jonax"))
            val suggestion = successState().searchCorrection!!.suggestions.single()

            // When
            sendEvent(BooksUiEvent.OnSearchSuggestionClick(suggestion))
            advanceUntilIdle()

            // Then
            assertEquals(
                AnalyticsEventNames.BOOKS_SEARCH_USED to mapOf<String, Any>(
                    AnalyticsParams.QUERY_LENGTH to 5,
                    AnalyticsParams.IS_CORRECTED to true,
                ),
                trackedEvents.single { it.first == AnalyticsEventNames.BOOKS_SEARCH_USED },
            )
        }

    @Test
    fun `GIVEN favorites WHEN misspelling a book that is not one THEN shows no books nor correction`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.Favorites))

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("genezis"))

            // Then
            val state = successState()
            assertTrue(state.filteredBooks.isEmpty())
            assertNull(state.searchCorrection)
        }

    @Test
    fun `GIVEN the favorites filter WHEN typing a typo of a favorite book THEN shows it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.Favorites))

        // When
        sendEvent(BooksUiEvent.OnSearchQueryChange("mathew"))

        // Then
        assertEquals(listOf(BookId.MAT), successState().filteredBooks.map { it.id })
    }

    @Test
    fun `GIVEN the app in Portuguese WHEN typing a misspelled name THEN corrects it to the Portuguese name`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            Locale.setDefault(Locale.forLanguageTag("pt-BR"))
            appLanguage.value = Language.PORTUGUESE_BRAZIL
            // Why: the names load from the resources off the test dispatcher, so this waits for the renamed state.
            viewModel.uiState.first { state ->
                (state as? BooksUiState.Success)?.books?.any { it.name == PORTUGUESE_GENESIS } == true
            }

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("genezis"))

            // Then
            val state = successState()
            assertEquals(listOf(BookId.GEN), state.filteredBooks.map { it.id })
            assertEquals(PORTUGUESE_GENESIS, state.searchCorrection?.shownName)
            assertEquals(PORTUGUESE_GENESIS, state.highlightQuery)
        }

    @Test
    fun `GIVEN the books tab WHEN opening THEN hides the voice sheet`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        val state = successState()

        // Then
        assertEquals(BookVoiceSearchState.Hidden, state.voiceSearch)
    }

    @Test
    fun `GIVEN the voice sheet hidden WHEN tapping the microphone THEN listens and asks the platform to recognize`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchClick)

            // Then
            assertEquals(BookVoiceSearchState.Listening(transcript = ""), successState().voiceSearch)
            assertEquals(listOf<BooksUiAction>(BooksUiAction.StartVoiceRecognition(languageTag = "en")), actions)
            assertEquals(
                listOf(AnalyticsEventNames.BOOKS_VOICE_SEARCH_STARTED to emptyMap<String, Any>()),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a voice search not understood WHEN retrying THEN listens again from an empty transcript`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            sendEvent(BooksUiEvent.OnVoiceSearchTranscript("gen"))
            sendEvent(BooksUiEvent.OnVoiceSearchFailure(BookVoiceSearchFailure.NotUnderstood))

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchRetry)

            // Then
            assertEquals(BookVoiceSearchState.Listening(transcript = ""), successState().voiceSearch)
            assertEquals(
                listOf<BooksUiAction>(
                    BooksUiAction.StartVoiceRecognition(languageTag = "en"),
                    BooksUiAction.StartVoiceRecognition(languageTag = "en"),
                ),
                actions,
            )
            assertEquals(
                AnalyticsEventNames.BOOKS_VOICE_SEARCH_RETRIED to emptyMap<String, Any>(),
                trackedEvents.last(),
            )
        }

    @Test
    fun `GIVEN the voice sheet listening WHEN a partial transcript arrives THEN shows it without tracking`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchTranscript("Gene"))

            // Then
            val state = successState()
            assertEquals(BookVoiceSearchState.Listening(transcript = "Gene"), state.voiceSearch)
            assertEquals("", state.searchQuery)
            assertEquals(listOf(AnalyticsEventNames.BOOKS_VOICE_SEARCH_STARTED), trackedEvents.map { it.first })
        }

    @Test
    fun `GIVEN the voice sheet hidden WHEN a transcript arrives THEN keeps the sheet hidden`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchTranscript("Gene"))

            // Then
            assertEquals(BookVoiceSearchState.Hidden, successState().voiceSearch)
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a voice search not understood WHEN a late transcript arrives THEN keeps showing not understood`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            sendEvent(BooksUiEvent.OnVoiceSearchFailure(BookVoiceSearchFailure.NotUnderstood))

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchTranscript("Gene"))

            // Then
            assertEquals(BookVoiceSearchState.NotUnderstood, successState().voiceSearch)
        }

    @Test
    fun `GIVEN a microphone denied sheet WHEN a late transcript arrives THEN keeps showing microphone denied`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            sendEvent(BooksUiEvent.OnVoiceSearchFailure(BookVoiceSearchFailure.MicrophoneDenied))

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchTranscript("Gene"))

            // Then
            assertEquals(BookVoiceSearchState.MicrophoneDenied, successState().voiceSearch)
        }

    @Test
    fun `GIVEN the voice sheet listening WHEN a name is recognized THEN closes the sheet and searches it trimmed`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchResult(" Matthew "))

            // Then
            val state = successState()
            assertEquals(BookVoiceSearchState.Hidden, state.voiceSearch)
            assertEquals("Matthew", state.searchQuery)
            assertEquals(listOf(BookId.MAT), state.filteredBooks.map { it.id })
            assertNull(state.searchCorrection)
            assertFalse(state.shouldShowTestamentToggle)
            assertEquals(
                listOf<BooksUiAction>(
                    BooksUiAction.StartVoiceRecognition(languageTag = "en"),
                    BooksUiAction.ScrollToTop,
                ),
                actions,
            )
        }

    @Test
    fun `GIVEN the voice sheet listening WHEN a name is recognized THEN tracks it as recognized not as typed`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchResult(" Matthew "))
            advanceUntilIdle()

            // Then
            assertEquals(
                listOf(
                    AnalyticsEventNames.BOOKS_VOICE_SEARCH_STARTED to emptyMap(),
                    AnalyticsEventNames.BOOKS_VOICE_SEARCH_RECOGNIZED to mapOf<String, Any>(
                        AnalyticsParams.QUERY_LENGTH to 7,
                        AnalyticsParams.IS_CORRECTED to false,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the voice sheet listening WHEN a misspelled name is recognized THEN shows the closest book corrected`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchResult("genezis"))

            // Then
            val state = successState()
            assertEquals(listOf(BookId.GEN), state.filteredBooks.map { it.id })
            assertEquals(
                BookSearchCorrectionModel(
                    shownName = "Genesis",
                    typedQuery = "genezis",
                    suggestions = emptyList(),
                ),
                state.searchCorrection,
            )
            assertEquals(
                AnalyticsEventNames.BOOKS_VOICE_SEARCH_RECOGNIZED to mapOf<String, Any>(
                    AnalyticsParams.QUERY_LENGTH to 7,
                    AnalyticsParams.IS_CORRECTED to true,
                ),
                trackedEvents.last(),
            )
        }

    @Test
    fun `GIVEN a typed search WHEN a blank result arrives THEN shows not understood and keeps the search`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnSearchQueryChange("exo"))
            advanceUntilIdle()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchResult("   "))

            // Then
            val state = successState()
            assertEquals(BookVoiceSearchState.NotUnderstood, state.voiceSearch)
            assertEquals("exo", state.searchQuery)
            assertEquals(listOf(BookId.EXO), state.filteredBooks.map { it.id })
            assertEquals(
                AnalyticsEventNames.BOOKS_VOICE_SEARCH_FAILED to mapOf<String, Any>(
                    AnalyticsParams.REASON to "not_understood",
                ),
                trackedEvents.last(),
            )
            assertEquals(
                listOf<BooksUiAction>(
                    BooksUiAction.ScrollToTop,
                    BooksUiAction.StartVoiceRecognition(languageTag = "en"),
                ),
                actions,
            )
        }

    @Test
    fun `GIVEN the voice sheet listening WHEN an empty result arrives THEN shows not understood and tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchResult(""))

            // Then
            val state = successState()
            assertEquals(BookVoiceSearchState.NotUnderstood, state.voiceSearch)
            assertEquals("", state.searchQuery)
            assertEquals(
                listOf(
                    AnalyticsEventNames.BOOKS_VOICE_SEARCH_STARTED to emptyMap(),
                    AnalyticsEventNames.BOOKS_VOICE_SEARCH_FAILED to mapOf<String, Any>(
                        AnalyticsParams.REASON to "not_understood",
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a cancelled voice search WHEN its result arrives late THEN changes nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnVoiceSearchClick)
        sendEvent(BooksUiEvent.OnVoiceSearchCancel)
        val trackedBefore = trackedEvents.toList()
        val actionsBefore = actions.toList()

        // When
        sendEvent(BooksUiEvent.OnVoiceSearchResult("Matthew"))
        advanceUntilIdle()

        // Then
        val state = successState()
        assertEquals(BookVoiceSearchState.Hidden, state.voiceSearch)
        assertEquals("", state.searchQuery)
        assertEquals(listOf(BookId.GEN, BookId.EXO, BookId.MAT, BookId.JHN), state.filteredBooks.map { it.id })
        assertEquals(trackedBefore, trackedEvents)
        assertEquals(actionsBefore, actions)
    }

    @Test
    fun `GIVEN a cancelled voice search WHEN a blank result arrives late THEN stays hidden without tracking`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            sendEvent(BooksUiEvent.OnVoiceSearchCancel)
            val trackedBefore = trackedEvents.toList()

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchResult(""))

            // Then
            assertEquals(BookVoiceSearchState.Hidden, successState().voiceSearch)
            assertEquals(trackedBefore, trackedEvents)
        }

    @Test
    fun `GIVEN a voice search not understood WHEN a late result arrives THEN keeps showing not understood`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            sendEvent(BooksUiEvent.OnVoiceSearchFailure(BookVoiceSearchFailure.NotUnderstood))
            val trackedBefore = trackedEvents.toList()

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchResult("Matthew"))

            // Then
            val state = successState()
            assertEquals(BookVoiceSearchState.NotUnderstood, state.voiceSearch)
            assertEquals("", state.searchQuery)
            assertEquals(trackedBefore, trackedEvents)
        }

    @Test
    fun `GIVEN the voice sheet listening WHEN the speech is not understood THEN shows not understood and tracks why`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchFailure(BookVoiceSearchFailure.NotUnderstood))

            // Then
            assertEquals(BookVoiceSearchState.NotUnderstood, successState().voiceSearch)
            assertEquals(
                AnalyticsEventNames.BOOKS_VOICE_SEARCH_FAILED to mapOf<String, Any>(
                    AnalyticsParams.REASON to "not_understood",
                ),
                trackedEvents.last(),
            )
        }

    @Test
    fun `GIVEN the voice sheet listening WHEN the microphone is denied THEN shows microphone denied and tracks why`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchFailure(BookVoiceSearchFailure.MicrophoneDenied))

            // Then
            assertEquals(BookVoiceSearchState.MicrophoneDenied, successState().voiceSearch)
            assertEquals(
                AnalyticsEventNames.BOOKS_VOICE_SEARCH_FAILED to mapOf<String, Any>(
                    AnalyticsParams.REASON to "microphone_denied",
                ),
                trackedEvents.last(),
            )
        }

    @Test
    fun `GIVEN the voice sheet listening WHEN recognition is unavailable THEN hides the sheet and tracks why`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchFailure(BookVoiceSearchFailure.Unavailable))

            // Then
            assertEquals(BookVoiceSearchState.Hidden, successState().voiceSearch)
            assertEquals(
                AnalyticsEventNames.BOOKS_VOICE_SEARCH_FAILED to mapOf<String, Any>(
                    AnalyticsParams.REASON to "unavailable",
                ),
                trackedEvents.last(),
            )
        }

    @Test
    fun `GIVEN a cancelled voice search WHEN a failure arrives late THEN keeps the sheet hidden without tracking`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            sendEvent(BooksUiEvent.OnVoiceSearchCancel)

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchFailure(BookVoiceSearchFailure.MicrophoneDenied))

            // Then
            assertEquals(BookVoiceSearchState.Hidden, successState().voiceSearch)
            assertTrue(trackedEvents.none { (name, _) -> name == AnalyticsEventNames.BOOKS_VOICE_SEARCH_FAILED })
        }

    @Test
    fun `GIVEN a typed search pending tracking WHEN a voice result arrives THEN does not track the typed one`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnSearchQueryChange("ge"))
            sendEvent(BooksUiEvent.OnVoiceSearchClick)

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchResult("Matthew"))
            advanceUntilIdle()

            // Then
            assertTrue(trackedEvents.none { (name, _) -> name == AnalyticsEventNames.BOOKS_SEARCH_USED })
        }

    @Test
    fun `GIVEN the voice sheet already hidden WHEN a late cancel arrives THEN neither tracks nor stops`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            sendEvent(BooksUiEvent.OnVoiceSearchResult("Matthew"))
            val actionsBefore = actions.size

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchCancel)

            // Then
            assertTrue(trackedEvents.none { (name, _) -> name == AnalyticsEventNames.BOOKS_VOICE_SEARCH_CANCELLED })
            assertEquals(actionsBefore, actions.size)
        }

    @Test
    fun `GIVEN the voice sheet listening WHEN the platform is interrupted THEN hides it without tracking`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            val eventsBefore = trackedEvents.size

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchInterrupted)

            // Then
            assertEquals(BookVoiceSearchState.Hidden, successState().voiceSearch)
            assertEquals(eventsBefore, trackedEvents.size)
            assertEquals(listOf<BooksUiAction>(BooksUiAction.StartVoiceRecognition(languageTag = "en")), actions)
        }

    @Test
    fun `GIVEN the app in Portuguese WHEN starting a voice search THEN asks to listen in Portuguese`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            appLanguage.value = Language.PORTUGUESE_BRAZIL
            advanceUntilIdle()

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchClick)

            // Then
            assertEquals(BooksUiAction.StartVoiceRecognition(languageTag = "pt-BR"), actions.last())
        }

    @Test
    fun `GIVEN the voice sheet listening WHEN cancelling THEN hides it and asks the platform to stop`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            sendEvent(BooksUiEvent.OnVoiceSearchTranscript("Gen"))

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchCancel)

            // Then
            val state = successState()
            assertEquals(BookVoiceSearchState.Hidden, state.voiceSearch)
            assertEquals("", state.searchQuery)
            assertEquals(
                listOf<BooksUiAction>(
                    BooksUiAction.StartVoiceRecognition(languageTag = "en"),
                    BooksUiAction.StopVoiceRecognition,
                ),
                actions,
            )
            assertEquals(
                AnalyticsEventNames.BOOKS_VOICE_SEARCH_CANCELLED to emptyMap<String, Any>(),
                trackedEvents.last(),
            )
        }

    @Test
    fun `GIVEN a microphone denied sheet WHEN opening the settings THEN hides it and opens the microphone settings`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            sendEvent(BooksUiEvent.OnVoiceSearchFailure(BookVoiceSearchFailure.MicrophoneDenied))

            // When
            sendEvent(BooksUiEvent.OnMicrophoneSettingsClick)

            // Then
            assertEquals(BookVoiceSearchState.Hidden, successState().voiceSearch)
            assertEquals(
                listOf<BooksUiAction>(
                    BooksUiAction.StartVoiceRecognition(languageTag = "en"),
                    BooksUiAction.OpenMicrophoneSettings,
                ),
                actions,
            )
            assertEquals(
                AnalyticsEventNames.BOOKS_MICROPHONE_SETTINGS_OPENED to emptyMap<String, Any>(),
                trackedEvents.last(),
            )
        }

    @Test
    fun `GIVEN a microphone denied sheet WHEN dismissing it THEN hides it without any action`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            sendEvent(BooksUiEvent.OnVoiceSearchFailure(BookVoiceSearchFailure.MicrophoneDenied))

            // When
            sendEvent(BooksUiEvent.OnMicrophoneDeniedDismiss)

            // Then
            assertEquals(BookVoiceSearchState.Hidden, successState().voiceSearch)
            assertEquals(listOf<BooksUiAction>(BooksUiAction.StartVoiceRecognition(languageTag = "en")), actions)
            assertEquals(
                AnalyticsEventNames.BOOKS_MICROPHONE_DENIED_DISMISSED to emptyMap<String, Any>(),
                trackedEvents.last(),
            )
        }

    @Test
    fun `GIVEN the old testament and a favorites filter WHEN tapping the microphone THEN keeps them`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selectedTestament = BookTestamentFilter.OldTestament.name)
            sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.Favorites))
            val stateBefore = successState()

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchClick)

            // Then
            assertEquals(
                stateBefore.copy(voiceSearch = BookVoiceSearchState.Listening(transcript = "")),
                successState(),
            )
        }

    @Test
    fun `GIVEN the old testament and favorites WHEN a name is recognized THEN searches within the filter`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selectedTestament = BookTestamentFilter.OldTestament.name)
            sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.Favorites))
            sendEvent(BooksUiEvent.OnVoiceSearchClick)

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchResult("Matthew"))

            // Then
            val state = successState()
            assertEquals(BookTestamentFilter.OldTestament, state.selectedTestamentFilter)
            assertEquals(
                listOf(BookFilterType.Favorites),
                state.filterOptions.filter { it.isSelected }.map { it.type },
            )
            assertEquals(listOf(BookId.MAT), state.filteredBooks.map { it.id })
        }

    private fun successState(): BooksUiState.Success = assertIs<BooksUiState.Success>(viewModel.uiState.value)

    private fun chapter(isRead: Boolean): BookChapterModel = BookChapterModel(
        number = 1,
        verses = emptyList(),
        isRead = isRead,
        readUpdatedAt = null,
    )

    private fun TestScope.sendEvent(event: BooksUiEvent) {
        viewModel.onEvent(event)
        runCurrent()
    }

    private fun TestScope.createViewModel(
        layoutFormat: String? = null,
        selectedTestament: String? = null,
        loadBookNames: LoadBookNames = LoadBookNames { getBookNames() },
    ) {
        val navigator = Navigator()
        val recordedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
        trackedEvents = recordedEvents
        loginNudgeRequests = 0
        repository = FakeBooksRepository(listOf(genesis, exodus, matthew, john))
        repository.layoutFormat.value = layoutFormat
        repository.selectedTestament.value = selectedTestament
        commands = mutableListOf<NavigationCommand>().also { collected ->
            backgroundScope.launch { navigator.commands.collect { collected += it } }
        }
        val bookGroupMapper = BookGroupMapper()
        viewModel = BooksViewModel(
            booksRepository = repository,
            toggleBookFavorite = ToggleBookFavoriteUseCase(repository),
            bookGroupMapper = bookGroupMapper,
            bookCategorizationMapper = BookCategorizationMapper(bookGroupMapper),
            requestLoginNudgeIfNeeded = { loginNudgeRequests++ },
            navigator = navigator,
            loadBookNames = loadBookNames,
            searchBooks = SearchBooksUseCase(),
            trackEvent = { name, params -> recordedEvents += name to params },
            observeBooksScreenPreferences = ObserveBooksScreenPreferencesUseCase(repository),
            getAppLanguageFlow = GetAppLanguageFlow { appLanguage },
        )
    }

    private suspend fun TestScope.prepareScenario(
        layoutFormat: String? = null,
        selectedTestament: String? = null,
        loadBookNames: LoadBookNames = LoadBookNames { getBookNames() },
    ) {
        createViewModel(
            layoutFormat = layoutFormat,
            selectedTestament = selectedTestament,
            loadBookNames = loadBookNames,
        )
        viewModel.uiState.first { it is BooksUiState.Success }
        actions = mutableListOf<BooksUiAction>().also { collected ->
            backgroundScope.launch { viewModel.uiAction.collect { collected += it } }
        }
        runCurrent()
    }

    private companion object {
        const val PORTUGUESE_GENESIS = "Gênesis"
    }
}
