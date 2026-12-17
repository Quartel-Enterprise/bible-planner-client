package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchState
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadedBooksModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesModel
import com.quare.bibleplanner.core.episodes.domain.model.isFree
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeDownloadedBooks
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.VerseModel
import com.quare.bibleplanner.core.model.route.EpisodeSeriesNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.observe
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import com.quare.bibleplanner.feature.episodes.domain.model.EpisodeCatalogModel
import com.quare.bibleplanner.feature.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.feature.episodes.domain.usecase.ObserveEpisodeCatalog
import com.quare.bibleplanner.feature.episodes.presentation.helper.ContinueEpisodeSelector
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeCatalogFilter
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeCatalogSearcher
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLanguagePicker
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeListOptions
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLocaleObserver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackFailureWatcher
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackRequester
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodesVoiceSearch
import com.quare.bibleplanner.feature.episodes.presentation.helper.isLocked
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodeBookUiMapper
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodeRowMapper
import com.quare.bibleplanner.feature.episodes.presentation.model.ContinueEpisodeKind
import com.quare.bibleplanner.feature.episodes.presentation.model.ContinueEpisodeModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeAnalyticsSources
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeListInputModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeListOptionsModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLocaleModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSearchResultModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesContinueUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class EpisodesViewModel internal constructor(
    private val catalogSearcher: EpisodeCatalogSearcher,
    private val voiceSearch: EpisodesVoiceSearch,
    private val booksRepository: BooksRepository,
    private val playbackController: EpisodePlaybackController,
    private val bookUiMapper: EpisodeBookUiMapper,
    private val continueSelector: ContinueEpisodeSelector,
    private val languagePicker: EpisodeLanguagePicker,
    private val rowMapper: EpisodeRowMapper,
    private val playbackRequester: EpisodePlaybackRequester,
    private val failureWatcher: EpisodePlaybackFailureWatcher,
    private val navigator: Navigator,
    private val listOptions: EpisodeListOptions,
    private val catalogFilter: EpisodeCatalogFilter,
    trackEvent: TrackEvent,
    observeEpisodeCatalog: ObserveEpisodeCatalog,
    observeEpisodeDownloadedBooks: ObserveEpisodeDownloadedBooks,
    localeObserver: EpisodeLocaleObserver,
    observeIsProUser: ObserveIsProUser,
) : TrackedViewModel<EpisodesUiEvent>(trackEvent) {
    val uiState: StateFlow<EpisodesUiState>
        field = MutableStateFlow<EpisodesUiState>(EpisodesUiState.Loading)

    val uiAction: SharedFlow<EpisodesUiAction>
        field = MutableSharedFlow<EpisodesUiAction>()

    // Why: SwiftUI can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<EpisodesUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<EpisodesUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    private val searchTrackDebounceDelay: Duration = 1.seconds
    private val voiceResultTrackTimeout: Duration = 10.seconds
    private val searchQuery = MutableStateFlow("")
    private val retryCount = MutableStateFlow(0)
    private var searchTrackJob: Job? = null

    // Why: null until the subscription is known, so a Pro person is never sent to the paywall on a fast tap.
    private var isPro: Boolean? = null
    private var catalogSeries: List<EpisodeSeriesProgressModel> = emptyList()
    private var comingSoonBookIds: Set<BookId> = emptySet()
    private var locale: EpisodeLocaleModel? = null
    private var lastSearch: EpisodeSearchResultModel? = null
    private val noDownloadedBooks = EpisodeDownloadedBooksModel(
        isSupported = false,
        bookIds = emptySet(),
    )

    init {
        val catalog = retryCount.flatMapLatest { observeEpisodeCatalog() }
        val catalogState = combine(
            catalog,
            localeObserver.observeLocale(),
            combine(
                searchQuery,
                observeListOptionsWithoutMenus(),
                observeDownloadedBooks(observeEpisodeDownloadedBooks),
                ::Triple,
            ),
            combine(
                observeIsProUser(),
                observeSessionWithoutPosition(),
                ::Pair,
            ),
            observeReferenceBooks(),
        ) { catalogModel, localeModel, (query, options, downloaded), (isProUser, session), bibleBooks ->
            locale = localeModel
            isPro = isProUser
            toUiState(
                catalog = catalogModel,
                locale = localeModel,
                list = EpisodeListInputModel(
                    query = query,
                    options = options,
                    downloaded = downloaded,
                ),
                bibleBooks = bibleBooks,
                session = session,
            )
        }
        // Why: opening or closing a menu changes only its flag, so it skips the catalog's search, filters and groups.
        observe(
            combine(
                catalogState,
                listOptions.state,
            ) { state, options ->
                (state as? EpisodesUiState.Loaded)?.copy(
                    isSortMenuVisible = options.isSortMenuVisible,
                    isFilterMenuVisible = options.isFilterMenuVisible,
                ) ?: state
            },
        ) { state -> uiState.value = state }
        observe(failureWatcher.observeFailures()) { uiAction.emit(EpisodesUiAction.ShowPlaybackFailure) }
    }

    override fun handleEvent(event: EpisodesUiEvent) {
        when (event) {
            is EpisodesUiEvent.OnSearchQueryChange -> {
                catalogSearcher.unpin()
                searchQuery.value = event.query
                trackSearchUsed(event.query)
            }

            EpisodesUiEvent.OnSearchClear -> {
                searchTrackJob?.cancel()
                catalogSearcher.unpin()
                searchQuery.value = ""
            }

            is EpisodesUiEvent.OnSearchSuggestionClick -> {
                // Why: the typed text gave way to the tapped name, so the search it was waiting to track never ended.
                searchTrackJob?.cancel()
                catalogSearcher.pin(event.suggestion.id)
                searchQuery.value = event.suggestion.name
            }

            is EpisodesUiEvent.OnSearchEpisodeClick -> playSearchEpisode(
                bookId = event.bookId,
                episodeNumber = event.episodeNumber,
            )

            // Why: only the results on screen play, not those of a catalog that went back to loading since.
            EpisodesUiEvent.OnSearchSubmit ->
                lastSearch
                    ?.takeIf { uiState.value is EpisodesUiState.Loaded }
                    ?.episodes
                    ?.firstOrNull()
                    ?.let { episode ->
                        playSearchEpisode(
                            bookId = episode.bookId,
                            episodeNumber = episode.row.number,
                        )
                    }

            EpisodesUiEvent.OnVoiceSearchClick, EpisodesUiEvent.OnVoiceSearchRetry -> startVoiceSearch()

            is EpisodesUiEvent.OnVoiceSearchTranscript -> if (voiceSearch.updateTranscript(event.transcript)) {
                updateVoiceSearchState()
            }

            is EpisodesUiEvent.OnVoiceSearchResult -> onVoiceSearchResult(event.transcript)

            is EpisodesUiEvent.OnVoiceSearchFailure -> if (voiceSearch.applyFailure(event.failure)) {
                updateVoiceSearchState()
            }

            EpisodesUiEvent.OnVoiceSearchCancel -> if (voiceSearch.cancelListening()) {
                updateVoiceSearchState()
                emitAction(EpisodesUiAction.StopVoiceRecognition)
            }

            EpisodesUiEvent.OnVoiceSearchInterrupted, EpisodesUiEvent.OnMicrophoneDeniedDismiss -> hideVoiceSearch()

            is EpisodesUiEvent.OnMicrophonesAvailable -> {
                voiceSearch.updateMicrophones(
                    microphones = event.microphones,
                    defaultMicrophoneId = event.defaultMicrophoneId,
                )
                updateVoiceSearchState()
            }

            EpisodesUiEvent.OnPickedMicrophoneUnavailable -> {
                voiceSearch.markPreferredMicrophoneUnavailable()
                updateVoiceSearchState()
            }

            is EpisodesUiEvent.OnMicrophoneSelect -> if (voiceSearch.selectMicrophone(event.microphoneId)) {
                // Why: listening again doesn't wait for the write, so a Cancel meanwhile stops what already started.
                startVoiceSearch()
                viewModelScope.launch {
                    booksRepository.setVoiceSearchMicrophoneId(event.microphoneId)
                }
            }

            EpisodesUiEvent.OnMicrophoneMenuOpen -> voiceSearch.setMicrophoneMenuOpen(true)

            EpisodesUiEvent.OnMicrophoneMenuDismiss -> voiceSearch.setMicrophoneMenuOpen(false)

            EpisodesUiEvent.OnMicrophoneSettingsClick -> {
                hideVoiceSearch()
                emitAction(EpisodesUiAction.OpenMicrophoneSettings)
            }

            // Why: a book still coming has no series to open.
            is EpisodesUiEvent.OnBookClick -> if (event.bookId !in comingSoonBookIds) {
                openSeries(
                    bookId = event.bookId,
                    openBookId = event.openBookId,
                )
            }

            EpisodesUiEvent.OnContinueClick -> playContinueEpisode()

            EpisodesUiEvent.OnRetryClick -> retryCount.value++

            EpisodesUiEvent.OnToggleSortMenu -> listOptions.toggleSortMenu()

            EpisodesUiEvent.OnDismissSortMenu -> listOptions.dismissSortMenu()

            is EpisodesUiEvent.OnSortOrderSelect -> listOptions.selectSortOrder(event.sortOrder)

            EpisodesUiEvent.OnToggleFilterMenu -> listOptions.toggleFilterMenu()

            EpisodesUiEvent.OnDismissFilterMenu -> listOptions.dismissFilterMenu()

            is EpisodesUiEvent.OnToggleFilter -> listOptions.toggleFilter(event.filterType)
        }
    }

    private fun toUiState(
        catalog: EpisodeCatalogModel,
        locale: EpisodeLocaleModel,
        list: EpisodeListInputModel,
        bibleBooks: List<BookDataModel>,
        session: EpisodePlaybackSessionModel?,
    ): EpisodesUiState = when (catalog) {
        EpisodeCatalogModel.Loading -> EpisodesUiState.Loading

        is EpisodeCatalogModel.Failed -> EpisodesUiState.Failed(
            isAppCheckRejected = catalog.failure == EpisodeFailureModel.APP_CHECK_REJECTED,
        )

        is EpisodeCatalogModel.Loaded -> {
            catalogSeries = catalog.series
            comingSoonBookIds = catalog.comingSoonBookIds.toSet()
            val query = list.query
            val options = list.options
            val continueEpisode = continueSelector.findContinueEpisodeOrNull(catalog.series)
            val filterOptions = catalogFilter.toOptions(
                options = options.filterOptions,
                downloaded = list.downloaded,
            )
            // Why: only the filters the menu offers count, so one it no longer shows can't hide the continue card.
            val isFiltering = filterOptions.any { option -> option.isSelected }
            val search = catalogSearcher.search(
                query = query,
                books = bookUiMapper.toBooks(
                    catalog = catalog,
                    locale = locale,
                ),
                isAllowed = catalogFilter.createPredicate(
                    series = catalog.series,
                    activeFilters = options.activeFilters,
                    downloaded = list.downloaded,
                ),
                sortOrder = options.sortOrder,
                series = catalog.series,
                bibleBooks = bibleBooks,
                locale = locale,
                // Why: until the subscription is known a Pro episode shows its lock, as it would for a free account.
                isPro = isPro == true,
                session = session,
            )
            lastSearch = search
            EpisodesUiState.Loaded(
                searchQuery = query,
                continueListening = continueEpisode
                    ?.takeIf { query.isBlank() && !isFiltering }
                    ?.let { episode ->
                        toContinueUiModel(
                            continueEpisode = episode,
                            series = catalog.series,
                            locale = locale,
                        )
                    },
                groups = if (options.sortOrder == null) bookUiMapper.toGroups(search.books) else emptyList(),
                searchEpisodes = search.episodes,
                searchNotice = search.notice,
                searchCorrection = search.correction,
                isSearchEmpty = query.isNotBlank() && search.books.isEmpty() && search.notice == null,
                isFilterEmpty = query.isBlank() && isFiltering && search.books.isEmpty(),
                sortOrder = options.sortOrder,
                // Why: the search already lists the series in the picked order.
                sortedBooks = if (options.sortOrder == null) emptyList() else search.books,
                isSortMenuVisible = options.isSortMenuVisible,
                filterOptions = filterOptions,
                isFilterMenuVisible = options.isFilterMenuVisible,
                hasFailedSeries = catalog.hasFailedSeries,
                voiceSearch = voiceSearch.state,
                microphonePicker = voiceSearch.microphonePicker,
            )
        }
    }

    private fun toContinueUiModel(
        continueEpisode: ContinueEpisodeModel,
        series: List<EpisodeSeriesProgressModel>,
        locale: EpisodeLocaleModel,
    ): EpisodesContinueUiModel {
        val episode = continueEpisode.episode
        // Why: the card reads in the language the episode plays in, the one it was heard in when it was.
        val language = languagePicker.findPlaybackLanguageOrNull(
            episode = episode,
            preferredLanguage = continueEpisode.language,
            appLanguage = locale.language,
        )
        val details = language?.let(episode.languages::get)
        val progress = series
            .find { seriesProgress -> seriesProgress.series.bookId == continueEpisode.bookId }
            ?.progress
            .orEmpty()
        return EpisodesContinueUiModel(
            bookId = continueEpisode.bookId,
            bookName = locale.bookNames[continueEpisode.bookId] ?: continueEpisode.bookId.name,
            episodeNumber = episode.number,
            title = details?.title.orEmpty(),
            thumbnailUrl = details?.thumbnailUrl,
            progressPercent = rowMapper.calculateProgressPercent(
                episode = episode,
                progress = progress,
                language = language,
            ),
            kind = continueEpisode.kind,
            // Why: until the subscription is known a Pro episode shows its lock, as it would for a free account.
            isLocked = !episode.isFree && isPro != true,
            isFinished = continueEpisode.kind == ContinueEpisodeKind.LISTEN_AGAIN,
        )
    }

    private fun playContinueEpisode() {
        val currentLocale = locale ?: return
        val isProUser = isPro ?: return
        viewModelScope.launch {
            playbackRequester
                .requestContinuePlayback(
                    seriesProgress = catalogSeries,
                    isPro = isProUser,
                    locale = currentLocale,
                    source = EpisodeAnalyticsSources.EPISODES_TAB,
                )?.let { started ->
                    failureWatcher.watch(
                        bookId = started.bookId,
                        episodeNumber = started.episode.number,
                    )
                }
        }
    }

    private fun openSeries(
        bookId: BookId,
        openBookId: BookId?,
    ) {
        /*
         * Why: the open series leaves the back stack before the next one enters, through the same ordered commands,
         * so back closes the panel instead of walking through the series opened before.
         */
        if (openBookId != null && openBookId != bookId) {
            navigator.navigateBackFrom(EpisodeSeriesNavRoute(openBookId.name))
        }
        navigator.navigate(EpisodeSeriesNavRoute(bookId.name))
    }

    // Why: read when the typing stops, so is_corrected and is_reference describe the search the person ended on.
    private fun trackSearchUsed(query: String) {
        searchTrackJob?.cancel()
        if (query.isBlank()) return
        searchTrackJob = viewModelScope.launch {
            delay(searchTrackDebounceDelay)
            val search = lastSearch
            trackEvent(
                name = AnalyticsEventNames.EPISODES_SEARCH_USED,
                params = mapOf(
                    AnalyticsParams.QUERY_LENGTH to query.length,
                    AnalyticsParams.IS_CORRECTED to (search?.correction != null),
                    AnalyticsParams.IS_REFERENCE to (search?.isReference == true),
                ),
            )
        }
    }

    private fun playSearchEpisode(
        bookId: BookId,
        episodeNumber: Int,
    ) {
        val currentLocale = locale ?: return
        val isProUser = isPro ?: return
        val episode = findSeriesOrNull(bookId)
            ?.episodes
            ?.find { candidate -> candidate.number == episodeNumber }
            ?: return
        trackEvent(
            name = AnalyticsEventNames.EPISODE_CLICKED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                AnalyticsParams.EPISODE_NUMBER to episodeNumber,
                AnalyticsParams.IS_LOCKED to episode.isLocked(isProUser),
                AnalyticsParams.SOURCE to EpisodeAnalyticsSources.EPISODES_SEARCH,
            ),
        )
        viewModelScope.launch {
            val isStarted = playbackRequester.requestPlayback(
                bookId = bookId,
                episode = episode,
                isPro = isProUser,
                locale = currentLocale,
                preferredLanguage = null,
            )
            if (isStarted) {
                failureWatcher.watch(
                    bookId = bookId,
                    episodeNumber = episodeNumber,
                )
            }
        }
    }

    private fun findSeriesOrNull(bookId: BookId): EpisodeSeriesModel? =
        catalogSeries.find { seriesProgress -> seriesProgress.series.bookId == bookId }?.series

    private fun startVoiceSearch() {
        voiceSearch.listen()
        val session = voiceSearch.session
        updateVoiceSearchState()
        viewModelScope.launch {
            val microphoneId = voiceSearch.loadPreferredMicrophoneId()
            // Why: a Cancel, or a newer start, while the preference is read leaves this one nothing to turn on.
            if (voiceSearch.state !is BookVoiceSearchState.Listening || voiceSearch.session != session) return@launch
            uiAction.emit(
                EpisodesUiAction.StartVoiceRecognition(
                    languageTag = (locale?.language ?: return@launch).toLocaleTag(),
                    microphoneId = microphoneId,
                ),
            )
        }
    }

    private fun onVoiceSearchResult(transcript: String) {
        val query = voiceSearch.findResultQueryOrNull(transcript)
        if (query == null) {
            updateVoiceSearchState()
            return
        }
        // Why: the spoken search replaces a typed one still waiting to be tracked, which the person never finished.
        searchTrackJob?.cancel()
        catalogSearcher.unpin()
        /*
         * Why: the sheet closes in the state that searches the spoken text, as the web field takes the query of the
         * state the sheet closes in; only the same text, which searches nothing new, closes it alone.
         */
        if (searchQuery.value == query) updateVoiceSearchState() else searchQuery.value = query
        // Why: the state is rebuilt by the catalog's collector, so is_corrected is read once it searched the spoken text.
        viewModelScope.launch {
            // Why: a catalog that never loads the spoken search still reports it, as not corrected.
            val searched = withTimeoutOrNull(voiceResultTrackTimeout) {
                uiState.first { state -> (state as? EpisodesUiState.Loaded)?.searchQuery == query }
            }
            trackEvent(
                name = AnalyticsEventNames.EPISODES_VOICE_SEARCH_RECOGNIZED,
                params = mapOf(
                    AnalyticsParams.QUERY_LENGTH to query.length,
                    AnalyticsParams.IS_CORRECTED to ((searched as? EpisodesUiState.Loaded)?.searchCorrection != null),
                ),
            )
        }
    }

    private fun hideVoiceSearch() {
        voiceSearch.hide()
        updateVoiceSearchState()
    }

    // Why: the sheet changes alone, several times a second while it listens, without searching the catalog again.
    private fun updateVoiceSearchState() {
        uiState.update { state ->
            (state as? EpisodesUiState.Loaded)?.copy(
                voiceSearch = voiceSearch.state,
                microphonePicker = voiceSearch.microphonePicker,
            ) ?: state
        }
    }

    private fun observeDownloadedBooks(
        observeEpisodeDownloadedBooks: ObserveEpisodeDownloadedBooks,
    ): Flow<EpisodeDownloadedBooksModel> = observeEpisodeDownloadedBooks()
        .onStart { emit(noDownloadedBooks) }
        .catch { emit(noDownloadedBooks) }

    private fun observeListOptionsWithoutMenus(): Flow<EpisodeListOptionsModel> = listOptions.state
        .map { options ->
            options.copy(
                isFilterMenuVisible = false,
                isSortMenuVisible = false,
            )
        }.distinctUntilChanged()

    // Why: the player moves the position several times a second, which no row shows, so only other changes rebuild it.
    private fun observeSessionWithoutPosition(): Flow<EpisodePlaybackSessionModel?> = playbackController.state
        .map { playbackState -> playbackState.session?.copy(position = Duration.ZERO) }
        .distinctUntilChanged()

    /*
     * Why: a reference only needs which chapters and verses exist, so reading a chapter rebuilds nothing; the tab
     * shows before the books load, and a books error leaves references unsearched instead of the tab loading forever.
     */
    private fun observeReferenceBooks(): Flow<List<BookDataModel>> = booksRepository
        .getBooksFlow()
        .map { books -> books.map(::toReferenceBook) }
        .distinctUntilChanged()
        .onStart { emit(emptyList()) }
        .catch { emit(emptyList()) }

    private fun toReferenceBook(book: BookDataModel): BookDataModel = BookDataModel(
        id = book.id,
        chapters = book.chapters.map { chapter ->
            BookChapterModel(
                number = chapter.number,
                verses = chapter.verses.map { verse ->
                    VerseModel(
                        number = verse.number,
                        isRead = false,
                    )
                },
                isRead = false,
                readUpdatedAt = null,
            )
        },
        isRead = false,
        isFavorite = false,
    )

    private fun emitAction(action: EpisodesUiAction) {
        viewModelScope.launch { uiAction.emit(action) }
    }
}
