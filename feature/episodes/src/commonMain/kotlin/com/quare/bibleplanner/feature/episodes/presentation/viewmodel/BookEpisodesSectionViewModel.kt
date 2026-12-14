package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.AreEpisodesAvailable
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeBookIds
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.EpisodeSeriesNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.domain.usecase.ObserveBookSeries
import com.quare.bibleplanner.feature.episodes.presentation.helper.ContinueEpisodeSelector
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLocaleObserver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackFailureWatcher
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackRequester
import com.quare.bibleplanner.feature.episodes.presentation.helper.SeriesProgressSummarizer
import com.quare.bibleplanner.feature.episodes.presentation.mapper.toSeriesContinueUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionInputModel
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeAnalyticsSources
import com.quare.bibleplanner.ui.utils.observe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Why: the card of the book's series between its synopsis and its chapters, shown only for a published series.
@OptIn(ExperimentalCoroutinesApi::class)
class BookEpisodesSectionViewModel internal constructor(
    private val progressSummarizer: SeriesProgressSummarizer,
    private val continueSelector: ContinueEpisodeSelector,
    private val playbackRequester: EpisodePlaybackRequester,
    private val failureWatcher: EpisodePlaybackFailureWatcher,
    private val navigator: Navigator,
    route: BookDetailsNavRoute,
    trackEvent: TrackEvent,
    areEpisodesAvailable: AreEpisodesAvailable,
    observeEpisodeBookIds: ObserveEpisodeBookIds,
    observeBookSeries: ObserveBookSeries,
    localeObserver: EpisodeLocaleObserver,
    observeIsProUser: ObserveIsProUser,
) : TrackedViewModel<BookEpisodesSectionUiEvent>(trackEvent) {
    val uiState: StateFlow<BookEpisodesSectionUiState>
        field = MutableStateFlow<BookEpisodesSectionUiState>(BookEpisodesSectionUiState.Hidden)

    val uiAction: SharedFlow<BookEpisodesSectionUiAction>
        field = MutableSharedFlow<BookEpisodesSectionUiAction>()

    // Why: SwiftUI can't collect a Flow; it observes the section through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<BookEpisodesSectionUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<BookEpisodesSectionUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    private val bookId = BookId.valueOf(route.bookId)
    private var input: BookEpisodesSectionInputModel? = null

    init {
        val hasSeries = if (areEpisodesAvailable()) {
            observeEpisodeBookIds()
                .map { bookIds -> bookId in bookIds }
                .distinctUntilChanged()
        } else {
            flowOf(false)
        }
        observe(
            hasSeries.flatMapLatest { isShown ->
                if (isShown) {
                    observeInput(
                        observeBookSeries = observeBookSeries,
                        localeObserver = localeObserver,
                        observeIsProUser = observeIsProUser,
                    )
                } else {
                    flowOf(null)
                }
            },
        ) { latestInput ->
            input = latestInput
            uiState.value = latestInput?.let(::toUiState) ?: BookEpisodesSectionUiState.Hidden
        }
        observe(failureWatcher.observeFailures()) { uiAction.emit(BookEpisodesSectionUiAction.ShowPlaybackFailure) }
    }

    override fun handleEvent(event: BookEpisodesSectionUiEvent) {
        when (event) {
            BookEpisodesSectionUiEvent.OnCardClick -> {
                trackEvent(
                    name = AnalyticsEventNames.EPISODE_SERIES_CLICKED,
                    params = mapOf(
                        AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                        AnalyticsParams.SOURCE to EpisodeAnalyticsSources.BOOK_DETAILS,
                    ),
                )
                navigator.navigate(EpisodeSeriesNavRoute(bookId.name))
            }

            BookEpisodesSectionUiEvent.OnContinueClick -> onContinueClick()
        }
    }

    private fun observeInput(
        observeBookSeries: ObserveBookSeries,
        localeObserver: EpisodeLocaleObserver,
        observeIsProUser: ObserveIsProUser,
    ): Flow<BookEpisodesSectionInputModel> = combine(
        observeBookSeries(bookId),
        localeObserver.observeLocale(),
        observeIsProUser(),
    ) { bookSeries, locale, isPro ->
        BookEpisodesSectionInputModel(
            bookSeries = bookSeries,
            locale = locale,
            isPro = isPro,
        )
    }

    private fun toUiState(input: BookEpisodesSectionInputModel): BookEpisodesSectionUiState =
        when (val bookSeries = input.bookSeries) {
            BookSeriesModel.Loading -> BookEpisodesSectionUiState.Loading

            BookSeriesModel.NotPublished, BookSeriesModel.Failed -> BookEpisodesSectionUiState.Hidden

            is BookSeriesModel.Loaded -> {
                val summary = progressSummarizer.calculateSummary(bookSeries.seriesProgress)
                BookEpisodesSectionUiState.Loaded(
                    episodeCount = summary.episodeCount,
                    listenedCount = summary.listenedCount,
                    percent = summary.percent,
                    isCompleted = summary.isCompleted,
                    continueAction = continueSelector
                        .findContinueEpisodeOrNull(listOf(bookSeries.seriesProgress))
                        ?.toSeriesContinueUiModel(),
                )
            }
        }

    private fun onContinueClick() {
        val currentInput = input ?: return
        val seriesProgress = (currentInput.bookSeries as? BookSeriesModel.Loaded)?.seriesProgress ?: return
        viewModelScope.launch {
            playbackRequester
                .requestContinuePlayback(
                    seriesProgress = listOf(seriesProgress),
                    isPro = currentInput.isPro,
                    locale = currentInput.locale,
                    source = EpisodeAnalyticsSources.BOOK_DETAILS,
                )?.let { started ->
                    failureWatcher.watch(
                        bookId = started.bookId,
                        episodeNumber = started.episode.number,
                    )
                }
        }
    }
}
