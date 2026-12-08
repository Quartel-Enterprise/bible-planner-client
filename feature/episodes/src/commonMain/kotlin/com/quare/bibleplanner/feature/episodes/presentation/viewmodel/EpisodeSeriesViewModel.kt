package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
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
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePartGrouper
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackFailureWatcher
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackRequester
import com.quare.bibleplanner.feature.episodes.presentation.helper.SeriesProgressSummarizer
import com.quare.bibleplanner.feature.episodes.presentation.helper.isLocked
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodeRowMapper
import com.quare.bibleplanner.feature.episodes.presentation.mapper.toSeriesContinueUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeAnalyticsSources
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePartUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowContextModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesInputModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSeriesUiState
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Duration

@OptIn(ExperimentalCoroutinesApi::class)
class EpisodeSeriesViewModel internal constructor(
    private val route: EpisodeSeriesNavRoute,
    private val progressSummarizer: SeriesProgressSummarizer,
    private val continueSelector: ContinueEpisodeSelector,
    private val partGrouper: EpisodePartGrouper,
    private val rowMapper: EpisodeRowMapper,
    private val playbackRequester: EpisodePlaybackRequester,
    private val failureWatcher: EpisodePlaybackFailureWatcher,
    private val navigator: Navigator,
    trackEvent: TrackEvent,
    observeBookSeries: ObserveBookSeries,
    localeObserver: EpisodeLocaleObserver,
    observeIsProUser: ObserveIsProUser,
    playbackController: EpisodePlaybackController,
) : TrackedViewModel<EpisodeSeriesUiEvent>(trackEvent) {
    val uiState: StateFlow<EpisodeSeriesUiState>
        field = MutableStateFlow<EpisodeSeriesUiState>(EpisodeSeriesUiState.Loading)

    val uiAction: SharedFlow<EpisodeSeriesUiAction>
        field = MutableSharedFlow<EpisodeSeriesUiAction>()

    // Why: SwiftUI can't collect a Flow; it observes the screen through these, built only when it asks for them.
    val stateWatcher: FlowWatcher<EpisodeSeriesUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<EpisodeSeriesUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    private val bookId = BookId.valueOf(route.bookId)
    private val retryCount = MutableStateFlow(0)
    private var input: EpisodeSeriesInputModel? = null

    init {
        observe(
            combine(
                retryCount.flatMapLatest { observeBookSeries(bookId) },
                localeObserver.observeLocale(),
                observeIsProUser(),
                observeSessionWithoutPosition(playbackController),
            ) { bookSeries, locale, isPro, session ->
                EpisodeSeriesInputModel(
                    bookSeries = bookSeries,
                    locale = locale,
                    isPro = isPro,
                    session = session,
                )
            },
        ) { latestInput ->
            input = latestInput
            uiState.value = toUiState(latestInput)
        }
        observe(failureWatcher.observeFailures()) { uiAction.emit(EpisodeSeriesUiAction.ShowPlaybackFailure) }
    }

    override fun handleEvent(event: EpisodeSeriesUiEvent) {
        when (event) {
            is EpisodeSeriesUiEvent.OnEpisodeClick -> onEpisodeClick(event.episodeNumber)

            EpisodeSeriesUiEvent.OnContinueClick -> onContinueClick()

            EpisodeSeriesUiEvent.OnBackClick -> {
                trackBackClicked(isBesideList = false)
                navigator.navigateBack()
            }

            EpisodeSeriesUiEvent.OnCloseClick -> {
                trackBackClicked(isBesideList = true)
                navigator.navigateBackFrom(route)
            }

            EpisodeSeriesUiEvent.OnRetryClick -> retryCount.value++
        }
    }

    // Why: the player moves the position several times a second, which no row shows, so only other changes rebuild it.
    private fun observeSessionWithoutPosition(
        playbackController: EpisodePlaybackController,
    ): Flow<EpisodePlaybackSessionModel?> = playbackController.state
        .map { playbackState -> playbackState.session?.copy(position = Duration.ZERO) }
        .distinctUntilChanged()

    private fun toUiState(input: EpisodeSeriesInputModel): EpisodeSeriesUiState = when (val series = input.bookSeries) {
        BookSeriesModel.Loading -> EpisodeSeriesUiState.Loading

        BookSeriesModel.NotPublished -> EpisodeSeriesUiState.NotPublished

        BookSeriesModel.Failed -> EpisodeSeriesUiState.Failed

        is BookSeriesModel.Loaded -> {
            val seriesProgress = series.seriesProgress
            val continueEpisode = continueSelector.findContinueEpisodeOrNull(listOf(seriesProgress))
            val summary = progressSummarizer.calculateSummary(seriesProgress)
            val rowContext = EpisodeRowContextModel(
                bookId = bookId,
                progress = seriesProgress.progress,
                appLanguage = input.locale.language,
                isPro = input.isPro,
                session = input.session,
            )
            EpisodeSeriesUiState.Loaded(
                bookId = bookId,
                bookName = input.locale.bookNames[bookId] ?: bookId.name,
                listenedCount = summary.listenedCount,
                episodeCount = summary.episodeCount,
                percent = summary.percent,
                continueAction = continueEpisode?.toSeriesContinueUiModel(),
                parts = partGrouper
                    .buildGroups(
                        series = seriesProgress.series,
                        appLanguage = input.locale.language,
                    ).map { group ->
                        EpisodePartUiModel(
                            title = group.title,
                            rows = group.episodes.map { episode ->
                                rowMapper.toRow(
                                    episode = episode,
                                    context = rowContext,
                                )
                            },
                        )
                    },
            )
        }
    }

    private fun onEpisodeClick(episodeNumber: Int) {
        val currentInput = input ?: return
        val episode = findEpisodeOrNull(
            input = currentInput,
            episodeNumber = episodeNumber,
        ) ?: return
        trackEvent(
            name = AnalyticsEventNames.EPISODE_CLICKED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                AnalyticsParams.EPISODE_NUMBER to episode.number,
                AnalyticsParams.IS_LOCKED to episode.isLocked(currentInput.isPro),
                AnalyticsParams.SOURCE to EpisodeAnalyticsSources.EPISODE_SERIES,
            ),
        )
        play(
            input = currentInput,
            episode = episode,
        )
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
                    source = EpisodeAnalyticsSources.EPISODE_SERIES,
                )?.let { started ->
                    failureWatcher.watch(
                        bookId = started.bookId,
                        episodeNumber = started.episode.number,
                    )
                }
        }
    }

    private fun play(
        input: EpisodeSeriesInputModel,
        episode: EpisodeModel,
    ) {
        viewModelScope.launch {
            val isStarted = playbackRequester.requestPlayback(
                bookId = bookId,
                episode = episode,
                isPro = input.isPro,
                locale = input.locale,
                preferredLanguage = null,
            )
            if (isStarted) {
                failureWatcher.watch(
                    bookId = bookId,
                    episodeNumber = episode.number,
                )
            }
        }
    }

    private fun findEpisodeOrNull(
        input: EpisodeSeriesInputModel,
        episodeNumber: Int,
    ): EpisodeModel? = (input.bookSeries as? BookSeriesModel.Loaded)
        ?.seriesProgress
        ?.series
        ?.episodes
        ?.find { episode -> episode.number == episodeNumber }

    private fun trackBackClicked(isBesideList: Boolean) {
        trackEvent(
            name = AnalyticsEventNames.EPISODE_SERIES_BACK_CLICKED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                AnalyticsParams.IS_BESIDE_LIST to isBesideList,
            ),
        )
    }
}
