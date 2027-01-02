package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.books.presentation.model.BookVoiceSearchState
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadedBooksModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSuggestionModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSuggestionReason
import com.quare.bibleplanner.core.episodes.domain.model.isLocked
import com.quare.bibleplanner.core.episodes.domain.resolver.findLanguageToOpenOrNull
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeCatalog
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeDownloadedBooks
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeDownloads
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
import com.quare.bibleplanner.core.search.presentation.DelayedSearchTracker
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.feature.episodes.domain.usecase.ObserveSeriesCoverAnimationsEnabled
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeCatalogFilter
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeCatalogSearcher
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeListOptions
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLocaleObserver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackFailureWatcher
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackRequester
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeSuggestionObserver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodesVoiceSearch
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodeBookUiMapper
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodesContinueMapper
import com.quare.bibleplanner.feature.episodes.presentation.mapper.toConnectionFailureCauseOrNull
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeAnalyticsSources
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeListInputModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeListOptionsModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLocaleModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSearchResultModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
    private val continueMapper: EpisodesContinueMapper,
    private val playbackRequester: EpisodePlaybackRequester,
    private val failureWatcher: EpisodePlaybackFailureWatcher,
    private val navigator: Navigator,
    private val listOptions: EpisodeListOptions,
    private val catalogFilter: EpisodeCatalogFilter,
    private val observeEpisodeDownloads: ObserveEpisodeDownloads,
    suggestionObserver: EpisodeSuggestionObserver,
    trackEvent: TrackEvent,
    observeEpisodeCatalog: ObserveEpisodeCatalog,
    observeEpisodeDownloadedBooks: ObserveEpisodeDownloadedBooks,
    localeObserver: EpisodeLocaleObserver,
    observeSeriesCoverAnimationsEnabled: ObserveSeriesCoverAnimationsEnabled,
) : TrackedViewModel<EpisodesUiEvent>(trackEvent) {
    val uiState: StateFlow<EpisodesUiState>
        field = MutableStateFlow<EpisodesUiState>(EpisodesUiState.Loading)

    val uiAction: SharedFlow<EpisodesUiAction>
        field = MutableSharedFlow<EpisodesUiAction>()

    // Why: SwiftUI can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<EpisodesUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<EpisodesUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    private val voiceResultTrackTimeout: Duration = 10.seconds
    private val searchQuery = MutableStateFlow("")
    private val retryCount = MutableStateFlow(0)
    private val searchTracker = DelayedSearchTracker(viewModelScope)

    // Why: null until the subscription is known, so a Pro person is never sent to the paywall on a fast tap.
    private var isPro: Boolean? = null
    private var catalogSeries: List<EpisodeSeriesProgressModel> = emptyList()
    private var comingSoonBookIds: Set<BookId> = emptySet()
    private var locale: EpisodeLocaleModel? = null
    private var suggestion: EpisodeSuggestionModel? = null
    private var lastSearch: EpisodeSearchResultModel? = null
    private var areCoverAnimationsEnabled = false
    private val noDownloadedBooks = EpisodeDownloadedBooksModel(
        isSupported = false,
        bookIds = emptySet(),
    )

    init {
        val catalog = retryCount.flatMapLatest { observeEpisodeCatalog() }
        val catalogState = combine(
            suggestionObserver.observe(catalog),
            localeObserver.observeLocale(),
            combine(
                searchQuery,
                observeListOptionsWithoutMenus(),
                observeDownloadedBooks(observeEpisodeDownloadedBooks),
                ::Triple,
            ),
            observeSessionWithoutPosition(),
            observeReferenceBooks(),
        ) { catalogInput, localeModel, (query, options, downloaded), session, bibleBooks ->
            locale = localeModel
            isPro = catalogInput.isPro
            suggestion = catalogInput.suggestion
            toUiState(
                catalog = catalogInput.catalog,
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
        observe(catalogState) { state -> uiState.value = state }
        /*
         * Why: a menu or the covers' animations change only a flag of the state shown. They skip the catalog's search,
         * filters and groups, and leave a voice search as it is, which the catalog's last state may not have.
         */
        observe(listOptions.state) { options ->
            updateLoaded { state ->
                state.copy(
                    isSortMenuVisible = options.isSortMenuVisible,
                    isFilterMenuVisible = options.isFilterMenuVisible,
                )
            }
        }
        observe(observeSeriesCoverAnimationsEnabled()) { isEnabled ->
            areCoverAnimationsEnabled = isEnabled
            updateLoaded { state -> state.copy(areCoverAnimationsEnabled = isEnabled) }
        }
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
                searchTracker.cancel()
                catalogSearcher.unpin()
                searchQuery.value = ""
            }

            is EpisodesUiEvent.OnSearchSuggestionClick -> {
                // Why: the typed text gave way to the tapped name, so the search it was waiting to track never ended.
                searchTracker.cancel()
                searchTracker.onQueryReplaced(event.suggestion.name)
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

            EpisodesUiEvent.OnProContinuationClick -> playProContinuation()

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
            cause = catalog.failure.toConnectionFailureCauseOrNull(),
        )

        is EpisodeCatalogModel.Loaded -> {
            catalogSeries = catalog.series
            comingSoonBookIds = catalog.comingSoonBookIds.toSet()
            val query = list.query
            val options = list.options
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
                    isPro = isPro == true,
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
                continueListening = suggestion
                    ?.takeIf { query.isBlank() && !isFiltering }
                    ?.let { currentSuggestion ->
                        continueMapper.toUiModel(
                            suggestion = currentSuggestion,
                            series = catalog.series,
                            locale = locale,
                            isPro = isPro == true,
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
                isSortMenuVisible = listOptions.state.value.isSortMenuVisible,
                filterOptions = filterOptions,
                isFilterMenuVisible = listOptions.state.value.isFilterMenuVisible,
                hasFailedSeries = catalog.hasFailedSeries,
                areCoverAnimationsEnabled = areCoverAnimationsEnabled,
                voiceSearch = voiceSearch.state,
                microphonePicker = voiceSearch.microphonePicker,
            )
        }
    }

    private fun playContinueEpisode() {
        val currentSuggestion = suggestion ?: return
        playSuggestedEpisode(
            continueEpisode = currentSuggestion.episode,
            reason = currentSuggestion.reason.analyticsValue,
        )
    }

    private fun playProContinuation() {
        playSuggestedEpisode(
            continueEpisode = suggestion?.proContinuation ?: return,
            reason = EpisodeSuggestionReason.PRO_CONTINUATION_ANALYTICS_VALUE,
        )
    }

    private fun playSuggestedEpisode(
        continueEpisode: ContinueEpisodeModel,
        reason: String,
    ) {
        val currentLocale = locale ?: return
        val isProUser = isPro ?: return
        viewModelScope.launch {
            playbackRequester
                .requestContinuePlayback(
                    continueEpisode = continueEpisode,
                    isPro = { isProUser },
                    locale = currentLocale,
                    source = EpisodeAnalyticsSources.EPISODES_TAB,
                    reason = reason,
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
        searchTracker.onQueryChange(query = query) {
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
        val seriesProgress = catalogSeries.find { candidate -> candidate.series.bookId == bookId } ?: return
        val episode = seriesProgress.series.episodes
            .find { candidate -> candidate.number == episodeNumber }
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
            // Why: downloads that can't be read only cost the language choice, never the episode.
            val downloads = suspendRunCatching { observeEpisodeDownloads().first() }.getOrNull()
            val isStarted = playbackRequester.requestPlayback(
                bookId = bookId,
                episode = episode,
                isPro = isProUser,
                locale = currentLocale,
                preferredLanguage = seriesProgress.findLanguageToOpenOrNull(
                    episodeNumber = episodeNumber,
                    appLanguage = currentLocale.language,
                    downloads = downloads?.downloads.orEmpty(),
                ),
            )
            if (isStarted) {
                failureWatcher.watch(
                    bookId = bookId,
                    episodeNumber = episodeNumber,
                )
            }
        }
    }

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
        searchTracker.cancel()
        searchTracker.onQueryReplaced(query)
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
        updateLoaded { state ->
            state.copy(
                voiceSearch = voiceSearch.state,
                microphonePicker = voiceSearch.microphonePicker,
            )
        }
    }

    private fun updateLoaded(change: (EpisodesUiState.Loaded) -> EpisodesUiState.Loaded) {
        uiState.update { state -> (state as? EpisodesUiState.Loaded)?.let(change) ?: state }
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
