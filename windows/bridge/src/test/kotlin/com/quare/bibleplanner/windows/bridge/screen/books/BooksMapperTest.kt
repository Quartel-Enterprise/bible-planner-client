package com.quare.bibleplanner.windows.bridge.screen.books

import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.books.presentation.model.BookReferenceNoticeModel
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchState
import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.search.presentation.model.FilterOptionModel
import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.core.search.presentation.model.SearchCorrectionModel
import com.quare.bibleplanner.core.search.presentation.model.SearchSuggestionModel
import com.quare.bibleplanner.feature.books.presentation.model.BookFilterType
import com.quare.bibleplanner.feature.books.presentation.model.BookGroupPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat
import com.quare.bibleplanner.feature.books.presentation.model.BookPassageModel
import com.quare.bibleplanner.feature.books.presentation.model.BookPassageVerseText
import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BookTestamentFilter
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiAction
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiState
import com.quare.bibleplanner.windows.bridge.screen.cover.BookCoverState
import com.quare.bibleplanner.windows.bridge.screen.search.SearchCorrectionState
import com.quare.bibleplanner.windows.bridge.screen.search.SearchSuggestionState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

internal class BooksMapperTest {
    private val mapper = BooksMapper()
    private val genesis = BookPresentationModel(
        id = BookId.GEN,
        name = "Genesis",
        chapterProgressText = "25 / 50",
        progress = 0.5f,
        percentageText = "50%",
        isCompleted = false,
        isFavorite = true,
        cover = null,
    )
    private val obadiah = BookPresentationModel(
        id = BookId.OBA,
        name = "Obadiah",
        chapterProgressText = "1 / 1",
        progress = 1f,
        percentageText = "100%",
        isCompleted = true,
        isFavorite = false,
        cover = BookCoverPresentationModel(
            readShare = 1f,
            isCheckVisible = true,
            isFinaleVisible = false,
        ),
    )
    private val genesisState = BookState(
        id = "GEN",
        name = "Genesis",
        chapterProgressText = "25 / 50",
        progress = 0.5f,
        percentageText = "50%",
        isCompleted = false,
        isFavorite = true,
        cover = null,
    )
    private val obadiahState = BookState(
        id = "OBA",
        name = "Obadiah",
        chapterProgressText = "1 / 1",
        progress = 1f,
        percentageText = "100%",
        isCompleted = true,
        isFavorite = false,
        cover = BookCoverState(
            readShare = 1f,
            isCheckVisible = true,
            isFinaleVisible = false,
        ),
    )
    private val jobSuggestion = SearchSuggestionModel(
        id = BookId.JOB,
        name = "Job",
    )
    private val correction = SearchCorrectionModel(
        shownName = "Joel",
        typedQuery = "joeb",
        suggestions = listOf(
            jobSuggestion,
            SearchSuggestionModel(
                id = BookId.JON,
                name = "Jonah",
            ),
        ),
    )

    @Test
    fun `GIVEN books that load WHEN mapping the state THEN nothing is loaded`() {
        // Given
        val state = BooksUiState.Loading

        // When
        val screenState = mapper.mapState(state)

        // Then
        assertNull(screenState.loaded)
    }

    @Test
    fun `GIVEN a books table still empty WHEN mapping the state THEN nothing is loaded`() {
        // Given
        val state = success(
            books = emptyList(),
            filteredBooks = emptyList(),
        )

        // When
        val screenState = mapper.mapState(state)

        // Then
        assertNull(screenState.loaded)
    }

    @Test
    fun `GIVEN a search that matches nothing WHEN mapping the state THEN it is loaded without filtered books`() {
        // Given
        val state = success(
            filteredBooks = emptyList(),
            searchQuery = "xyz",
        )

        // When
        val loaded = assertNotNull(mapper.mapState(state).loaded)

        // Then
        assertEquals("xyz", loaded.searchQuery)
        assertEquals(emptyList(), loaded.filteredBooks)
    }

    @Test
    fun `GIVEN loaded books WHEN mapping the state THEN gets their plain values`() {
        // Given
        val state = success(
            filteredBooks = listOf(obadiah),
            selectedTestamentFilter = BookTestamentFilter.OldTestament,
            searchQuery = "obad",
            highlightQuery = "Obad",
            visibleGroups = listOf(
                BookGroupPresentationModel(
                    group = BookGroup.Pentateuch,
                    books = listOf(genesis),
                ),
                BookGroupPresentationModel(
                    group = BookGroup.MinorProphets,
                    books = listOf(obadiah),
                ),
            ),
            sortOrder = NameSortOrder.AlphabeticalDescending,
            layoutFormat = BookLayoutFormat.GridMedium,
        )

        // When
        val screenState = mapper.mapState(state)

        // Then
        assertEquals(
            LoadedBooksState(
                testament = BookTestamentFilter.OldTestament,
                searchQuery = "obad",
                passages = emptyList(),
                highlightQuery = "Obad",
                searchCorrection = null,
                referenceNotice = null,
                showsGroups = false,
                groups = listOf(
                    BookGroupState(
                        key = "pentateuch",
                        books = listOf(genesisState),
                    ),
                    BookGroupState(
                        key = "minor_prophets",
                        books = listOf(obadiahState),
                    ),
                ),
                filteredBooks = listOf(obadiahState),
                filters = emptyList(),
                sortOrder = NameSortOrder.AlphabeticalDescending,
                layout = BookLayoutFormat.GridMedium,
                areCoverAnimationsEnabled = true,
            ),
            screenState.loaded,
        )
    }

    @Test
    fun `GIVEN the testament toggle shown and hidden WHEN mapping the state THEN the groups follow it`() {
        // Given
        val states = listOf(true, false).map { isShown -> success(shouldShowTestamentToggle = isShown) }

        // When
        val showsGroups = states.map { state -> mapper.mapState(state).loaded?.showsGroups }

        // Then
        assertEquals(listOf<Boolean?>(true, false), showsGroups)
    }

    @Test
    fun `GIVEN some filters selected WHEN mapping the state THEN gets only those in the order of the menu`() {
        // Given
        val state = success(
            filterOptions = listOf(
                FilterOptionModel(
                    type = BookFilterType.Favorites,
                    isSelected = true,
                ),
                FilterOptionModel(
                    type = BookFilterType.OnlyUnread,
                    isSelected = false,
                ),
                FilterOptionModel(
                    type = BookFilterType.OnlyRead,
                    isSelected = true,
                ),
            ),
        )

        // When
        val filters = mapper.mapState(state).loaded?.filters

        // Then
        assertEquals(listOf(BookFilterType.Favorites, BookFilterType.OnlyRead), filters)
    }

    @Test
    fun `GIVEN no order picked WHEN mapping the state THEN the sort order is null`() {
        // Given
        val state = success(sortOrder = null)

        // When
        val loaded = assertNotNull(mapper.mapState(state).loaded)

        // Then
        assertNull(loaded.sortOrder)
    }

    @Test
    fun `GIVEN a corrected search WHEN mapping the state THEN gets the correction with its suggestions`() {
        // Given
        val state = success(searchCorrection = correction)

        // When
        val searchCorrection = mapper.mapState(state).loaded?.searchCorrection

        // Then
        assertEquals(
            SearchCorrectionState(
                shownName = "Joel",
                typedQuery = "joeb",
                suggestions = listOf(
                    SearchSuggestionState(
                        id = "JOB",
                        name = "Job",
                    ),
                    SearchSuggestionState(
                        id = "JON",
                        name = "Jonah",
                    ),
                ),
            ),
            searchCorrection,
        )
    }

    @Test
    fun `GIVEN a chapter the book does not have WHEN mapping the state THEN the notice counts the chapters`() {
        // Given
        val state = success(
            referenceNotice = BookReferenceNoticeModel.ChapterNotFound(
                bookName = "Genesis",
                chapterNumber = 60,
                chapterCount = 50,
            ),
        )

        // When
        val notice = mapper.mapState(state).loaded?.referenceNotice

        // Then
        assertEquals(
            ReferenceNoticeState(
                bookName = "Genesis",
                chapterNumber = 60,
                verseNumber = null,
                count = 50,
            ),
            notice,
        )
    }

    @Test
    fun `GIVEN a verse the chapter does not have WHEN mapping the state THEN the notice counts the verses`() {
        // Given
        val state = success(
            referenceNotice = BookReferenceNoticeModel.VerseNotFound(
                bookName = "Genesis",
                chapterNumber = 1,
                verseNumber = 99,
                verseCount = 31,
            ),
        )

        // When
        val notice = mapper.mapState(state).loaded?.referenceNotice

        // Then
        assertEquals(
            ReferenceNoticeState(
                bookName = "Genesis",
                chapterNumber = 1,
                verseNumber = 99,
                count = 31,
            ),
            notice,
        )
    }

    @Test
    fun `GIVEN passages with each text WHEN mapping the state THEN only a loaded one has the text of the verse`() {
        // Given
        val state = success(
            referencePassages = listOf(
                null,
                BookPassageVerseText.Loading,
                BookPassageVerseText.Unavailable,
                BookPassageVerseText.Hidden,
                BookPassageVerseText.Loaded("Let there be light"),
            ).map { verseText -> passage(verseText = verseText) },
        )

        // When
        val passages = mapper.mapState(state).loaded?.passages

        // Then
        assertEquals(
            listOf(
                PassageTextStatus.WholeChapter to null,
                PassageTextStatus.Loading to null,
                PassageTextStatus.Unavailable to null,
                PassageTextStatus.Hidden to null,
                PassageTextStatus.Loaded to "Let there be light",
            ),
            passages?.map { passage -> passage.textStatus to passage.verseText },
        )
    }

    @Test
    fun `GIVEN passages of a search WHEN mapping the state THEN gets their plain values in order`() {
        // Given
        val state = success(
            referencePassages = listOf(
                passage(
                    title = "Genesis 2",
                    chapterNumber = 2,
                    isChapterRead = true,
                ),
                passage(
                    title = "Genesis 1",
                    chapterNumber = 1,
                    isChapterRead = false,
                ),
            ),
        )

        // When
        val passages = mapper.mapState(state).loaded?.passages

        // Then
        assertEquals(
            listOf(
                BookPassageState(
                    title = "Genesis 2",
                    chapterNumber = 2,
                    chapterCount = 50,
                    isChapterRead = true,
                    textStatus = PassageTextStatus.WholeChapter,
                    verseText = null,
                ),
                BookPassageState(
                    title = "Genesis 1",
                    chapterNumber = 1,
                    chapterCount = 50,
                    isChapterRead = false,
                    textStatus = PassageTextStatus.WholeChapter,
                    verseText = null,
                ),
            ),
            passages,
        )
    }

    @Test
    fun `GIVEN some passages WHEN opening one by its title THEN sends that passage`() {
        // Given
        val second = passage(
            title = "Genesis 2",
            chapterNumber = 2,
        )
        val state = success(referencePassages = listOf(passage(title = "Genesis 1"), second))

        // When
        val event = mapper.mapEventOrNull(
            event = BooksEvent.OpenPassage("Genesis 2"),
            state = state,
        )

        // Then
        assertEquals(BooksUiEvent.OnPassageClick(second), event)
    }

    @Test
    fun `GIVEN states without the passage WHEN opening it THEN there is no event`() {
        // Given
        val states = listOf(
            success(referencePassages = listOf(passage(title = "Genesis 1"))),
            success(referencePassages = emptyList()),
            BooksUiState.Loading,
        )

        // When
        val events = states.mapNotNull { state ->
            mapper.mapEventOrNull(
                event = BooksEvent.OpenPassage("Genesis 2"),
                state = state,
            )
        }

        // Then
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN a suggestion of the correction WHEN selecting it THEN sends that suggestion`() {
        // Given
        val state = success(searchCorrection = correction)

        // When
        val event = mapper.mapEventOrNull(
            event = BooksEvent.SelectSuggestion(BookId.JOB),
            state = state,
        )

        // Then
        assertEquals(BooksUiEvent.OnSearchSuggestionClick(jobSuggestion), event)
    }

    @Test
    fun `GIVEN states without the suggestion WHEN selecting it THEN there is no event`() {
        // Given
        val states = listOf(
            success(searchCorrection = correction.copy(suggestions = emptyList())),
            success(searchCorrection = null),
            BooksUiState.Loading,
        )

        // When
        val events = states.mapNotNull { state ->
            mapper.mapEventOrNull(
                event = BooksEvent.SelectSuggestion(BookId.JOB),
                state = state,
            )
        }

        // Then
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN a book the filters hide WHEN opening it THEN sends that book`() {
        // Given
        val state = success(filteredBooks = listOf(obadiah))

        // When
        val event = mapper.mapEventOrNull(
            event = BooksEvent.OpenBook(BookId.GEN),
            state = state,
        )

        // Then
        assertEquals(BooksUiEvent.OnBookClick(genesis), event)
    }

    @Test
    fun `GIVEN states without the book WHEN opening it THEN there is no event`() {
        // Given
        val states = listOf(success(), BooksUiState.Loading)

        // When
        val events = states.mapNotNull { state ->
            mapper.mapEventOrNull(
                event = BooksEvent.OpenBook(BookId.REV),
                state = state,
            )
        }

        // Then
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN the events without a lookup WHEN mapping THEN each becomes the one of the shared ViewModel`() {
        // Given
        val booksEvents = listOf(
            BooksEvent.Search("gen"),
            BooksEvent.SelectTestament(BookTestamentFilter.NewTestament),
            BooksEvent.OpenFilters,
            BooksEvent.DismissFilters,
            BooksEvent.ToggleFilter(BookFilterType.OnlyUnread),
            BooksEvent.OpenSort,
            BooksEvent.DismissSort,
            BooksEvent.SelectSortOrder(NameSortOrder.AlphabeticalAscending),
            BooksEvent.SelectLayout(BookLayoutFormat.List),
            BooksEvent.SubmitSearch,
            BooksEvent.ToggleFavorite(BookId.GEN),
        )

        // When
        val events = booksEvents.map { event ->
            mapper.mapEventOrNull(
                event = event,
                state = success(),
            )
        }

        // Then
        assertEquals(
            listOf<BooksUiEvent?>(
                BooksUiEvent.OnSearchQueryChange("gen"),
                BooksUiEvent.OnTestamentSelect(BookTestamentFilter.NewTestament),
                BooksUiEvent.OnToggleFilterMenu,
                BooksUiEvent.OnDismissFilterMenu,
                BooksUiEvent.OnToggleFilter(BookFilterType.OnlyUnread),
                BooksUiEvent.OnToggleSortMenu,
                BooksUiEvent.OnDismissSortMenu,
                BooksUiEvent.OnSortOrderSelect(NameSortOrder.AlphabeticalAscending),
                BooksUiEvent.OnLayoutFormatSelect(BookLayoutFormat.List),
                BooksUiEvent.OnSearchSubmit,
                BooksUiEvent.OnToggleFavorite(BookId.GEN),
            ),
            events,
        )
    }

    @Test
    fun `GIVEN a scroll to the top WHEN mapping the action THEN it crosses`() {
        // Given
        val uiAction = BooksUiAction.ScrollToTop

        // When
        val action = mapper.mapActionOrNull(uiAction)

        // Then
        assertEquals(BooksAction.ScrollToTop, action)
    }

    @Test
    fun `GIVEN the voice search actions WHEN mapping them THEN none crosses`() {
        // Given
        val uiActions = listOf(
            BooksUiAction.StartVoiceRecognition(
                languageTag = "en",
                microphoneId = null,
            ),
            BooksUiAction.StopVoiceRecognition,
            BooksUiAction.OpenMicrophoneSettings,
        )

        // When
        val actions = uiActions.mapNotNull(mapper::mapActionOrNull)

        // Then
        assertEquals(emptyList(), actions)
    }

    private fun passage(
        title: String = "Genesis 1:3",
        chapterNumber: Int = 1,
        isChapterRead: Boolean = false,
        verseText: BookPassageVerseText? = null,
    ): BookPassageModel = BookPassageModel(
        bookId = BookId.GEN,
        title = title,
        chapterNumber = chapterNumber,
        chapterCount = 50,
        startVerse = null,
        endVerse = null,
        isChapterRead = isChapterRead,
        verseText = verseText,
    )

    private fun success(
        books: List<BookPresentationModel> = listOf(genesis, obadiah),
        filteredBooks: List<BookPresentationModel> = books,
        selectedTestamentFilter: BookTestamentFilter = BookTestamentFilter.All,
        searchQuery: String = "",
        highlightQuery: String = "",
        searchCorrection: SearchCorrectionModel<BookId>? = null,
        referencePassages: List<BookPassageModel> = emptyList(),
        referenceNotice: BookReferenceNoticeModel? = null,
        visibleGroups: List<BookGroupPresentationModel> = emptyList(),
        filterOptions: List<FilterOptionModel<BookFilterType>> = emptyList(),
        shouldShowTestamentToggle: Boolean = false,
        sortOrder: NameSortOrder? = null,
        layoutFormat: BookLayoutFormat = BookLayoutFormat.Grid,
    ): BooksUiState.Success = BooksUiState.Success(
        books = books,
        filteredBooks = filteredBooks,
        selectedTestamentFilter = selectedTestamentFilter,
        searchQuery = searchQuery,
        highlightQuery = highlightQuery,
        searchCorrection = searchCorrection,
        referencePassages = referencePassages,
        referenceNotice = referenceNotice,
        voiceSearch = BookVoiceSearchState.Hidden,
        microphonePicker = null,
        visibleGroups = visibleGroups,
        filterOptions = filterOptions,
        shouldShowTestamentToggle = shouldShowTestamentToggle,
        isFilterMenuVisible = false,
        isSortMenuVisible = false,
        isTestamentMenuVisible = false,
        sortOrder = sortOrder,
        layoutFormat = layoutFormat,
        areCoverAnimationsEnabled = true,
    )
}
