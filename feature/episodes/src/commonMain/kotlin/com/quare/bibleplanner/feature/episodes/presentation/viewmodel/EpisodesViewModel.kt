package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.books.domain.usecase.SearchBooks
import com.quare.bibleplanner.core.books.presentation.mapper.BookGroupMapper
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.isFree
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.EpisodeSeriesNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.observe
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.feature.episodes.domain.model.EpisodeCatalogModel
import com.quare.bibleplanner.feature.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.feature.episodes.domain.usecase.ObserveEpisodeCatalog
import com.quare.bibleplanner.feature.episodes.presentation.helper.ContinueEpisodeSelector
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLanguagePicker
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLocaleObserver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackFailureWatcher
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackRequester
import com.quare.bibleplanner.feature.episodes.presentation.helper.SeriesProgressSummarizer
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodeRowMapper
import com.quare.bibleplanner.feature.episodes.presentation.model.ContinueEpisodeKind
import com.quare.bibleplanner.feature.episodes.presentation.model.ContinueEpisodeModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeAnalyticsSources
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookGroupUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeBookUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLocaleModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesContinueUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodesUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class EpisodesViewModel internal constructor(
    private val searchBooks: SearchBooks,
    private val bookGroupMapper: BookGroupMapper,
    private val progressSummarizer: SeriesProgressSummarizer,
    private val continueSelector: ContinueEpisodeSelector,
    private val languagePicker: EpisodeLanguagePicker,
    private val rowMapper: EpisodeRowMapper,
    private val playbackRequester: EpisodePlaybackRequester,
    private val failureWatcher: EpisodePlaybackFailureWatcher,
    private val navigator: Navigator,
    trackEvent: TrackEvent,
    observeEpisodeCatalog: ObserveEpisodeCatalog,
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
    private val searchQuery = MutableStateFlow("")
    private val retryCount = MutableStateFlow(0)
    private var searchTrackJob: Job? = null

    // Why: null until the subscription is known, so a Pro person is never sent to the paywall on a fast tap.
    private var isPro: Boolean? = null
    private var catalogSeries: List<EpisodeSeriesProgressModel> = emptyList()
    private var comingSoonBookIds: Set<BookId> = emptySet()
    private var locale: EpisodeLocaleModel? = null

    init {
        val catalog = retryCount.flatMapLatest { observeEpisodeCatalog() }
        observe(
            combine(
                catalog,
                localeObserver.observeLocale(),
                searchQuery,
                observeIsProUser(),
            ) { catalogModel, localeModel, query, isProUser ->
                locale = localeModel
                isPro = isProUser
                toUiState(
                    catalog = catalogModel,
                    locale = localeModel,
                    query = query,
                )
            },
        ) { state -> uiState.value = state }
        observe(failureWatcher.observeFailures()) { uiAction.emit(EpisodesUiAction.ShowPlaybackFailure) }
    }

    override fun handleEvent(event: EpisodesUiEvent) {
        when (event) {
            is EpisodesUiEvent.OnSearchQueryChange -> {
                searchQuery.value = event.query
                trackSearchUsed(event.query)
            }

            EpisodesUiEvent.OnSearchClear -> {
                searchTrackJob?.cancel()
                searchQuery.value = ""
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
        }
    }

    private fun toUiState(
        catalog: EpisodeCatalogModel,
        locale: EpisodeLocaleModel,
        query: String,
    ): EpisodesUiState = when (catalog) {
        EpisodeCatalogModel.Loading -> EpisodesUiState.Loading

        is EpisodeCatalogModel.Failed -> EpisodesUiState.Failed(
            isAppCheckRejected = catalog.failure == EpisodeFailureModel.APP_CHECK_REJECTED,
        )

        is EpisodeCatalogModel.Loaded -> {
            catalogSeries = catalog.series
            comingSoonBookIds = catalog.comingSoonBookIds.toSet()
            val continueEpisode = continueSelector.findContinueEpisodeOrNull(catalog.series)
            val books = filterBySearch(
                books = catalog.series.map { seriesProgress ->
                    toBookUiModel(
                        seriesProgress = seriesProgress,
                        locale = locale,
                    )
                } +
                    catalog.comingSoonBookIds.map { bookId -> toComingSoonBookUiModel(bookId, locale.bookNames) },
                bookNames = locale.bookNames,
                query = query,
            )
            EpisodesUiState.Loaded(
                searchQuery = query,
                continueListening = continueEpisode
                    ?.takeIf { query.isBlank() }
                    ?.let { episode ->
                        toContinueUiModel(
                            continueEpisode = episode,
                            series = catalog.series,
                            locale = locale,
                        )
                    },
                groups = toGroups(books),
                isSearchEmpty = query.isNotBlank() && books.isEmpty(),
                hasFailedSeries = catalog.hasFailedSeries,
            )
        }
    }

    private fun filterBySearch(
        books: List<EpisodeBookUiModel>,
        bookNames: Map<BookId, String>,
        query: String,
    ): List<EpisodeBookUiModel> {
        if (query.isBlank()) return books
        val listedBookIds = books.map(EpisodeBookUiModel::bookId).toSet()
        val matchingBookIds = searchBooks(
            query = query,
            bookNames = bookNames.filterKeys(listedBookIds::contains),
        ).bookIds.toSet()
        return books.filter { book -> book.bookId in matchingBookIds }
    }

    private fun toBookUiModel(
        seriesProgress: EpisodeSeriesProgressModel,
        locale: EpisodeLocaleModel,
    ): EpisodeBookUiModel {
        val bookId = seriesProgress.series.bookId
        val summary = progressSummarizer.calculateSummary(seriesProgress)
        return EpisodeBookUiModel(
            bookId = bookId,
            name = locale.bookNames[bookId] ?: bookId.name,
            coverUrl = languagePicker.findCoverUrlOrNull(
                series = seriesProgress.series,
                appLanguage = locale.language,
            ),
            listenedCount = summary.listenedCount,
            episodeCount = summary.episodeCount,
            percent = summary.percent,
            isCompleted = summary.isCompleted,
            isComingSoon = false,
        )
    }

    private fun toComingSoonBookUiModel(
        bookId: BookId,
        bookNames: Map<BookId, String>,
    ): EpisodeBookUiModel = EpisodeBookUiModel(
        bookId = bookId,
        name = bookNames[bookId] ?: bookId.name,
        coverUrl = null,
        listenedCount = 0,
        episodeCount = 0,
        percent = 0,
        isCompleted = false,
        isComingSoon = true,
    )

    private fun toGroups(books: List<EpisodeBookUiModel>): List<EpisodeBookGroupUiModel> {
        val booksByGroup = books.groupBy { book -> bookGroupMapper.fromBookId(book.bookId) }
        return bookGroupMapper.canonicalGroupOrder.mapNotNull { group ->
            booksByGroup[group]?.let { groupBooks ->
                EpisodeBookGroupUiModel(
                    group = group,
                    books = groupBooks.sortedBy { book -> book.bookId.ordinal },
                )
            }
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

    private fun trackSearchUsed(query: String) {
        searchTrackJob?.cancel()
        if (query.isBlank()) return
        searchTrackJob = viewModelScope.launch {
            delay(searchTrackDebounceDelay)
            trackEvent(
                name = AnalyticsEventNames.EPISODES_SEARCH_USED,
                params = mapOf(AnalyticsParams.QUERY_LENGTH to query.length),
            )
        }
    }
}
