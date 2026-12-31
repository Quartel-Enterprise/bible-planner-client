package com.quare.bibleplanner.feature.books.presentation.viewmodel

import com.quare.bibleplanner.core.books.domain.model.SelectedBibleTextSourceModel
import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.domain.usecase.FindScripturePassagesUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ObserveBooksScreenPreferencesUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ToggleBookFavoriteUseCase
import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.books.presentation.model.BookMicrophone
import com.quare.bibleplanner.core.books.presentation.model.BookMicrophonePickerModel
import com.quare.bibleplanner.core.books.presentation.model.BookReferenceNoticeModel
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchFailure
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchState
import com.quare.bibleplanner.core.books.presentation.search.BookNameSearch
import com.quare.bibleplanner.core.books.presentation.search.BookSearch
import com.quare.bibleplanner.core.books.testing.FakeBooksRepository
import com.quare.bibleplanner.core.books.util.getBookNames
import com.quare.bibleplanner.core.covers.domain.repository.BookFinaleRepository
import com.quare.bibleplanner.core.covers.testing.FakeBookFinaleRepository
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.book.VerseModel
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.core.search.domain.usecase.impl.MatchNamesUseCase
import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.core.search.presentation.model.SearchCorrectionModel
import com.quare.bibleplanner.core.search.presentation.model.SearchSuggestionModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.books.presentation.mapper.BookCategorizationMapper
import com.quare.bibleplanner.feature.books.presentation.mapper.BookPresentationMapper
import com.quare.bibleplanner.feature.books.presentation.model.BookFilterType
import com.quare.bibleplanner.feature.books.presentation.model.BookGridZoom
import com.quare.bibleplanner.feature.books.presentation.model.BookGridZoomSource
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat
import com.quare.bibleplanner.feature.books.presentation.model.BookPassageModel
import com.quare.bibleplanner.feature.books.presentation.model.BookPassageVerseText
import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BookTestamentFilter
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiAction
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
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
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class BooksViewModelTest {
    private val textSource = MutableStateFlow(
        SelectedBibleTextSourceModel(
            versionId = ARA,
            isDownloaded = true,
        ),
    )
    private val chapterVerseTexts = mutableMapOf<ChapterRef, Map<Int, String>>()
    private val verseTextGates = mutableMapOf<String, CompletableDeferred<Unit>>()
    private val verseTextReads = mutableListOf<ChapterRef>()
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
    private val referenceGenesis = BookDataModel(
        id = BookId.GEN,
        chapters = listOf(
            numberedChapter(
                number = 1,
                verseCount = 5,
                isRead = true,
            ),
            numberedChapter(
                number = 2,
                verseCount = 3,
                isRead = false,
            ),
        ),
        isRead = false,
        isFavorite = false,
    )
    private val referenceJohn = BookDataModel(
        id = BookId.JHN,
        chapters = (1..3).map { number ->
            numberedChapter(
                number = number,
                verseCount = 20,
                isRead = false,
            )
        },
        isRead = false,
        isFavorite = false,
    )
    private val referenceFirstJohn = BookDataModel(
        id = BookId.FIRST_JN,
        chapters = (1..3).map { number ->
            numberedChapter(
                number = number,
                verseCount = 20,
                isRead = true,
            )
        },
        isRead = true,
        isFavorite = true,
    )
    private val referenceBooks = listOf(referenceGenesis, matthew, referenceJohn, referenceFirstJohn)
    private val genesisOneInAra = ChapterRef(
        bibleVersionId = ARA,
        bookId = BookId.GEN,
        chapterNumber = 1,
    )
    private val genesisOneInNvi = ChapterRef(
        bibleVersionId = NVI,
        bookId = BookId.GEN,
        chapterNumber = 1,
    )
    private val genesisOneTexts = mapOf(
        1 to "In the beginning",
        2 to "The earth was formless",
        3 to "Let there be light",
        4 to "The light was good",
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

    private val builtInMicrophone = BookMicrophone(
        id = "built-in",
        name = "Built-in microphone",
    )
    private val usbMicrophone = BookMicrophone(
        id = "usb",
        name = "USB microphone",
    )
    private val headsetMicrophone = BookMicrophone(
        id = "headset",
        name = "Headset",
    )
    private val microphones = listOf(usbMicrophone, builtInMicrophone, headsetMicrophone)
    private var microphoneSaveGate: CompletableDeferred<Unit>? = null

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
    fun `GIVEN a persisted old testament WHEN opening THEN lists its books in the medium grid`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selectedTestament = BookTestamentFilter.OldTestament.name)

            // When
            val state = successState()

            // Then
            assertEquals(BookTestamentFilter.OldTestament, state.selectedTestamentFilter)
            assertEquals(BookLayoutFormat.GridMedium, state.layoutFormat)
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
                        cover = null,
                    ),
                    BookPresentationModel(
                        id = BookId.EXO,
                        name = "Exodus",
                        chapterProgressText = "1 / 2",
                        progress = 0.5f,
                        percentageText = "50%",
                        isCompleted = false,
                        isFavorite = false,
                        cover = null,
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
        assertEquals(BookLayoutFormat.GridMedium, state.layoutFormat)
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
                        AnalyticsParams.IS_REFERENCE to false,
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
        sendEvent(BooksUiEvent.OnSortOrderSelect(NameSortOrder.AlphabeticalAscending))

        // Then
        val state = successState()
        assertEquals(listOf(BookId.EXO, BookId.GEN, BookId.JHN, BookId.MAT), state.filteredBooks.map { it.id })
        assertEquals(NameSortOrder.AlphabeticalAscending, state.sortOrder)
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
        sendEvent(BooksUiEvent.OnSortOrderSelect(NameSortOrder.AlphabeticalDescending))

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
            sendEvent(BooksUiEvent.OnSortOrderSelect(NameSortOrder.AlphabeticalAscending))

            // When
            sendEvent(BooksUiEvent.OnSortOrderSelect(NameSortOrder.AlphabeticalAscending))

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
            prepareScenario(layoutFormat = BookLayoutFormat.List.name)

            // When
            sendEvent(BooksUiEvent.OnLayoutFormatSelect(BookLayoutFormat.Grid))

            // Then
            assertEquals(BookLayoutFormat.Grid, successState().layoutFormat)
            assertEquals(listOf(BookLayoutFormat.Grid.name), repository.layoutFormats)
            assertEquals(listOf<BooksUiAction>(BooksUiAction.ScrollToTop), actions)
            assertEquals(
                listOf(
                    layoutChanged(
                        layout = "grid",
                        source = SELECTOR_SOURCE,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the list layout WHEN selecting the medium grid THEN shows persists and tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(layoutFormat = BookLayoutFormat.List.name)

            // When
            sendEvent(BooksUiEvent.OnLayoutFormatSelect(BookLayoutFormat.GridMedium))

            // Then
            assertEquals(BookLayoutFormat.GridMedium, successState().layoutFormat)
            assertEquals(listOf(BookLayoutFormat.GridMedium.name), repository.layoutFormats)
            assertEquals(listOf<BooksUiAction>(BooksUiAction.ScrollToTop), actions)
            assertEquals(
                listOf(
                    layoutChanged(
                        layout = "grid_medium",
                        source = SELECTOR_SOURCE,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the list layout WHEN selecting the dense grid THEN shows persists and tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(layoutFormat = BookLayoutFormat.List.name)

            // When
            sendEvent(BooksUiEvent.OnLayoutFormatSelect(BookLayoutFormat.GridDense))

            // Then
            assertEquals(BookLayoutFormat.GridDense, successState().layoutFormat)
            assertEquals(listOf(BookLayoutFormat.GridDense.name), repository.layoutFormats)
            assertEquals(listOf<BooksUiAction>(BooksUiAction.ScrollToTop), actions)
            assertEquals(
                listOf(
                    layoutChanged(
                        layout = "grid_dense",
                        source = SELECTOR_SOURCE,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the dense grid WHEN selecting the list THEN shows persists and tracks it`() = runTest(testDispatcher) {
        // Given
        prepareScenario(layoutFormat = BookLayoutFormat.GridDense.name)

        // When
        sendEvent(BooksUiEvent.OnLayoutFormatSelect(BookLayoutFormat.List))

        // Then
        assertEquals(BookLayoutFormat.List, successState().layoutFormat)
        assertEquals(listOf(BookLayoutFormat.List.name), repository.layoutFormats)
        assertEquals(listOf<BooksUiAction>(BooksUiAction.ScrollToTop), actions)
        assertEquals(
            listOf(
                layoutChanged(
                    layout = "list",
                    source = SELECTOR_SOURCE,
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN a persisted list WHEN the medium grid is saved THEN follows it`() = runTest(testDispatcher) {
        // Given
        prepareScenario(layoutFormat = BookLayoutFormat.List.name)
        val initialFormat = successState().layoutFormat

        // When
        repository.layoutFormat.value = BookLayoutFormat.GridMedium.name
        runCurrent()

        // Then
        assertEquals(BookLayoutFormat.List, initialFormat)
        assertEquals(BookLayoutFormat.GridMedium, successState().layoutFormat)
    }

    @Test
    fun `GIVEN a persisted dense grid WHEN opening THEN restores it`() = runTest(testDispatcher) {
        // Given
        prepareScenario(layoutFormat = BookLayoutFormat.GridDense.name)

        // When
        val state = successState()

        // Then
        assertEquals(BookLayoutFormat.GridDense, state.layoutFormat)
    }

    @Test
    fun `GIVEN the roomiest grid WHEN pinching to smaller cards THEN moves to the medium grid without scrolling`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(layoutFormat = BookLayoutFormat.Grid.name)

            // When
            sendEvent(
                BooksUiEvent.OnGridZoom(
                    zoom = BookGridZoom.SmallerCards,
                    source = BookGridZoomSource.Pinch,
                ),
            )

            // Then
            assertEquals(BookLayoutFormat.GridMedium, successState().layoutFormat)
            assertEquals(listOf(BookLayoutFormat.GridMedium.name), repository.layoutFormats)
            assertTrue(actions.isEmpty())
            assertEquals(
                listOf(
                    layoutChanged(
                        layout = "grid_medium",
                        source = PINCH_SOURCE,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the medium grid WHEN zooming to smaller cards by keyboard THEN moves to the dense grid`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(layoutFormat = BookLayoutFormat.GridMedium.name)

            // When
            sendEvent(
                BooksUiEvent.OnGridZoom(
                    zoom = BookGridZoom.SmallerCards,
                    source = BookGridZoomSource.Keyboard,
                ),
            )

            // Then
            assertEquals(BookLayoutFormat.GridDense, successState().layoutFormat)
            assertEquals(listOf(BookLayoutFormat.GridDense.name), repository.layoutFormats)
            assertTrue(actions.isEmpty())
            assertEquals(
                listOf(
                    layoutChanged(
                        layout = "grid_dense",
                        source = KEYBOARD_SOURCE,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the dense grid WHEN pinching to larger cards THEN moves to the medium grid`() = runTest(testDispatcher) {
        // Given
        prepareScenario(layoutFormat = BookLayoutFormat.GridDense.name)

        // When
        sendEvent(
            BooksUiEvent.OnGridZoom(
                zoom = BookGridZoom.LargerCards,
                source = BookGridZoomSource.Pinch,
            ),
        )

        // Then
        assertEquals(BookLayoutFormat.GridMedium, successState().layoutFormat)
        assertEquals(listOf(BookLayoutFormat.GridMedium.name), repository.layoutFormats)
        assertTrue(actions.isEmpty())
        assertEquals(
            listOf(
                layoutChanged(
                    layout = "grid_medium",
                    source = PINCH_SOURCE,
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN the medium grid WHEN zooming to larger cards by keyboard THEN moves to the roomiest grid`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(layoutFormat = BookLayoutFormat.GridMedium.name)

            // When
            sendEvent(
                BooksUiEvent.OnGridZoom(
                    zoom = BookGridZoom.LargerCards,
                    source = BookGridZoomSource.Keyboard,
                ),
            )

            // Then
            assertEquals(BookLayoutFormat.Grid, successState().layoutFormat)
            assertEquals(listOf(BookLayoutFormat.Grid.name), repository.layoutFormats)
            assertTrue(actions.isEmpty())
            assertEquals(
                listOf(
                    layoutChanged(
                        layout = "grid",
                        source = KEYBOARD_SOURCE,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN the list layout WHEN zooming to smaller cards THEN does nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(layoutFormat = BookLayoutFormat.List.name)
        val stateBefore = successState()

        // When
        sendEvent(
            BooksUiEvent.OnGridZoom(
                zoom = BookGridZoom.SmallerCards,
                source = BookGridZoomSource.Pinch,
            ),
        )

        // Then
        assertEquals(stateBefore, successState())
        assertTrue(repository.layoutFormats.isEmpty())
        assertTrue(actions.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN the list layout WHEN zooming to larger cards THEN does nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(layoutFormat = BookLayoutFormat.List.name)
        val stateBefore = successState()

        // When
        sendEvent(
            BooksUiEvent.OnGridZoom(
                zoom = BookGridZoom.LargerCards,
                source = BookGridZoomSource.Keyboard,
            ),
        )

        // Then
        assertEquals(stateBefore, successState())
        assertTrue(repository.layoutFormats.isEmpty())
        assertTrue(actions.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN the roomiest grid WHEN zooming to larger cards THEN does nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(layoutFormat = BookLayoutFormat.Grid.name)
        val stateBefore = successState()

        // When
        sendEvent(
            BooksUiEvent.OnGridZoom(
                zoom = BookGridZoom.LargerCards,
                source = BookGridZoomSource.Pinch,
            ),
        )

        // Then
        assertEquals(stateBefore, successState())
        assertTrue(repository.layoutFormats.isEmpty())
        assertTrue(actions.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN the dense grid WHEN zooming to smaller cards THEN does nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(layoutFormat = BookLayoutFormat.GridDense.name)
        val stateBefore = successState()

        // When
        sendEvent(
            BooksUiEvent.OnGridZoom(
                zoom = BookGridZoom.SmallerCards,
                source = BookGridZoomSource.Keyboard,
            ),
        )

        // Then
        assertEquals(stateBefore, successState())
        assertTrue(repository.layoutFormats.isEmpty())
        assertTrue(actions.isEmpty())
        assertTrue(trackedEvents.isEmpty())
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
                SearchCorrectionModel<BookId>(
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
                SearchCorrectionModel<BookId>(
                    shownName = "Jonas",
                    typedQuery = "Jonax",
                    suggestions = listOf(
                        SearchSuggestionModel<BookId>(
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
        val suggestion = SearchSuggestionModel<BookId>(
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
                        AnalyticsParams.IS_REFERENCE to false,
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
                    AnalyticsParams.IS_REFERENCE to false,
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
                    AnalyticsParams.IS_REFERENCE to false,
                ),
                trackedEvents.single { it.first == AnalyticsEventNames.BOOKS_SEARCH_USED },
            )
        }

    @Test
    fun `GIVEN a tracked search and a tapped suggestion WHEN typing the same query again THEN tracks it again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadBookNames = LoadBookNames { tiedBookNames })
            sendEvent(BooksUiEvent.OnSearchQueryChange("Jonax"))
            advanceUntilIdle()
            sendEvent(BooksUiEvent.OnSearchSuggestionClick(successState().searchCorrection!!.suggestions.single()))

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("Jonax"))
            advanceUntilIdle()

            // Then
            assertEquals(2, trackedEvents.count { it.first == AnalyticsEventNames.BOOKS_SEARCH_USED })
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
    fun `GIVEN a verse reference WHEN typing it THEN lists the passage loading its text`() = runTest(testDispatcher) {
        // Given
        prepareScenario(books = referenceBooks)
        verseTextGates[ARA] = CompletableDeferred()

        // When
        sendEvent(BooksUiEvent.OnSearchQueryChange("gen 1:3"))

        // Then
        assertEquals(
            listOf(
                BookPassageModel(
                    bookId = BookId.GEN,
                    title = "Genesis 1:3",
                    chapterNumber = 1,
                    chapterCount = 2,
                    startVerse = 3,
                    endVerse = null,
                    isChapterRead = true,
                    verseText = BookPassageVerseText.Loading,
                ),
            ),
            successState().referencePassages,
        )
        assertNull(successState().referenceNotice)
    }

    @Test
    fun `GIVEN the chapter texts in the selected version WHEN typing a verse THEN shows the verse text`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = referenceBooks)
            chapterVerseTexts[genesisOneInAra] = genesisOneTexts

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("gen 1:3"))

            // Then
            assertEquals(
                BookPassageVerseText.Loaded("Let there be light"),
                successState().referencePassages.single().verseText,
            )
            assertEquals(listOf(genesisOneInAra), verseTextReads)
        }

    @Test
    fun `GIVEN the chapter texts WHEN typing a verse range THEN titles it with an en dash and joins the verses`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = referenceBooks)
            chapterVerseTexts[genesisOneInAra] = genesisOneTexts

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("gen 1:2-4"))

            // Then
            val passage = successState().referencePassages.single()
            assertEquals("Genesis 1:2–4", passage.title)
            assertEquals(2, passage.startVerse)
            assertEquals(4, passage.endVerse)
            assertEquals(
                BookPassageVerseText.Loaded("The earth was formless Let there be light The light was good"),
                passage.verseText,
            )
        }

    @Test
    fun `GIVEN a verse without text WHEN the selected version finishes downloading THEN shows its text`() =
        runTest(testDispatcher) {
            // Given
            textSource.value = textSource.value.copy(isDownloaded = false)
            prepareScenario(books = referenceBooks)
            sendEvent(BooksUiEvent.OnSearchQueryChange("gen 1:3"))
            chapterVerseTexts[genesisOneInAra] = genesisOneTexts

            // When
            textSource.value = textSource.value.copy(isDownloaded = true)
            runCurrent()

            // Then
            assertEquals(
                BookPassageVerseText.Loaded(genesisOneTexts.getValue(3)),
                successState().referencePassages.single().verseText,
            )
        }

    @Test
    fun `GIVEN a verse with text WHEN the selected version is deleted THEN asks for a download`() =
        runTest(testDispatcher) {
            // Given
            chapterVerseTexts[genesisOneInAra] = genesisOneTexts
            prepareScenario(books = referenceBooks)
            sendEvent(BooksUiEvent.OnSearchQueryChange("gen 1:3"))
            chapterVerseTexts.remove(genesisOneInAra)

            // When
            textSource.value = textSource.value.copy(isDownloaded = false)
            runCurrent()

            // Then
            assertEquals(BookPassageVerseText.Unavailable, successState().referencePassages.single().verseText)
        }

    @Test
    fun `GIVEN a chapter reference WHEN typing it THEN lists the whole chapter without reading verse texts`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = referenceBooks)

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("gen 2"))

            // Then
            assertEquals(
                listOf(
                    BookPassageModel(
                        bookId = BookId.GEN,
                        title = "Genesis 2",
                        chapterNumber = 2,
                        chapterCount = 2,
                        startVerse = null,
                        endVerse = null,
                        isChapterRead = false,
                        verseText = null,
                    ),
                ),
                successState().referencePassages,
            )
            assertTrue(verseTextReads.isEmpty())
        }

    @Test
    fun `GIVEN a reference two books share WHEN typing it THEN lists both in Bible order and only those books`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = referenceBooks)

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("jo 3"))

            // Then
            val state = successState()
            assertEquals(listOf("John 3", "1 John 3"), state.referencePassages.map { it.title })
            assertEquals(listOf(BookId.JHN, BookId.FIRST_JN), state.filteredBooks.map { it.id })
        }

    @Test
    fun `GIVEN a reference WHEN typing it THEN shows no correction and highlights nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario(books = referenceBooks)

        // When
        sendEvent(BooksUiEvent.OnSearchQueryChange("gen 1:3"))

        // Then
        val state = successState()
        assertNull(state.searchCorrection)
        assertEquals("", state.highlightQuery)
        assertEquals(listOf(BookId.GEN), state.filteredBooks.map { it.id })
    }

    @Test
    fun `GIVEN a chapter the book does not have WHEN typing it THEN shows the chapter notice and the book`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = referenceBooks)

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("gen 9"))

            // Then
            val state = successState()
            assertEquals(
                BookReferenceNoticeModel.ChapterNotFound(
                    bookName = "Genesis",
                    chapterNumber = 9,
                    chapterCount = 2,
                ),
                state.referenceNotice,
            )
            assertTrue(state.referencePassages.isEmpty())
            assertEquals(listOf(BookId.GEN), state.filteredBooks.map { it.id })
        }

    @Test
    fun `GIVEN a verse the chapter does not have WHEN typing it THEN shows the verse notice`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = referenceBooks)

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("gen 1:9"))

            // Then
            val state = successState()
            assertEquals(
                BookReferenceNoticeModel.VerseNotFound(
                    bookName = "Genesis",
                    chapterNumber = 1,
                    verseNumber = 9,
                    verseCount = 5,
                ),
                state.referenceNotice,
            )
            assertTrue(state.referencePassages.isEmpty())
        }

    @Test
    fun `GIVEN a book name WHEN typing it THEN shows no passages nor notice`() = runTest(testDispatcher) {
        // Given
        prepareScenario(books = referenceBooks)

        // When
        sendEvent(BooksUiEvent.OnSearchQueryChange("Gen"))

        // Then
        val state = successState()
        assertTrue(state.referencePassages.isEmpty())
        assertNull(state.referenceNotice)
        assertEquals(listOf(BookId.GEN), state.filteredBooks.map { it.id })
        assertEquals("gen", state.highlightQuery)
    }

    @Test
    fun `GIVEN a verse already loaded WHEN typing another verse of the chapter THEN reads the chapter once`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = referenceBooks)
            chapterVerseTexts[genesisOneInAra] = genesisOneTexts
            sendEvent(BooksUiEvent.OnSearchQueryChange("gen 1:3"))

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("gen 1:4"))

            // Then
            assertEquals(listOf(genesisOneInAra), verseTextReads)
            assertEquals(
                BookPassageVerseText.Loaded("The light was good"),
                successState().referencePassages.single().verseText,
            )
        }

    @Test
    fun `GIVEN a verse loaded WHEN the selected version changes THEN reads it again in the new version`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = referenceBooks)
            chapterVerseTexts[genesisOneInAra] = genesisOneTexts
            chapterVerseTexts[genesisOneInNvi] = mapOf(3 to "Light be")
            sendEvent(BooksUiEvent.OnSearchQueryChange("gen 1:3"))

            // When
            textSource.value = textSource.value.copy(versionId = NVI)
            runCurrent()

            // Then
            assertEquals(listOf(genesisOneInAra, genesisOneInNvi), verseTextReads)
            assertEquals(
                BookPassageVerseText.Loaded("Light be"),
                successState().referencePassages.single().verseText,
            )
        }

    @Test
    fun `GIVEN a verse loading WHEN the version changes and the old text finishes last THEN drops the old text`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = referenceBooks)
            chapterVerseTexts[genesisOneInAra] = genesisOneTexts
            chapterVerseTexts[genesisOneInNvi] = mapOf(3 to "Light be")
            val araGate = CompletableDeferred<Unit>().also { verseTextGates[ARA] = it }
            sendEvent(BooksUiEvent.OnSearchQueryChange("gen 1:3"))
            textSource.value = textSource.value.copy(versionId = NVI)
            runCurrent()

            // When
            araGate.complete(Unit)
            runCurrent()

            // Then
            assertEquals(
                BookPassageVerseText.Loaded("Light be"),
                successState().referencePassages.single().verseText,
            )
        }

    @Test
    fun `GIVEN the favorites filter hiding the book WHEN typing a reference THEN still lists the passage`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = referenceBooks)
            sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.Favorites))

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("gen 2"))

            // Then
            val state = successState()
            assertEquals(listOf("Genesis 2"), state.referencePassages.map { it.title })
            assertTrue(state.filteredBooks.isEmpty())
        }

    @Test
    fun `GIVEN a misspelled book with a chapter WHEN typing it THEN corrects the book and lists that chapter`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = referenceBooks)

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("Gnesis 2"))

            // Then
            val state = successState()
            assertEquals(listOf("Genesis 2"), state.referencePassages.map { it.title })
            assertEquals(listOf(BookId.GEN), state.filteredBooks.map { it.id })
            assertEquals(
                SearchCorrectionModel<BookId>(
                    shownName = "Genesis 2",
                    typedQuery = "Gnesis 2",
                    suggestions = emptyList(),
                ),
                state.searchCorrection,
            )
        }

    @Test
    fun `GIVEN the favorites filter hiding the book WHEN misspelling its reference THEN still says it is corrected`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = referenceBooks)
            sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.Favorites))

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("Gnesis 2"))

            // Then
            val state = successState()
            assertEquals(listOf("Genesis 2"), state.referencePassages.map { it.title })
            assertEquals("Genesis 2", state.searchCorrection?.shownName)
        }

    @Test
    fun `GIVEN the favorites filter WHEN misspelling a book with a missing chapter THEN keeps notice and correction`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = referenceBooks)
            sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.Favorites))

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("Gnesis 99"))

            // Then
            val state = successState()
            assertIs<BookReferenceNoticeModel.ChapterNotFound>(state.referenceNotice)
            assertEquals("Genesis", state.searchCorrection?.shownName)
        }

    @Test
    fun `GIVEN the favorites filter WHEN misspelling a reference THEN suggests a hidden book that has the chapter`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(loadBookNames = LoadBookNames { tiedBookNames })
            sendEvent(BooksUiEvent.OnToggleFilter(BookFilterType.Favorites))

            // When
            sendEvent(BooksUiEvent.OnSearchQueryChange("Jonax 1"))

            // Then
            assertEquals(
                listOf("Jonah 1"),
                successState().searchCorrection?.suggestions?.map { it.name },
            )
        }

    @Test
    fun `GIVEN a reference in English WHEN the app language changes THEN titles the passage in the new language`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = referenceBooks)
            sendEvent(BooksUiEvent.OnSearchQueryChange("gen 2"))
            Locale.setDefault(Locale.forLanguageTag("pt-BR"))

            // When
            appLanguage.value = Language.PORTUGUESE_BRAZIL
            // Why: the names load from the resources off the test dispatcher, so this waits for the renamed state.
            val state = viewModel.uiState.first { state ->
                (state as? BooksUiState.Success)?.books?.any { it.name == PORTUGUESE_GENESIS } == true
            }

            // Then
            assertEquals(
                listOf("$PORTUGUESE_GENESIS 2"),
                assertIs<BooksUiState.Success>(state).referencePassages.map { it.title },
            )
        }

    @Test
    fun `GIVEN a verse range listed WHEN clicking it THEN opens the reader on those verses and tracks it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = referenceBooks)
            sendEvent(BooksUiEvent.OnSearchQueryChange("gen 1:2-4"))
            val passage = successState().referencePassages.single()

            // When
            sendEvent(BooksUiEvent.OnPassageClick(passage))

            // Then
            assertEquals(
                listOf<NavigationCommand>(
                    NavigationCommand.Navigate(
                        ReadNavRoute(
                            bookId = "GEN",
                            chapterNumber = 1,
                            isChapterRead = true,
                            isFromBookDetails = false,
                            targetVerseNumbers = listOf(2, 3, 4),
                        ),
                    ),
                ),
                commands,
            )
            assertEquals(
                listOf(
                    passageOpened(
                        bookId = "gen",
                        hasVerse = true,
                        source = PASSAGE_ROW_SOURCE,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a whole chapter listed WHEN clicking it THEN opens the reader on the chapter without verses`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = referenceBooks)
            sendEvent(BooksUiEvent.OnSearchQueryChange("1 jo 3"))
            val passage = successState().referencePassages.single()

            // When
            sendEvent(BooksUiEvent.OnPassageClick(passage))

            // Then
            assertEquals(
                listOf<NavigationCommand>(
                    NavigationCommand.Navigate(
                        ReadNavRoute(
                            bookId = "FIRST_JN",
                            chapterNumber = 3,
                            isChapterRead = true,
                            isFromBookDetails = false,
                            targetVerseNumbers = emptyList(),
                        ),
                    ),
                ),
                commands,
            )
            assertEquals(
                listOf(
                    passageOpened(
                        bookId = "first_jn",
                        hasVerse = false,
                        source = PASSAGE_ROW_SOURCE,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN two passages listed WHEN submitting the search THEN opens the first one and tracks the keyboard`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = referenceBooks)
            sendEvent(BooksUiEvent.OnSearchQueryChange("jo 3:16"))

            // When
            sendEvent(BooksUiEvent.OnSearchSubmit)

            // Then
            assertEquals(
                listOf<NavigationCommand>(
                    NavigationCommand.Navigate(
                        ReadNavRoute(
                            bookId = "JHN",
                            chapterNumber = 3,
                            isChapterRead = false,
                            isFromBookDetails = false,
                            targetVerseNumbers = listOf(16),
                        ),
                    ),
                ),
                commands,
            )
            assertEquals(
                listOf(
                    passageOpened(
                        bookId = "jhn",
                        hasVerse = true,
                        source = KEYBOARD_SOURCE,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN only a reference notice WHEN submitting the search THEN opens nothing and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = referenceBooks)
            sendEvent(BooksUiEvent.OnSearchQueryChange("gen 9"))

            // When
            sendEvent(BooksUiEvent.OnSearchSubmit)

            // Then
            assertTrue(commands.isEmpty())
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a book name search WHEN submitting the search THEN opens nothing and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = referenceBooks)
            sendEvent(BooksUiEvent.OnSearchQueryChange("Gen"))

            // When
            sendEvent(BooksUiEvent.OnSearchSubmit)

            // Then
            assertTrue(commands.isEmpty())
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a verse reference WHEN the typing settles THEN tracks the search as a reference`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = referenceBooks)
            sendEvent(BooksUiEvent.OnSearchQueryChange("gen 1:3"))

            // When
            advanceUntilIdle()

            // Then
            assertEquals(
                listOf(
                    AnalyticsEventNames.BOOKS_SEARCH_USED to mapOf<String, Any>(
                        AnalyticsParams.QUERY_LENGTH to 7,
                        AnalyticsParams.IS_CORRECTED to false,
                        AnalyticsParams.IS_REFERENCE to true,
                    ),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN a reference to a missing chapter WHEN the typing settles THEN tracks the search as a reference`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(books = referenceBooks)
            sendEvent(BooksUiEvent.OnSearchQueryChange("gen 9"))

            // When
            advanceUntilIdle()

            // Then
            assertEquals(
                listOf(
                    AnalyticsEventNames.BOOKS_SEARCH_USED to mapOf<String, Any>(
                        AnalyticsParams.QUERY_LENGTH to 5,
                        AnalyticsParams.IS_CORRECTED to false,
                        AnalyticsParams.IS_REFERENCE to true,
                    ),
                ),
                trackedEvents,
            )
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
            assertEquals(
                listOf<BooksUiAction>(
                    BooksUiAction.StartVoiceRecognition(
                        languageTag = "en",
                        microphoneId = null,
                    ),
                ),
                actions,
            )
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
                    BooksUiAction.StartVoiceRecognition(
                        languageTag = "en",
                        microphoneId = null,
                    ),
                    BooksUiAction.StartVoiceRecognition(
                        languageTag = "en",
                        microphoneId = null,
                    ),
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
                    BooksUiAction.StartVoiceRecognition(
                        languageTag = "en",
                        microphoneId = null,
                    ),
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
                SearchCorrectionModel<BookId>(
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
                    BooksUiAction.StartVoiceRecognition(
                        languageTag = "en",
                        microphoneId = null,
                    ),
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
    fun `GIVEN a typed search pending tracking WHEN clearing the search THEN does not track it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnSearchQueryChange("gen"))

            // When
            sendEvent(BooksUiEvent.OnClearSearch)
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
            assertEquals(
                listOf<BooksUiAction>(
                    BooksUiAction.StartVoiceRecognition(
                        languageTag = "en",
                        microphoneId = null,
                    ),
                ),
                actions,
            )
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
            assertEquals(
                BooksUiAction.StartVoiceRecognition(
                    languageTag = "pt-BR",
                    microphoneId = null,
                ),
                actions.last(),
            )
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
                    BooksUiAction.StartVoiceRecognition(
                        languageTag = "en",
                        microphoneId = null,
                    ),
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
                    BooksUiAction.StartVoiceRecognition(
                        languageTag = "en",
                        microphoneId = null,
                    ),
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
            assertEquals(
                listOf<BooksUiAction>(
                    BooksUiAction.StartVoiceRecognition(
                        languageTag = "en",
                        microphoneId = null,
                    ),
                ),
                actions,
            )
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

    @Test
    fun `GIVEN a platform that reports no inputs WHEN listening THEN offers no microphone picker`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchClick)

            // Then
            assertNull(successState().microphonePicker)
        }

    @Test
    fun `GIVEN the voice sheet listening WHEN an empty input list is reported THEN offers no microphone picker`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)

            // When
            reportMicrophones(
                available = emptyList(),
                defaultId = null,
            )

            // Then
            assertNull(successState().microphonePicker)
        }

    @Test
    fun `GIVEN the voice sheet listening WHEN a single input is reported THEN offers no microphone picker`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)

            // When
            reportMicrophones(available = listOf(builtInMicrophone))

            // Then
            assertNull(successState().microphonePicker)
        }

    @Test
    fun `GIVEN no input picked before WHEN several are reported THEN offers them with the default selected`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            val trackedBefore = trackedEvents.toList()

            // When
            reportMicrophones()

            // Then
            assertEquals(
                BookMicrophonePickerModel(
                    microphones = microphones,
                    selectedId = builtInMicrophone.id,
                ),
                successState().microphonePicker,
            )
            assertEquals(trackedBefore, trackedEvents)
        }

    @Test
    fun `GIVEN an input picked before WHEN it is among the reported ones THEN selects it`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        repository.voiceSearchMicrophoneId.value = headsetMicrophone.id
        sendEvent(BooksUiEvent.OnVoiceSearchClick)

        // When
        reportMicrophones()

        // Then
        assertEquals(headsetMicrophone.id, successState().microphonePicker?.selectedId)
    }

    @Test
    fun `GIVEN an input picked before that is gone WHEN inputs are reported THEN selects the default and keeps it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            repository.voiceSearchMicrophoneId.value = UNPLUGGED_MICROPHONE_ID
            sendEvent(BooksUiEvent.OnVoiceSearchClick)

            // When
            reportMicrophones()

            // Then
            assertEquals(builtInMicrophone.id, successState().microphonePicker?.selectedId)
            assertEquals(UNPLUGGED_MICROPHONE_ID, repository.voiceSearchMicrophoneId.value)
        }

    @Test
    fun `GIVEN neither the picked nor the default input present WHEN inputs are reported THEN selects the first`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            repository.voiceSearchMicrophoneId.value = UNPLUGGED_MICROPHONE_ID
            sendEvent(BooksUiEvent.OnVoiceSearchClick)

            // When
            reportMicrophones(defaultId = "unknown")

            // Then
            assertEquals(usbMicrophone.id, successState().microphonePicker?.selectedId)
        }

    @Test
    fun `GIVEN no default input WHEN several are reported THEN selects the first`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnVoiceSearchClick)

        // When
        reportMicrophones(defaultId = null)

        // Then
        assertEquals(usbMicrophone.id, successState().microphonePicker?.selectedId)
    }

    @Test
    fun `GIVEN a microphone picker WHEN only one input remains THEN removes the picker`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnVoiceSearchClick)
        reportMicrophones()

        // When
        reportMicrophones(available = listOf(builtInMicrophone))

        // Then
        assertNull(successState().microphonePicker)
    }

    @Test
    fun `GIVEN the voice sheet listening WHEN picking another input THEN remembers it and listens again on it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            reportMicrophones()
            sendEvent(BooksUiEvent.OnVoiceSearchTranscript("Gen"))

            // When
            sendEvent(BooksUiEvent.OnMicrophoneSelect(usbMicrophone.id))

            // Then
            val state = successState()
            assertEquals(BookVoiceSearchState.Listening(transcript = ""), state.voiceSearch)
            assertEquals(usbMicrophone.id, state.microphonePicker?.selectedId)
            assertEquals(usbMicrophone.id, repository.voiceSearchMicrophoneId.value)
            assertEquals(
                listOf<BooksUiAction>(
                    startRecognition(microphoneId = null),
                    startRecognition(microphoneId = usbMicrophone.id),
                ),
                actions,
            )
            assertEquals(
                listOf(
                    AnalyticsEventNames.BOOKS_VOICE_SEARCH_STARTED to emptyMap(),
                    microphoneSelected(isDefault = false),
                ),
                trackedEvents,
            )
        }

    @Test
    fun `GIVEN another input picked before WHEN picking the default one THEN tracks it as the default`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            repository.voiceSearchMicrophoneId.value = usbMicrophone.id
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            reportMicrophones()

            // When
            sendEvent(BooksUiEvent.OnMicrophoneSelect(builtInMicrophone.id))

            // Then
            assertEquals(builtInMicrophone.id, repository.voiceSearchMicrophoneId.value)
            assertEquals(startRecognition(microphoneId = builtInMicrophone.id), actions.last())
            assertEquals(microphoneSelected(isDefault = true), trackedEvents.last())
        }

    @Test
    fun `GIVEN a voice search not understood WHEN picking another input THEN listens again on it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            reportMicrophones()
            sendEvent(BooksUiEvent.OnVoiceSearchFailure(BookVoiceSearchFailure.NotUnderstood))

            // When
            sendEvent(BooksUiEvent.OnMicrophoneSelect(headsetMicrophone.id))

            // Then
            assertEquals(BookVoiceSearchState.Listening(transcript = ""), successState().voiceSearch)
            assertEquals(headsetMicrophone.id, repository.voiceSearchMicrophoneId.value)
            assertEquals(startRecognition(microphoneId = headsetMicrophone.id), actions.last())
            assertEquals(microphoneSelected(isDefault = false), trackedEvents.last())
        }

    @Test
    fun `GIVEN the voice sheet listening WHEN picking the selected input THEN changes nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            reportMicrophones()
            sendEvent(BooksUiEvent.OnVoiceSearchTranscript("Gen"))
            val stateBefore = successState()
            val trackedBefore = trackedEvents.toList()
            val actionsBefore = actions.toList()
            val rememberedBefore = repository.voiceSearchMicrophoneId.value

            // When
            sendEvent(BooksUiEvent.OnMicrophoneSelect(builtInMicrophone.id))

            // Then
            assertEquals(stateBefore, successState())
            assertEquals(trackedBefore, trackedEvents)
            assertEquals(actionsBefore, actions)
            assertEquals(rememberedBefore, repository.voiceSearchMicrophoneId.value)
        }

    @Test
    fun `GIVEN a picked input that is gone WHEN picking the default shown as selected THEN keeps remembering it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            repository.voiceSearchMicrophoneId.value = UNPLUGGED_MICROPHONE_ID
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            reportMicrophones()
            sendEvent(BooksUiEvent.OnVoiceSearchTranscript("Gen"))
            val stateBefore = successState()
            val trackedBefore = trackedEvents.toList()
            val actionsBefore = actions.toList()
            val rememberedBefore = repository.voiceSearchMicrophoneId.value

            // When
            sendEvent(BooksUiEvent.OnMicrophoneSelect(builtInMicrophone.id))

            // Then
            assertEquals(stateBefore, successState())
            assertEquals(trackedBefore, trackedEvents)
            assertEquals(actionsBefore, actions)
            assertEquals(rememberedBefore, repository.voiceSearchMicrophoneId.value)
        }

    @Test
    fun `GIVEN the voice sheet listening WHEN picking an input that is not offered THEN changes nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            reportMicrophones()
            sendEvent(BooksUiEvent.OnVoiceSearchTranscript("Gen"))
            val stateBefore = successState()
            val trackedBefore = trackedEvents.toList()
            val actionsBefore = actions.toList()
            val rememberedBefore = repository.voiceSearchMicrophoneId.value

            // When
            sendEvent(BooksUiEvent.OnMicrophoneSelect(UNPLUGGED_MICROPHONE_ID))

            // Then
            assertEquals(stateBefore, successState())
            assertEquals(trackedBefore, trackedEvents)
            assertEquals(actionsBefore, actions)
            assertEquals(rememberedBefore, repository.voiceSearchMicrophoneId.value)
        }

    @Test
    fun `GIVEN a closed voice sheet WHEN picking another input THEN changes nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnVoiceSearchClick)
        reportMicrophones()
        sendEvent(BooksUiEvent.OnVoiceSearchCancel)
        val stateBefore = successState()
        val trackedBefore = trackedEvents.toList()
        val actionsBefore = actions.toList()
        val rememberedBefore = repository.voiceSearchMicrophoneId.value

        // When
        sendEvent(BooksUiEvent.OnMicrophoneSelect(usbMicrophone.id))

        // Then
        assertEquals(stateBefore, successState())
        assertEquals(trackedBefore, trackedEvents)
        assertEquals(actionsBefore, actions)
        assertEquals(rememberedBefore, repository.voiceSearchMicrophoneId.value)
    }

    @Test
    fun `GIVEN a single input and no picker WHEN picking it THEN changes nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnVoiceSearchClick)
        reportMicrophones(available = listOf(usbMicrophone))
        val stateBefore = successState()
        val trackedBefore = trackedEvents.toList()
        val actionsBefore = actions.toList()
        val rememberedBefore = repository.voiceSearchMicrophoneId.value

        // When
        sendEvent(BooksUiEvent.OnMicrophoneSelect(usbMicrophone.id))

        // Then
        assertEquals(stateBefore, successState())
        assertEquals(trackedBefore, trackedEvents)
        assertEquals(actionsBefore, actions)
        assertEquals(rememberedBefore, repository.voiceSearchMicrophoneId.value)
    }

    @Test
    fun `GIVEN an input picked before that is not plugged in WHEN tapping the microphone THEN still asks for it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            repository.voiceSearchMicrophoneId.value = UNPLUGGED_MICROPHONE_ID

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchClick)

            // Then
            assertEquals(listOf<BooksUiAction>(startRecognition(microphoneId = UNPLUGGED_MICROPHONE_ID)), actions)
            assertEquals(UNPLUGGED_MICROPHONE_ID, repository.voiceSearchMicrophoneId.value)
        }

    @Test
    fun `GIVEN an input picked before WHEN retrying a voice search THEN asks to listen on it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            repository.voiceSearchMicrophoneId.value = usbMicrophone.id
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            sendEvent(BooksUiEvent.OnVoiceSearchFailure(BookVoiceSearchFailure.NotUnderstood))

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchRetry)

            // Then
            assertEquals(
                listOf<BooksUiAction>(
                    startRecognition(microphoneId = usbMicrophone.id),
                    startRecognition(microphoneId = usbMicrophone.id),
                ),
                actions,
            )
        }

    @Test
    fun `GIVEN a tapped microphone not listening yet WHEN cancelling THEN never starts the microphone`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(BooksUiEvent.OnVoiceSearchClick)

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchCancel)

            // Then
            assertEquals(BookVoiceSearchState.Hidden, successState().voiceSearch)
            assertEquals(listOf<BooksUiAction>(BooksUiAction.StopVoiceRecognition), actions)
        }

    @Test
    fun `GIVEN a picked input still being saved WHEN cancelling THEN never starts the microphone again`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            reportMicrophones()
            val saveGate = CompletableDeferred<Unit>().also { microphoneSaveGate = it }
            sendEvent(BooksUiEvent.OnMicrophoneSelect(usbMicrophone.id))
            sendEvent(BooksUiEvent.OnVoiceSearchCancel)

            // When
            saveGate.complete(Unit)
            runCurrent()

            // Then
            assertEquals(BookVoiceSearchState.Hidden, successState().voiceSearch)
            assertEquals(
                listOf<BooksUiAction>(
                    startRecognition(microphoneId = null),
                    startRecognition(microphoneId = usbMicrophone.id),
                    BooksUiAction.StopVoiceRecognition,
                ),
                actions,
            )
        }

    @Test
    fun `GIVEN a picked input that cannot be captured WHEN told THEN shows the default and keeps the pick`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            reportMicrophones()
            sendEvent(BooksUiEvent.OnMicrophoneSelect(usbMicrophone.id))
            val selectedBefore = successState().microphonePicker?.selectedId
            val trackedBefore = trackedEvents.size

            // When
            sendEvent(BooksUiEvent.OnPickedMicrophoneUnavailable)

            // Then
            assertEquals(usbMicrophone.id, selectedBefore)
            assertNotEquals(usbMicrophone.id, successState().microphonePicker?.selectedId)
            assertEquals(usbMicrophone.id, repository.voiceSearchMicrophoneId.value)
            assertEquals(trackedBefore, trackedEvents.size)
        }

    @Test
    fun `GIVEN a session fallen back to the default WHEN listening again THEN shows the picked input`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            reportMicrophones()
            sendEvent(BooksUiEvent.OnMicrophoneSelect(usbMicrophone.id))
            sendEvent(BooksUiEvent.OnPickedMicrophoneUnavailable)

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchFailure(BookVoiceSearchFailure.NotUnderstood))
            sendEvent(BooksUiEvent.OnVoiceSearchRetry)

            // Then
            assertEquals(usbMicrophone.id, successState().microphonePicker?.selectedId)
            assertEquals(startRecognition(microphoneId = usbMicrophone.id), actions.last())
        }

    @Test
    fun `GIVEN the sheet closed WHEN opening it again THEN offers no input until the platform reports them`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            reportMicrophones()
            sendEvent(BooksUiEvent.OnVoiceSearchCancel)

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchClick)

            // Then
            assertNull(successState().microphonePicker)
        }

    @Test
    fun `GIVEN the microphone menu open WHEN a name is recognized THEN tracks the menu as dismissed`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            reportMicrophones()
            sendEvent(BooksUiEvent.OnMicrophoneMenuOpen)

            // When
            sendEvent(BooksUiEvent.OnVoiceSearchResult("gen"))

            // Then
            assertEquals(
                1,
                trackedEvents.count { it.first == AnalyticsEventNames.BOOKS_MICROPHONE_MENU_DISMISSED },
            )
        }

    @Test
    fun `GIVEN a microphone picker WHEN opening its menu THEN only tracks the opening`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        sendEvent(BooksUiEvent.OnVoiceSearchClick)
        reportMicrophones()
        val stateBefore = successState()
        val actionsBefore = actions.toList()

        // When
        sendEvent(BooksUiEvent.OnMicrophoneMenuOpen)

        // Then
        assertEquals(stateBefore, successState())
        assertEquals(actionsBefore, actions)
        assertEquals(
            AnalyticsEventNames.BOOKS_MICROPHONE_MENU_OPENED to emptyMap<String, Any>(),
            trackedEvents.last(),
        )
        assertEquals(2, trackedEvents.size)
    }

    @Test
    fun `GIVEN a microphone picker WHEN dismissing its menu THEN only tracks the dismissal`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            sendEvent(BooksUiEvent.OnVoiceSearchClick)
            reportMicrophones()
            val stateBefore = successState()
            val actionsBefore = actions.toList()

            // When
            sendEvent(BooksUiEvent.OnMicrophoneMenuDismiss)

            // Then
            assertEquals(stateBefore, successState())
            assertEquals(actionsBefore, actions)
            assertEquals(
                AnalyticsEventNames.BOOKS_MICROPHONE_MENU_DISMISSED to emptyMap<String, Any>(),
                trackedEvents.last(),
            )
            assertEquals(2, trackedEvents.size)
        }

    private fun successState(): BooksUiState.Success = assertIs<BooksUiState.Success>(viewModel.uiState.value)

    private fun chapter(isRead: Boolean): BookChapterModel = BookChapterModel(
        number = 1,
        verses = emptyList(),
        isRead = isRead,
        readUpdatedAt = null,
    )

    private fun numberedChapter(
        number: Int,
        verseCount: Int,
        isRead: Boolean,
    ): BookChapterModel = BookChapterModel(
        number = number,
        verses = (1..verseCount).map { verse ->
            VerseModel(
                number = verse,
                isRead = isRead,
            )
        },
        isRead = isRead,
        readUpdatedAt = null,
    )

    private fun passageOpened(
        bookId: String,
        hasVerse: Boolean,
        source: String,
    ): Pair<String, Map<String, Any>> = AnalyticsEventNames.BOOKS_SEARCH_PASSAGE_OPENED to mapOf(
        AnalyticsParams.BOOK_ID to bookId,
        AnalyticsParams.HAS_VERSE to hasVerse,
        AnalyticsParams.SOURCE to source,
    )

    private fun layoutChanged(
        layout: String,
        source: String,
    ): Pair<String, Map<String, Any>> = AnalyticsEventNames.BOOKS_LAYOUT_CHANGED to mapOf(
        AnalyticsParams.LAYOUT to layout,
        AnalyticsParams.SOURCE to source,
    )

    private fun TestScope.sendEvent(event: BooksUiEvent) {
        viewModel.onEvent(event)
        runCurrent()
    }

    private fun TestScope.reportMicrophones(
        available: List<BookMicrophone> = microphones,
        defaultId: String? = builtInMicrophone.id,
    ) {
        sendEvent(
            BooksUiEvent.OnMicrophonesAvailable(
                microphones = available,
                defaultMicrophoneId = defaultId,
            ),
        )
    }

    private fun startRecognition(microphoneId: String?): BooksUiAction.StartVoiceRecognition =
        BooksUiAction.StartVoiceRecognition(
            languageTag = "en",
            microphoneId = microphoneId,
        )

    private fun microphoneSelected(isDefault: Boolean): Pair<String, Map<String, Any>> =
        AnalyticsEventNames.BOOKS_MICROPHONE_SELECTED to mapOf(AnalyticsParams.IS_DEFAULT to isDefault)

    // Why: a save the test can hold open, as the one on disk takes a while.
    private fun gatedMicrophoneRepository(delegate: FakeBooksRepository): BooksRepository =
        object : BooksRepository by delegate {
            override suspend fun setVoiceSearchMicrophoneId(microphoneId: String) {
                microphoneSaveGate?.await()
                delegate.setVoiceSearchMicrophoneId(microphoneId)
            }
        }

    private fun TestScope.createViewModel(
        layoutFormat: String? = null,
        selectedTestament: String? = null,
        loadBookNames: LoadBookNames = LoadBookNames { getBookNames() },
        books: List<BookDataModel> = listOf(genesis, exodus, matthew, john),
    ) {
        val navigator = Navigator()
        val recordedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
        trackedEvents = recordedEvents
        loginNudgeRequests = 0
        repository = FakeBooksRepository(books)
        repository.layoutFormat.value = layoutFormat
        repository.selectedTestament.value = selectedTestament
        commands = mutableListOf<NavigationCommand>().also { collected ->
            backgroundScope.launch { navigator.commands.collect { collected += it } }
        }
        val bookGroupMapper = BookGroupMapper()
        val booksRepository = gatedMicrophoneRepository(repository)
        viewModel = BooksViewModel(
            booksRepository = booksRepository,
            toggleBookFavorite = ToggleBookFavoriteUseCase(repository),
            bookGroupMapper = bookGroupMapper,
            bookCategorizationMapper = BookCategorizationMapper(bookGroupMapper),
            requestLoginNudgeIfNeeded = { loginNudgeRequests++ },
            navigator = navigator,
            loadBookNames = loadBookNames,
            bookSearch = BookSearch(
                nameSearch = BookNameSearch(MatchNamesUseCase()),
                findScripturePassages = FindScripturePassagesUseCase(),
            ),
            bookPresentationMapper = BookPresentationMapper(),
            bookReferenceSearcher = BookReferenceSearcher(
                getChapterVerseTexts = { chapter ->
                    verseTextReads += chapter
                    verseTextGates[chapter.bibleVersionId]?.await()
                    chapterVerseTexts[chapter].orEmpty()
                },
            ),
            voiceSearch = BooksVoiceSearch(
                booksRepository = booksRepository,
                trackEvent = { name, params -> recordedEvents += name to params },
            ),
            covers = BooksCovers(
                observeCoverAnimationsEnabled = { flowOf(true) },
                // Why: the seen finales never answer, so the books of these tests have no covers.
                finaleRepository = object : BookFinaleRepository by FakeBookFinaleRepository() {
                    override fun observeSeenCompletions(): Flow<Map<BookId, Long>> = emptyFlow()
                },
                getBookCoverState = { _, _ -> error("Unexpected call") },
            ),
            trackEvent = { name, params -> recordedEvents += name to params },
            observeBooksScreenPreferences = ObserveBooksScreenPreferencesUseCase(repository),
            getAppLanguageFlow = GetAppLanguageFlow { appLanguage },
            observeSelectedBibleTextSource = { textSource },
        )
    }

    private suspend fun TestScope.prepareScenario(
        layoutFormat: String? = null,
        selectedTestament: String? = null,
        loadBookNames: LoadBookNames = LoadBookNames { getBookNames() },
        books: List<BookDataModel> = listOf(genesis, exodus, matthew, john),
    ) {
        createViewModel(
            layoutFormat = layoutFormat,
            selectedTestament = selectedTestament,
            loadBookNames = loadBookNames,
            books = books,
        )
        viewModel.uiState.first { it is BooksUiState.Success }
        actions = mutableListOf<BooksUiAction>().also { collected ->
            backgroundScope.launch { viewModel.uiAction.collect { collected += it } }
        }
        runCurrent()
    }

    private companion object {
        const val PORTUGUESE_GENESIS = "Gênesis"
        const val ARA = "ARA"
        const val NVI = "NVI"
        const val UNPLUGGED_MICROPHONE_ID = "unplugged"
        const val PASSAGE_ROW_SOURCE = "passage_row"
        const val KEYBOARD_SOURCE = "keyboard"
        const val PINCH_SOURCE = "pinch"
        const val SELECTOR_SOURCE = "selector"
    }
}
