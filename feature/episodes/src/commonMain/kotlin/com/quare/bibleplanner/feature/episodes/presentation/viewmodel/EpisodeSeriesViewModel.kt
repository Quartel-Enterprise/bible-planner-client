package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadEventModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeDownloadEvents
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeDownloads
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
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeDownloadActions
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLanguagePicker
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeListenedActions
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLocaleObserver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePartGrouper
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackFailureWatcher
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackRequester
import com.quare.bibleplanner.feature.episodes.presentation.helper.SeriesCompletionCelebrator
import com.quare.bibleplanner.feature.episodes.presentation.helper.SeriesProgressSummarizer
import com.quare.bibleplanner.feature.episodes.presentation.helper.ShownEpisodePlayers
import com.quare.bibleplanner.feature.episodes.presentation.helper.isLocked
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodeRowMapper
import com.quare.bibleplanner.feature.episodes.presentation.mapper.toSeriesContinueUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeAnalyticsSources
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeDownloadItemUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeDownloadsUiModel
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
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterIsInstance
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
    private val downloadActions: EpisodeDownloadActions,
    private val listenedActions: EpisodeListenedActions,
    private val languagePicker: EpisodeLanguagePicker,
    private val celebrator: SeriesCompletionCelebrator,
    private val navigator: Navigator,
    private val playbackController: EpisodePlaybackController,
    trackEvent: TrackEvent,
    observeBookSeries: ObserveBookSeries,
    localeObserver: EpisodeLocaleObserver,
    observeIsProUser: ObserveIsProUser,
    observeEpisodeDownloads: ObserveEpisodeDownloads,
    observeEpisodeDownloadEvents: ObserveEpisodeDownloadEvents,
    shownEpisodePlayers: ShownEpisodePlayers,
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
                combine(
                    retryCount.flatMapLatest { observeBookSeries(bookId) },
                    celebrator.observeCelebratedCount(bookId),
                    shownEpisodePlayers.observeIsAnyShown(),
                    ::Triple,
                ),
                localeObserver.observeLocale(),
                observeIsProUser(),
                observeSessionWithoutPosition(playbackController),
                observeEpisodeDownloads(),
            ) { (bookSeries, celebratedCount, isPlayerShown), locale, isPro, session, downloads ->
                EpisodeSeriesInputModel(
                    bookSeries = bookSeries,
                    locale = locale,
                    isPro = isPro,
                    session = session,
                    downloads = downloads,
                    celebratedEpisodeCount = celebratedCount,
                    isPlayerShown = isPlayerShown,
                )
            },
        ) { latestInput ->
            input = latestInput
            uiState.value = toUiState(latestInput)
        }
        observe(failureWatcher.observeFailures()) { uiAction.emit(EpisodeSeriesUiAction.ShowPlaybackFailure) }
        observe(
            observeEpisodeDownloadEvents()
                .filterIsInstance<EpisodeDownloadEventModel.Failed>()
                .filter { event -> event.key.bookId == bookId },
        ) { event -> uiAction.emit(EpisodeSeriesUiAction.ShowDownloadFailure(event.isNoStorage)) }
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

            is EpisodeSeriesUiEvent.OnDownloadClick -> onDownloadClick(event.episodeNumber)

            is EpisodeSeriesUiEvent.OnCancelDownloadClick ->
                findDownloadKeyOrNull(event.episodeNumber)?.let(downloadActions::cancel)

            is EpisodeSeriesUiEvent.OnDeleteDownloadClick -> findDownloadKeyOrNull(event.episodeNumber)?.let { key ->
                viewModelScope.launch {
                    downloadActions.delete(
                        key = key,
                        source = EpisodeAnalyticsSources.EPISODE_SERIES,
                    )
                }
            }

            EpisodeSeriesUiEvent.OnManageDownloadsClick -> Unit

            is EpisodeSeriesUiEvent.OnDeleteListedDownloadClick -> viewModelScope.launch {
                downloadActions.deleteFromList(
                    EpisodeDownloadKeyModel(
                        bookId = event.bookId,
                        episode = event.episodeNumber,
                        language = event.language,
                    ),
                )
            }

            is EpisodeSeriesUiEvent.OnSeriesCompletedShown -> viewModelScope.launch {
                celebrator.markShown(
                    bookId = bookId,
                    episodeCount = event.episodeCount,
                    source = EpisodeAnalyticsSources.EPISODE_SERIES,
                )
            }

            is EpisodeSeriesUiEvent.OnListenedToggle -> onListenedToggle(
                episodeNumber = event.episodeNumber,
                isListened = event.isListened,
            )

            EpisodeSeriesUiEvent.OnDeleteAllDownloadsClick -> {
                val count = input?.downloads?.downloads?.size ?: 0
                viewModelScope.launch { downloadActions.deleteAll(count) }
            }
        }
    }

    private fun onListenedToggle(
        episodeNumber: Int,
        isListened: Boolean,
    ) {
        if (isListened) {
            // Why: marked in the language the row plays, as hearing it to the end would.
            val language = findDownloadKeyOrNull(episodeNumber)?.language ?: return
            viewModelScope.launch {
                listenedActions.markListened(
                    bookId = bookId,
                    episodeNumber = episodeNumber,
                    language = language,
                    source = EpisodeAnalyticsSources.EPISODE_SERIES,
                )
            }
        } else {
            val currentInput = input ?: return
            findEpisodeOrNull(
                input = currentInput,
                episodeNumber = episodeNumber,
            ) ?: return
            restartIfLoaded(episodeNumber)
            viewModelScope.launch {
                listenedActions.markNotListened(
                    bookId = bookId,
                    episodeNumber = episodeNumber,
                    source = EpisodeAnalyticsSources.EPISODE_SERIES,
                )
            }
        }
    }

    // Why: the player would otherwise go on from, and save again, the position the episode was just sent back from.
    private fun restartIfLoaded(episodeNumber: Int) {
        val session = playbackController.state.value.session ?: return
        // Why: an ended session too, or a later save of it (on stop) would mark the episode as listened again.
        if (session.bookId == bookId && session.episode == episodeNumber) playbackController.seekTo(Duration.ZERO)
    }

    private fun onDownloadClick(episodeNumber: Int) {
        val currentInput = input ?: return
        val key = findDownloadKeyOrNull(episodeNumber) ?: return
        viewModelScope.launch {
            downloadActions.download(
                key = key,
                isPro = currentInput.isPro,
            )
        }
    }

    // Why: the same language the row's title and download state are shown in.
    private fun findDownloadKeyOrNull(episodeNumber: Int): EpisodeDownloadKeyModel? {
        val currentInput = input ?: return null
        val episode = findEpisodeOrNull(
            input = currentInput,
            episodeNumber = episodeNumber,
        ) ?: return null
        val language = languagePicker.findLanguageOrNull(
            episode = episode,
            appLanguage = currentInput.locale.language,
        ) ?: return null
        return EpisodeDownloadKeyModel(
            bookId = bookId,
            episode = episodeNumber,
            language = language,
        )
    }

    private fun toDownloadsUiModel(input: EpisodeSeriesInputModel): EpisodeDownloadsUiModel? {
        if (!input.downloads.isSupported) return null
        val items = input.downloads.downloads.map { download ->
            EpisodeDownloadItemUiModel(
                bookId = download.key.bookId,
                bookName = input.locale.bookNames[download.key.bookId] ?: download.key.bookId.name,
                episodeNumber = download.key.episode,
                language = download.key.language,
                sizeBytes = download.sizeBytes,
            )
        }
        return EpisodeDownloadsUiModel(
            items = items,
            totalBytes = items.sumOf(EpisodeDownloadItemUiModel::sizeBytes),
        )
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
                downloads = input.downloads,
            )
            EpisodeSeriesUiState.Loaded(
                bookId = bookId,
                bookName = input.locale.bookNames[bookId] ?: bookId.name,
                coverUrl = languagePicker.findCoverUrlOrNull(
                    series = seriesProgress.series,
                    appLanguage = input.locale.language,
                ),
                listenedCount = summary.listenedCount,
                episodeCount = summary.episodeCount,
                percent = summary.percent,
                isCompleted = summary.isCompleted,
                // Why: a player on screen celebrates the series itself, so the two never both show it.
                pendingCelebrationEpisodeCount = celebrator
                    .findPendingCelebrationOrNull(
                        summary = summary,
                        celebratedEpisodeCount = input.celebratedEpisodeCount,
                    )?.takeUnless { input.isPlayerShown },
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
                downloads = toDownloadsUiModel(input),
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
