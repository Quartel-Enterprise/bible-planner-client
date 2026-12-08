package com.quare.bibleplanner.feature.books.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.domain.usecase.ObserveBooksScreenPreferencesUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ObserveSelectedBibleTextSource
import com.quare.bibleplanner.core.books.domain.usecase.SearchBooks
import com.quare.bibleplanner.core.books.domain.usecase.ToggleBookFavoriteUseCase
import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import com.quare.bibleplanner.core.books.presentation.model.BookTestament
import com.quare.bibleplanner.core.loginnudge.domain.usecase.RequestLoginNudgeIfNeeded
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.language.domain.usecase.GetAppLanguageFlow
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import com.quare.bibleplanner.feature.books.presentation.mapper.BookCategorizationMapper
import com.quare.bibleplanner.feature.books.presentation.mapper.BookPresentationMapper
import com.quare.bibleplanner.feature.books.presentation.model.BookFilterType
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat
import com.quare.bibleplanner.feature.books.presentation.model.BookPassageModel
import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BookReferenceResultModel
import com.quare.bibleplanner.feature.books.presentation.model.BookSearchCorrectionModel
import com.quare.bibleplanner.feature.books.presentation.model.BookSearchSuggestionModel
import com.quare.bibleplanner.feature.books.presentation.model.BookSortOrder
import com.quare.bibleplanner.feature.books.presentation.model.BookTestamentFilter
import com.quare.bibleplanner.feature.books.presentation.model.BookVoiceSearchFailure
import com.quare.bibleplanner.feature.books.presentation.model.BookVoiceSearchState
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiAction
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiState
import com.quare.bibleplanner.feature.books.presentation.model.toAnalyticsValue
import com.quare.bibleplanner.feature.books.presentation.model.toFilterOptions
import com.quare.bibleplanner.feature.books.presentation.model.toReadNavRoute
import com.quare.bibleplanner.feature.books.presentation.model.toggle
import com.quare.bibleplanner.ui.utils.observe
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class BooksViewModel internal constructor(
    private val booksRepository: BooksRepository,
    private val toggleBookFavorite: ToggleBookFavoriteUseCase,
    private val bookGroupMapper: BookGroupMapper,
    private val bookCategorizationMapper: BookCategorizationMapper,
    private val requestLoginNudgeIfNeeded: RequestLoginNudgeIfNeeded,
    private val navigator: Navigator,
    private val loadBookNames: LoadBookNames,
    private val searchBooks: SearchBooks,
    private val bookReferenceSearcher: BookReferenceSearcher,
    private val bookPresentationMapper: BookPresentationMapper,
    private val voiceSearch: BookVoiceSearch,
    trackEvent: TrackEvent,
    observeBooksScreenPreferences: ObserveBooksScreenPreferencesUseCase,
    getAppLanguageFlow: GetAppLanguageFlow,
    observeSelectedBibleTextSource: ObserveSelectedBibleTextSource,
) : TrackedViewModel<BooksUiEvent>(trackEvent) {
    val uiState: StateFlow<BooksUiState>
        field = MutableStateFlow<BooksUiState>(BooksUiState.Loading)

    val uiAction: SharedFlow<BooksUiAction>
        field = MutableSharedFlow<BooksUiAction>()

    // Why: SwiftUI can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<BooksUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<BooksUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    private var allBooks: List<BookDataModel> = emptyList()
    private var bookNames: Map<BookId, String> = emptyMap()
    private var bookNamesJob: Job? = null
    private var appLanguage: Language = Language.ENGLISH

    init {
        observe(observeBooksScreenPreferences()) { result ->
            allBooks = result.books

            result.layoutFormat?.let { persistedFormat ->
                runCatching { BookLayoutFormat.valueOf(persistedFormat) }.getOrNull()?.let {
                    layoutFormat = it
                }
            }

            result.selectedTestament?.let { persistedTestament ->
                runCatching { BookTestamentFilter.valueOf(persistedTestament) }.getOrNull()?.let {
                    persistedTestamentValue = it
                }
            }

            if (bookNames.isEmpty() && allBooks.isNotEmpty()) {
                /*
                 * Why: a later emission while the names load would start another read of all 66; the one running
                 * draws the latest books when it ends.
                 */
                if (bookNamesJob?.isActive != true) reloadBookNames()
            } else {
                updateState()
            }
        }
        observe(getAppLanguageFlow()) { language -> appLanguage = language }
        // Why: the names feed search and sort too, so an in-app language switch reloads them instead of mixing languages.
        observe(getAppLanguageFlow().distinctUntilChanged().drop(1)) {
            // Why: a read still running is in the old language, so it gives way to one in the new language.
            bookNamesJob?.cancel()
            reloadBookNames()
        }
        observe(observeSelectedBibleTextSource()) { textSource ->
            bookReferenceSearcher.setTextSource(textSource)
            if (uiState.value is BooksUiState.Success) updateState()
        }
    }

    private fun reloadBookNames() {
        bookNamesJob = viewModelScope.launch {
            bookNames = loadBookNames()
            updateState()
        }
    }

    private var activeFilterTypes: Set<BookFilterType> = emptySet()
    private var searchTrackJob: Job? = null
    private val searchTrackDebounceDelay: Duration = 1.seconds
    private var isFilterMenuVisible: Boolean = false
    private var isSortMenuVisible: Boolean = false
    private var isTestamentMenuVisible: Boolean = false
    private var sortOrder: BookSortOrder? = null
    private var layoutFormat: BookLayoutFormat = BookLayoutFormat.List
    private var persistedTestamentValue: BookTestamentFilter? = null

    // Why: a tapped "Jó" shows Jó, not every name containing "jo", until the search text changes again.
    private var pinnedSuggestionId: BookId? = null

    override fun handleEvent(event: BooksUiEvent) {
        when (event) {
            is BooksUiEvent.OnSearchQueryChange -> {
                pinnedSuggestionId = null
                updateState(searchQuery = event.query)
                val state = uiState.value as? BooksUiState.Success
                trackSearchUsed(
                    query = event.query,
                    isCorrected = state?.searchCorrection != null,
                    isReference = state?.referencePassages?.isNotEmpty() == true || state?.referenceNotice != null,
                )
                viewModelScope.launch {
                    uiAction.emit(BooksUiAction.ScrollToTop)
                }
            }

            is BooksUiEvent.OnPassageClick -> openPassage(
                passage = event.passage,
                source = SOURCE_PASSAGE_ROW,
            )

            is BooksUiEvent.OnSearchSubmit -> {
                (uiState.value as? BooksUiState.Success)?.referencePassages?.firstOrNull()?.let { passage ->
                    openPassage(
                        passage = passage,
                        source = SOURCE_KEYBOARD,
                    )
                }
            }

            is BooksUiEvent.OnSearchSuggestionClick -> {
                pinnedSuggestionId = event.suggestion.id
                updateState(searchQuery = event.suggestion.name)
                viewModelScope.launch {
                    uiAction.emit(BooksUiAction.ScrollToTop)
                }
            }

            BooksUiEvent.OnVoiceSearchClick, BooksUiEvent.OnVoiceSearchRetry -> startVoiceSearch()

            is BooksUiEvent.OnVoiceSearchTranscript -> onVoiceSearchTranscript(event.transcript)

            is BooksUiEvent.OnVoiceSearchResult -> onVoiceSearchResult(event.transcript)

            is BooksUiEvent.OnVoiceSearchFailure -> if (voiceSearch.applyFailure(event.failure)) updateState()

            BooksUiEvent.OnVoiceSearchCancel -> if (voiceSearch.cancel()) {
                updateState()
                viewModelScope.launch {
                    uiAction.emit(BooksUiAction.StopVoiceRecognition)
                }
            }

            BooksUiEvent.OnVoiceSearchInterrupted -> hideVoiceSearch()

            is BooksUiEvent.OnMicrophonesAvailable -> {
                voiceSearch.updateMicrophones(event)
                updateState()
            }

            BooksUiEvent.OnPickedMicrophoneUnavailable -> {
                voiceSearch.markPreferredMicrophoneUnavailable()
                updateState()
            }

            is BooksUiEvent.OnMicrophoneSelect -> if (voiceSearch.selectMicrophone(event.microphoneId)) {
                // Why: listening again doesn't wait for the write, so a Cancel meanwhile stops what already started.
                startVoiceSearch()
                viewModelScope.launch {
                    booksRepository.setVoiceSearchMicrophoneId(event.microphoneId)
                }
            }

            BooksUiEvent.OnMicrophoneMenuOpen -> voiceSearch.setMicrophoneMenuOpen(true)

            BooksUiEvent.OnMicrophoneMenuDismiss -> voiceSearch.setMicrophoneMenuOpen(false)

            BooksUiEvent.OnMicrophoneSettingsClick -> {
                hideVoiceSearch()
                viewModelScope.launch {
                    uiAction.emit(BooksUiAction.OpenMicrophoneSettings)
                }
            }

            BooksUiEvent.OnMicrophoneDeniedDismiss -> hideVoiceSearch()

            is BooksUiEvent.OnTestamentSelect -> onTestamentSelect(event.testamentFilter)

            is BooksUiEvent.OnToggleTestamentMenu -> {
                isTestamentMenuVisible = !isTestamentMenuVisible
                updateState()
            }

            is BooksUiEvent.OnDismissTestamentMenu -> {
                isTestamentMenuVisible = false
                updateState()
            }

            is BooksUiEvent.OnBookClick -> onBookClick(event.book)

            is BooksUiEvent.OnToggleFilter -> onToggleFilter(event.filterType)

            is BooksUiEvent.OnToggleFavorite -> {
                val book = (uiState.value as? BooksUiState.Success)?.books?.find { it.id == event.bookId }
                book?.let {
                    val isFavorite = !it.isFavorite
                    trackEvent(
                        name = AnalyticsEventNames.BOOK_FAVORITE_TOGGLED,
                        params = mapOf(
                            AnalyticsParams.BOOK_ID to event.bookId.name.lowercase(),
                            AnalyticsParams.IS_FAVORITE to isFavorite,
                            AnalyticsParams.SOURCE to SOURCE_BOOKS_LIST,
                        ),
                    )
                    viewModelScope.launch {
                        toggleBookFavorite(event.bookId, isFavorite)
                        requestLoginNudgeIfNeeded()
                    }
                }
            }

            is BooksUiEvent.OnToggleFilterMenu -> {
                isFilterMenuVisible = !isFilterMenuVisible
                updateState()
            }

            is BooksUiEvent.OnToggleSortMenu -> {
                isSortMenuVisible = !isSortMenuVisible
                updateState()
            }

            is BooksUiEvent.OnSortOrderSelect -> {
                sortOrder = if (sortOrder == event.sortOrder) null else event.sortOrder
                isSortMenuVisible = false
                updateState()
                sortOrder?.let { newSortOrder ->
                    trackEvent(
                        name = AnalyticsEventNames.BOOKS_SORT_CHANGED,
                        params = mapOf(AnalyticsParams.SORT_ORDER to newSortOrder.toAnalyticsValue()),
                    )
                }
                viewModelScope.launch {
                    uiAction.emit(BooksUiAction.ScrollToTop)
                }
            }

            is BooksUiEvent.OnDismissSortMenu -> {
                isSortMenuVisible = false
                updateState()
            }

            is BooksUiEvent.OnDismissFilterMenu -> {
                isFilterMenuVisible = false
                updateState()
            }

            is BooksUiEvent.OnClearSearch -> {
                pinnedSuggestionId = null
                updateState(searchQuery = "")
            }

            is BooksUiEvent.OnLayoutFormatSelect -> {
                layoutFormat = event.layoutFormat
                updateState()
                viewModelScope.launch {
                    booksRepository.setBookLayoutFormat(event.layoutFormat.name)
                    uiAction.emit(BooksUiAction.ScrollToTop)
                }
            }
        }
    }

    private fun startVoiceSearch() {
        voiceSearch.listen()
        val session = voiceSearch.session
        updateState()
        viewModelScope.launch {
            val microphoneId = voiceSearch.loadPreferredMicrophoneId()
            // Why: a Cancel, or a newer start, while the preference is read leaves this one nothing to turn on.
            if (voiceSearch.state !is BookVoiceSearchState.Listening || voiceSearch.session != session) return@launch
            uiAction.emit(
                BooksUiAction.StartVoiceRecognition(
                    languageTag = appLanguage.toLocaleTag(),
                    microphoneId = microphoneId,
                ),
            )
        }
    }

    private fun hideVoiceSearch() {
        voiceSearch.hide()
        updateState()
    }

    // Why: partial transcripts arrive several times a second and change only the sheet, not the books it searches.
    private fun onVoiceSearchTranscript(transcript: String) {
        if (!voiceSearch.updateTranscript(transcript)) return
        uiState.update { state -> (state as? BooksUiState.Success)?.copy(voiceSearch = voiceSearch.state) ?: state }
    }

    // Why: a result that arrives after the sheet was cancelled changes nothing.
    private fun onVoiceSearchResult(transcript: String) {
        if (voiceSearch.state !is BookVoiceSearchState.Listening) return
        if (transcript.isBlank()) {
            if (voiceSearch.applyFailure(BookVoiceSearchFailure.NotUnderstood)) updateState()
            return
        }
        voiceSearch.hide()
        val query = transcript.trim()
        // Why: the spoken search replaces a typed one still waiting to be tracked, which the person never finished.
        searchTrackJob?.cancel()
        updateState(searchQuery = query)
        trackEvent(
            name = AnalyticsEventNames.BOOKS_VOICE_SEARCH_RECOGNIZED,
            params = mapOf(
                AnalyticsParams.QUERY_LENGTH to query.length,
                AnalyticsParams.IS_CORRECTED to ((uiState.value as? BooksUiState.Success)?.searchCorrection != null),
            ),
        )
        viewModelScope.launch {
            uiAction.emit(BooksUiAction.ScrollToTop)
        }
    }

    private fun onToggleFilter(filterType: BookFilterType) {
        activeFilterTypes = activeFilterTypes.toggle(filterType)
        isFilterMenuVisible = false
        updateState()
        trackEvent(
            name = AnalyticsEventNames.BOOKS_FILTER_TOGGLED,
            params = mapOf(
                AnalyticsParams.FILTER_TYPE to filterType.toAnalyticsValue(),
                AnalyticsParams.IS_ACTIVE to activeFilterTypes.contains(filterType),
            ),
        )
        viewModelScope.launch {
            uiAction.emit(BooksUiAction.ScrollToTop)
        }
    }

    private fun onTestamentSelect(testamentFilter: BookTestamentFilter) {
        isTestamentMenuVisible = false
        val isAlreadySelected = (uiState.value as? BooksUiState.Success)?.selectedTestamentFilter == testamentFilter
        if (isAlreadySelected) {
            updateState()
            return
        }
        persistedTestamentValue = testamentFilter
        updateState(selectedTestamentFilter = testamentFilter)
        trackEvent(
            name = AnalyticsEventNames.TESTAMENT_SWITCHED,
            params = mapOf(AnalyticsParams.TESTAMENT to testamentFilter.toAnalyticsValue()),
        )
        viewModelScope.launch {
            booksRepository.setSelectedTestament(testamentFilter.name)
            uiAction.emit(BooksUiAction.ScrollToTop)
        }
    }

    private fun openPassage(
        passage: BookPassageModel,
        source: String,
    ) {
        trackEvent(
            name = AnalyticsEventNames.BOOKS_SEARCH_PASSAGE_OPENED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to passage.bookId.name.lowercase(),
                AnalyticsParams.HAS_VERSE to (passage.startVerse != null),
                AnalyticsParams.SOURCE to source,
            ),
        )
        navigator.navigate(passage.toReadNavRoute())
    }

    private fun trackSearchUsed(
        query: String,
        isCorrected: Boolean,
        isReference: Boolean,
    ) {
        searchTrackJob?.cancel()
        if (query.isBlank()) return
        searchTrackJob = viewModelScope.launch {
            delay(searchTrackDebounceDelay)
            trackEvent(
                name = AnalyticsEventNames.BOOKS_SEARCH_USED,
                params = mapOf(
                    AnalyticsParams.QUERY_LENGTH to query.length,
                    AnalyticsParams.IS_CORRECTED to isCorrected,
                    AnalyticsParams.IS_REFERENCE to isReference,
                ),
            )
        }
    }

    private fun onBookClick(book: BookPresentationModel) {
        navigator.navigate(BookDetailsNavRoute(book.id.name))
    }

    private fun updateState(
        searchQuery: String? = null,
        selectedTestamentFilter: BookTestamentFilter? = null,
    ) {
        val currentState = uiState.value
        val currentQuery = searchQuery ?: (currentState as? BooksUiState.Success)?.searchQuery.orEmpty()
        val currentTestamentFilter = selectedTestamentFilter
            ?: persistedTestamentValue
            ?: (currentState as? BooksUiState.Success)?.selectedTestamentFilter
            ?: BookTestamentFilter.All
        val currentTestament = currentTestamentFilter.testament

        val isOnlyRead = activeFilterTypes.contains(BookFilterType.OnlyRead)
        val isOnlyUnread = activeFilterTypes.contains(BookFilterType.OnlyUnread)
        val isFavoritesOnly = activeFilterTypes.contains(BookFilterType.Favorites)

        val presentationModels = allBooks.map { book ->
            bookPresentationMapper.map(
                book = book,
                name = bookNames[book.id] ?: book.id.name,
            )
        }

        val namesById = presentationModels.associate { book -> book.id to book.name }
        val reference = bookReferenceSearcher.search(
            query = currentQuery,
            books = allBooks,
            bookNames = bookNames,
        )
        loadVerseTexts(reference)
        val searchResult = searchBooks(
            query = currentQuery,
            bookNames = namesById,
        )
        val pinnedName = pinnedSuggestionId?.let(namesById::get)?.takeIf { it == currentQuery }
        val matchingBookIds = when {
            reference != null -> reference.bookIds
            pinnedName == null -> searchResult.bookIds.toSet()
            else -> namesById.filterValues { name -> name == pinnedName || name.endsWith(" $pinnedName") }.keys
        }
        // Why: a reference names its books exactly, so no closest name stands in for what was typed.
        val correction = searchResult.correction?.takeIf { pinnedName == null && reference == null }
        val isSearchFilterOrSortActive = currentQuery.isNotBlank() ||
            activeFilterTypes.isNotEmpty() ||
            sortOrder != null

        fun isAllowedByFilters(book: BookPresentationModel): Boolean {
            val matchesOnlyRead = if (isOnlyRead) book.isCompleted else true
            val matchesOnlyUnread = if (isOnlyUnread) !book.isCompleted else true
            val matchesFavorites = if (isFavoritesOnly) book.isFavorite else true
            return matchesOnlyRead && matchesOnlyUnread && matchesFavorites
        }

        val filtered = presentationModels.filter { book ->
            val matchesQuery = book.id in matchingBookIds
            val matchesTestament = if (isSearchFilterOrSortActive || currentTestament == null) {
                true
            } else {
                bookGroupMapper.fromBookId(book.id).testament == currentTestament
            }

            matchesQuery && isAllowedByFilters(book) && matchesTestament
        }

        val booksById = presentationModels.associateBy { book -> book.id }
        // Why: when the filters leave none of the corrected books, the screen says nothing was found instead.
        val searchCorrection = correction?.takeIf { filtered.isNotEmpty() }?.let { safeCorrection ->
            // Why: when the filters hide the closest book, the card names the one the list does show.
            val shownBook = filtered.find { book -> book.id == safeCorrection.bookId } ?: filtered.first()
            BookSearchCorrectionModel(
                shownName = shownBook.name,
                typedQuery = currentQuery.trim(),
                // Why: a suggestion the filters would hide would lead straight to "No books found".
                suggestions = safeCorrection.alternatives
                    .mapNotNull(booksById::get)
                    .filter(::isAllowedByFilters)
                    .take(MAX_SEARCH_SUGGESTIONS)
                    .map { book ->
                        BookSearchSuggestionModel(
                            id = book.id,
                            name = book.name,
                        )
                    },
            )
        }

        val filterOptions = activeFilterTypes.toFilterOptions()

        val categorizedBooks = bookCategorizationMapper
            .map(filtered)
            .mapValues { (_, groups) ->
                groups.map { group ->
                    group.copy(
                        books = bookPresentationMapper.sort(
                            books = group.books,
                            sortOrder = sortOrder,
                        ),
                    )
                }
            }

        uiState.update {
            BooksUiState.Success(
                books = presentationModels,
                filteredBooks = bookPresentationMapper.sort(
                    books = filtered,
                    sortOrder = sortOrder,
                ),
                selectedTestamentFilter = currentTestamentFilter,
                searchQuery = currentQuery,
                highlightQuery = if (reference == null) {
                    searchCorrection?.shownName ?: pinnedName ?: searchResult.searchedText
                } else {
                    ""
                },
                searchCorrection = searchCorrection,
                referencePassages = reference?.passages.orEmpty(),
                referenceNotice = reference?.notice,
                voiceSearch = voiceSearch.state,
                microphonePicker = voiceSearch.microphonePicker,
                filterOptions = filterOptions,
                shouldShowTestamentToggle = !isSearchFilterOrSortActive,
                isFilterMenuVisible = isFilterMenuVisible,
                isSortMenuVisible = isSortMenuVisible,
                isTestamentMenuVisible = isTestamentMenuVisible,
                sortOrder = sortOrder,
                visibleGroups = if (currentTestament == null) {
                    BookTestament.entries.flatMap { categorizedBooks[it].orEmpty() }
                } else {
                    categorizedBooks[currentTestament].orEmpty()
                },
                layoutFormat = layoutFormat,
            )
        }
    }

    private fun loadVerseTexts(reference: BookReferenceResultModel?) {
        val chapters = bookReferenceSearcher.findChaptersToLoad(reference)
        if (chapters.isEmpty()) return
        viewModelScope.launch {
            bookReferenceSearcher.loadVerseTexts(chapters)
            updateState()
        }
    }

    private companion object {
        const val SOURCE_BOOKS_LIST = "books_list"
        const val SOURCE_PASSAGE_ROW = "passage_row"
        const val SOURCE_KEYBOARD = "keyboard"
        const val MAX_SEARCH_SUGGESTIONS = 3
    }
}
