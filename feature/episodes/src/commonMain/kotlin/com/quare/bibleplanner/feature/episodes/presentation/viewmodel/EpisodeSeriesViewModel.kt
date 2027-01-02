package com.quare.bibleplanner.feature.episodes.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodeListenedActions
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.episode.restartIfEnded
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.isLocked
import com.quare.bibleplanner.core.episodes.domain.resolver.ContinueEpisodeSelector
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.domain.resolver.SeriesProgressSummarizer
import com.quare.bibleplanner.core.episodes.domain.resolver.findLanguageToOpenOrNull
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeDownloadEvents
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeDownloads
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.EpisodeSeriesNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.observe
import com.quare.bibleplanner.core.prostatus.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.domain.usecase.ObserveBookSeries
import com.quare.bibleplanner.feature.episodes.domain.usecase.ObserveSeriesCoverAnimationsEnabled
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeDownloadActions
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLocaleObserver
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePartGrouper
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackFailureWatcher
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodePlaybackRequester
import com.quare.bibleplanner.feature.episodes.presentation.helper.SeriesCompletionCelebrator
import com.quare.bibleplanner.feature.episodes.presentation.helper.ShownEpisodePlayers
import com.quare.bibleplanner.feature.episodes.presentation.helper.observeFailures
import com.quare.bibleplanner.feature.episodes.presentation.mapper.EpisodeRowMapper
import com.quare.bibleplanner.feature.episodes.presentation.mapper.toConnectionFailureCauseOrNull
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
import com.quare.bibleplanner.feature.episodes.presentation.model.getBookName
import kotlin.time.Duration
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
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    observeSeriesCoverAnimationsEnabled: ObserveSeriesCoverAnimationsEnabled,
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
    private var areCoverAnimationsEnabled = false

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
        // Why: it changes only a flag, so the episodes aren't grouped again.
        observe(observeSeriesCoverAnimationsEnabled()) { isEnabled ->
            areCoverAnimationsEnabled = isEnabled
            uiState.update { state ->
                (state as? EpisodeSeriesUiState.Loaded)?.copy(areCoverAnimationsEnabled = isEnabled) ?: state
            }
        }
        observe(failureWatcher.observeFailures()) { uiAction.emit(EpisodeSeriesUiAction.ShowPlaybackFailure) }
        observe(observeEpisodeDownloadEvents.observeFailures(bookId)) { event ->
            uiAction.emit(EpisodeSeriesUiAction.ShowDownloadFailure(event.isNoStorage))
        }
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
            // Why: marked in the language the row is shown in; heard to the end in one language counts for all.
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
            playbackController.restartIfEnded(
                bookId = bookId,
                episodeNumber = episodeNumber,
            )
            viewModelScope.launch {
                listenedActions.markNotListened(
                    bookId = bookId,
                    episodeNumber = episodeNumber,
                    source = EpisodeAnalyticsSources.EPISODE_SERIES,
                )
            }
        }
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

    private fun findDownloadKeyOrNull(episodeNumber: Int): EpisodeDownloadKeyModel? {
        val currentInput = input ?: return null
        val episode = findEpisodeOrNull(
            input = currentInput,
            episodeNumber = episodeNumber,
        ) ?: return null
        return languagePicker.findDownloadKeyOrNull(
            bookId = bookId,
            episode = episode,
            appLanguage = currentInput.locale.language,
        )
    }

    private fun toDownloadsUiModel(input: EpisodeSeriesInputModel): EpisodeDownloadsUiModel? {
        if (!input.downloads.isSupported) return null
        val items = input.downloads.downloads.map { download ->
            EpisodeDownloadItemUiModel(
                bookId = download.key.bookId,
                bookName = input.locale.getBookName(download.key.bookId),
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

        is BookSeriesModel.Failed -> EpisodeSeriesUiState.Failed(
            isAppCheckRejected = series.failure == EpisodeFailureModel.APP_CHECK_REJECTED,
            cause = series.failure.toConnectionFailureCauseOrNull(),
        )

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
                bookName = input.locale.getBookName(bookId),
                coverUrl = languagePicker.findCoverUrlOrNull(
                    series = seriesProgress.series,
                    appLanguage = input.locale.language,
                ),
                areCoverAnimationsEnabled = areCoverAnimationsEnabled,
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
        val continueEpisode = continueSelector.findContinueEpisodeOrNull(listOf(seriesProgress)) ?: return
        viewModelScope.launch {
            playbackRequester
                .requestContinuePlayback(
                    continueEpisode = continueEpisode,
                    isPro = { currentInput.isPro },
                    locale = currentInput.locale,
                    source = EpisodeAnalyticsSources.EPISODE_SERIES,
                    reason = null,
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
                preferredLanguage = (input.bookSeries as? BookSeriesModel.Loaded)
                    ?.seriesProgress
                    ?.findLanguageToOpenOrNull(
                        episodeNumber = episode.number,
                        appLanguage = input.locale.language,
                        downloads = input.downloads.downloads,
                    ),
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
