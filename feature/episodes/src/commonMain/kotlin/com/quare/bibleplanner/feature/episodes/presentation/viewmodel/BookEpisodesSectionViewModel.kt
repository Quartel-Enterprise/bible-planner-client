package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.AreEpisodesAvailable
import com.quare.bibleplanner.core.episodes.domain.resolver.ContinueEpisodeSelector
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.domain.resolver.SeriesProgressSummarizer
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.core.model.route.EpisodeSeriesNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.observe
import com.quare.bibleplanner.core.prostatus.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.domain.usecase.ObserveSavedFirstBookSeries
import com.quare.bibleplanner.feature.episodes.domain.usecase.ObserveSeriesCoverAnimationsEnabled
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLocaleObserver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackFailureWatcher
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackRequester
import com.quare.bibleplanner.feature.episodes.presentation.mapper.toSeriesContinueUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionInputModel
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.BookEpisodesSectionUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeAnalyticsSources
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// Why: the card of the book's series between its synopsis and its chapters, or a note that it's coming.
class BookEpisodesSectionViewModel internal constructor(
    private val progressSummarizer: SeriesProgressSummarizer,
    private val continueSelector: ContinueEpisodeSelector,
    private val playbackRequester: EpisodePlaybackRequester,
    private val failureWatcher: EpisodePlaybackFailureWatcher,
    private val navigator: Navigator,
    private val languagePicker: EpisodeLanguagePicker,
    route: BookDetailsNavRoute,
    trackEvent: TrackEvent,
    areEpisodesAvailable: AreEpisodesAvailable,
    observeSavedFirstBookSeries: ObserveSavedFirstBookSeries,
    localeObserver: EpisodeLocaleObserver,
    observeIsProUser: ObserveIsProUser,
    observeSeriesCoverAnimationsEnabled: ObserveSeriesCoverAnimationsEnabled,
) : TrackedViewModel<BookEpisodesSectionUiEvent>(trackEvent) {
    val uiState: StateFlow<BookEpisodesSectionUiState>
        field = MutableStateFlow<BookEpisodesSectionUiState>(
            // Why: known up front, so the section holds its place from the first frame, or never takes one.
            if (areEpisodesAvailable()) BookEpisodesSectionUiState.Loading else BookEpisodesSectionUiState.Hidden,
        )

    val uiAction: SharedFlow<BookEpisodesSectionUiAction>
        field = MutableSharedFlow<BookEpisodesSectionUiAction>()

    // Why: SwiftUI can't collect a Flow; it observes the section through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<BookEpisodesSectionUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<BookEpisodesSectionUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    private val bookId = BookId.valueOf(route.bookId)

    // Why: null until the store answers, which may take a request, or never happen offline: only playing asks for it.
    private val isPro = MutableStateFlow<Boolean?>(null)
    private var input: BookEpisodesSectionInputModel? = null
    private var continueJob: Job? = null
    private var isContinueLoading = false

    init {
        if (areEpisodesAvailable()) {
            observe(
                observeInput(
                    observeSavedFirstBookSeries = observeSavedFirstBookSeries,
                    localeObserver = localeObserver,
                    observeSeriesCoverAnimationsEnabled = observeSeriesCoverAnimationsEnabled,
                ),
            ) { latestInput ->
                input = latestInput
                uiState.value = toUiState(latestInput)
            }
            observe(observeIsProUser()) { latestIsPro -> isPro.value = latestIsPro }
        }
        observe(failureWatcher.observeFailures()) { uiAction.emit(BookEpisodesSectionUiAction.ShowPlaybackFailure) }
    }

    override fun handleEvent(event: BookEpisodesSectionUiEvent) {
        when (event) {
            BookEpisodesSectionUiEvent.OnCardClick -> {
                // Why: only a published series has a screen to open.
                if (input?.bookSeries !is BookSeriesModel.Loaded) return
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
        observeSavedFirstBookSeries: ObserveSavedFirstBookSeries,
        localeObserver: EpisodeLocaleObserver,
        observeSeriesCoverAnimationsEnabled: ObserveSeriesCoverAnimationsEnabled,
    ): Flow<BookEpisodesSectionInputModel> = combine(
        observeSavedFirstBookSeries(bookId),
        localeObserver.observeLocale(),
        observeSeriesCoverAnimationsEnabled(),
    ) { bookSeries, locale, areCoverAnimationsEnabled ->
        BookEpisodesSectionInputModel(
            bookSeries = bookSeries,
            locale = locale,
            areCoverAnimationsEnabled = areCoverAnimationsEnabled,
        )
    }

    private fun toUiState(input: BookEpisodesSectionInputModel): BookEpisodesSectionUiState =
        when (val bookSeries = input.bookSeries) {
            BookSeriesModel.Loading -> BookEpisodesSectionUiState.Loading

            BookSeriesModel.NotPublished -> BookEpisodesSectionUiState.ComingSoon

            is BookSeriesModel.Failed -> BookEpisodesSectionUiState.Hidden

            is BookSeriesModel.Loaded -> {
                val summary = progressSummarizer.calculateSummary(bookSeries.seriesProgress)
                BookEpisodesSectionUiState.Loaded(
                    bookId = bookId,
                    coverUrl = languagePicker.findCoverUrlOrNull(
                        series = bookSeries.seriesProgress.series,
                        appLanguage = input.locale.language,
                    ),
                    areCoverAnimationsEnabled = input.areCoverAnimationsEnabled,
                    episodeCount = summary.episodeCount,
                    listenedCount = summary.listenedCount,
                    percent = summary.percent,
                    isCompleted = summary.isCompleted,
                    continueAction = continueSelector
                        .findContinueEpisodeOrNull(listOf(bookSeries.seriesProgress))
                        ?.toSeriesContinueUiModel(),
                    isContinueLoading = isContinueLoading,
                )
            }
        }

    private fun onContinueClick() {
        // Why: a second tap while the first waits for the store would start the episode twice.
        if (continueJob?.isActive == true) return
        val currentInput = input ?: return
        val seriesProgress = (currentInput.bookSeries as? BookSeriesModel.Loaded)?.seriesProgress ?: return
        val continueEpisode = continueSelector.findContinueEpisodeOrNull(listOf(seriesProgress)) ?: return
        continueJob = viewModelScope.launch {
            playbackRequester
                .requestContinuePlayback(
                    continueEpisode = continueEpisode,
                    isPro = ::awaitIsProUser,
                    locale = currentInput.locale,
                    source = EpisodeAnalyticsSources.BOOK_DETAILS,
                    reason = null,
                )?.let { started ->
                    failureWatcher.watch(
                        bookId = started.bookId,
                        episodeNumber = started.episode.number,
                    )
                }
        }
    }

    /*
     * Why: a store that hasn't answered isn't a free account, whose tap opens the paywall: the button says it waits, as
     * a share link to a Pro episode does.
     */
    private suspend fun awaitIsProUser(): Boolean = isPro.value ?: run {
        setContinueLoading(true)
        val isProUser = isPro.filterNotNull().first()
        setContinueLoading(false)
        isProUser
    }

    private fun setContinueLoading(isLoading: Boolean) {
        isContinueLoading = isLoading
        input?.let { latestInput -> uiState.value = toUiState(latestInput) }
    }
}
